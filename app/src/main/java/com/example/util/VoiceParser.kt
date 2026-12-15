package com.example.util

import com.example.data.CustomerSummary
import com.example.data.DailyEntryType
import com.example.data.TransactionType

enum class VoiceEntryTarget {
    CREDIT,
    PAYMENT,
    SALE,
    EXPENSE,
}

data class ParsedVoiceEntry(
    val target: VoiceEntryTarget,
    val amount: Double?,
    val matchedCustomer: CustomerSummary?,
    val note: String,
    val rawText: String,
)

object VoiceParser {
    private val wordNumbers = mapOf(
        "একশ" to 100.0,
        "একশো" to 100.0,
        "দুইশ" to 200.0,
        "দুইশো" to 200.0,
        "দুশো" to 200.0,
        "তিনশ" to 300.0,
        "তিনশো" to 300.0,
        "চারশ" to 400.0,
        "চারশো" to 400.0,
        "পাঁচশ" to 500.0,
        "পাঁচশো" to 500.0,
        "ছয়শ" to 600.0,
        "ছয়শো" to 600.0,
        "সাতশ" to 700.0,
        "সাতশো" to 700.0,
        "আটশ" to 800.0,
        "আটশো" to 800.0,
        "নয়শ" to 900.0,
        "নয়শো" to 900.0,
        "এক হাজার" to 1000.0,
        "হাজার" to 1000.0,
        "দুই হাজার" to 2000.0,
        "পাঁচ হাজার" to 5000.0,
        "পঞ্চাশ" to 50.0,
        "বিশ" to 20.0,
        "দশ" to 10.0,
    )

    fun parseBanglaSpeech(
        spokenText: String,
        customers: List<CustomerSummary>,
    ): ParsedVoiceEntry {
        val text = spokenText.trim()
        val normalizedDigits = BanglaFormat.toEnglishDigits(text)

        // 1. Detect transaction target type
        val target = when {
            text.contains("পেলাম") || text.contains("জমা") || text.contains("দিয়েছে") || text.contains("শোধ") || text.contains("আদায়") ->
                VoiceEntryTarget.PAYMENT
            text.contains("খরচ") || text.contains("ভাড়া") || text.contains("বিল") ->
                VoiceEntryTarget.EXPENSE
            text.contains("বিক্রি") || text.contains("বেচা") || text.contains("নগদ বিক্রি") ->
                VoiceEntryTarget.SALE
            else -> VoiceEntryTarget.CREDIT
        }

        // 2. Detect amount (numeric first, then common Bangla words)
        val numRegex = Regex("""(\d+(?:[.,]\d+)?)""")
        val numericMatch = numRegex.find(normalizedDigits.replace(",", ""))
        var amount = numericMatch?.value?.toDoubleOrNull()
        if (amount == null) {
            for ((word, value) in wordNumbers) {
                if (text.contains(word)) {
                    amount = value
                    break
                }
            }
        }

        // 3. Match customer name (check full name or first word of customer name)
        val matchedCustomer = customers.firstOrNull { summary ->
            val name = summary.customer.name.trim()
            val firstWord = name.split(" ").firstOrNull().orEmpty()
            text.contains(name, ignoreCase = true) ||
                (firstWord.length >= 2 && text.contains(firstWord, ignoreCase = true))
        }

        // 4. Clean note
        var note = text
        matchedCustomer?.let { summary ->
            val name = summary.customer.name
            note = note.replace("${name}কে", "")
                .replace("${name}ের", "")
                .replace(name, "")
        }
        if (numericMatch != null) {
            note = BanglaFormat.toEnglishDigits(note).replace(numericMatch.value, "")
        }
        val stopWords = listOf(
            "টাকা", "বাকি দিলাম", "বাকি", "দিলাম", "পেলাম", "জমা", "আদায়",
            "খরচ", "বিক্রি", "নগদ", "হলো", "করেছে", "বাবদ",
        )
        for (sw in stopWords) {
            note = note.replace(sw, " ")
        }
        note = note.replace(Regex("""\s+"""), " ").trim()

        return ParsedVoiceEntry(
            target = target,
            amount = amount,
            matchedCustomer = matchedCustomer,
            note = note,
            rawText = spokenText,
        )
    }

    fun targetLabel(target: VoiceEntryTarget): String = when (target) {
        VoiceEntryTarget.CREDIT -> "বাকি দিলাম"
        VoiceEntryTarget.PAYMENT -> "টাকা পেলাম"
        VoiceEntryTarget.SALE -> "নগদ বিক্রি"
        VoiceEntryTarget.EXPENSE -> "দোকান খরচ"
    }

    fun toTransactionType(target: VoiceEntryTarget): String = when (target) {
        VoiceEntryTarget.CREDIT -> TransactionType.CREDIT
        VoiceEntryTarget.PAYMENT -> TransactionType.PAYMENT
        VoiceEntryTarget.SALE -> DailyEntryType.SALE
        VoiceEntryTarget.EXPENSE -> DailyEntryType.EXPENSE
    }
}
