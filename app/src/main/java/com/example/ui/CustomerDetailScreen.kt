package com.example.ui

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.AddCircle
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.CustomerEntity
import com.example.data.CustomerSummary
import com.example.data.ReminderChannel
import com.example.data.ReminderHistoryEntity
import com.example.data.TransactionEntity
import com.example.data.TransactionType
import com.example.ui.theme.PureWhite
import com.example.util.BanglaFormat
import com.example.util.PdfReceiptGenerator
import com.example.util.WhatsAppHelper

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CustomerDetailPane(
    summary: CustomerSummary,
    transactions: List<TransactionEntity>,
    reminders: List<ReminderHistoryEntity>,
    undoAvailable: Boolean,
    showBackButton: Boolean,
    onBackClick: () -> Unit,
    onAddCreditClick: () -> Unit,
    onAddPaymentClick: () -> Unit,
    onEditTransactionClick: (TransactionEntity) -> Unit,
    onEditCustomerClick: () -> Unit,
    onDeleteCustomer: (CustomerEntity) -> Unit,
    onDeleteTransaction: (TransactionEntity) -> Unit,
    onUndoClick: () -> Unit,
    onUpdateDueDate: (Long?) -> Unit,
    onRequestNotificationPermission: () -> Unit,
    onLogReminder: (channel: String, dueAmount: Double, message: String) -> Unit,
    onFeedbackMessage: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val customer = summary.customer
    var showMenu by remember { mutableStateOf(false) }
    var showDeleteCustomerConfirm by remember { mutableStateOf(false) }
    var transactionToDelete by remember { mutableStateOf<TransactionEntity?>(null) }
    var showDueDatePicker by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        // Header Bar with Back button & Customer info
        item(key = "detail_top_bar") {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (showBackButton) {
                        IconButton(
                            onClick = onBackClick,
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("back_to_list_button"),
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "পিছনে যান",
                                tint = MaterialTheme.colorScheme.primary,
                            )
                        }
                    }

                    CustomerAvatarBadge(
                        name = customer.name,
                        avatarIndex = customer.avatarIndex,
                        sizeDp = 50,
                    )

                    Spacer(modifier = Modifier.width(12.dp))

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = customer.name,
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        if (customer.phone.isNotBlank()) {
                            Text(
                                text = BanglaFormat.toBanglaDigits(customer.phone),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        if (customer.note.isNotBlank()) {
                            Text(
                                text = customer.note,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }

                    if (customer.phone.isNotBlank()) {
                        IconButton(
                            onClick = {
                                val englishDigits = BanglaFormat.toEnglishDigits(customer.phone)
                                val dialIntent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:$englishDigits"))
                                runCatching { context.startActivity(dialIntent) }
                                if (summary.totalDue > 0.0) {
                                    onLogReminder(
                                        ReminderChannel.PHONE,
                                        summary.totalDue,
                                        "ফোনে তাগাদা কল (${BanglaFormat.formatTaka(summary.totalDue)})",
                                    )
                                }
                            },
                            modifier = Modifier.size(48.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Phone,
                                contentDescription = "ফোন করুন",
                                tint = MaterialTheme.colorScheme.primary,
                            )
                        }
                    }

                    Box {
                        IconButton(
                            onClick = { showMenu = true },
                            modifier = Modifier.size(48.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.MoreVert,
                                contentDescription = "আরো বিকল্প",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        DropdownMenu(
                            expanded = showMenu,
                            onDismissRequest = { showMenu = false },
                        ) {
                            DropdownMenuItem(
                                text = { Text("তথ্য ঠিক করুন") },
                                leadingIcon = { Icon(Icons.Filled.Edit, contentDescription = null) },
                                onClick = {
                                    showMenu = false
                                    onEditCustomerClick()
                                },
                            )
                            DropdownMenuItem(
                                text = { Text("ক্রেতার খাতা মুছুন", color = MaterialTheme.colorScheme.error) },
                                leadingIcon = {
                                    Icon(Icons.Filled.Delete, contentDescription = null, tint = MaterialTheme.colorScheme.error)
                                },
                                onClick = {
                                    showMenu = false
                                    showDeleteCustomerConfirm = true
                                },
                            )
                        }
                    }
                }
            }
        }

        // Undo Banner if recent edit/add/delete
        if (undoAvailable) {
            item(key = "detail_undo_banner") {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.tertiaryContainer,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = "সর্বশেষ পরিবর্তন বাতিল করবেন?",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onTertiaryContainer,
                        )
                        TextButton(onClick = onUndoClick, modifier = Modifier.testTag("detail_undo_button")) {
                            Icon(Icons.AutoMirrored.Filled.Undo, contentDescription = null)
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("আগের অবস্থায় ফিরুন", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        // Current Due Hero Card + Customer-wise Report Breakdown
        item(key = "current_due_card") {
            val hasDue = summary.totalDue > 0.0
            val isAdvance = summary.totalDue < 0.0
            val cardColor = if (hasDue) MaterialTheme.colorScheme.errorContainer else MaterialTheme.colorScheme.primaryContainer
            val dueTextColor = if (hasDue) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary

            Surface(
                shape = RoundedCornerShape(22.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(
                    1.5.dp,
                    if (hasDue) MaterialTheme.colorScheme.error.copy(alpha = 0.35f) else MaterialTheme.colorScheme.primary.copy(alpha = 0.4f),
                ),
                shadowElevation = 2.dp,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = cardColor,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Text(
                                text = when {
                                    hasDue -> "বর্তমান মোট বাকি"
                                    isAdvance -> "ক্রেতার অগ্রিম জমা"
                                    else -> "সব বাকি পরিশোধিত"
                                },
                                style = MaterialTheme.typography.titleMedium,
                                color = if (hasDue) MaterialTheme.colorScheme.onErrorContainer else MaterialTheme.colorScheme.onPrimaryContainer,
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = BanglaFormat.formatTaka(kotlin.math.abs(summary.totalDue)),
                                style = MaterialTheme.typography.displaySmall.copy(fontWeight = FontWeight.Bold),
                                color = dueTextColor,
                                modifier = Modifier.testTag("customer_current_due_text"),
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    // Customer-wise Financial Report Summary Row
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("মোট বাকি নিয়েছেন", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(
                                text = BanglaFormat.formatTaka(summary.totalCredit),
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            )
                        }
                        Box(
                            modifier = Modifier
                                .width(1.dp)
                                .height(36.dp)
                                .background(MaterialTheme.colorScheme.outline),
                        )
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("মোট টাকা দিয়েছেন", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(
                                text = BanglaFormat.formatTaka(summary.totalPayment),
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.primary,
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    // Payment Due Date Selector + Local Notification trigger
                    OutlinedButton(
                        onClick = {
                            onRequestNotificationPermission()
                            showDueDatePicker = true
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("set_due_date_button"),
                        shape = RoundedCornerShape(12.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.CalendarToday,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = customer.dueDateMillis?.let {
                                "আদায়ের তারিখ: ${BanglaFormat.formatDateBangla(it)}"
                            } ?: "টাকা আদায়ের তারিখ নির্ধারণ করুন",
                            style = MaterialTheme.typography.labelLarge,
                            modifier = Modifier.weight(1f),
                        )
                        if (customer.dueDateMillis != null) {
                            TextButton(onClick = { onUpdateDueDate(null) }) {
                                Text("সরান")
                            }
                        }
                    }
                }
            }
        }

        // Two BIG Primary Action Buttons: বাকি দিলাম | টাকা পেলাম
        item(key = "big_action_buttons") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                BigActionButton(
                    text = "বাকি দিলাম",
                    icon = Icons.Filled.AddCircle,
                    containerColor = MaterialTheme.colorScheme.error,
                    contentColor = MaterialTheme.colorScheme.onError,
                    onClick = onAddCreditClick,
                    testTag = "credit_given_button",
                    modifier = Modifier.weight(1f),
                )
                BigActionButton(
                    text = "টাকা পেলাম",
                    icon = Icons.Filled.CheckCircle,
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                    onClick = onAddPaymentClick,
                    testTag = "payment_received_button",
                    modifier = Modifier.weight(1f),
                )
            }
        }

        // WhatsApp Reminder + PDF Receipt & Share Buttons
        item(key = "whatsapp_and_pdf_buttons") {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(
                    onClick = {
                        if (summary.totalDue <= 0.0) {
                            onFeedbackMessage("এই ক্রেতার কোনো বাকি নেই!")
                        } else {
                            val message = WhatsAppHelper.buildReminderMessage(customer.name, summary.totalDue)
                            onLogReminder(ReminderChannel.WHATSAPP, summary.totalDue, message)
                            val opened = WhatsAppHelper.openWhatsAppReminder(
                                context = context,
                                phoneNumber = customer.phone,
                                customerName = customer.name,
                                dueAmount = summary.totalDue,
                            )
                            if (!opened) {
                                onFeedbackMessage("হোয়াটসঅ্যাপ খোলা যায়নি, তবে তাগাদা রেকর্ড হয়েছে")
                            }
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 56.dp)
                        .testTag("whatsapp_reminder_button"),
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0xFF128C7E),
                        contentColor = PureWhite,
                    ),
                    elevation = ButtonDefaults.buttonElevation(defaultElevation = 2.dp),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.Send,
                        contentDescription = null,
                        modifier = Modifier.size(22.dp),
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = "হোয়াটসঅ্যাপে মনে করিয়ে দিন",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    )
                }

                OutlinedButton(
                    onClick = {
                        PdfReceiptGenerator.shareCustomerReceiptPdf(
                            context = context,
                            summary = summary,
                            transactions = transactions,
                        ).onFailure {
                            onFeedbackMessage("PDF রসিদ তৈরি করা যায়নি")
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 52.dp)
                        .testTag("share_customer_pdf_button"),
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary),
                ) {
                    Icon(
                        imageVector = Icons.Filled.PictureAsPdf,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(22.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "PDF রসিদ ও হিসাব রিপোর্ট শেয়ার করুন",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
            }
        }

        // Payment Reminder History Section
        if (reminders.isNotEmpty()) {
            item(key = "reminder_history_header") {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(top = 4.dp),
                ) {
                    Icon(
                        imageVector = Icons.Filled.History,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "তাগাদার ইতিহাস (${BanglaFormat.toBanglaDigits(reminders.size.toString())} বার)",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    )
                }
            }
            items(
                items = reminders.take(5),
                key = { "rem_${it.id}" },
            ) { rem ->
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                text = when (rem.channel) {
                                    ReminderChannel.WHATSAPP -> "হোয়াটসঅ্যাপ তাগাদা"
                                    ReminderChannel.PHONE -> "ফোন কল তাগাদা"
                                    else -> "নোটিফিকেশন তাগাদা"
                                },
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary,
                            )
                            Text(
                                text = BanglaFormat.formatDateTimeBangla(rem.sentAt),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "পাওনা ছিল: ${BanglaFormat.formatTaka(rem.dueAmountAtSend)}",
                            style = MaterialTheme.typography.bodyMedium,
                        )
                    }
                }
            }
        }

        // Full History Header
        item(key = "history_title") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "লেনদেনের সম্পূর্ণ ইতিহাস",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                )
                Text(
                    text = "${BanglaFormat.toBanglaDigits(transactions.size.toString())} টি",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
        }

        if (transactions.isEmpty()) {
            item(key = "empty_history") {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = "এখনো কোনো লেনদেন যোগ করা হয়নি। উপরের \"বাকি দিলাম\" বা \"টাকা পেলাম\" বোতাম চাপুন।",
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(20.dp),
                    )
                }
            }
        } else {
            items(
                items = transactions,
                key = { it.id },
            ) { tx ->
                TransactionHistoryCard(
                    transaction = tx,
                    onEditClick = { onEditTransactionClick(tx) },
                    onDeleteClick = { transactionToDelete = tx },
                )
            }
        }

        item(key = "detail_bottom_spacer") {
            Spacer(modifier = Modifier.height(16.dp))
        }
    }

    if (showDueDatePicker) {
        val pickerState = rememberDatePickerState(
            initialSelectedDateMillis = customer.dueDateMillis ?: System.currentTimeMillis(),
        )
        DatePickerDialog(
            onDismissRequest = { showDueDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        pickerState.selectedDateMillis?.let { onUpdateDueDate(it) }
                        showDueDatePicker = false
                    },
                ) { Text("সেট করুন") }
            },
            dismissButton = {
                TextButton(onClick = { showDueDatePicker = false }) { Text("বাতিল") }
            },
        ) {
            DatePicker(state = pickerState)
        }
    }

    if (showDeleteCustomerConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteCustomerConfirm = false },
            title = { Text("ক্রেতা মুছে ফেলবেন?", fontWeight = FontWeight.Bold) },
            text = {
                Text("\"${customer.name}\"-এর সমস্ত বাকি ও লেনদেনের ইতিহাস স্থায়ীভাবে মুছে যাবে।")
            },
            confirmButton = {
                Button(
                    onClick = {
                        showDeleteCustomerConfirm = false
                        onDeleteCustomer(customer)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                ) { Text("মুছে ফেলুন") }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteCustomerConfirm = false }) { Text("বাতিল") }
            },
        )
    }

    transactionToDelete?.let { tx ->
        AlertDialog(
            onDismissRequest = { transactionToDelete = null },
            title = { Text("লেনদেন মুছবেন?", fontWeight = FontWeight.Bold) },
            text = {
                Text("${BanglaFormat.formatTaka(tx.amount)} টাকার এই হিসাবটি মুছে ফেলতে চান?")
            },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteTransaction(tx)
                        transactionToDelete = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                ) { Text("হ্যাঁ, মুছুন") }
            },
            dismissButton = {
                TextButton(onClick = { transactionToDelete = null }) { Text("বাতিল") }
            },
        )
    }
}

