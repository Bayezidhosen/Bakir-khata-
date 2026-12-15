package com.example.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import java.util.Calendar

@Database(
    entities = [CustomerEntity::class, TransactionEntity::class],
    version = 1,
    exportSchema = false,
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun ledgerDao(): LedgerDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getInstance(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "bakir_khata_db",
                ).build().also { INSTANCE = it }
            }
        }
    }
}

object SampleDataSeeder {
    private const val PREFS_NAME = "bakir_khata_prefs"
    private const val KEY_SEEDED = "sample_seeded_v1"

    suspend fun seedIfFirstLaunch(context: Context, dao: LedgerDao) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        if (prefs.getBoolean(KEY_SEEDED, false)) return
        if (dao.getCustomerCount() > 0) {
            prefs.edit().putBoolean(KEY_SEEDED, true).apply()
            return
        }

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

        val c1 = dao.insertCustomer(
            CustomerEntity(
                name = "করিম উদ্দিন",
                phone = "01711-234567",
                note = "পূর্ব পাড়া, নিয়মিত ক্রেতা",
                avatarIndex = 0,
                createdAt = daysAgo(15),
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
            // জসিম মিয়া: মোট বাকি ৩,১০০ (আজকের বাকি সহ)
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

            // করিম উদ্দিন: মোট বাকি ২,৪৫০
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

            // রহিমা বেগম: মোট বাকি ১,৮২০ (আজকের আদায় সহ)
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

            // সালমা আক্তার: মোট বাকি ৯৫০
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

            // আবুল কালাম: মোট বাকি ৪২০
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
}
