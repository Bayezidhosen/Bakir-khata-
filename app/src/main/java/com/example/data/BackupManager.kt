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
)

object BackupManager {
    private const val BACKUP_FORMAT_VERSION = 1

    fun encodeBackupJson(
        customers: List<CustomerEntity>,
        transactions: List<TransactionEntity>,
    ): String {
        val root = JSONObject().apply {
            put("app", "bakir_khata")
            put("version", BACKUP_FORMAT_VERSION)
            put("exportedAt", System.currentTimeMillis())

            val custArray = JSONArray()
            for (c in customers) {
                custArray.put(
                    JSONObject().apply {
                        put("id", c.id)
                        put("name", c.name)
                        put("phone", c.phone)
                        put("note", c.note)
                        put("avatarIndex", c.avatarIndex)
                        put("createdAt", c.createdAt)
                    },
                )
            }
            put("customers", custArray)

            val txArray = JSONArray()
            for (t in transactions) {
                txArray.put(
                    JSONObject().apply {
                        put("id", t.id)
                        put("customerId", t.customerId)
                        put("type", t.type)
                        put("amount", t.amount)
                        put("dateMillis", t.dateMillis)
                        put("note", t.note)
                        put("createdAt", t.createdAt)
                    },
                )
            }
            put("transactions", txArray)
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
                            ),
                        )
                    }
                }
            }
        }

        return BackupPayload(customers = customers, transactions = transactions)
    }

    suspend fun exportToUri(
        context: Context,
        uri: Uri,
        customers: List<CustomerEntity>,
        transactions: List<TransactionEntity>,
    ): Result<Int> = withContext(Dispatchers.IO) {
        runCatching {
            val json = encodeBackupJson(customers, transactions)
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
