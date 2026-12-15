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
import androidx.compose.material.icons.filled.AddCircle
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import com.example.data.TransactionEntity
import com.example.data.TransactionType
import com.example.ui.theme.BorderSoft
import com.example.ui.theme.CreditOnRedContainer
import com.example.ui.theme.CreditRed
import com.example.ui.theme.CreditRedContainer
import com.example.ui.theme.GreenPrimary
import com.example.ui.theme.GreenPrimaryContainer
import com.example.ui.theme.PaymentGreen
import com.example.ui.theme.PaymentGreenContainer
import com.example.ui.theme.PaymentOnGreenContainer
import com.example.ui.theme.PureWhite
import com.example.ui.theme.TextInk
import com.example.ui.theme.TextMuted
import com.example.util.BanglaFormat
import com.example.util.WhatsAppHelper

@Composable
fun CustomerDetailPane(
    summary: CustomerSummary,
    transactions: List<TransactionEntity>,
    showBackButton: Boolean,
    onBackClick: () -> Unit,
    onAddCreditClick: () -> Unit,
    onAddPaymentClick: () -> Unit,
    onEditCustomerClick: () -> Unit,
    onDeleteCustomer: (CustomerEntity) -> Unit,
    onDeleteTransaction: (Long) -> Unit,
    onFeedbackMessage: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val customer = summary.customer
    var showMenu by remember { mutableStateOf(false) }
    var showDeleteCustomerConfirm by remember { mutableStateOf(false) }
    var transactionToDelete by remember { mutableStateOf<TransactionEntity?>(null) }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        // Header Bar with Back button & Customer info
        item(key = "detail_top_bar") {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = PureWhite,
                border = BorderStroke(1.dp, BorderSoft),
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
                                tint = GreenPrimary,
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
                            color = TextInk,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        if (customer.phone.isNotBlank()) {
                            Text(
                                text = BanglaFormat.toBanglaDigits(customer.phone),
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextMuted,
                            )
                        }
                        if (customer.note.isNotBlank()) {
                            Text(
                                text = customer.note,
                                style = MaterialTheme.typography.labelMedium,
                                color = TextMuted,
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
                            },
                            modifier = Modifier.size(48.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Phone,
                                contentDescription = "ফোন করুন",
                                tint = GreenPrimary,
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
                                tint = TextMuted,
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
                                text = { Text("ক্রেতার খাতা মুছুন", color = CreditRed) },
                                leadingIcon = {
                                    Icon(Icons.Filled.Delete, contentDescription = null, tint = CreditRed)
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

        // Current Due Hero Card
        item(key = "current_due_card") {
            val hasDue = summary.totalDue > 0.0
            val isAdvance = summary.totalDue < 0.0
            val cardColor = when {
                hasDue -> CreditRedContainer
                else -> GreenPrimaryContainer
            }
            val dueTextColor = when {
                hasDue -> CreditRed
                else -> PaymentGreen
            }

            Surface(
                shape = RoundedCornerShape(22.dp),
                color = PureWhite,
                border = BorderStroke(1.5.dp, if (hasDue) CreditRed.copy(alpha = 0.35f) else GreenPrimary.copy(alpha = 0.4f)),
                shadowElevation = 2.dp,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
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
                                color = if (hasDue) CreditOnRedContainer else PaymentOnGreenContainer,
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

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("মোট বাকি নিয়েছেন", style = MaterialTheme.typography.labelMedium, color = TextMuted)
                            Text(
                                text = BanglaFormat.formatTaka(summary.totalCredit),
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = TextInk,
                            )
                        }
                        Box(
                            modifier = Modifier
                                .width(1.dp)
                                .height(36.dp)
                                .background(BorderSoft),
                        )
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("মোট টাকা দিয়েছেন", style = MaterialTheme.typography.labelMedium, color = TextMuted)
                            Text(
                                text = BanglaFormat.formatTaka(summary.totalPayment),
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = PaymentGreen,
                            )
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
                    containerColor = CreditRed,
                    contentColor = PureWhite,
                    onClick = onAddCreditClick,
                    testTag = "credit_given_button",
                    modifier = Modifier.weight(1f),
                )
                BigActionButton(
                    text = "টাকা পেলাম",
                    icon = Icons.Filled.CheckCircle,
                    containerColor = GreenPrimary,
                    contentColor = PureWhite,
                    onClick = onAddPaymentClick,
                    testTag = "payment_received_button",
                    modifier = Modifier.weight(1f),
                )
            }
        }

        // Big WhatsApp Reminder Button
        item(key = "whatsapp_button") {
            Button(
                onClick = {
                    if (summary.totalDue <= 0.0) {
                        onFeedbackMessage("এই ক্রেতার কোনো বাকি নেই!")
                    } else {
                        val opened = WhatsAppHelper.openWhatsAppReminder(
                            context = context,
                            phoneNumber = customer.phone,
                            customerName = customer.name,
                            dueAmount = summary.totalDue,
                        )
                        if (!opened) {
                            onFeedbackMessage("হোয়াটসঅ্যাপ খোলা যায়নি")
                        }
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 58.dp)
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
                    color = TextInk,
                )
                Text(
                    text = "${BanglaFormat.toBanglaDigits(transactions.size.toString())} টি",
                    style = MaterialTheme.typography.labelLarge,
                    color = GreenPrimary,
                )
            }
        }

        if (transactions.isEmpty()) {
            item(key = "empty_history") {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = PureWhite,
                    border = BorderStroke(1.dp, BorderSoft),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = "এখনো কোনো লেনদেন যোগ করা হয়নি। উপরের \"বাকি দিলাম\" বা \"টাকা পেলাম\" বোতাম চাপুন।",
                        style = MaterialTheme.typography.bodyLarge,
                        color = TextMuted,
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
                    onDeleteClick = { transactionToDelete = tx },
                )
            }
        }

        item(key = "detail_bottom_spacer") {
            Spacer(modifier = Modifier.height(16.dp))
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
                    colors = ButtonDefaults.buttonColors(containerColor = CreditRed),
                ) {
                    Text("মুছে ফেলুন")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteCustomerConfirm = false }) {
                    Text("বাতিল")
                }
            },
        )
    }

    transactionToDelete?.let { tx ->
        AlertDialog(
            onDismissRequest = { transactionToDelete = null },
            title = { Text("লেনদেন মুছবেন?", fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    "${BanglaFormat.formatTaka(tx.amount)} টাকার এই হিসাবটি মুছে ফেলতে চান?",
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteTransaction(tx.id)
                        transactionToDelete = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = CreditRed),
                ) {
                    Text("হ্যাঁ, মুছুন")
                }
            },
            dismissButton = {
                TextButton(onClick = { transactionToDelete = null }) {
                    Text("বাতিল")
                }
            },
        )
    }
}

