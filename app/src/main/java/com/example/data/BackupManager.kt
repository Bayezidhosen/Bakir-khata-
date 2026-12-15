package com.example.data

import android.content.Context
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

data class BackupPayload(
    val customers: List<CustomerEntity>,
    val transactions: List<TransactionEntity>,
    val dailyEntries: List<DailyEntryEntity> = emptyList(),
    val products: List<ProductEntity> = emptyList(),
    val reminders: List<ReminderHistoryEntity> = emptyList(),
)

object BackupManager {
    private const val BACKUP_FORMAT_VERSION = 2

    fun encodeBackupJson(
        customers: List<CustomerEntity>,
        transactions: List<TransactionEntity>,
        dailyEntries: List<DailyEntryEntity> = emptyList(),
        products: List<ProductEntity> = emptyList(),
        reminders: List<ReminderHistoryEntity> = emptyList(),
    ): String {
        val root = JSONObject().apply {
            put("app", "bakir_khata")
            put("version", BACKUP_FORMAT_VERSION)
            put("exportedAt", System.currentTimeMillis())

            put(
                "customers",
                JSONArray().apply {
                    for (c in customers) {
                        put(
                            JSONObject().apply {
                                put("id", c.id)
                                put("name", c.name)
                                put("phone", c.phone)
                                put("note", c.note)
                                put("avatarIndex", c.avatarIndex)
                                put("createdAt", c.createdAt)
                                if (c.dueDateMillis != null) put("dueDateMillis", c.dueDateMillis)
                            },
                        )
                    }
                },
            )

            put(
                "transactions",
                JSONArray().apply {
                    for (t in transactions) {
                        put(
                            JSONObject().apply {
                                put("id", t.id)
                                put("customerId", t.customerId)
                                put("type", t.type)
                                put("amount", t.amount)
                                put("dateMillis", t.dateMillis)
                                put("note", t.note)
                                put("createdAt", t.createdAt)
                                if (t.updatedAt != null) put("updatedAt", t.updatedAt)
                            },
                        )
                    }
                },
            )

            put(
                "dailyEntries",
                JSONArray().apply {
                    for (d in dailyEntries) {
                        put(
                            JSONObject().apply {
                                put("id", d.id)
                                put("type", d.type)
                                put("title", d.title)
                                put("amount", d.amount)
                                put("dateMillis", d.dateMillis)
                                put("note", d.note)
                                put("createdAt", d.createdAt)
                            },
                        )
                    }
                },
            )

            put(
                "products",
                JSONArray().apply {
                    for (p in products) {
                        put(
                            JSONObject().apply {
                                put("id", p.id)
                                put("name", p.name)
                                put("unit", p.unit)
                                put("price", p.price)
                                put("createdAt", p.createdAt)
                            },
                        )
                    }
                },
            )

            put(
                "reminders",
                JSONArray().apply {
                    for (r in reminders) {
                        put(
                            JSONObject().apply {
                                put("id", r.id)
                                put("customerId", r.customerId)
                                put("channel", r.channel)
                                put("dueAmountAtSend", r.dueAmountAtSend)
                                put("message", r.message)
                                put("sentAt", r.sentAt)
                            },
                        )
                    }
                },
            )
        }
        return root.toString(2)
    }

