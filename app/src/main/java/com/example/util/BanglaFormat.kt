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

    private val bongabdoMonths = arrayOf(
        "বৈশাখ",
        "জ্যৈষ্ঠ",
        "আষাঢ়",
        "শ্রাবণ",
        "ভাদ্র",
        "আশ্বিন",
        "কার্তিক",
        "অগ্রহায়ণ",
        "পৌষ",
        "মাঘ",
        "ফাল্গুন",
        "চৈত্র",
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

    fun formatMonthYearBangla(year: Int, monthIndex: Int): String {
        val safeMonth = monthIndex.coerceIn(0, 11)
        return "${banglaMonths[safeMonth]} ${toBanglaDigits(year.toString())}"
    }

    fun formatTimeBangla(millis: Long): String {
        val cal = Calendar.getInstance().apply { timeInMillis = millis }
        val hour24 = cal.get(Calendar.HOUR_OF_DAY)
        val minute = cal.get(Calendar.MINUTE)
        val period = when {
            hour24 < 6 -> "রাত"
            hour24 < 12 -> "সকাল"
            hour24 < 16 -> "দুপুর"
            hour24 < 18 -> "বিকাল"
            else -> "রাত"
        }
        val hour12 = when {
            hour24 == 0 -> 12
            hour24 > 12 -> hour24 - 12
            else -> hour24
        }
        val hStr = toBanglaDigits(hour12.toString())
        val mStr = toBanglaDigits(minute.toString().padStart(2, '0'))
        return "$period $hStr:$mStr"
    }

    fun formatDateTimeBangla(millis: Long): String {
        return "${formatDateBangla(millis)}, ${formatTimeBangla(millis)}"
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

    /**
     * Converts Gregorian date to revised Bangladesh Bangla Academy Bongabdo date.
     */
    fun formatBongabdoDate(millis: Long): String {
        val cal = Calendar.getInstance().apply { timeInMillis = millis }
        val gYear = cal.get(Calendar.YEAR)
        val gMonth = cal.get(Calendar.MONTH) + 1 // 1..12
        val gDay = cal.get(Calendar.DAY_OF_MONTH)

        val isAfterPohelaBoishakh = (gMonth > 4) || (gMonth == 4 && gDay >= 14)
        val banglaYear = if (isAfterPohelaBoishakh) gYear - 593 else gYear - 594

        // Revised Bangla Academy start of Boishakh: April 14
        val startGregorian = Calendar.getInstance().apply {
            set(Calendar.YEAR, if (isAfterPohelaBoishakh) gYear else gYear - 1)
            set(Calendar.MONTH, Calendar.APRIL)
            set(Calendar.DAY_OF_MONTH, 14)
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val targetGregorian = Calendar.getInstance().apply {
            timeInMillis = millis
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }

        val dayOffset = ((targetGregorian.timeInMillis - startGregorian.timeInMillis) / (24L * 60L * 60L * 1000L)).toInt()
        val isLeapNextGregorian = ((if (isAfterPohelaBoishakh) gYear + 1 else gYear).let { yr ->
            (yr % 4 == 0 && yr % 100 != 0) || (yr % 400 == 0)
        })
        // Bangla Academy 2019 revision: first 6 months = 31 days, next 5 months = 30 days, Falgun = 29 (30 in leap year), Chaitra = 30
        val monthLengths = intArrayOf(
            31, 31, 31, 31, 31, 31,
            30, 30, 30, 30,
            if (isLeapNextGregorian) 30 else 29,
            30,
        )

        var remaining = dayOffset.coerceAtLeast(0)
        var bMonth = 0
        while (bMonth < 11 && remaining >= monthLengths[bMonth]) {
            remaining -= monthLengths[bMonth]
            bMonth++
        }
        val bDay = remaining + 1
        return "${toBanglaDigits(bDay.toString())} ${bongabdoMonths[bMonth]} ${toBanglaDigits(banglaYear.toString())} বঙ্গাব্দ"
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

    fun monthBounds(year: Int, monthIndex: Int): Pair<Long, Long> {
        val start = Calendar.getInstance().apply {
            set(Calendar.YEAR, year)
            set(Calendar.MONTH, monthIndex.coerceIn(0, 11))
            set(Calendar.DAY_OF_MONTH, 1)
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
        val end = Calendar.getInstance().apply {
            timeInMillis = start
            set(Calendar.DAY_OF_MONTH, getActualMaximum(Calendar.DAY_OF_MONTH))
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