@Composable
private fun TransactionHistoryCard(
    transaction: TransactionEntity,
    onEditClick: () -> Unit,
    onDeleteClick: () -> Unit,
) {
    val isCredit = transaction.type == TransactionType.CREDIT
    val accent = if (isCredit) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
    val container = if (isCredit) MaterialTheme.colorScheme.errorContainer else MaterialTheme.colorScheme.primaryContainer
    val onContainer = if (isCredit) MaterialTheme.colorScheme.onErrorContainer else MaterialTheme.colorScheme.onPrimaryContainer

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("transaction_item_${transaction.id}"),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .width(6.dp)
                    .height(48.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(accent),
            )

            Spacer(modifier = Modifier.width(10.dp))

            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = container,
                    ) {
                        Text(
                            text = if (isCredit) "বাকি দিলাম" else "টাকা পেলাম",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = onContainer,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                        )
                    }
                    Text(
                        text = BanglaFormat.formatDateLabelBangla(transaction.dateMillis),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    if (transaction.updatedAt != null) {
                        Text(
                            text = "(সংশোধিত)",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.tertiary,
                        )
                    }
                }

                if (transaction.note.isNotBlank()) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = transaction.note,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
            }

            Spacer(modifier = Modifier.width(6.dp))

            Text(
                text = BanglaFormat.formatTaka(transaction.amount),
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = accent,
            )

            IconButton(
                onClick = onEditClick,
                modifier = Modifier
                    .size(42.dp)
                    .testTag("edit_tx_${transaction.id}"),
            ) {
                Icon(
                    imageVector = Icons.Filled.Edit,
                    contentDescription = "সংশোধন করুন",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(19.dp),
                )
            }

            IconButton(
                onClick = onDeleteClick,
                modifier = Modifier
                    .size(42.dp)
                    .testTag("delete_tx_${transaction.id}"),
            ) {
                Icon(
                    imageVector = Icons.Filled.Delete,
                    contentDescription = "লেনদেন মুছুন",
                    tint = MaterialTheme.colorScheme.error.copy(alpha = 0.75f),
                    modifier = Modifier.size(19.dp),
                )
            }
        }
    }
}
