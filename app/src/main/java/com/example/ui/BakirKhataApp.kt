package com.example.ui

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.os.Build
import android.speech.RecognizerIntent
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.CustomerEntity
import com.example.data.DailyEntryEntity
import com.example.data.DailyEntryType
import com.example.data.ProductEntity
import com.example.data.TransactionEntity
import com.example.data.TransactionType
import com.example.util.NotificationHelper
import com.example.util.VoiceEntryTarget
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private data class NavTabItem(
    val tab: AppTab,
    val label: String,
    val icon: ImageVector,
)

private val navTabs = listOf(
    NavTabItem(AppTab.CUSTOMERS, "ক্রেতা", Icons.Filled.People),
    NavTabItem(AppTab.SALES_EXPENSES, "বেচাকেনা", Icons.Filled.Assessment),
    NavTabItem(AppTab.PRODUCTS, "পণ্য", Icons.Filled.ShoppingBag),
    NavTabItem(AppTab.SETTINGS, "সেটিংস", Icons.Filled.Settings),
)

@Composable
fun BakirKhataApp(
    viewModel: LedgerViewModel,
) {
    val context = LocalContext.current
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    var showAddCustomerDialog by remember { mutableStateOf(false) }
    var editingCustomer by remember { mutableStateOf<CustomerEntity?>(null) }
    var activeTransactionType by remember { mutableStateOf<String?>(null) }
    var editingTransaction by remember { mutableStateOf<TransactionEntity?>(null) }
    var showBackupDialog by remember { mutableStateOf(false) }

    var showVoiceDialog by remember { mutableStateOf(false) }
    var voiceSpokenText by remember { mutableStateOf("") }

    var activeDailyEntryType by remember { mutableStateOf<String?>(null) }
    var editingDailyEntry by remember { mutableStateOf<DailyEntryEntity?>(null) }

    var showAddProductDialog by remember { mutableStateOf(false) }
    var editingProduct by remember { mutableStateOf<ProductEntity?>(null) }

    var showSetPinDialog by remember { mutableStateOf(false) }

    val createBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json"),
    ) { uri ->
        if (uri != null) viewModel.exportBackupToUri(uri)
    }

    val openBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri != null) viewModel.inspectBackupFile(uri)
    }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        if (!granted) {
            viewModel.showMessage("নোটিফিকেশন অনুমতি না দিলে ফোনে তাগাদা অ্যালার্ট আসবে না")
        }
    }

    val speechLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult(),
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val matches = result.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
            val recognized = matches?.firstOrNull().orEmpty()
            if (recognized.isNotBlank()) {
                voiceSpokenText = recognized
            }
        }
    }

    fun launchSpeechRecognizer() {
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, "bn-BD")
            putExtra(RecognizerIntent.EXTRA_PROMPT, "বাংলায় বলুন (যেমন: করিমকে ৫০০ টাকা বাকি দিলাম)")
        }
        val launched = runCatching {
            speechLauncher.launch(intent)
            true
        }.getOrDefault(false)
        if (!launched) {
            viewModel.showMessage("এই ডিভাইসে ভয়েস মাইক নেই — নিচে বাংলায় লিখে হিসাব দিন")
        }
    }

    fun ensureNotificationPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            !NotificationHelper.hasNotificationPermission(context)
        ) {
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    LaunchedEffect(Unit) {
        viewModel.messages.collect { message ->
            snackbarHostState.showSnackbar(message)
        }
    }

    if (uiState.isPinLocked) {
        PinLockScreen(
            onVerifyPin = viewModel::verifyPin,
            onUnlocked = viewModel::unlockApp,
        )
        return
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isWideScreen = maxWidth >= 760.dp

        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = MaterialTheme.colorScheme.background,
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = {
                SnackbarHost(hostState = snackbarHostState) { data ->
                    Snackbar(
                        snackbarData = data,
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                        shape = RoundedCornerShape(14.dp),
                    )
                }
            },
            bottomBar = {
                if (!isWideScreen && uiState.selectedCustomer == null) {
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surface,
                    ) {
                        navTabs.forEach { item ->
                            NavigationBarItem(
                                selected = uiState.activeTab == item.tab,
                                onClick = { viewModel.selectTab(item.tab) },
                                icon = { Icon(item.icon, contentDescription = item.label) },
                                label = {
                                    Text(
                                        text = item.label,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                },
                                modifier = Modifier.testTag("nav_tab_${item.tab.name.lowercase()}"),
                            )
                        }
                    }
                }
            },
        ) { innerPadding ->
            if (uiState.isLoading) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                    contentAlignment = Alignment.Center,
                ) {
                    CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                }
            } else {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                ) {
                    if (isWideScreen) {
                        NavigationRail(
                            containerColor = MaterialTheme.colorScheme.surface,
                        ) {
                            Spacer(modifier = Modifier.height(12.dp))
                            navTabs.forEach { item ->
                                NavigationRailItem(
                                    selected = uiState.activeTab == item.tab,
                                    onClick = { viewModel.selectTab(item.tab) },
                                    icon = { Icon(item.icon, contentDescription = item.label) },
                                    label = { Text(item.label) },
                                    modifier = Modifier.testTag("rail_tab_${item.tab.name.lowercase()}"),
                                )
                            }
                        }
                    }

                    Box(modifier = Modifier.weight(1f)) {
                        when (uiState.activeTab) {
                            AppTab.CUSTOMERS -> {
                                if (isWideScreen) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .padding(horizontal = 10.dp),
                                    ) {
                                        HomePane(
                                            uiState = uiState,
                                            onSearchChange = viewModel::updateSearchQuery,
                                            onCustomerClick = { viewModel.selectCustomer(it) },
                                            onAddCustomerClick = { showAddCustomerDialog = true },
                                            onVoiceEntryClick = {
                                                voiceSpokenText = ""
                                                showVoiceDialog = true
                                            },
                                            onBackupRestoreClick = { showBackupDialog = true },
                                            onUndoClick = viewModel::undoLastTransactionChange,
                                            onSendDueNotificationClick = {
                                                ensureNotificationPermission()
                                                viewModel.sendDueAlertsNotificationNow()
                                            },
                                            modifier = Modifier
                                                .weight(0.46f)
                                                .fillMaxHeight(),
                                        )

                                        Box(
                                            modifier = Modifier
                                                .padding(vertical = 14.dp)
                                                .width(1.dp)
                                                .fillMaxHeight()
                                                .background(MaterialTheme.colorScheme.outline),
                                        )

                                        Box(
                                            modifier = Modifier
                                                .weight(0.54f)
                                                .fillMaxHeight(),
                                        ) {
                                            val selected = uiState.selectedCustomer
                                            if (selected != null) {
                                                CustomerDetailPane(
                                                    summary = selected,
                                                    transactions = uiState.selectedCustomerTransactions,
                                                    reminders = uiState.selectedCustomerReminders,
                                                    undoAvailable = uiState.undoAvailable,
                                                    showBackButton = false,
                                                    onBackClick = { viewModel.selectCustomer(null) },
                                                    onAddCreditClick = { activeTransactionType = TransactionType.CREDIT },
                                                    onAddPaymentClick = { activeTransactionType = TransactionType.PAYMENT },
                                                    onEditTransactionClick = { editingTransaction = it },
                                                    onEditCustomerClick = { editingCustomer = selected.customer },
                                                    onDeleteCustomer = { cust -> viewModel.deleteCustomer(cust.id, cust.name) },
                                                    onDeleteTransaction = viewModel::deleteTransaction,
                                                    onUndoClick = viewModel::undoLastTransactionChange,
                                                    onUpdateDueDate = { millis -> viewModel.updateCustomerDueDate(selected, millis) },
                                                    onRequestNotificationPermission = { ensureNotificationPermission() },
                                                    onLogReminder = { ch, amt, msg ->
                                                        viewModel.logPaymentReminder(selected.customer.id, ch, amt, msg)
                                                    },
                                                    onFeedbackMessage = viewModel::showMessage,
                                                )
                                            } else {
                                                WideScreenEmptyDetailPlaceholder()
                                            }
                                        }
                                    }
                                } else {
                                    val selected = uiState.selectedCustomer
                                    if (selected != null) {
                                        BackHandler { viewModel.selectCustomer(null) }
                                        CustomerDetailPane(
                                            summary = selected,
                                            transactions = uiState.selectedCustomerTransactions,
                                            reminders = uiState.selectedCustomerReminders,
                                            undoAvailable = uiState.undoAvailable,
                                            showBackButton = true,
                                            onBackClick = { viewModel.selectCustomer(null) },
                                            onAddCreditClick = { activeTransactionType = TransactionType.CREDIT },
                                            onAddPaymentClick = { activeTransactionType = TransactionType.PAYMENT },
                                            onEditTransactionClick = { editingTransaction = it },
                                            onEditCustomerClick = { editingCustomer = selected.customer },
                                            onDeleteCustomer = { cust -> viewModel.deleteCustomer(cust.id, cust.name) },
                                            onDeleteTransaction = viewModel::deleteTransaction,
                                            onUndoClick = viewModel::undoLastTransactionChange,
                                            onUpdateDueDate = { millis -> viewModel.updateCustomerDueDate(selected, millis) },
                                            onRequestNotificationPermission = { ensureNotificationPermission() },
                                            onLogReminder = { ch, amt, msg ->
                                                viewModel.logPaymentReminder(selected.customer.id, ch, amt, msg)
                                            },
                                            onFeedbackMessage = viewModel::showMessage,
                                        )
                                    } else {
                                        Box(
                                            modifier = Modifier.fillMaxSize(),
                                            contentAlignment = Alignment.TopCenter,
                                        ) {
                                            HomePane(
                                                uiState = uiState,
                                                onSearchChange = viewModel::updateSearchQuery,
                                                onCustomerClick = { viewModel.selectCustomer(it) },
                                                onAddCustomerClick = { showAddCustomerDialog = true },
                                                onVoiceEntryClick = {
                                                    voiceSpokenText = ""
                                                    showVoiceDialog = true
                                                },
                                                onBackupRestoreClick = { showBackupDialog = true },
                                                onUndoClick = viewModel::undoLastTransactionChange,
                                                onSendDueNotificationClick = {
                                                    ensureNotificationPermission()
                                                    viewModel.sendDueAlertsNotificationNow()
                                                },
                                                modifier = Modifier.widthIn(max = 640.dp),
                                            )
                                        }
                                    }
                                }
                            }

                            AppTab.SALES_EXPENSES -> {
                                BackHandler { viewModel.selectTab(AppTab.CUSTOMERS) }
                                Box(
                                    modifier = Modifier.fillMaxSize(),
                                    contentAlignment = Alignment.TopCenter,
                                ) {
                                    SalesExpensesScreen(
                                        uiState = uiState,
                                        onAddSaleClick = { activeDailyEntryType = DailyEntryType.SALE },
                                        onAddExpenseClick = { activeDailyEntryType = DailyEntryType.EXPENSE },
                                        onEditEntryClick = { editingDailyEntry = it },
                                        onDeleteEntry = viewModel::deleteDailyEntry,
                                        onStepMonth = viewModel::stepReportMonth,
                                        onFeedbackMessage = viewModel::showMessage,
                                        modifier = Modifier.widthIn(max = 760.dp),
                                    )
                                }
                            }

                            AppTab.PRODUCTS -> {
                                BackHandler { viewModel.selectTab(AppTab.CUSTOMERS) }
                                Box(
                                    modifier = Modifier.fillMaxSize(),
                                    contentAlignment = Alignment.TopCenter,
                                ) {
                                    ProductsScreen(
                                        uiState = uiState,
                                        onSearchChange = viewModel::updateProductSearchQuery,
                                        onAddProductClick = { showAddProductDialog = true },
                                        onEditProductClick = { editingProduct = it },
                                        onDeleteProduct = viewModel::deleteProduct,
                                        modifier = Modifier.widthIn(max = 760.dp),
                                    )
                                }
                            }

                            AppTab.SETTINGS -> {
                                BackHandler { viewModel.selectTab(AppTab.CUSTOMERS) }
                                Box(
                                    modifier = Modifier.fillMaxSize(),
                                    contentAlignment = Alignment.TopCenter,
                                ) {
                                    SettingsScreen(
                                        uiState = uiState,
                                        onToggleDarkMode = viewModel::toggleDarkMode,
                                        onRequestSetPin = { showSetPinDialog = true },
                                        onDisablePin = viewModel::removePinCode,
                                        onLockNowClick = viewModel::lockAppNow,
                                        onToggleNotifications = { enabled ->
                                            if (enabled) ensureNotificationPermission()
                                            viewModel.setDueNotificationsEnabled(enabled)
                                        },
                                        onTestNotificationClick = {
                                            ensureNotificationPermission()
                                            viewModel.sendDueAlertsNotificationNow()
                                        },
                                        onChangeBackupInterval = viewModel::setBackupReminderDays,
                                        onOpenBackupDialog = { showBackupDialog = true },
                                        modifier = Modifier.widthIn(max = 760.dp),
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddCustomerDialog) {
        AddEditCustomerDialog(
            onDismiss = { showAddCustomerDialog = false },
            onSave = { name, phone, note, dueDate ->
                showAddCustomerDialog = false
                if (dueDate != null) ensureNotificationPermission()
                viewModel.addCustomer(name, phone, note, dueDate, selectAfter = true)
            },
        )
    }

    editingCustomer?.let { existing ->
        val currentDue = uiState.customers.find { it.customer.id == existing.id }?.totalDue ?: 0.0
        AddEditCustomerDialog(
            initialCustomer = existing,
            onDismiss = { editingCustomer = null },
            onSave = { name, phone, note, dueDate ->
                editingCustomer = null
                if (dueDate != null) ensureNotificationPermission()
                viewModel.updateCustomer(
                    existing.copy(name = name, phone = phone, note = note, dueDateMillis = dueDate),
                    currentDue = currentDue,
                )
            },
        )
    }

    val selectedCustomer = uiState.selectedCustomer
    val txType = activeTransactionType
    if (selectedCustomer != null && txType != null) {
        AddTransactionDialog(
            customerName = selectedCustomer.customer.name,
            currentDue = selectedCustomer.totalDue,
            initialType = txType,
            products = uiState.products,
            onDismiss = { activeTransactionType = null },
            onSave = { finalType, amount, dateMillis, note ->
                activeTransactionType = null
                viewModel.addTransaction(
                    customerId = selectedCustomer.customer.id,
                    type = finalType,
                    amount = amount,
                    dateMillis = dateMillis,
                    note = note,
                )
            },
        )
    }

    editingTransaction?.let { tx ->
        val customerName = uiState.customers.find { it.customer.id == tx.customerId }?.customer?.name ?: ""
        val currentDue = uiState.customers.find { it.customer.id == tx.customerId }?.totalDue ?: 0.0
        AddTransactionDialog(
            customerName = customerName,
            currentDue = currentDue,
            initialType = tx.type,
            products = uiState.products,
            editingTransaction = tx,
            onDismiss = { editingTransaction = null },
            onSave = { newType, newAmount, newDate, newNote ->
                editingTransaction = null
                viewModel.updateTransaction(tx, newType, newAmount, newDate, newNote)
            },
        )
    }

    if (showVoiceDialog) {
        VoiceEntryDialog(
            initialSpeechText = voiceSpokenText,
            customers = uiState.customers,
            onStartVoiceMic = { launchSpeechRecognizer() },
            onDismiss = { showVoiceDialog = false },
            onConfirmEntry = { target, customerId, amount, note ->
                showVoiceDialog = false
                val now = System.currentTimeMillis()
                when (target) {
                    VoiceEntryTarget.CREDIT -> {
                        val cid = customerId ?: uiState.customers.firstOrNull()?.customer?.id
                        if (cid != null) {
                            viewModel.addTransaction(cid, TransactionType.CREDIT, amount, now, note)
                        } else {
                            viewModel.showMessage("প্রথমে একজন ক্রেতা যোগ করুন")
                        }
                    }
                    VoiceEntryTarget.PAYMENT -> {
                        val cid = customerId ?: uiState.customers.firstOrNull()?.customer?.id
                        if (cid != null) {
                            viewModel.addTransaction(cid, TransactionType.PAYMENT, amount, now, note)
                        } else {
                            viewModel.showMessage("প্রথমে একজন ক্রেতা যোগ করুন")
                        }
                    }
                    VoiceEntryTarget.SALE -> {
                        viewModel.addDailyEntry(
                            DailyEntryType.SALE,
                            note.ifBlank { "ভয়েস থেকে নগদ বিক্রি" },
                            amount,
                            now,
                            "",
                        )
                    }
                    VoiceEntryTarget.EXPENSE -> {
                        viewModel.addDailyEntry(
                            DailyEntryType.EXPENSE,
                            note.ifBlank { "ভয়েস থেকে দোকান খরচ" },
                            amount,
                            now,
                            "",
                        )
                    }
                }
            },
        )
    }

    activeDailyEntryType?.let { entryType ->
        DailyEntryDialog(
            initialType = entryType,
            onDismiss = { activeDailyEntryType = null },
            onSave = { type, title, amount, dateMillis, note ->
                activeDailyEntryType = null
                viewModel.addDailyEntry(type, title, amount, dateMillis, note)
            },
        )
    }

    editingDailyEntry?.let { existing ->
        DailyEntryDialog(
            initialType = existing.type,
            editingEntry = existing,
            onDismiss = { editingDailyEntry = null },
            onSave = { _, title, amount, dateMillis, note ->
                editingDailyEntry = null
                viewModel.updateDailyEntry(
                    existing.copy(title = title, amount = amount, dateMillis = dateMillis, note = note),
                )
            },
        )
    }

    if (showAddProductDialog) {
        AddEditProductDialog(
            onDismiss = { showAddProductDialog = false },
            onSave = { name, unit, price ->
                showAddProductDialog = false
                viewModel.addProduct(name, unit, price)
            },
        )
    }

    editingProduct?.let { prod ->
        AddEditProductDialog(
            initialProduct = prod,
            onDismiss = { editingProduct = null },
            onSave = { name, unit, price ->
                editingProduct = null
                viewModel.updateProduct(prod.copy(name = name, unit = unit, price = price))
            },
        )
    }

    if (showSetPinDialog) {
        SetPinDialog(
            onDismiss = { showSetPinDialog = false },
            onSavePin = { pin ->
                showSetPinDialog = false
                viewModel.setPinCode(pin)
            },
        )
    }

    if (showBackupDialog) {
        BackupRestoreDialog(
            customerCount = uiState.customers.size,
            onDismiss = { showBackupDialog = false },
            onExportClick = {
                showBackupDialog = false
                val dateTag = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
                createBackupLauncher.launch("bakir_khata_backup_$dateTag.json")
            },
            onImportClick = {
                showBackupDialog = false
                openBackupLauncher.launch(arrayOf("application/json", "*/*"))
            },
        )
    }

    uiState.pendingRestorePayload?.let { payload ->
        ConfirmRestoreDialog(
            payload = payload,
            onDismiss = viewModel::dismissRestorePreview,
            onConfirm = viewModel::confirmRestoreBackup,
        )
    }
}

@Composable
private fun WideScreenEmptyDetailPlaceholder() {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        contentAlignment = Alignment.Center,
    ) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            modifier = Modifier.widthIn(max = 420.dp),
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_shop_header_1797302850011),
                    contentDescription = "বাকির খাতা",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(160.dp)
                        .clip(RoundedCornerShape(16.dp)),
                )
                Spacer(modifier = Modifier.height(16.dp))
                Text(
                    text = "একজন ক্রেতা নির্বাচন করুন",
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    textAlign = TextAlign.Center,
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "বাম পাশের তালিকা থেকে যেকোনো ক্রেতার নামের উপর চাপ দিলে তার বাকি, তাগাদা, PDF রসিদ ও লেনদেনের সম্পূর্ণ খাতা এখানে দেখা যাবে।",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}
