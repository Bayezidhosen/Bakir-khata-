package com.example.util

import java.util.Calendar
import kotlin.math.abs
import kotlin.math.roundToLong

object BanglaFormat {
    private val banglaDigits = charArrayOf('০', '১', '২', '৩', '৪', '৫', '৬', '৭', '৮', '৯')

    private val banglaMonths = arrayOf(
        "জানুয়ারি",
        "ফেব্রুয়ারি",
        "মার্চ",
        "এপ্রিল",
        "মে",
        "জুন",
        "জুলাই",
        "আগস্ট",
        "সেপ্টেম্বর",
        "অক্টোবর",
        "নভেম্বর",
        "ডিসেম্বর",
    )

    fun toBanglaDigits(input: String): String {
        val sb = StringBuilder(input.length)
        for (ch in input) {
            if (ch in '0'..'9') {
                sb.append(banglaDigits[ch - '0'])
            } else {
                sb.append(ch)
            }
        }
        return sb.toString()
    }

    fun toEnglishDigits(input: String): String {
        val sb = StringBuilder(input.length)
        for (ch in input) {
            when (ch) {
                in '০'..'৯' -> sb.append(('0' + (ch - '০')))
                else -> sb.append(ch)
            }
        }
        return sb.toString()
    }

    fun parseAmount(input: String): Double? {
        val normalized = toEnglishDigits(input.trim())
            .replace(",", "")
            .replace("৳", "")
            .trim()
        return normalized.toDoubleOrNull()?.takeIf { it > 0.0 && it.isFinite() }
    }

    fun formatTaka(amount: Double, includeSymbol: Boolean = true): String {
        val rounded = (amount * 100.0).roundToLong() / 100.0
        val whole = abs(rounded).toLong()
        val fraction = ((abs(rounded) - whole) * 100.0).roundToLong()

        val grouped = formatBangladeshiNumber(whole)
        val numberText = if (fraction > 0L) {
            val fracStr = fraction.toString().padStart(2, '0').trimEnd('0')
            "$grouped.$fracStr"
        } else {
            grouped
        }
        val banglaNumber = toBanglaDigits(numberText)
        val sign = if (rounded < 0) "-" else ""
        return if (includeSymbol) "${sign}৳ $banglaNumber" else "${sign}$banglaNumber"
    }

    /**
     * Formats integer using Bangladeshi / South Asian comma grouping: 1,25,000
     */
    private fun formatBangladeshiNumber(number: Long): String {
        val raw = number.toString()
        if (raw.length <= 3) return raw
        val lastThree = raw.takeLast(3)
        val remaining = raw.dropLast(3)
        val sb = StringBuilder()
        var i = remaining.length
        while (i > 0) {
            val start = maxOf(0, i - 2)
            if (sb.isNotEmpty()) sb.insert(0, ',')
            sb.insert(0, remaining.substring(start, i))
            i = start
        }
        return "$sb,$lastThree"
    }

    fun formatDateBangla(millis: Long): String {
        val cal = Calendar.getInstance().apply { timeInMillis = millis }
        val day = toBanglaDigits(cal.get(Calendar.DAY_OF_MONTH).toString())
        val month = banglaMonths[cal.get(Calendar.MONTH)]
        val year = toBanglaDigits(cal.get(Calendar.YEAR).toString())
        return "$day $month $year"
    }

    fun formatDateLabelBangla(millis: Long, nowMillis: Long = System.currentTimeMillis()): String {
        val (todayStart, todayEnd) = dayBounds(nowMillis)
        if (millis in todayStart..todayEnd) {
            return "আজ (${formatDateBangla(millis)})"
        }
        val yesterdayCal = Calendar.getInstance().apply {
            timeInMillis = todayStart
            add(Calendar.DAY_OF_YEAR, -1)
        }
        val (yStart, yEnd) = dayBounds(yesterdayCal.timeInMillis)
        if (millis in yStart..yEnd) {
            return "গতকাল (${formatDateBangla(millis)})"
        }
        return formatDateBangla(millis)
    }

    fun dayBounds(anchorMillis: Long = System.currentTimeMillis()): Pair<Long, Long> {
        val start = Calendar.getInstance().apply {
            timeInMillis = anchorMillis
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
        val end = Calendar.getInstance().apply {
            timeInMillis = anchorMillis
            set(Calendar.HOUR_OF_DAY, 23)
            set(Calendar.MINUTE, 59)
            set(Calendar.SECOND, 59)
            set(Calendar.MILLISECOND, 999)
        }.timeInMillis
        return start to end
    }

    fun normalizeBdPhoneForWhatsApp(rawPhone: String): String {
        val english = toEnglishDigits(rawPhone).filter { it.isDigit() }
        return when {
            english.startsWith("880") && english.length >= 13 -> english
            english.startsWith("01") && english.length == 11 -> "88$english"
            english.startsWith("1") && english.length == 10 -> "880$english"
            else -> english
        }
    }
}
