package com.example.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import java.util.Calendar

@Database(
    entities = [
        CustomerEntity::class,
        TransactionEntity::class,
        DailyEntryEntity::class,
        ProductEntity::class,
        ReminderHistoryEntity::class,
    ],
    version = 2,
    exportSchema = false,
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun ledgerDao(): LedgerDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE customers ADD COLUMN dueDateMillis INTEGER")
                db.execSQL("ALTER TABLE transactions ADD COLUMN updatedAt INTEGER")
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS daily_entries (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        type TEXT NOT NULL,
                        title TEXT NOT NULL,
                        amount REAL NOT NULL,
                        dateMillis INTEGER NOT NULL,
                        note TEXT NOT NULL,
                        createdAt INTEGER NOT NULL
                    )
                    """.trimIndent(),
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS index_daily_entries_dateMillis ON daily_entries(dateMillis)")
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS products (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        name TEXT NOT NULL,
                        unit TEXT NOT NULL,
                        price REAL NOT NULL,
                        createdAt INTEGER NOT NULL
                    )
                    """.trimIndent(),
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS reminder_history (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        customerId INTEGER NOT NULL,
                        channel TEXT NOT NULL,
                        dueAmountAtSend REAL NOT NULL,
                        message TEXT NOT NULL,
                        sentAt INTEGER NOT NULL,
                        FOREIGN KEY(customerId) REFERENCES customers(id) ON DELETE CASCADE
                    )
                    """.trimIndent(),
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS index_reminder_history_customerId ON reminder_history(customerId)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_reminder_history_sentAt ON reminder_history(sentAt)")
            }
        }

        fun getInstance(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "bakir_khata_db",
                )
                    .addMigrations(MIGRATION_1_2)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}

object SampleDataSeeder {
    private const val PREFS_NAME = "bakir_khata_prefs"
    private const val KEY_SEEDED = "sample_seeded_v1"
    private const val KEY_SEEDED_V2 = "sample_seeded_v2_extras"

    suspend fun seedIfFirstLaunch(context: Context, dao: LedgerDao) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val now = System.currentTimeMillis()
        fun daysAgo(days: Int, hour: Int = 11): Long {
            return Calendar.getInstance().apply {
                timeInMillis = now
                add(Calendar.DAY_OF_YEAR, -days)
                set(Calendar.HOUR_OF_DAY, hour)
                set(Calendar.MINUTE, 15)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }.timeInMillis
        }
        fun daysFromNow(days: Int): Long {
            return Calendar.getInstance().apply {
                timeInMillis = now
                add(Calendar.DAY_OF_YEAR, days)
                set(Calendar.HOUR_OF_DAY, 10)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }.timeInMillis
        }

        if (!prefs.getBoolean(KEY_SEEDED, false) && dao.getCustomerCount() == 0) {
            val c1 = dao.insertCustomer(
                CustomerEntity(
                    name = "করিম উদ্দিন",
                    phone = "01711-234567",
                    note = "পূর্ব পাড়া, নিয়মিত ক্রেতা",
                    avatarIndex = 0,
                    createdAt = daysAgo(15),
                    dueDateMillis = daysFromNow(2),
                ),
            )
            val c2 = dao.insertCustomer(
                CustomerEntity(
                    name = "রহিমা বেগম",
                    phone = "01819-876543",
                    note = "বাসার রান্নার বাজার",
                    avatarIndex = 1,
                    createdAt = daysAgo(12),
                ),
            )
            val c3 = dao.insertCustomer(
                CustomerEntity(
                    name = "জসিম মিয়া",
                    phone = "01912-345678",
                    note = "রিকশা গ্যারেজের পাশের বাসা",
                    avatarIndex = 2,
                    createdAt = daysAgo(10),
                    dueDateMillis = daysFromNow(0), // Due today
                ),
            )
            val c4 = dao.insertCustomer(
                CustomerEntity(
                    name = "সালমা আক্তার",
                    phone = "01675-112233",
                    note = "স্কুল রোড",
                    avatarIndex = 3,
                    createdAt = daysAgo(7),
                ),
            )
            val c5 = dao.insertCustomer(
                CustomerEntity(
                    name = "আবুল কালাম",
                    phone = "01552-998877",
                    note = "বাজার মোড়",
                    avatarIndex = 4,
                    createdAt = daysAgo(5),
                ),
            )

            val transactions = listOf(
                TransactionEntity(
                    customerId = c3,
                    type = TransactionType.CREDIT,
                    amount = 2600.0,
                    dateMillis = daysAgo(6),
                    note = "মিনিকেট চাল ২৫ কেজি ও মসুর ডাল",
                    createdAt = daysAgo(6),
                ),
                TransactionEntity(
                    customerId = c3,
                    type = TransactionType.PAYMENT,
                    amount = 500.0,
                    dateMillis = daysAgo(2),
                    note = "নগদ জমা",
                    createdAt = daysAgo(2),
                ),
                TransactionEntity(
                    customerId = c3,
                    type = TransactionType.CREDIT,
                    amount = 1000.0,
                    dateMillis = daysAgo(0, 10),
                    note = "সয়াবিন তেল ৫ লিটার ও চিনি",
                    createdAt = daysAgo(0, 10),
                ),
                TransactionEntity(
                    customerId = c1,
                    type = TransactionType.CREDIT,
                    amount = 2200.0,
                    dateMillis = daysAgo(8),
                    note = "সাপ্তাহিক বাজার (চাল, আটা, আলু, পেঁয়াজ)",
                    createdAt = daysAgo(8),
                ),
                TransactionEntity(
                    customerId = c1,
                    type = TransactionType.PAYMENT,
                    amount = 400.0,
                    dateMillis = daysAgo(3),
                    note = "আংশিক পরিশোধ",
                    createdAt = daysAgo(3),
                ),
                TransactionEntity(
                    customerId = c1,
                    type = TransactionType.CREDIT,
                    amount = 650.0,
                    dateMillis = daysAgo(0, 9),
                    note = "ডিম ২ হালি, দুধ ও চা পাতা",
                    createdAt = daysAgo(0, 9),
                ),
                TransactionEntity(
                    customerId = c2,
                    type = TransactionType.CREDIT,
                    amount = 2520.0,
                    dateMillis = daysAgo(5),
                    note = "হলুদ-মরিচ গুঁড়া, তেল ও সেমাই",
                    createdAt = daysAgo(5),
                ),
                TransactionEntity(
                    customerId = c2,
                    type = TransactionType.PAYMENT,
                    amount = 700.0,
                    dateMillis = daysAgo(0, 12),
                    note = "নগদ পরিশোধ",
                    createdAt = daysAgo(0, 12),
                ),
                TransactionEntity(
                    customerId = c4,
                    type = TransactionType.CREDIT,
                    amount = 1450.0,
                    dateMillis = daysAgo(4),
                    note = "বাচ্চাদের বিস্কুট, দুধ ও সাবান",
                    createdAt = daysAgo(4),
                ),
                TransactionEntity(
                    customerId = c4,
                    type = TransactionType.PAYMENT,
                    amount = 500.0,
                    dateMillis = daysAgo(1),
                    note = "বিকাশে পরিশোধ",
                    createdAt = daysAgo(1),
                ),
                TransactionEntity(
                    customerId = c5,
                    type = TransactionType.CREDIT,
                    amount = 420.0,
                    dateMillis = daysAgo(2),
                    note = "চিনি, লবণ ও সরিষার তেল",
                    createdAt = daysAgo(2),
                ),
            )
            dao.insertTransactions(transactions)
            prefs.edit().putBoolean(KEY_SEEDED, true).apply()
        }

        if (!prefs.getBoolean(KEY_SEEDED_V2, false)) {
            if (dao.getProductCount() == 0) {
                dao.insertProducts(
                    listOf(
                        ProductEntity(name = "মিনিকেট চাল", unit = "কেজি", price = 75.0),
                        ProductEntity(name = "মসুর ডাল", unit = "কেজি", price = 135.0),
                        ProductEntity(name = "সয়াবিন তেল", unit = "লিটার", price = 175.0),
                        ProductEntity(name = "চিনি", unit = "কেজি", price = 125.0),
                        ProductEntity(name = "আটা", unit = "কেজি", price = 55.0),
                        ProductEntity(name = "ফার্মের ডিম", unit = "ডজন", price = 150.0),
                    ),
                )
            }
            if (dao.getAllDailyEntriesOnce().isEmpty()) {
                dao.insertDailyEntries(
                    listOf(
                        DailyEntryEntity(
                            type = DailyEntryType.SALE,
                            title = "সকালের নগদ বিক্রি",
                            amount = 3450.0,
                            dateMillis = daysAgo(0, 11),
                            note = "চাল, তেল ও নিত্যপণ্য",
                        ),
                        DailyEntryEntity(
                            type = DailyEntryType.EXPENSE,
                            title = "বরফ ও পলিথিন কেনা",
                            amount = 320.0,
                            dateMillis = daysAgo(0, 10),
                            note = "দোকানের খুচরা খরচ",
                        ),
                        DailyEntryEntity(
                            type = DailyEntryType.SALE,
                            title = "গতকালের নগদ বিক্রি",
                            amount = 4800.0,
                            dateMillis = daysAgo(1, 20),
                            note = "দিন শেষে ক্যাশ হিসাব",
                        ),
                        DailyEntryEntity(
                            type = DailyEntryType.EXPENSE,
                            title = "বিদ্যুৎ বিল",
                            amount = 950.0,
                            dateMillis = daysAgo(2, 14),
                            note = "দোকানের মাসিক বিল",
                        ),
                    ),
                )
            }
            prefs.edit().putBoolean(KEY_SEEDED_V2, true).apply()
        }
    }
}
