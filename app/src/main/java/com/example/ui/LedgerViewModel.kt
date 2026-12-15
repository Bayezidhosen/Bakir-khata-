package com.example.ui

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AppDatabase
import com.example.data.AppPreferences
import com.example.data.AppSettingsState
import com.example.data.AppThemeMode
import com.example.data.BackupPayload
import com.example.data.CustomerEntity
import com.example.data.CustomerSummary
import com.example.data.DailyEntryEntity
import com.example.data.FinancialReportSummary
import com.example.data.HomeLedgerSnapshot
import com.example.data.LedgerRepository
import com.example.data.ProductEntity
import com.example.data.ReminderChannel
import com.example.data.ReminderHistoryEntity
import com.example.data.TransactionEntity
import com.example.data.TransactionType
import com.example.util.BanglaFormat
import com.example.util.NotificationHelper
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.Calendar

enum class AppTab {
    CUSTOMERS,
    SALES_EXPENSES,
    PRODUCTS,
    SETTINGS,
}

sealed class UndoAction {
    data class AddedTransaction(val transactionId: Long) : UndoAction()
    data class EditedTransaction(val previous: TransactionEntity) : UndoAction()
    data class DeletedTransaction(val deleted: TransactionEntity) : UndoAction()
}

data class LedgerUiState(
    val isLoading: Boolean = true,
    val activeTab: AppTab = AppTab.CUSTOMERS,
    val searchQuery: String = "",
    val productSearchQuery: String = "",
    val customers: List<CustomerSummary> = emptyList(),
    val filteredCustomers: List<CustomerSummary> = emptyList(),
    val allTransactions: List<TransactionEntity> = emptyList(),
    val dailyEntries: List<DailyEntryEntity> = emptyList(),
    val products: List<ProductEntity> = emptyList(),
    val filteredProducts: List<ProductEntity> = emptyList(),
    val totalDueAll: Double = 0.0,
    val todayCredit: Double = 0.0,
    val todayCollection: Double = 0.0,
    val overdueCustomersCount: Int = 0,
    val selectedCustomerId: Long? = null,
    val selectedCustomer: CustomerSummary? = null,
    val selectedCustomerTransactions: List<TransactionEntity> = emptyList(),
    val selectedCustomerReminders: List<ReminderHistoryEntity> = emptyList(),
    val dailyReport: FinancialReportSummary = FinancialReportSummary(0.0, 0.0, 0.0, 0.0, 0.0, 0, 0, 0, 0),
    val monthlyReport: FinancialReportSummary = FinancialReportSummary(0.0, 0.0, 0.0, 0.0, 0.0, 0, 0, 0, 0),
    val selectedReportYear: Int = Calendar.getInstance().get(Calendar.YEAR),
    val selectedReportMonth: Int = Calendar.getInstance().get(Calendar.MONTH),
    val settings: AppSettingsState = AppSettingsState(),
    val isPinLocked: Boolean = false,
    val isBackupReminderDue: Boolean = false,
    val undoAvailable: Boolean = false,
    val pendingRestorePayload: BackupPayload? = null,
)

class LedgerViewModel(application: Application) : AndroidViewModel(application) {
    private val appContext = application.applicationContext
    private val preferences = AppPreferences(appContext)
    private val repository: LedgerRepository

    init {
        val db = AppDatabase.getInstance(appContext)
        repository = LedgerRepository(appContext, db.ledgerDao())
        viewModelScope.launch {
            repository.ensureSampleDataSeeded()
        }
    }

    private val _activeTab = MutableStateFlow(AppTab.CUSTOMERS)
    private val _searchQuery = MutableStateFlow("")
    private val _productSearchQuery = MutableStateFlow("")
    private val _selectedCustomerId = MutableStateFlow<Long?>(null)
    private val _pendingRestorePayload = MutableStateFlow<BackupPayload?>(null)
    private val _settings = MutableStateFlow(preferences.loadSettings())
    private val _isLocked = MutableStateFlow(preferences.loadSettings().pinEnabled)
    private val _undoStack = MutableStateFlow<UndoAction?>(null)

    private val nowCal = Calendar.getInstance()
    private val _reportYear = MutableStateFlow(nowCal.get(Calendar.YEAR))
    private val _reportMonth = MutableStateFlow(nowCal.get(Calendar.MONTH))

    private val _messages = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val messages = _messages.asSharedFlow()

