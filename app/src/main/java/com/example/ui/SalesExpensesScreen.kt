package com.example.ui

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
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.AddShoppingCart
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.DailyEntryEntity
import com.example.data.DailyEntryType
import com.example.data.FinancialReportSummary
import com.example.util.BanglaFormat
import com.example.util.PdfReceiptGenerator

@Composable
fun SalesExpensesScreen(
    uiState: LedgerUiState,
    onAddSaleClick: () -> Unit,
    onAddExpenseClick: () -> Unit,
    onEditEntryClick: (DailyEntryEntity) -> Unit,
    onDeleteEntry: (Long) -> Unit,
    onStepMonth: (Int) -> Unit,
    onFeedbackMessage: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    var showMonthlyReport by remember { mutableStateOf(false) }
    var entryToDelete by remember { mutableStateOf<DailyEntryEntity?>(null) }

    val activeReport = if (showMonthlyReport) uiState.monthlyReport else uiState.dailyReport
    val periodTitle = if (showMonthlyReport) {
        BanglaFormat.formatMonthYearBangla(uiState.selectedReportYear, uiState.selectedReportMonth)
    } else {
        "আজ (${BanglaFormat.formatDateBangla(System.currentTimeMillis())})"
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item(key = "sales_header") {
            Column {
                Text(
                    text = "দৈনিক বেচাকেনা ও খরচ",
                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onBackground,
                )
                Text(
                    text = "নগদ বিক্রি, খরচ ও মাসিক আর্থিক হিসাব",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        // Report Toggle: Daily vs Monthly
        item(key = "report_toggle") {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "আর্থিক রিপোর্ট",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilterChip(
                                selected = !showMonthlyReport,
                                onClick = { showMonthlyReport = false },
                                label = { Text("দৈনিক") },
                            )
                            FilterChip(
                                selected = showMonthlyReport,
                                onClick = { showMonthlyReport = true },
                                label = { Text("মাসিক") },
                            )
                        }
                    }

                    if (showMonthlyReport) {
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            IconButton(onClick = { onStepMonth(-1) }) {
                                Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = "আগের মাস")
                            }
                            Text(
                                text = periodTitle,
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.primary,
                            )
                            IconButton(onClick = { onStepMonth(1) }) {
                                Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = "পরের মাস")
                            }
                        }
                    } else {
                        Text(
                            text = periodTitle,
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    FinancialReportCardRows(report = activeReport)

                    Spacer(modifier = Modifier.height(14.dp))

                    OutlinedButton(
                        onClick = {
                            PdfReceiptGenerator.shareFinancialReportPdf(
                                context = context,
                                periodTitle = periodTitle,
                                report = activeReport,
                                totalMarketDue = uiState.totalDueAll,
                            ).onFailure {
                                onFeedbackMessage("PDF রিপোর্ট তৈরি করা যায়নি")
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 50.dp)
                            .testTag("share_report_pdf_button"),
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.PictureAsPdf,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "PDF রিপোর্ট ডাউনলোড ও শেয়ার করুন",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                }
            }
        }

        // Two Big Action Buttons: নগদ বিক্রি | দোকান খরচ
        item(key = "sales_expense_buttons") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                BigActionButton(
                    text = "নগদ বিক্রি",
                    icon = Icons.Filled.AddShoppingCart,
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                    onClick = onAddSaleClick,
                    testTag = "add_sale_button",
                    modifier = Modifier.weight(1f),
                )
                BigActionButton(
                    text = "দোকান খরচ",
                    icon = Icons.Filled.ReceiptLong,
                    containerColor = MaterialTheme.colorScheme.error,
                    contentColor = MaterialTheme.colorScheme.onError,
                    onClick = onAddExpenseClick,
                    testTag = "add_expense_button",
                    modifier = Modifier.weight(1f),
                )
            }
        }

        item(key = "entries_heading") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "সাম্প্রতিক বিক্রি ও খরচের খাতা",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                )
                Text(
                    text = "${BanglaFormat.toBanglaDigits(uiState.dailyEntries.size.toString())} টি",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
        }

        if (uiState.dailyEntries.isEmpty()) {
            item(key = "empty_entries") {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = "এখনো কোনো বিক্রি বা খরচ লেখা হয়নি। উপরের বোতাম চাপুন।",
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(20.dp),
                    )
                }
            }
        } else {
            items(
                items = uiState.dailyEntries,
                key = { it.id },
            ) { entry ->
                DailyEntryRowCard(
                    entry = entry,
                    onEditClick = { onEditEntryClick(entry) },
                    onDeleteClick = { entryToDelete = entry },
                )
            }
        }

        item(key = "sales_bottom_spacer") {
            Spacer(modifier = Modifier.height(16.dp))
        }
    }

    entryToDelete?.let { item ->
        AlertDialog(
            onDismissRequest = { entryToDelete = null },
            title = { Text("হিসাব মুছবেন?", fontWeight = FontWeight.Bold) },
            text = {
                Text("\"${item.title}\" (${BanglaFormat.formatTaka(item.amount)}) মুছে ফেলতে চান?")
            },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteEntry(item.id)
                        entryToDelete = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                ) { Text("হ্যাঁ, মুছুন") }
            },
            dismissButton = {
                TextButton(onClick = { entryToDelete = null }) { Text("বাতিল") }
            },
        )
    }
}

