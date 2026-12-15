package com.example.data

import android.content.Context
import android.net.Uri
import com.example.util.BanglaFormat
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine

data class HomeLedgerSnapshot(
    val customers: List<CustomerSummary>,
    val totalDueAll: Double,
    val todayCredit: Double,
    val todayCollection: Double,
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
            for (tx in list) {
                if (tx.type == TransactionType.CREDIT) {
                    credit += tx.amount
                } else if (tx.type == TransactionType.PAYMENT) {
                    payment += tx.amount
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

        HomeLedgerSnapshot(
            customers = summaries,
            totalDueAll = totalDueAll,
            todayCredit = todayCredit,
            todayCollection = todayCollection,
        )
    }

    fun observeCustomerTransactions(customerId: Long): Flow<List<TransactionEntity>> =
        dao.observeTransactionsForCustomer(customerId)

    suspend fun ensureSampleDataSeeded() {
        SampleDataSeeder.seedIfFirstLaunch(context, dao)
    }

    suspend fun addCustomer(name: String, phone: String, note: String): Long {
        val count = dao.getCustomerCount()
        return dao.insertCustomer(
            CustomerEntity(
                name = name.trim(),
                phone = phone.trim(),
                note = note.trim(),
                avatarIndex = count % 5,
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
    ) {
        dao.insertTransaction(
            TransactionEntity(
                customerId = customerId,
                type = type,
                amount = amount,
                dateMillis = dateMillis,
                note = note.trim(),
            ),
        )
    }

    suspend fun deleteTransaction(transactionId: Long) {
        dao.deleteTransactionById(transactionId)
    }

    suspend fun exportBackup(uri: Uri): Result<Int> {
        val customers = dao.getAllCustomersOnce()
        val transactions = dao.getAllTransactionsOnce()
        return BackupManager.exportToUri(context, uri, customers, transactions)
    }

    suspend fun previewBackup(uri: Uri): Result<BackupPayload> =
        BackupManager.importFromUri(context, uri)

    suspend fun restoreBackup(payload: BackupPayload) {
        dao.replaceAllData(payload.customers, payload.transactions)
    }
}