    fun decodeBackupJson(jsonText: String): BackupPayload {
        val root = JSONObject(jsonText)
        if (root.optString("app") != "bakir_khata") {
            error("এটি বাকির খাতার সঠিক ব্যাকআপ ফাইল নয়")
        }

        val custArray = root.getJSONArray("customers")
        val customers = buildList {
            for (i in 0 until custArray.length()) {
                val obj = custArray.getJSONObject(i)
                add(
                    CustomerEntity(
                        id = obj.getLong("id"),
                        name = obj.getString("name"),
                        phone = obj.optString("phone", ""),
                        note = obj.optString("note", ""),
                        avatarIndex = obj.optInt("avatarIndex", i % 5),
                        createdAt = obj.optLong("createdAt", System.currentTimeMillis()),
                        dueDateMillis = if (obj.has("dueDateMillis") && !obj.isNull("dueDateMillis")) {
                            obj.getLong("dueDateMillis")
                        } else {
                            null
                        },
                    ),
                )
            }
        }

        val validCustomerIds = customers.map { it.id }.toSet()
        val txArray = root.getJSONArray("transactions")
        val transactions = buildList {
            for (i in 0 until txArray.length()) {
                val obj = txArray.getJSONObject(i)
                val cid = obj.getLong("customerId")
                if (cid in validCustomerIds) {
                    val type = obj.getString("type")
                    if (type == TransactionType.CREDIT || type == TransactionType.PAYMENT) {
                        add(
                            TransactionEntity(
                                id = obj.getLong("id"),
                                customerId = cid,
                                type = type,
                                amount = obj.getDouble("amount"),
                                dateMillis = obj.getLong("dateMillis"),
                                note = obj.optString("note", ""),
                                createdAt = obj.optLong("createdAt", System.currentTimeMillis()),
                                updatedAt = if (obj.has("updatedAt") && !obj.isNull("updatedAt")) {
                                    obj.getLong("updatedAt")
                                } else {
                                    null
                                },
                            ),
                        )
                    }
                }
            }
        }

        val dailyEntries = buildList {
            val arr = root.optJSONArray("dailyEntries") ?: JSONArray()
            for (i in 0 until arr.length()) {
                val obj = arr.getJSONObject(i)
                val type = obj.getString("type")
                if (type == DailyEntryType.SALE || type == DailyEntryType.EXPENSE) {
                    add(
                        DailyEntryEntity(
                            id = obj.getLong("id"),
                            type = type,
                            title = obj.getString("title"),
                            amount = obj.getDouble("amount"),
                            dateMillis = obj.getLong("dateMillis"),
                            note = obj.optString("note", ""),
                            createdAt = obj.optLong("createdAt", System.currentTimeMillis()),
                        ),
                    )
                }
            }
        }

        val products = buildList {
            val arr = root.optJSONArray("products") ?: JSONArray()
            for (i in 0 until arr.length()) {
                val obj = arr.getJSONObject(i)
                add(
                    ProductEntity(
                        id = obj.getLong("id"),
                        name = obj.getString("name"),
                        unit = obj.optString("unit", "কেজি"),
                        price = obj.getDouble("price"),
                        createdAt = obj.optLong("createdAt", System.currentTimeMillis()),
                    ),
                )
            }
        }

        val reminders = buildList {
            val arr = root.optJSONArray("reminders") ?: JSONArray()
            for (i in 0 until arr.length()) {
                val obj = arr.getJSONObject(i)
                val cid = obj.getLong("customerId")
                if (cid in validCustomerIds) {
                    add(
                        ReminderHistoryEntity(
                            id = obj.getLong("id"),
                            customerId = cid,
                            channel = obj.optString("channel", ReminderChannel.WHATSAPP),
                            dueAmountAtSend = obj.optDouble("dueAmountAtSend", 0.0),
                            message = obj.optString("message", ""),
                            sentAt = obj.optLong("sentAt", System.currentTimeMillis()),
                        ),
                    )
                }
            }
        }

        return BackupPayload(
            customers = customers,
            transactions = transactions,
            dailyEntries = dailyEntries,
            products = products,
            reminders = reminders,
        )
    }

    suspend fun exportToUri(
        context: Context,
        uri: Uri,
        customers: List<CustomerEntity>,
        transactions: List<TransactionEntity>,
        dailyEntries: List<DailyEntryEntity>,
        products: List<ProductEntity>,
        reminders: List<ReminderHistoryEntity>,
    ): Result<Int> = withContext(Dispatchers.IO) {
        runCatching {
            val json = encodeBackupJson(customers, transactions, dailyEntries, products, reminders)
            context.contentResolver.openOutputStream(uri)?.use { stream ->
                stream.write(json.toByteArray(Charsets.UTF_8))
                stream.flush()
            } ?: error("ফাইল খোলা যায়নি")

            customers.size
        }
    }

    suspend fun importFromUri(context: Context, uri: Uri): Result<BackupPayload> =
        withContext(Dispatchers.IO) {
            runCatching {
                val jsonText = context.contentResolver.openInputStream(uri)?.use { stream ->
                    stream.bufferedReader(Charsets.UTF_8).readText()
                } ?: error("ফাইল পড়া যায়নি")
                decodeBackupJson(jsonText)
            }
        }
}
