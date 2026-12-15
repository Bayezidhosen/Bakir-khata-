package com.example.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface LedgerDao {
    // Customers
    @Query("SELECT * FROM customers ORDER BY id ASC")
    fun observeAllCustomers(): Flow<List<CustomerEntity>>

    @Query("SELECT * FROM customers ORDER BY id ASC")
    suspend fun getAllCustomersOnce(): List<CustomerEntity>

    @Query("SELECT COUNT(*) FROM customers")
    suspend fun getCustomerCount(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCustomer(customer: CustomerEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCustomers(customers: List<CustomerEntity>)

    @Update
    suspend fun updateCustomer(customer: CustomerEntity)

    @Query("DELETE FROM customers WHERE id = :customerId")
    suspend fun deleteCustomerById(customerId: Long)

    @Query("DELETE FROM customers")
    suspend fun deleteAllCustomers()

    // Transactions
    @Query("SELECT * FROM transactions ORDER BY dateMillis DESC, id DESC")
    fun observeAllTransactions(): Flow<List<TransactionEntity>>

    @Query("SELECT * FROM transactions WHERE customerId = :customerId ORDER BY dateMillis DESC, id DESC")
    fun observeTransactionsForCustomer(customerId: Long): Flow<List<TransactionEntity>>

    @Query("SELECT * FROM transactions ORDER BY id ASC")
    suspend fun getAllTransactionsOnce(): List<TransactionEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTransaction(transaction: TransactionEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTransactions(transactions: List<TransactionEntity>)

    @Update
    suspend fun updateTransaction(transaction: TransactionEntity)

    @Query("DELETE FROM transactions WHERE id = :transactionId")
    suspend fun deleteTransactionById(transactionId: Long)

    @Query("DELETE FROM transactions")
    suspend fun deleteAllTransactions()

    // Daily Sales & Expenses
    @Query("SELECT * FROM daily_entries ORDER BY dateMillis DESC, id DESC")
    fun observeAllDailyEntries(): Flow<List<DailyEntryEntity>>

    @Query("SELECT * FROM daily_entries ORDER BY id ASC")
    suspend fun getAllDailyEntriesOnce(): List<DailyEntryEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertDailyEntry(entry: DailyEntryEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertDailyEntries(entries: List<DailyEntryEntity>)

    @Update
    suspend fun updateDailyEntry(entry: DailyEntryEntity)

    @Query("DELETE FROM daily_entries WHERE id = :entryId")
    suspend fun deleteDailyEntryById(entryId: Long)

    @Query("DELETE FROM daily_entries")
    suspend fun deleteAllDailyEntries()

    // Products & Prices
    @Query("SELECT * FROM products ORDER BY name ASC")
    fun observeAllProducts(): Flow<List<ProductEntity>>

    @Query("SELECT * FROM products ORDER BY id ASC")
    suspend fun getAllProductsOnce(): List<ProductEntity>

    @Query("SELECT COUNT(*) FROM products")
    suspend fun getProductCount(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertProduct(product: ProductEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertProducts(products: List<ProductEntity>)

    @Update
    suspend fun updateProduct(product: ProductEntity)

    @Query("DELETE FROM products WHERE id = :productId")
    suspend fun deleteProductById(productId: Long)

    @Query("DELETE FROM products")
    suspend fun deleteAllProducts()

    // Reminder History
    @Query("SELECT * FROM reminder_history WHERE customerId = :customerId ORDER BY sentAt DESC, id DESC")
    fun observeRemindersForCustomer(customerId: Long): Flow<List<ReminderHistoryEntity>>

    @Query("SELECT * FROM reminder_history ORDER BY id ASC")
    suspend fun getAllRemindersOnce(): List<ReminderHistoryEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertReminder(reminder: ReminderHistoryEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertReminders(reminders: List<ReminderHistoryEntity>)

    @Query("DELETE FROM reminder_history")
    suspend fun deleteAllReminders()

    @Transaction
    suspend fun replaceAllData(
        customers: List<CustomerEntity>,
        transactions: List<TransactionEntity>,
        dailyEntries: List<DailyEntryEntity>,
        products: List<ProductEntity>,
        reminders: List<ReminderHistoryEntity>,
    ) {
        deleteAllReminders()
        deleteAllTransactions()
        deleteAllCustomers()
        deleteAllDailyEntries()
        deleteAllProducts()
        insertCustomers(customers)
        insertTransactions(transactions)
        insertDailyEntries(dailyEntries)
        insertProducts(products)
        insertReminders(reminders)
    }
}
