package com.example.data

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

object TransactionType {
    const val CREDIT = "CREDIT"   // বাকি দিলাম
    const val PAYMENT = "PAYMENT" // টাকা পেলাম
}

@Entity(tableName = "customers")
data class CustomerEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val phone: String,
    val note: String = "",
    val avatarIndex: Int = 0,
    val createdAt: Long = System.currentTimeMillis(),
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
)

data class CustomerSummary(
    val customer: CustomerEntity,
    val totalCredit: Double,
    val totalPayment: Double,
    val totalDue: Double,
    val transactionCount: Int,
    val lastActivityMillis: Long,
)
