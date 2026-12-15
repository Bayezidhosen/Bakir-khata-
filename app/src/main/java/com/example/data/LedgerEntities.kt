package com.example.data

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

object TransactionType {
    const val CREDIT = "CREDIT"   // বাকি দিলাম
    const val PAYMENT = "PAYMENT" // টাকা পেলাম
}

object DailyEntryType {
    const val SALE = "SALE"       // নগদ বিক্রি
    const val EXPENSE = "EXPENSE" // দোকান খরচ
}

object ReminderChannel {
    const val WHATSAPP = "WHATSAPP"
    const val NOTIFICATION = "NOTIFICATION"
    const val PHONE = "PHONE"
}

@Entity(tableName = "customers")
data class CustomerEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val phone: String,
    val note: String = "",
    val avatarIndex: Int = 0,
    val createdAt: Long = System.currentTimeMillis(),
    val dueDateMillis: Long? = null,
)

@Entity(
    tableName = "transactions",
    foreignKeys = [
        ForeignKey(
            entity = CustomerEntity::class,
            parentColumns = ["id"],
            childColumns = ["customerId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index(value = ["customerId"]), Index(value = ["dateMillis"])],
)
data class TransactionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val customerId: Long,
    val type: String, // TransactionType.CREDIT or TransactionType.PAYMENT
    val amount: Double,
    val dateMillis: Long,
    val note: String = "",
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long? = null,
)

@Entity(
    tableName = "daily_entries",
    indices = [Index(value = ["dateMillis"])],
)
data class DailyEntryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val type: String, // DailyEntryType.SALE or DailyEntryType.EXPENSE
    val title: String,
    val amount: Double,
    val dateMillis: Long,
    val note: String = "",
    val createdAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "products")
data class ProductEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val unit: String = "কেজি",
    val price: Double,
    val createdAt: Long = System.currentTimeMillis(),
)

@Entity(
    tableName = "reminder_history",
    foreignKeys = [
        ForeignKey(
            entity = CustomerEntity::class,
            parentColumns = ["id"],
            childColumns = ["customerId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index(value = ["customerId"]), Index(value = ["sentAt"])],
)
data class ReminderHistoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val customerId: Long,
    val channel: String,
    val dueAmountAtSend: Double,
    val message: String,
    val sentAt: Long = System.currentTimeMillis(),
)

data class CustomerSummary(
    val customer: CustomerEntity,
    val totalCredit: Double,
    val totalPayment: Double,
    val totalDue: Double,
    val transactionCount: Int,
    val lastActivityMillis: Long,
    val lastPaymentMillis: Long?,
)

data class FinancialReportSummary(
    val cashSales: Double,
    val creditGiven: Double,
    val creditCollected: Double,
    val expenses: Double,
    val netCashInHand: Double,
    val salesCount: Int,
    val expenseCount: Int,
    val creditTxCount: Int,
    val paymentTxCount: Int,
)
