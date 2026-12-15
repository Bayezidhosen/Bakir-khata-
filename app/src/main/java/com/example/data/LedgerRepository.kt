package com.example.data

import android.content.Context
import android.net.Uri
import com.example.util.BanglaFormat
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine

data class HomeLedgerSnapshot(
    val customers: List<CustomerSummary>,
    val allTransactions: List<TransactionEntity>,
    val totalDueAll: Double,
    val todayCredit: Double,
    val todayCollection: Double,
    val overdueCustomersCount: Int,
)

class LedgerRepository(
    private val context: Context,
    private val dao: LedgerDao,
) {
    val homeSnapshot: Flow<HomeLedgerSnapshot> = combine(
        dao.observeAllCustomers(),
        dao.observeAllTransactions(),
    ) { customers, transactions ->
        val (todayStart, todayEnd) = BanglaFormat.dayBounds()
        val txByCustomer = transactions.groupBy { it.customerId }

        val summaries = customers.map { customer ->
            val list = txByCustomer[customer.id].orEmpty()
            var credit = 0.0
            var payment = 0.0
            var latest = customer.createdAt
            var lastPayment: Long? = null
            for (tx in list) {
                if (tx.type == TransactionType.CREDIT) {
                    credit += tx.amount
                } else if (tx.type == TransactionType.PAYMENT) {
                    payment += tx.amount
                    if (lastPayment == null || tx.dateMillis > lastPayment) {
                        lastPayment = tx.dateMillis
                    }
                }
                if (tx.dateMillis > latest) latest = tx.dateMillis
            }
            CustomerSummary(
                customer = customer,
                totalCredit = credit,
                totalPayment = payment,
                totalDue = credit - payment,
                transactionCount = list.size,
                lastActivityMillis = latest,
                lastPaymentMillis = lastPayment,
            )
        }.sortedWith(
            compareByDescending<CustomerSummary> { it.totalDue }
                .thenBy { it.customer.name },
        )

        var todayCredit = 0.0
        var todayCollection = 0.0
        for (tx in transactions) {
            if (tx.dateMillis in todayStart..todayEnd) {
                if (tx.type == TransactionType.CREDIT) {
                    todayCredit += tx.amount
                } else if (tx.type == TransactionType.PAYMENT) {
                    todayCollection += tx.amount
                }
            }
        }

        val totalDueAll = summaries.sumOf { it.totalDue.coerceAtLeast(0.0) }
        val overdueCount = summaries.count { summary ->
            val dueMillis = summary.customer.dueDateMillis
            dueMillis != null && summary.totalDue > 0.0 && dueMillis <= todayEnd
        }

        HomeLedgerSnapshot(
            customers = summaries,
            allTransactions = transactions,
            totalDueAll = totalDueAll,
            todayCredit = todayCredit,
            todayCollection = todayCollection,
            overdueCustomersCount = overdueCount,
        )
    }

    val allDailyEntries: Flow<List<DailyEntryEntity>> = dao.observeAllDailyEntries()
    val allProducts: Flow<List<ProductEntity>> = dao.observeAllProducts()

    fun observeCustomerTransactions(customerId: Long): Flow<List<TransactionEntity>> =
        dao.observeTransactionsForCustomer(customerId)

    fun observeCustomerReminders(customerId: Long): Flow<List<ReminderHistoryEntity>> =
        dao.observeRemindersForCustomer(customerId)

    suspend fun ensureSampleDataSeeded() {
        SampleDataSeeder.seedIfFirstLaunch(context, dao)
    }

    suspend fun addCustomer(
        name: String,
        phone: String,
        note: String,
        dueDateMillis: Long? = null,
    ): Long {
        val count = dao.getCustomerCount()
        return dao.insertCustomer(
            CustomerEntity(
                name = name.trim(),
                phone = phone.trim(),
                note = note.trim(),
                avatarIndex = count % 5,
                dueDateMillis = dueDateMillis,
            ),
        )
    }

    suspend fun updateCustomer(customer: CustomerEntity) {
        dao.updateCustomer(customer)
    }

    suspend fun deleteCustomer(customerId: Long) {
        dao.deleteCustomerById(customerId)
    }

    suspend fun addTransaction(
        customerId: Long,
        type: String,
        amount: Double,
        dateMillis: Long,
        note: String,
    ): Long {
        return dao.insertTransaction(
            TransactionEntity(
                customerId = customerId,
                type = type,
                amount = amount,
                dateMillis = dateMillis,
                note = note.trim(),
            ),
        )
    }

    suspend fun insertTransactionExact(transaction: TransactionEntity): Long {
        return dao.insertTransaction(transaction)
    }

    suspend fun updateTransaction(transaction: TransactionEntity) {
        dao.updateTransaction(transaction.copy(updatedAt = System.currentTimeMillis()))
    }

    suspend fun deleteTransaction(transactionId: Long) {
        dao.deleteTransactionById(transactionId)
    }

    // Daily Sales & Expenses
    suspend fun addDailyEntry(
        type: String,
        title: String,
        amount: Double,
        dateMillis: Long,
        note: String,
    ): Long {
        return dao.insertDailyEntry(
            DailyEntryEntity(
                type = type,
                title = title.trim(),
                amount = amount,
                dateMillis = dateMillis,
                note = note.trim(),
            ),
        )
    }

    suspend fun updateDailyEntry(entry: DailyEntryEntity) {
        dao.updateDailyEntry(entry)
    }

    suspend fun deleteDailyEntry(entryId: Long) {
        dao.deleteDailyEntryById(entryId)
    }

    // Products & Prices
    suspend fun addProduct(name: String, unit: String, price: Double): Long {
        return dao.insertProduct(
            ProductEntity(
                name = name.trim(),
                unit = unit.trim().ifBlank { "পিস" },
                price = price,
            ),
        )
    }

    suspend fun updateProduct(product: ProductEntity) {
        dao.updateProduct(product)
    }

    suspend fun deleteProduct(productId: Long) {
        dao.deleteProductById(productId)
    }

    // Reminders
    suspend fun logReminder(
        customerId: Long,
        channel: String,
        dueAmountAtSend: Double,
        message: String,
    ) {
        dao.insertReminder(
            ReminderHistoryEntity(
                customerId = customerId,
                channel = channel,
                dueAmountAtSend = dueAmountAtSend,
                message = message,
            ),
        )
    }

    // Financial Reports
    fun computeReportForRange(
        startMillis: Long,
        endMillis: Long,
        transactions: List<TransactionEntity>,
        dailyEntries: List<DailyEntryEntity>,
    ): FinancialReportSummary {
        var cashSales = 0.0
        var expenses = 0.0
        var salesCount = 0
        var expenseCount = 0
        for (entry in dailyEntries) {
            if (entry.dateMillis in startMillis..endMillis) {
                if (entry.type == DailyEntryType.SALE) {
                    cashSales += entry.amount
                    salesCount++
                } else if (entry.type == DailyEntryType.EXPENSE) {
                    expenses += entry.amount
                    expenseCount++
                }
            }
        }

        var creditGiven = 0.0
        var creditCollected = 0.0
        var creditCount = 0
        var paymentCount = 0
        for (tx in transactions) {
            if (tx.dateMillis in startMillis..endMillis) {
                if (tx.type == TransactionType.CREDIT) {
                    creditGiven += tx.amount
                    creditCount++
                } else if (tx.type == TransactionType.PAYMENT) {
                    creditCollected += tx.amount
                    paymentCount++
                }
            }
        }

        return FinancialReportSummary(
            cashSales = cashSales,
            creditGiven = creditGiven,
            creditCollected = creditCollected,
            expenses = expenses,
            netCashInHand = cashSales + creditCollected - expenses,
            salesCount = salesCount,
            expenseCount = expenseCount,
            creditTxCount = creditCount,
            paymentTxCount = paymentCount,
        )
    }

    // Backup & Restore
    suspend fun exportBackup(uri: Uri): Result<Int> {
        val customers = dao.getAllCustomersOnce()
        val transactions = dao.getAllTransactionsOnce()
        val dailyEntries = dao.getAllDailyEntriesOnce()
        val products = dao.getAllProductsOnce()
        val reminders = dao.getAllRemindersOnce()
        return BackupManager.exportToUri(
            context = context,
            uri = uri,
            customers = customers,
            transactions = transactions,
            dailyEntries = dailyEntries,
            products = products,
            reminders = reminders,
        )
    }

    suspend fun previewBackup(uri: Uri): Result<BackupPayload> =
        BackupManager.importFromUri(context, uri)

    suspend fun restoreBackup(payload: BackupPayload) {
        dao.replaceAllData(
            customers = payload.customers,
            transactions = payload.transactions,
            dailyEntries = payload.dailyEntries,
            products = payload.products,
            reminders = payload.reminders,
        )
    }
}
