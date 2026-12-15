package com.example.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Backup
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.example.data.BackupPayload
import com.example.data.CustomerEntity
import com.example.data.CustomerSummary
import com.example.data.DailyEntryEntity
import com.example.data.DailyEntryType
import com.example.data.ProductEntity
import com.example.data.TransactionEntity
import com.example.data.TransactionType
import com.example.util.BanglaFormat
import com.example.util.VoiceEntryTarget
import com.example.util.VoiceParser
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddEditCustomerDialog(
    initialCustomer: CustomerEntity? = null,
    onDismiss: () -> Unit,
    onSave: (name: String, phone: String, note: String, dueDateMillis: Long?) -> Unit,
) {
    var name by remember { mutableStateOf(initialCustomer?.name ?: "") }
    var phone by remember { mutableStateOf(initialCustomer?.phone ?: "") }
    var note by remember { mutableStateOf(initialCustomer?.note ?: "") }
    var dueDateMillis by remember { mutableStateOf(initialCustomer?.dueDateMillis) }
    var showDueDatePicker by remember { mutableStateOf(false) }
    var nameError by remember { mutableStateOf(false) }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 4.dp,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier
                    .padding(20.dp)
                    .verticalScroll(rememberScrollState()),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = if (initialCustomer == null) "নতুন ক্রেতা যোগ করুন" else "ক্রেতার তথ্য ঠিক করুন",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Filled.Close, contentDescription = "বন্ধ করুন")
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                OutlinedTextField(
                    value = name,
                    onValueChange = {
                        name = it
                        if (nameError && it.isNotBlank()) nameError = false
                    },
                    label = { Text("ক্রেতার নাম *") },
                    placeholder = { Text("যেমন: করিম উদ্দিন") },
                    isError = nameError,
                    supportingText = if (nameError) {
                        { Text("দয়া করে ক্রেতার নাম লিখুন") }
                    } else {
                        null
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("customer_name_input"),
                )

                Spacer(modifier = Modifier.height(10.dp))

                OutlinedTextField(
                    value = phone,
                    onValueChange = { phone = it },
                    label = { Text("মোবাইল নম্বর") },
                    placeholder = { Text("যেমন: 01711-000000") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("customer_phone_input"),
                )

                Spacer(modifier = Modifier.height(10.dp))

                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text("ঠিকানা বা বিবরণ (ঐচ্ছিক)") },
                    placeholder = { Text("যেমন: বাজার রোড") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("customer_note_input"),
                )

                Spacer(modifier = Modifier.height(10.dp))

                OutlinedButton(
                    onClick = { showDueDatePicker = true },
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 50.dp),
                    shape = RoundedCornerShape(14.dp),
                ) {
                    Icon(
                        imageVector = Icons.Filled.CalendarToday,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = dueDateMillis?.let { "আদায়ের তারিখ: ${BanglaFormat.formatDateBangla(it)}" }
                            ?: "টাকা আদায়ের সম্ভাব্য তারিখ (ঐচ্ছিক)",
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.weight(1f),
                    )
                    if (dueDateMillis != null) {
                        TextButton(onClick = { dueDateMillis = null }) {
                            Text("মুছুন")
                        }
                    }
                }

                Spacer(modifier = Modifier.height(18.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 52.dp),
                        shape = RoundedCornerShape(14.dp),
                    ) {
                        Text("বাতিল", style = MaterialTheme.typography.labelLarge)
                    }

                    Button(
                        onClick = {
                            if (name.isBlank()) {
                                nameError = true
                            } else {
                                onSave(name.trim(), phone.trim(), note.trim(), dueDateMillis)
                            }
                        },
                        modifier = Modifier
                            .weight(1.4f)
                            .heightIn(min = 52.dp)
                            .testTag("save_customer_button"),
                        shape = RoundedCornerShape(14.dp),
                    ) {
                        Icon(Icons.Filled.Check, contentDescription = null)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("সংরক্ষণ করুন", style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }
    }

    if (showDueDatePicker) {
        val pickerState = rememberDatePickerState(
            initialSelectedDateMillis = dueDateMillis ?: System.currentTimeMillis(),
        )
        DatePickerDialog(
            onDismissRequest = { showDueDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        pickerState.selectedDateMillis?.let { dueDateMillis = it }
                        showDueDatePicker = false
                    },
                ) {
                    Text("ঠিক আছে")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDueDatePicker = false }) {
                    Text("বাতিল")
                }
            },
        ) {
            DatePicker(state = pickerState)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AddTransactionDialog(
    customerName: String,
    currentDue: Double,
    initialType: String,
    products: List<ProductEntity>,
    editingTransaction: TransactionEntity? = null,
    onDismiss: () -> Unit,
    onSave: (type: String, amount: Double, dateMillis: Long, note: String) -> Unit,
) {
    var txType by remember { mutableStateOf(editingTransaction?.type ?: initialType) }
    val isCredit = txType == TransactionType.CREDIT
    val accentColor = if (isCredit) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
    val headerBg = if (isCredit) MaterialTheme.colorScheme.errorContainer else MaterialTheme.colorScheme.primaryContainer

    var amountText by remember {
        mutableStateOf(
            editingTransaction?.let {
                if (it.amount % 1.0 == 0.0) it.amount.toLong().toString() else it.amount.toString()
            } ?: "",
        )
    }
    var noteText by remember { mutableStateOf(editingTransaction?.note ?: "") }
    var dateMillis by remember { mutableLongStateOf(editingTransaction?.dateMillis ?: System.currentTimeMillis()) }
    var amountError by remember { mutableStateOf(false) }
    var showDatePicker by remember { mutableStateOf(false) }
    var showProductPicker by remember { mutableStateOf(false) }
    var selectedProduct by remember { mutableStateOf<ProductEntity?>(null) }
    var productQty by remember { mutableIntStateOf(1) }

    val quickAmounts = listOf(100, 200, 500, 1000)
    val quickNotes = if (isCredit) {
        listOf("চাল ও ডাল", "তেল ও চিনি", "সবজি ও মশলা", "দুধ ও ডিম")
    } else {
        listOf("আংশিক পরিশোধ", "নগদ জমা", "বিকাশ জমা", "সম্পূর্ণ পরিশোধ")
    }

    val enteredAmount = BanglaFormat.parseAmount(amountText) ?: 0.0

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 4.dp,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier
                    .padding(20.dp)
                    .verticalScroll(rememberScrollState()),
            ) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = headerBg,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = when {
                                    editingTransaction != null -> "হিসাব সংশোধন করুন"
                                    isCredit -> "বাকি দিলাম"
                                    else -> "টাকা পেলাম (আংশিক বা সম্পূর্ণ)"
                                },
                                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                color = accentColor,
                            )
                            Text(
                                text = customerName,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                        }
                        IconButton(onClick = onDismiss) {
                            Icon(Icons.Filled.Close, contentDescription = "বন্ধ করুন")
                        }
                    }
                }

                if (editingTransaction != null) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = isCredit,
                            onClick = { txType = TransactionType.CREDIT },
                            label = { Text("বাকি দিলাম") },
                        )
                        FilterChip(
                            selected = !isCredit,
                            onClick = { txType = TransactionType.PAYMENT },
                            label = { Text("টাকা পেলাম") },
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Partial payment quick chips when receiving payment & customer owes money
                if (!isCredit && currentDue > 0.0 && editingTransaction == null) {
                    Text(
                        text = "বর্তমান বাকি ${BanglaFormat.formatTaka(currentDue)} — আংশিক বা সম্পূর্ণ পরিশোধ:",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        val quarter = (currentDue * 0.25).roundToInt().coerceAtLeast(1)
                        val half = (currentDue * 0.50).roundToInt().coerceAtLeast(1)
                        val full = currentDue.roundToInt().coerceAtLeast(1)
                        listOf(
                            "২৫% (${BanglaFormat.formatTaka(quarter.toDouble())})" to quarter to "আংশিক পরিশোধ",
                            "৫০% (${BanglaFormat.formatTaka(half.toDouble())})" to half to "আংশিক পরিশোধ",
                            "সম্পূর্ণ (${BanglaFormat.formatTaka(full.toDouble())})" to full to "সম্পূর্ণ পরিশোধ",
                        ).forEach { (pair, suggestedNote) ->
                            val (label, valAmt) = pair
                            FilterChip(
                                selected = enteredAmount.roundToInt() == valAmt,
                                onClick = {
                                    amountText = valAmt.toString()
                                    if (noteText.isBlank()) noteText = suggestedNote
                                    amountError = false
                                },
                                label = { Text(label, style = MaterialTheme.typography.labelMedium) },
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                }

                OutlinedTextField(
                    value = amountText,
                    onValueChange = {
                        amountText = it
                        if (amountError) amountError = false
                    },
                    label = { Text("টাকার পরিমাণ (৳) *") },
                    placeholder = { Text("যেমন: ৫০০") },
                    isError = amountError,
                    supportingText = if (amountError) {
                        { Text("সঠিক টাকার পরিমাণ লিখুন") }
                    } else if (!isCredit && enteredAmount > 0.0 && currentDue > 0.0 && editingTransaction == null) {
                        {
                            val remaining = (currentDue - enteredAmount).coerceAtLeast(0.0)
                            Text(
                                text = "জমা দেওয়ার পর বাকি থাকবে: ${BanglaFormat.formatTaka(remaining)}",
                                color = MaterialTheme.colorScheme.primary,
                            )
                        }
                    } else {
                        null
                    },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    textStyle = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("transaction_amount_input"),
                )

                Spacer(modifier = Modifier.height(8.dp))

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    quickAmounts.forEach { preset ->
                        FilterChip(
                            selected = enteredAmount == preset.toDouble(),
                            onClick = {
                                amountText = preset.toString()
                                amountError = false
                            },
                            label = {
                                Text(
                                    text = BanglaFormat.formatTaka(preset.toDouble()),
                                    style = MaterialTheme.typography.labelLarge,
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = headerBg,
                                selectedLabelColor = accentColor,
                            ),
                        )
                    }
                }

                // Product & Price selector for "বাকি দিলাম"
                if (isCredit && products.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedButton(
                        onClick = { showProductPicker = !showProductPicker },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                    ) {
                        Icon(Icons.Filled.ShoppingBag, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (showProductPicker) "পণ্যের তালিকা লুকান" else "পণ্য ও দাম থেকে হিসাব বসান",
                            style = MaterialTheme.typography.labelLarge,
                        )
                    }

                    if (showProductPicker) {
                        Spacer(modifier = Modifier.height(8.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            products.forEach { prod ->
                                val isPicked = selectedProduct?.id == prod.id
                                FilterChip(
                                    selected = isPicked,
                                    onClick = {
                                        selectedProduct = prod
                                        productQty = 1
                                        val total = prod.price * 1
                                        amountText = if (total % 1.0 == 0.0) total.toLong().toString() else total.toString()
                                        noteText = "${prod.name} (${BanglaFormat.toBanglaDigits("1")} ${prod.unit})"
                                        amountError = false
                                    },
                                    label = {
                                        Text("${prod.name} - ${BanglaFormat.formatTaka(prod.price)}")
                                    },
                                )
                            }
                        }
                        selectedProduct?.let { prod ->
                            Spacer(modifier = Modifier.height(6.dp))
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Text("পরিমাণ (${prod.unit}):", style = MaterialTheme.typography.bodyMedium)
                                IconButton(
                                    onClick = {
                                        if (productQty > 1) {
                                            productQty--
                                            val total = prod.price * productQty
                                            amountText = if (total % 1.0 == 0.0) total.toLong().toString() else total.toString()
                                            noteText = "${prod.name} (${BanglaFormat.toBanglaDigits(productQty.toString())} ${prod.unit})"
                                        }
                                    },
                                ) {
                                    Icon(Icons.Filled.Remove, contentDescription = "কমান")
                                }
                                Text(
                                    text = BanglaFormat.toBanglaDigits(productQty.toString()),
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                )
                                IconButton(
                                    onClick = {
                                        productQty++
                                        val total = prod.price * productQty
                                        amountText = if (total % 1.0 == 0.0) total.toLong().toString() else total.toString()
                                        noteText = "${prod.name} (${BanglaFormat.toBanglaDigits(productQty.toString())} ${prod.unit})"
                                    },
                                ) {
                                    Icon(Icons.Filled.Add, contentDescription = "বাড়ান")
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                OutlinedButton(
                    onClick = { showDatePicker = true },
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 50.dp)
                        .testTag("transaction_date_button"),
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                ) {
                    Icon(
                        imageVector = Icons.Filled.CalendarToday,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp),
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = "তারিখ: ${BanglaFormat.formatDateLabelBangla(dateMillis)}",
                        style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f),
                    )
                    Text(
                        text = "বদলান",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                OutlinedTextField(
                    value = noteText,
                    onValueChange = { noteText = it },
                    label = { Text("বিবরণ / নোট (ঐচ্ছিক)") },
                    placeholder = { Text(if (isCredit) "যেমন: চাল, ডাল ও তেল" else "যেমন: আংশিক পরিশোধ") },
                    maxLines = 2,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("transaction_note_input"),
                )

                Spacer(modifier = Modifier.height(6.dp))

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    quickNotes.forEach { presetNote ->
                        FilterChip(
                            selected = noteText == presetNote,
                            onClick = { noteText = presetNote },
                            label = { Text(presetNote, style = MaterialTheme.typography.labelMedium) },
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 54.dp),
                        shape = RoundedCornerShape(14.dp),
                    ) {
                        Text("বাতিল", style = MaterialTheme.typography.labelLarge)
                    }
                    Button(
                        onClick = {
                            val parsed = BanglaFormat.parseAmount(amountText)
                            if (parsed == null) {
                                amountError = true
                            } else {
                                onSave(txType, parsed, dateMillis, noteText.trim())
                            }
                        },
                        modifier = Modifier
                            .weight(1.4f)
                            .heightIn(min = 54.dp)
                            .testTag("save_transaction_button"),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = accentColor),
                    ) {
                        Icon(Icons.Filled.Check, contentDescription = null)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("সংরক্ষণ করুন", style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }
    }

    if (showDatePicker) {
        val pickerState = rememberDatePickerState(initialSelectedDateMillis = dateMillis)
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        pickerState.selectedDateMillis?.let { dateMillis = it }
                        showDatePicker = false
                    },
                ) {
                    Text("ঠিক আছে")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) {
                    Text("বাতিল")
                }
            },
        ) {
            DatePicker(state = pickerState)
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun VoiceEntryDialog(
    initialSpeechText: String,
    customers: List<CustomerSummary>,
    onStartVoiceMic: () -> Unit,
    onDismiss: () -> Unit,
    onConfirmEntry: (
        target: VoiceEntryTarget,
        customerId: Long?,
        amount: Double,
        note: String,
    ) -> Unit,
) {
    var spokenText by remember(initialSpeechText) { mutableStateOf(initialSpeechText) }
    val parsed = remember(spokenText, customers) {
        VoiceParser.parseBanglaSpeech(spokenText, customers)
    }

    var selectedTarget by remember(parsed) { mutableStateOf(parsed.target) }
    var selectedCustomerId by remember(parsed) {
        mutableStateOf(parsed.matchedCustomer?.customer?.id ?: customers.firstOrNull()?.customer?.id)
    }
    var amountText by remember(parsed) {
        mutableStateOf(
            parsed.amount?.let { if (it % 1.0 == 0.0) it.toLong().toString() else it.toString() } ?: "",
        )
    }
    var noteText by remember(parsed) { mutableStateOf(parsed.note) }
    var amountError by remember { mutableStateOf(false) }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 4.dp,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier
                    .padding(20.dp)
                    .verticalScroll(rememberScrollState()),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "মুখে বলে হিসাব লিখুন",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    )
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Filled.Close, contentDescription = "বন্ধ করুন")
                    }
                }

                Text(
                    text = "উদাহরণ: \"করিমকে ৫০০ টাকা বাকি দিলাম চাল\" অথবা \"রহিমা ৭০০ টাকা পেলাম\"",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )

                Spacer(modifier = Modifier.height(10.dp))

                Button(
                    onClick = onStartVoiceMic,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 52.dp)
                        .testTag("voice_mic_trigger_button"),
                    shape = RoundedCornerShape(14.dp),
                ) {
                    Icon(Icons.Filled.Mic, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("মাইক্রোফোন চালু করে বাংলায় বলুন", style = MaterialTheme.typography.labelLarge)
                }

                Spacer(modifier = Modifier.height(10.dp))

                OutlinedTextField(
                    value = spokenText,
                    onValueChange = { spokenText = it },
                    label = { Text("বলা কথা / বাংলা বাক্য") },
                    placeholder = { Text("যেমন: জসিম ৫০০ টাকা বাকি দিলাম তেল") },
                    maxLines = 2,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("voice_text_input"),
                )

                Spacer(modifier = Modifier.height(10.dp))

                Text("হিসাবের ধরন:", style = MaterialTheme.typography.labelMedium)
                Spacer(modifier = Modifier.height(4.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    VoiceEntryTarget.entries.forEach { target ->
                        FilterChip(
                            selected = selectedTarget == target,
                            onClick = { selectedTarget = target },
                            label = { Text(VoiceParser.targetLabel(target)) },
                        )
                    }
                }

                if (selectedTarget == VoiceEntryTarget.CREDIT || selectedTarget == VoiceEntryTarget.PAYMENT) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text("ক্রেতা বেছে নিন:", style = MaterialTheme.typography.labelMedium)
                    Spacer(modifier = Modifier.height(4.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        customers.take(8).forEach { c ->
                            FilterChip(
                                selected = selectedCustomerId == c.customer.id,
                                onClick = { selectedCustomerId = c.customer.id },
                                label = { Text(c.customer.name) },
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                OutlinedTextField(
                    value = amountText,
                    onValueChange = {
                        amountText = it
                        amountError = false
                    },
                    label = { Text("টাকার পরিমাণ (৳) *") },
                    isError = amountError,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth(),
                )

                Spacer(modifier = Modifier.height(8.dp))

                OutlinedTextField(
                    value = noteText,
                    onValueChange = { noteText = it },
                    label = { Text("বিবরণ / নোট") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth(),
                )

                Spacer(modifier = Modifier.height(16.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 52.dp),
                        shape = RoundedCornerShape(14.dp),
                    ) {
                        Text("বাতিল")
                    }
                    Button(
                        onClick = {
                            val amt = BanglaFormat.parseAmount(amountText)
                            if (amt == null) {
                                amountError = true
                            } else {
                                onConfirmEntry(selectedTarget, selectedCustomerId, amt, noteText.trim())
                            }
                        },
                        modifier = Modifier
                            .weight(1.4f)
                            .heightIn(min = 52.dp)
                            .testTag("save_voice_entry_button"),
                        shape = RoundedCornerShape(14.dp),
                    ) {
                        Icon(Icons.Filled.Check, contentDescription = null)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("সংরক্ষণ করুন")
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun DailyEntryDialog(
    initialType: String,
    editingEntry: DailyEntryEntity? = null,
    onDismiss: () -> Unit,
    onSave: (type: String, title: String, amount: Double, dateMillis: Long, note: String) -> Unit,
) {
    val type = editingEntry?.type ?: initialType
    val isSale = type == DailyEntryType.SALE
    var title by remember { mutableStateOf(editingEntry?.title ?: "") }
    var amountText by remember {
        mutableStateOf(
            editingEntry?.let {
                if (it.amount % 1.0 == 0.0) it.amount.toLong().toString() else it.amount.toString()
            } ?: "",
        )
    }
    var note by remember { mutableStateOf(editingEntry?.note ?: "") }
    var dateMillis by remember { mutableLongStateOf(editingEntry?.dateMillis ?: System.currentTimeMillis()) }
    var showDatePicker by remember { mutableStateOf(false) }
    var amountError by remember { mutableStateOf(false) }
    var titleError by remember { mutableStateOf(false) }

    val quickTitles = if (isSale) {
        listOf("সকালের নগদ বিক্রি", "বিকালের নগদ বিক্রি", "দিন শেষে মোট বিক্রি")
    } else {
        listOf("মাল কেনা", "দোকান ভাড়া", "বিদ্যুৎ বিল", "কর্মচারী বেতন", "চা-নাস্তা ও খুচরা খরচ")
    }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 4.dp,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier
                    .padding(20.dp)
                    .verticalScroll(rememberScrollState()),
            ) {
                Text(
                    text = if (isSale) "নগদ বিক্রি লিখুন" else "দোকানের খরচ লিখুন",
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    color = if (isSale) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error,
                )

                Spacer(modifier = Modifier.height(12.dp))

                OutlinedTextField(
                    value = title,
                    onValueChange = {
                        title = it
                        titleError = false
                    },
                    label = { Text(if (isSale) "বিক্রির শিরোনাম *" else "খরচের খাত *") },
                    isError = titleError,
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth(),
                )

                Spacer(modifier = Modifier.height(6.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    quickTitles.forEach { preset ->
                        FilterChip(
                            selected = title == preset,
                            onClick = {
                                title = preset
                                titleError = false
                            },
                            label = { Text(preset, style = MaterialTheme.typography.labelMedium) },
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                OutlinedTextField(
                    value = amountText,
                    onValueChange = {
                        amountText = it
                        amountError = false
                    },
                    label = { Text("টাকার পরিমাণ (৳) *") },
                    isError = amountError,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth(),
                )

                Spacer(modifier = Modifier.height(10.dp))

                OutlinedButton(
                    onClick = { showDatePicker = true },
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 50.dp),
                    shape = RoundedCornerShape(14.dp),
                ) {
                    Icon(Icons.Filled.CalendarToday, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "তারিখ: ${BanglaFormat.formatDateLabelBangla(dateMillis)}",
                        modifier = Modifier.weight(1f),
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text("বিবরণ (ঐচ্ছিক)") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth(),
                )

                Spacer(modifier = Modifier.height(16.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 52.dp),
                        shape = RoundedCornerShape(14.dp),
                    ) {
                        Text("বাতিল")
                    }
                    Button(
                        onClick = {
                            val amt = BanglaFormat.parseAmount(amountText)
                            if (title.isBlank()) titleError = true
                            if (amt == null) amountError = true
                            if (title.isNotBlank() && amt != null) {
                                onSave(type, title.trim(), amt, dateMillis, note.trim())
                            }
                        },
                        modifier = Modifier
                            .weight(1.4f)
                            .heightIn(min = 52.dp),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (isSale) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error,
                        ),
                    ) {
                        Icon(Icons.Filled.Check, contentDescription = null)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("সংরক্ষণ করুন")
                    }
                }
            }
        }
    }

    if (showDatePicker) {
        val pickerState = rememberDatePickerState(initialSelectedDateMillis = dateMillis)
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        pickerState.selectedDateMillis?.let { dateMillis = it }
                        showDatePicker = false
                    },
                ) { Text("ঠিক আছে") }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) { Text("বাতিল") }
            },
        ) { DatePicker(state = pickerState) }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AddEditProductDialog(
    initialProduct: ProductEntity? = null,
    onDismiss: () -> Unit,
    onSave: (name: String, unit: String, price: Double) -> Unit,
) {
    var name by remember { mutableStateOf(initialProduct?.name ?: "") }
    var unit by remember { mutableStateOf(initialProduct?.unit ?: "কেজি") }
    var priceText by remember {
        mutableStateOf(
            initialProduct?.let {
                if (it.price % 1.0 == 0.0) it.price.toLong().toString() else it.price.toString()
            } ?: "",
        )
    }
    var nameError by remember { mutableStateOf(false) }
    var priceError by remember { mutableStateOf(false) }

    val units = listOf("কেজি", "লিটার", "পিস", "ডজন", "প্যাকেট", "বোতল")

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 4.dp,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(modifier = Modifier.padding(20.dp)) {
                Text(
                    text = if (initialProduct == null) "নতুন পণ্য যোগ করুন" else "পণ্যের দাম ঠিক করুন",
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                )

                Spacer(modifier = Modifier.height(12.dp))

                OutlinedTextField(
                    value = name,
                    onValueChange = {
                        name = it
                        nameError = false
                    },
                    label = { Text("পণ্যের নাম *") },
                    placeholder = { Text("যেমন: মিনিকেট চাল") },
                    isError = nameError,
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth(),
                )

                Spacer(modifier = Modifier.height(10.dp))

                OutlinedTextField(
                    value = priceText,
                    onValueChange = {
                        priceText = it
                        priceError = false
                    },
                    label = { Text("দাম (৳) *") },
                    placeholder = { Text("যেমন: ৭৫") },
                    isError = priceError,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth(),
                )

                Spacer(modifier = Modifier.height(10.dp))
                Text("একক (Unit):", style = MaterialTheme.typography.labelMedium)
                Spacer(modifier = Modifier.height(4.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    units.forEach { u ->
                        FilterChip(
                            selected = unit == u,
                            onClick = { unit = u },
                            label = { Text(u) },
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 52.dp),
                        shape = RoundedCornerShape(14.dp),
                    ) { Text("বাতিল") }

                    Button(
                        onClick = {
                            val parsedPrice = BanglaFormat.parseAmount(priceText)
                            if (name.isBlank()) nameError = true
                            if (parsedPrice == null) priceError = true
                            if (name.isNotBlank() && parsedPrice != null) {
                                onSave(name.trim(), unit, parsedPrice)
                            }
                        },
                        modifier = Modifier
                            .weight(1.4f)
                            .heightIn(min = 52.dp),
                        shape = RoundedCornerShape(14.dp),
                    ) {
                        Icon(Icons.Filled.Check, contentDescription = null)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("সংরক্ষণ করুন")
                    }
                }
            }
        }
    }
}

@Composable
fun SetPinDialog(
    onDismiss: () -> Unit,
    onSavePin: (String) -> Unit,
) {
    var pin1 by remember { mutableStateOf("") }
    var pin2 by remember { mutableStateOf("") }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("নতুন ৪ সংখ্যার পিন দিন", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = pin1,
                    onValueChange = {
                        val cleaned = BanglaFormat.toEnglishDigits(it).filter { ch -> ch.isDigit() }.take(4)
                        pin1 = cleaned
                        errorMsg = null
                    },
                    label = { Text("৪ সংখ্যার পিন লিখুন") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = pin2,
                    onValueChange = {
                        val cleaned = BanglaFormat.toEnglishDigits(it).filter { ch -> ch.isDigit() }.take(4)
                        pin2 = cleaned
                        errorMsg = null
                    },
                    label = { Text("একই পিন আবার লিখুন") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth(),
                )
                errorMsg?.let { msg ->
                    Text(msg, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.labelMedium)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    when {
                        pin1.length != 4 -> errorMsg = "অবশ্যই ৪ সংখ্যার পিন দিতে হবে"
                        pin1 != pin2 -> errorMsg = "দুইবার দেওয়া পিন এক হয়নি"
                        else -> onSavePin(pin1)
                    }
                },
            ) {
                Text("পিন চালু করুন")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("বাতিল") }
        },
    )
}

@Composable
fun BackupRestoreDialog(
    customerCount: Int,
    onDismiss: () -> Unit,
    onExportClick: () -> Unit,
    onImportClick: () -> Unit,
) {
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 4.dp,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(modifier = Modifier.padding(20.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "ব্যাকআপ ও রিস্টোর",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Filled.Close, contentDescription = "বন্ধ করুন")
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    text = "আপনার খাতার সকল হিসাব (বর্তমানে ${BanglaFormat.toBanglaDigits(customerCount.toString())} জন ক্রেতা, বিক্রি, খরচ ও পণ্য) ফোনের ভেতরেই নিরাপদ থাকে। ফোন পরিবর্তন করলে বা নিরাপত্তার জন্য JSON ফাইল হিসেবে সংরক্ষণ করতে পারেন।",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )

                Spacer(modifier = Modifier.height(18.dp))

                BigActionButton(
                    text = "JSON ফাইলে ব্যাকআপ নিন",
                    icon = Icons.Filled.Backup,
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                    onClick = onExportClick,
                    testTag = "export_backup_button",
                    modifier = Modifier.fillMaxWidth(),
                )

                Spacer(modifier = Modifier.height(12.dp))

                OutlinedButton(
                    onClick = onImportClick,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 58.dp)
                        .testTag("import_backup_button"),
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary),
                ) {
                    Icon(
                        imageVector = Icons.Filled.Restore,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(24.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "ব্যাকআপ ফাইল থেকে রিস্টোর করুন",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.primary,
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))
            }
        }
    }
}

@Composable
fun ConfirmRestoreDialog(
    payload: BackupPayload,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "ব্যাকআপ রিস্টোর করবেন?",
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
            )
        },
        text = {
            Text(
                text = "এই ফাইলে ${BanglaFormat.toBanglaDigits(payload.customers.size.toString())} জন ক্রেতা, " +
                    "${BanglaFormat.toBanglaDigits(payload.transactions.size.toString())} টি বাকি/আদায়, " +
                    "${BanglaFormat.toBanglaDigits(payload.dailyEntries.size.toString())} টি বিক্রি/খরচ ও " +
                    "${BanglaFormat.toBanglaDigits(payload.products.size.toString())} টি পণ্য পাওয়া গেছে। " +
                    "রিস্টোর করলে বর্তমান হিসাব বদলে এই ফাইলের তথ্য চালু হবে।",
                style = MaterialTheme.typography.bodyLarge,
            )
        },
        confirmButton = {
            Button(
                onClick = onConfirm,
                modifier = Modifier.testTag("confirm_restore_button"),
            ) {
                Text("হ্যাঁ, রিস্টোর করুন")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("বাতিল")
            }
        },
    )
}
