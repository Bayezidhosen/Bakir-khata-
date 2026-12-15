package com.example.ui

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AppDatabase
import com.example.data.BackupPayload
import com.example.data.CustomerEntity
import com.example.data.CustomerSummary
import com.example.data.HomeLedgerSnapshot
import com.example.data.LedgerRepository
import com.example.data.TransactionEntity
import com.example.util.BanglaFormat
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class LedgerUiState(
    val isLoading: Boolean = true,
    val searchQuery: String = "",
    val customers: List<CustomerSummary> = emptyList(),
    val filteredCustomers: List<CustomerSummary> = emptyList(),
    val totalDueAll: Double = 0.0,
    val todayCredit: Double = 0.0,
    val todayCollection: Double = 0.0,
    val selectedCustomerId: Long? = null,
    val selectedCustomer: CustomerSummary? = null,
    val selectedCustomerTransactions: List<TransactionEntity> = emptyList(),
    val pendingRestorePayload: BackupPayload? = null,
)

class LedgerViewModel(application: Application) : AndroidViewModel(application) {
    private val repository: LedgerRepository

    init {
        val db = AppDatabase.getInstance(application)
        repository = LedgerRepository(application, db.ledgerDao())
        viewModelScope.launch {
            repository.ensureSampleDataSeeded()
        }
    }

    private val _searchQuery = MutableStateFlow("")
    private val _selectedCustomerId = MutableStateFlow<Long?>(null)
    private val _pendingRestorePayload = MutableStateFlow<BackupPayload?>(null)

    private val _messages = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val messages = _messages.asSharedFlow()

    @OptIn(ExperimentalCoroutinesApi::class)
    private val selectedTransactionsFlow = _selectedCustomerId.flatMapLatest { id ->
        if (id == null) {
            flowOf(emptyList())
        } else {
            repository.observeCustomerTransactions(id)
        }
    }

    val uiState: StateFlow<LedgerUiState> = combine(
        repository.homeSnapshot,
        _searchQuery,
        _selectedCustomerId,
        selectedTransactionsFlow,
        _pendingRestorePayload,
    ) { snapshot: HomeLedgerSnapshot, query, selectedId, transactions, pendingRestore ->
        val normalizedQuery = BanglaFormat.toEnglishDigits(query.trim()).lowercase()
        val filtered = if (normalizedQuery.isBlank()) {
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
        val selectedSummary = snapshot.customers.find { it.customer.id == selectedId }
        LedgerUiState(
            isLoading = false,
            searchQuery = query,
            customers = snapshot.customers,
            filteredCustomers = filtered,
            totalDueAll = snapshot.totalDueAll,
            todayCredit = snapshot.todayCredit,
            todayCollection = snapshot.todayCollection,
            selectedCustomerId = selectedSummary?.customer?.id,
            selectedCustomer = selectedSummary,
            selectedCustomerTransactions = transactions,
            pendingRestorePayload = pendingRestore,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = LedgerUiState(),
    )

    val selectedCustomerId: StateFlow<Long?> = _selectedCustomerId.asStateFlow()

    fun updateSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun selectCustomer(customerId: Long?) {
        _selectedCustomerId.value = customerId
    }

    fun addCustomer(name: String, phone: String, note: String, selectAfter: Boolean = false) {
        viewModelScope.launch {
            val newId = repository.addCustomer(name, phone, note)
            if (selectAfter) {
                _selectedCustomerId.value = newId
            }
            _messages.emit("নতুন ক্রেতা \"$name\" যোগ করা হয়েছে")
        }
    }

    fun updateCustomer(customer: CustomerEntity) {
        viewModelScope.launch {
            repository.updateCustomer(customer)
            _messages.emit("ক্রেতার তথ্য হালনাগাদ করা হয়েছে")
        }
    }

    fun deleteCustomer(customerId: Long, customerName: String) {
        viewModelScope.launch {
            if (_selectedCustomerId.value == customerId) {
                _selectedCustomerId.value = null
            }
            repository.deleteCustomer(customerId)
            _messages.emit("\"$customerName\"-এর খাতা মুছে ফেলা হয়েছে")
        }
    }

    fun addTransaction(
        customerId: Long,
        type: String,
        amount: Double,
        dateMillis: Long,
        note: String,
    ) {
        viewModelScope.launch {
            repository.addTransaction(
                customerId = customerId,
                type = type,
                amount = amount,
                dateMillis = dateMillis,
                note = note,
            )
            val label = if (type == com.example.data.TransactionType.CREDIT) {
                "বাকি হিসাব যোগ করা হয়েছে"
            } else {
                "টাকা আদায় সংরক্ষণ করা হয়েছে"
            }
            _messages.emit(label)
        }
    }

    fun deleteTransaction(transactionId: Long) {
        viewModelScope.launch {
            repository.deleteTransaction(transactionId)
            _messages.emit("লেনদেনটি মুছে ফেলা হয়েছে")
        }
    }

    fun exportBackupToUri(uri: Uri) {
        viewModelScope.launch {
            repository.exportBackup(uri)
                .onSuccess { count ->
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
            repository.restoreBackup(payload)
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
