package com.example.ui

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
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.R
import com.example.data.CustomerEntity
import com.example.ui.theme.BorderSoft
import com.example.ui.theme.CanvasWhite
import com.example.ui.theme.GreenPrimary
import com.example.ui.theme.PureWhite
import com.example.ui.theme.TextInk
import com.example.ui.theme.TextMuted
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun BakirKhataApp(
    viewModel: LedgerViewModel = viewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    var showAddCustomerDialog by remember { mutableStateOf(false) }
    var editingCustomer by remember { mutableStateOf<CustomerEntity?>(null) }
    var activeTransactionType by remember { mutableStateOf<String?>(null) }
    var showBackupDialog by remember { mutableStateOf(false) }

    val createBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json"),
    ) { uri ->
        if (uri != null) {
            viewModel.exportBackupToUri(uri)
        }
    }

    val openBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri != null) {
            viewModel.inspectBackupFile(uri)
        }
    }

    LaunchedEffect(Unit) {
        viewModel.messages.collect { message ->
            snackbarHostState.showSnackbar(message)
        }
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = CanvasWhite,
        contentWindowInsets = WindowInsets.safeDrawing,
        snackbarHost = {
            SnackbarHost(hostState = snackbarHostState) { data ->
                Snackbar(
                    snackbarData = data,
                    containerColor = GreenPrimary,
                    contentColor = PureWhite,
                    shape = RoundedCornerShape(14.dp),
                )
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
                CircularProgressIndicator(color = GreenPrimary)
            }
        } else {
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
            ) {
                val isWideScreen = maxWidth >= 760.dp

                if (isWideScreen) {
                    // Tablet / Laptop Two-Pane Canonical Layout
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 12.dp),
                    ) {
                        HomePane(
                            uiState = uiState,
                            onSearchChange = viewModel::updateSearchQuery,
                            onCustomerClick = { viewModel.selectCustomer(it) },
                            onAddCustomerClick = { showAddCustomerDialog = true },
                            onBackupRestoreClick = { showBackupDialog = true },
                            modifier = Modifier
                                .weight(0.46f)
                                .fillMaxHeight(),
                        )

                        Box(
                            modifier = Modifier
                                .padding(vertical = 14.dp)
                                .width(1.dp)
                                .fillMaxHeight()
                                .background(BorderSoft),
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
                                    showBackButton = false,
                                    onBackClick = { viewModel.selectCustomer(null) },
                                    onAddCreditClick = {
                                        activeTransactionType = com.example.data.TransactionType.CREDIT
                                    },
                                    onAddPaymentClick = {
                                        activeTransactionType = com.example.data.TransactionType.PAYMENT
                                    },
                                    onEditCustomerClick = { editingCustomer = selected.customer },
                                    onDeleteCustomer = { cust ->
                                        viewModel.deleteCustomer(cust.id, cust.name)
                                    },
                                    onDeleteTransaction = viewModel::deleteTransaction,
                                    onFeedbackMessage = viewModel::showMessage,
                                )
                            } else {
                                WideScreenEmptyDetailPlaceholder()
                            }
                        }
                    }
                } else {
                    // Phone Single-Pane Navigation with BackHandler
                    val selected = uiState.selectedCustomer
                    if (selected != null) {
                        BackHandler {
                            viewModel.selectCustomer(null)
                        }
                        CustomerDetailPane(
                            summary = selected,
                            transactions = uiState.selectedCustomerTransactions,
                            showBackButton = true,
                            onBackClick = { viewModel.selectCustomer(null) },
                            onAddCreditClick = {
                                activeTransactionType = com.example.data.TransactionType.CREDIT
                            },
                            onAddPaymentClick = {
                                activeTransactionType = com.example.data.TransactionType.PAYMENT
                            },
                            onEditCustomerClick = { editingCustomer = selected.customer },
                            onDeleteCustomer = { cust ->
                                viewModel.deleteCustomer(cust.id, cust.name)
                            },
                            onDeleteTransaction = viewModel::deleteTransaction,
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
                                onBackupRestoreClick = { showBackupDialog = true },
                                modifier = Modifier.widthIn(max = 620.dp),
                            )
                        }
                    }
                }
            }
        }
    }

    if (showAddCustomerDialog) {
        AddEditCustomerDialog(
            onDismiss = { showAddCustomerDialog = false },
            onSave = { name, phone, note ->
                showAddCustomerDialog = false
                viewModel.addCustomer(name, phone, note, selectAfter = true)
            },
        )
    }

    editingCustomer?.let { existing ->
        AddEditCustomerDialog(
            initialCustomer = existing,
            onDismiss = { editingCustomer = null },
            onSave = { name, phone, note ->
                editingCustomer = null
                viewModel.updateCustomer(
                    existing.copy(name = name, phone = phone, note = note),
                )
            },
        )
    }

    val selectedCustomer = uiState.selectedCustomer
    val txType = activeTransactionType
    if (selectedCustomer != null && txType != null) {
        AddTransactionDialog(
            customerName = selectedCustomer.customer.name,
            transactionType = txType,
            onDismiss = { activeTransactionType = null },
            onSave = { amount, dateMillis, note ->
                activeTransactionType = null
                viewModel.addTransaction(
                    customerId = selectedCustomer.customer.id,
                    type = txType,
                    amount = amount,
                    dateMillis = dateMillis,
                    note = note,
                )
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
            color = PureWhite,
            border = BorderStroke(1.dp, BorderSoft),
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
                    color = TextInk,
                    textAlign = TextAlign.Center,
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "বাম পাশের তালিকা থেকে যেকোনো ক্রেতার নামের উপর চাপ দিলে তার বাকি ও লেনদেনের সম্পূর্ণ খাতা এখানে দেখা যাবে।",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextMuted,
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}
