package com.example

import com.example.util.BanglaFormat
import com.example.util.WhatsAppHelper
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleUnitTest {
    @Test
    fun formatTaka_usesBangladeshiGroupingAndDigits() {
        assertEquals("৳ ০", BanglaFormat.formatTaka(0.0))
        assertEquals("৳ ৪২০", BanglaFormat.formatTaka(420.0))
        assertEquals("৳ ২,৪৫০", BanglaFormat.formatTaka(2450.0))
        assertEquals("৳ ১,২৫,০০০", BanglaFormat.formatTaka(125000.0))
    }

    @Test
    fun parseAmount_acceptsBothEnglishAndBanglaDigits() {
        assertEquals(500.0, BanglaFormat.parseAmount("500")!!, 0.01)
        assertEquals(1250.5, BanglaFormat.parseAmount("১২৫০.৫")!!, 0.01)
        assertNull(BanglaFormat.parseAmount("0"))
        assertNull(BanglaFormat.parseAmount("abc"))
    }

    @Test
    fun normalizePhone_formatsBangladeshNumberForWhatsApp() {
        assertEquals("8801711234567", BanglaFormat.normalizeBdPhoneForWhatsApp("01711-234567"))
        assertEquals("8801819876543", BanglaFormat.normalizeBdPhoneForWhatsApp("০১৮১৯-৮৭৬৫৪৩"))
    }

    @Test
    fun reminderMessage_includesNameAndBanglaDueAmount() {
        val msg = WhatsAppHelper.buildReminderMessage("করিম উদ্দিন", 2450.0)
        assertTrue(msg.contains("করিম উদ্দিন"))
        assertTrue(msg.contains("৳ ২,৪৫০"))
    }
}