    @OptIn(ExperimentalCoroutinesApi::class)
    private val selectedTransactionsFlow = _selectedCustomerId.flatMapLatest { id ->
        if (id == null) flowOf(emptyList()) else repository.observeCustomerTransactions(id)
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    private val selectedRemindersFlow = _selectedCustomerId.flatMapLatest { id ->
        if (id == null) flowOf(emptyList()) else repository.observeCustomerReminders(id)
    }

    private data class FilterNavBundle(
        val tab: AppTab,
        val query: String,
        val productQuery: String,
        val selectedId: Long?,
        val reportYear: Int,
        val reportMonth: Int,
    )

    private data class SettingsLockBundle(
        val settings: AppSettingsState,
        val isLocked: Boolean,
        val undoAction: UndoAction?,
        val pendingRestore: BackupPayload?,
    )

    private val filterNavFlow = combine(
        combine(_activeTab, _searchQuery, _productSearchQuery) { tab, q, pq -> Triple(tab, q, pq) },
        combine(_selectedCustomerId, _reportYear, _reportMonth) { id, yr, mo -> Triple(id, yr, mo) },
    ) { left, right ->
        FilterNavBundle(
            tab = left.first,
            query = left.second,
            productQuery = left.third,
            selectedId = right.first,
            reportYear = right.second,
            reportMonth = right.third,
        )
    }

    private val settingsLockFlow = combine(
        _settings,
        _isLocked,
        _undoStack,
        _pendingRestorePayload,
    ) { settings, locked, undo, restore ->
        SettingsLockBundle(settings, locked, undo, restore)
    }

    private data class RepoDataBundle(
        val snapshot: HomeLedgerSnapshot,
        val dailyEntries: List<DailyEntryEntity>,
        val products: List<ProductEntity>,
        val selectedTxs: List<TransactionEntity>,
        val selectedReminders: List<ReminderHistoryEntity>,
    )

    private val repoDataFlow = combine(
        repository.homeSnapshot,
        repository.allDailyEntries,
        repository.allProducts,
        selectedTransactionsFlow,
        selectedRemindersFlow,
    ) { snapshot, dailyEntries, products, selectedTxs, selectedReminders ->
        RepoDataBundle(snapshot, dailyEntries, products, selectedTxs, selectedReminders)
    }

    val uiState: StateFlow<LedgerUiState> = combine(
        repoDataFlow,
        filterNavFlow,
        settingsLockFlow,
    ) { repo, nav, sec ->
        val snapshot = repo.snapshot
        val dailyEntries = repo.dailyEntries
        val products = repo.products
        val selectedTxs = repo.selectedTxs
        val selectedReminders = repo.selectedReminders

        val normalizedQuery = BanglaFormat.toEnglishDigits(nav.query.trim()).lowercase()
        val filteredCustomers = if (normalizedQuery.isBlank()) {
            snapshot.customers
        } else {
            snapshot.customers.filter { summary ->
                val nameMatch = summary.customer.name.lowercase().contains(normalizedQuery)
                val phoneNorm = BanglaFormat.toEnglishDigits(summary.customer.phone)
                    .replace("-", "")
                    .replace(" ", "")
                val queryDigits = normalizedQuery.replace("-", "").replace(" ", "")
                val phoneMatch = queryDigits.isNotEmpty() && phoneNorm.contains(queryDigits)
                val rawPhoneMatch = summary.customer.phone.lowercase().contains(normalizedQuery)
                nameMatch || phoneMatch || rawPhoneMatch
            }
        }

        val prodQuery = nav.productQuery.trim().lowercase()
        val filteredProducts = if (prodQuery.isBlank()) {
            products
        } else {
            products.filter { it.name.lowercase().contains(prodQuery) || it.unit.lowercase().contains(prodQuery) }
        }

        val selectedSummary = snapshot.customers.find { it.customer.id == nav.selectedId }

        val (todayStart, todayEnd) = BanglaFormat.dayBounds()
        val dailyReport = repository.computeReportForRange(
            startMillis = todayStart,
            endMillis = todayEnd,
            transactions = snapshot.allTransactions,
            dailyEntries = dailyEntries,
        )

        val (monthStart, monthEnd) = BanglaFormat.monthBounds(nav.reportYear, nav.reportMonth)
        val monthlyReport = repository.computeReportForRange(
            startMillis = monthStart,
            endMillis = monthEnd,
            transactions = snapshot.allTransactions,
            dailyEntries = dailyEntries,
        )

        LedgerUiState(
            isLoading = false,
            activeTab = nav.tab,
            searchQuery = nav.query,
            productSearchQuery = nav.productQuery,
            customers = snapshot.customers,
            filteredCustomers = filteredCustomers,
            allTransactions = snapshot.allTransactions,
            dailyEntries = dailyEntries,
            products = products,
            filteredProducts = filteredProducts,
            totalDueAll = snapshot.totalDueAll,
            todayCredit = snapshot.todayCredit,
            todayCollection = snapshot.todayCollection,
            overdueCustomersCount = snapshot.overdueCustomersCount,
            selectedCustomerId = selectedSummary?.customer?.id,
            selectedCustomer = selectedSummary,
            selectedCustomerTransactions = selectedTxs,
            selectedCustomerReminders = selectedReminders,
            dailyReport = dailyReport,
            monthlyReport = monthlyReport,
            selectedReportYear = nav.reportYear,
            selectedReportMonth = nav.reportMonth,
            settings = sec.settings,
            isPinLocked = sec.isLocked && sec.settings.pinEnabled,
            isBackupReminderDue = preferences.isBackupReminderDue(),
            undoAvailable = sec.undoAction != null,
            pendingRestorePayload = sec.pendingRestore,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = LedgerUiState(),
    )

    fun selectTab(tab: AppTab) {
        _activeTab.value = tab
    }

    fun updateSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun updateProductSearchQuery(query: String) {
        _productSearchQuery.value = query
    }

    fun selectCustomer(customerId: Long?) {
        _selectedCustomerId.value = customerId
    }

    fun stepReportMonth(delta: Int) {
        val cal = Calendar.getInstance().apply {
            set(Calendar.YEAR, _reportYear.value)
            set(Calendar.MONTH, _reportMonth.value)
            add(Calendar.MONTH, delta)
        }
        _reportYear.value = cal.get(Calendar.YEAR)
        _reportMonth.value = cal.get(Calendar.MONTH)
    }

    // Customers
    fun addCustomer(
        name: String,
        phone: String,
        note: String,
        dueDateMillis: Long? = null,
        selectAfter: Boolean = false,
    ) {
        viewModelScope.launch {
            val newId = repository.addCustomer(name, phone, note, dueDateMillis)
            if (selectAfter) _selectedCustomerId.value = newId
            _messages.emit("নতুন ক্রেতা \"$name\" যোগ করা হয়েছে")
        }
    }

    fun updateCustomer(customer: CustomerEntity, currentDue: Double = 0.0) {
        viewModelScope.launch {
            repository.updateCustomer(customer)
            val dueMillis = customer.dueDateMillis
            if (dueMillis != null && currentDue > 0.0 && _settings.value.dueNotificationsEnabled) {
                NotificationHelper.scheduleDueNotification(
                    context = appContext,
                    customerId = customer.id,
                    customerName = customer.name,
                    dueAmount = currentDue,
                    dueDateMillis = dueMillis,
                )
            }
            _messages.emit("ক্রেতার তথ্য হালনাগাদ করা হয়েছে")
        }
    }

    fun updateCustomerDueDate(summary: CustomerSummary, dueDateMillis: Long?) {
        viewModelScope.launch {
            val updated = summary.customer.copy(dueDateMillis = dueDateMillis)
            repository.updateCustomer(updated)
            if (dueDateMillis != null && summary.totalDue > 0.0 && _settings.value.dueNotificationsEnabled) {
                NotificationHelper.scheduleDueNotification(
                    context = appContext,
                    customerId = updated.id,
                    customerName = updated.name,
                    dueAmount = summary.totalDue,
                    dueDateMillis = dueDateMillis,
                )
                _messages.emit("আদায়ের তারিখ ও রিমাইন্ডার সেট করা হয়েছে")
            } else if (dueDateMillis == null) {
                _messages.emit("আদায়ের তারিখ সরানো হয়েছে")
            } else {
                _messages.emit("আদায়ের তারিখ সংরক্ষণ করা হয়েছে")
            }
        }
    }

    fun deleteCustomer(customerId: Long, customerName: String) {
        viewModelScope.launch {
            if (_selectedCustomerId.value == customerId) _selectedCustomerId.value = null
            repository.deleteCustomer(customerId)
            _messages.emit("\"$customerName\"-এর খাতা মুছে ফেলা হয়েছে")
        }
    }

    // Transactions + Undo + Edit
    fun addTransaction(
        customerId: Long,
        type: String,
        amount: Double,
        dateMillis: Long,
        note: String,
    ) {
        viewModelScope.launch {
            val insertedId = repository.addTransaction(
                customerId = customerId,
                type = type,
                amount = amount,
                dateMillis = dateMillis,
                note = note,
            )
            _undoStack.value = UndoAction.AddedTransaction(insertedId)
            val label = if (type == TransactionType.CREDIT) {
                "বাকি হিসাব যোগ করা হয়েছে"
            } else {
                "টাকা আদায় সংরক্ষণ করা হয়েছে"
            }
            _messages.emit(label)
        }
    }

    fun updateTransaction(
        original: TransactionEntity,
        newType: String,
        newAmount: Double,
        newDateMillis: Long,
        newNote: String,
    ) {
        viewModelScope.launch {
            _undoStack.value = UndoAction.EditedTransaction(original)
            repository.updateTransaction(
                original.copy(
                    type = newType,
                    amount = newAmount,
                    dateMillis = newDateMillis,
                    note = newNote.trim(),
                ),
            )
            _messages.emit("লেনদেনটি সংশোধন করা হয়েছে")
        }
    }

    fun deleteTransaction(transaction: TransactionEntity) {
        viewModelScope.launch {
            _undoStack.value = UndoAction.DeletedTransaction(transaction)
            repository.deleteTransaction(transaction.id)
            _messages.emit("লেনদেনটি মুছে ফেলা হয়েছে")
        }
    }

    fun undoLastTransactionChange() {
        val action = _undoStack.value ?: return
        viewModelScope.launch {
            _undoStack.value = null
            when (action) {
                is UndoAction.AddedTransaction -> {
                    repository.deleteTransaction(action.transactionId)
                    _messages.emit("সর্বশেষ যোগ করা লেনদেন বাতিল করা হয়েছে")
                }
                is UndoAction.EditedTransaction -> {
                    repository.insertTransactionExact(action.previous)
                    _messages.emit("সংশোধন বাতিল করে আগের হিসাব ফেরত আনা হয়েছে")
                }
                is UndoAction.DeletedTransaction -> {
                    repository.insertTransactionExact(action.deleted)
                    _messages.emit("মুছে ফেলা লেনদেনটি ফেরত আনা হয়েছে")
                }
            }
        }
    }

    // Daily Sales & Expenses
    fun addDailyEntry(
        type: String,
        title: String,
        amount: Double,
        dateMillis: Long,
        note: String,
    ) {
        viewModelScope.launch {
            repository.addDailyEntry(type, title, amount, dateMillis, note)
            val label = if (type == com.example.data.DailyEntryType.SALE) {
                "দৈনিক বিক্রি যোগ করা হয়েছে"
            } else {
                "দোকান খরচ যোগ করা হয়েছে"
            }
            _messages.emit(label)
        }
    }

    fun updateDailyEntry(entry: DailyEntryEntity) {
        viewModelScope.launch {
            repository.updateDailyEntry(entry)
            _messages.emit("হিসাবটি হালনাগাদ করা হয়েছে")
        }
    }

    fun deleteDailyEntry(entryId: Long) {
        viewModelScope.launch {
            repository.deleteDailyEntry(entryId)
            _messages.emit("হিসাবটি মুছে ফেলা হয়েছে")
        }
    }

    // Products & Prices
    fun addProduct(name: String, unit: String, price: Double) {
        viewModelScope.launch {
            repository.addProduct(name, unit, price)
            _messages.emit("নতুন পণ্য \"$name\" যোগ করা হয়েছে")
        }
    }

    fun updateProduct(product: ProductEntity) {
        viewModelScope.launch {
            repository.updateProduct(product)
            _messages.emit("পণ্যের দাম ও তথ্য হালনাগাদ হয়েছে")
        }
    }

    fun deleteProduct(productId: Long) {
        viewModelScope.launch {
            repository.deleteProduct(productId)
            _messages.emit("পণ্যটি তালিকা থেকে মুছে ফেলা হয়েছে")
        }
    }

    // Reminder History
    fun logPaymentReminder(
        customerId: Long,
        channel: String,
        dueAmount: Double,
        message: String,
    ) {
        viewModelScope.launch {
            repository.logReminder(customerId, channel, dueAmount, message)
            if (channel == ReminderChannel.PHONE) {
                _messages.emit("তাগাদার ইতিহাস সংরক্ষণ করা হয়েছে")
            }
        }
    }

    fun sendDueAlertsNotificationNow() {
        val dueCustomers = uiState.value.customers.filter {
            val d = it.customer.dueDateMillis
            val (_, todayEnd) = BanglaFormat.dayBounds()
            d != null && it.totalDue > 0.0 && d <= todayEnd
        }
        if (dueCustomers.isEmpty()) {
            showMessage("আজকের কোনো বকেয়া আদায়ের তারিখ পার হয়নি")
            return
        }
        val names = dueCustomers.take(3).joinToString(", ") { it.customer.name }
        val total = dueCustomers.sumOf { it.totalDue }
        NotificationHelper.showDueNotificationNow(
            context = appContext,
            notificationId = 9001,
            title = "আদায়ের তারিখ হয়েছে (${BanglaFormat.toBanglaDigits(dueCustomers.size.toString())} জন)",
            body = "$names — মোট পাওনা ${BanglaFormat.formatTaka(total)}",
        )
        showMessage("তাগাদা নোটিফিকেশন পাঠানো হয়েছে")
    }

    // Theme, PIN, Backup Reminder Settings
    fun toggleDarkMode(enabled: Boolean) {
        val mode = if (enabled) AppThemeMode.DARK else AppThemeMode.LIGHT
        preferences.setThemeMode(mode)
        _settings.value = preferences.loadSettings()
    }

    fun setPinCode(pin: String) {
        preferences.setPin(pin)
        _settings.value = preferences.loadSettings()
        _isLocked.value = false
        showMessage("৪ সংখ্যার পিন লক চালু করা হয়েছে")
    }

    fun removePinCode() {
        preferences.clearPin()
        _settings.value = preferences.loadSettings()
        _isLocked.value = false
        showMessage("অ্যাপ পিন লক বন্ধ করা হয়েছে")
    }

    fun verifyPin(pin: String): Boolean = preferences.verifyPin(pin)

    fun unlockApp() {
        _isLocked.value = false
    }

    fun lockAppNow() {
        if (_settings.value.pinEnabled) {
            _isLocked.value = true
        }
    }

    fun setBackupReminderDays(days: Int) {
        preferences.setBackupReminderDays(days)
        _settings.value = preferences.loadSettings()
    }

    fun setDueNotificationsEnabled(enabled: Boolean) {
        preferences.setDueNotificationsEnabled(enabled)
        _settings.value = preferences.loadSettings()
    }

    // Backup & Restore
    fun exportBackupToUri(uri: Uri) {
        viewModelScope.launch {
            repository.exportBackup(uri)
                .onSuccess { count ->
                    preferences.updateLastBackupMillis()
                    _settings.value = preferences.loadSettings()
                    _messages.emit(
                        "সফলভাবে ব্যাকআপ সংরক্ষণ হয়েছে (${BanglaFormat.toBanglaDigits(count.toString())} জন ক্রেতা)",
                    )
                }
                .onFailure { err ->
                    _messages.emit(err.message ?: "ব্যাকআপ সংরক্ষণ করা যায়নি")
                }
        }
    }

    fun inspectBackupFile(uri: Uri) {
        viewModelScope.launch {
            repository.previewBackup(uri)
                .onSuccess { payload ->
                    _pendingRestorePayload.value = payload
                }
                .onFailure { err ->
                    _messages.emit(err.message ?: "ব্যাকআপ ফাইলটি পড়া যায়নি")
                }
        }
    }

    fun confirmRestoreBackup() {
        val payload = _pendingRestorePayload.value ?: return
        viewModelScope.launch {
            _pendingRestorePayload.value = null
            _selectedCustomerId.value = null
            _undoStack.value = null
            repository.restoreBackup(payload)
            preferences.updateLastBackupMillis()
            _settings.value = preferences.loadSettings()
            _messages.emit(
                "ব্যাকআপ থেকে ${BanglaFormat.toBanglaDigits(payload.customers.size.toString())} জন ক্রেতার তথ্য রিস্টোর হয়েছে",
            )
        }
    }

    fun dismissRestorePreview() {
        _pendingRestorePayload.value = null
    }

    fun showMessage(msg: String) {
        viewModelScope.launch {
            _messages.emit(msg)
        }
    }
}