@Composable
private fun TransactionHistoryCard(
    transaction: TransactionEntity,
    onDeleteClick: () -> Unit,
) {
    val isCredit = transaction.type == TransactionType.CREDIT
    val accent = if (isCredit) CreditRed else PaymentGreen
    val container = if (isCredit) CreditRedContainer else PaymentGreenContainer
    val onContainer = if (isCredit) CreditOnRedContainer else PaymentOnGreenContainer

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = PureWhite,
        border = BorderStroke(1.dp, BorderSoft),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("transaction_item_${transaction.id}"),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .width(6.dp)
                    .height(48.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(accent),
            )

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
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
                        color = TextMuted,
                    )
                }

                if (transaction.note.isNotBlank()) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = transaction.note,
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextInk,
                    )
                }
            }

            Spacer(modifier = Modifier.width(8.dp))

            Text(
                text = BanglaFormat.formatTaka(transaction.amount),
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = accent,
            )

            IconButton(
                onClick = onDeleteClick,
                modifier = Modifier.size(48.dp),
            ) {
                Icon(
                    imageVector = Icons.Filled.Delete,
                    contentDescription = "লেনদেন মুছুন",
                    tint = TextMuted.copy(alpha = 0.7f),
                    modifier = Modifier.size(20.dp),
                )
            }
        }
    }
}