@Composable
private fun FinancialReportCardRows(report: FinancialReportSummary) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        ReportMetricRow(
            label = "নগদ বিক্রি (${BanglaFormat.toBanglaDigits(report.salesCount.toString())} টি)",
            value = BanglaFormat.formatTaka(report.cashSales),
            valueColor = MaterialTheme.colorScheme.primary,
        )
        ReportMetricRow(
            label = "বাকি আদায় (${BanglaFormat.toBanglaDigits(report.paymentTxCount.toString())} টি)",
            value = BanglaFormat.formatTaka(report.creditCollected),
            valueColor = MaterialTheme.colorScheme.primary,
        )
        ReportMetricRow(
            label = "নতুন বাকি দেওয়া (${BanglaFormat.toBanglaDigits(report.creditTxCount.toString())} টি)",
            value = BanglaFormat.formatTaka(report.creditGiven),
            valueColor = MaterialTheme.colorScheme.tertiary,
        )
        ReportMetricRow(
            label = "মোট দোকান খরচ (${BanglaFormat.toBanglaDigits(report.expenseCount.toString())} টি)",
            value = BanglaFormat.formatTaka(report.expenses),
            valueColor = MaterialTheme.colorScheme.error,
        )
        HorizontalDivider(color = MaterialTheme.colorScheme.outline)
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = if (report.netCashInHand >= 0) {
                MaterialTheme.colorScheme.primaryContainer
            } else {
                MaterialTheme.colorScheme.errorContainer
            },
            modifier = Modifier.fillMaxWidth(),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "হাতে নিট টাকা (নগদ + আদায় - খরচ)",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    text = BanglaFormat.formatTaka(report.netCashInHand),
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    color = if (report.netCashInHand >= 0) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.error
                    },
                )
            }
        }
    }
}

@Composable
private fun ReportMetricRow(
    label: String,
    value: String,
    valueColor: androidx.compose.ui.graphics.Color,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f),
        )
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
            color = valueColor,
        )
    }
}

@Composable
private fun DailyEntryRowCard(
    entry: DailyEntryEntity,
    onEditClick: () -> Unit,
    onDeleteClick: () -> Unit,
) {
    val isSale = entry.type == DailyEntryType.SALE
    val accent = if (isSale) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error
    val container = if (isSale) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.errorContainer

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = Modifier.fillMaxWidth(),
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
                    Surface(shape = RoundedCornerShape(8.dp), color = container) {
                        Text(
                            text = if (isSale) "নগদ বিক্রি" else "খরচ",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = accent,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                        )
                    }
                    Text(
                        text = BanglaFormat.formatDateLabelBangla(entry.dateMillis),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Spacer(modifier = Modifier.height(3.dp))
                Text(
                    text = entry.title,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface,
                )
                if (entry.note.isNotBlank()) {
                    Text(
                        text = entry.note,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            Text(
                text = BanglaFormat.formatTaka(entry.amount),
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = accent,
            )
            IconButton(onClick = onEditClick, modifier = Modifier.size(44.dp)) {
                Icon(
                    imageVector = Icons.Filled.Edit,
                    contentDescription = "সংশোধন করুন",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(19.dp),
                )
            }
            IconButton(onClick = onDeleteClick, modifier = Modifier.size(44.dp)) {
                Icon(
                    imageVector = Icons.Filled.Delete,
                    contentDescription = "মুছুন",
                    tint = MaterialTheme.colorScheme.error.copy(alpha = 0.75f),
                    modifier = Modifier.size(19.dp),
                )
            }
        }
    }
}
