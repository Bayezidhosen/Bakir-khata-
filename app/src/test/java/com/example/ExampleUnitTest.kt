package com.example

import com.example.data.CustomerEntity
import com.example.data.CustomerSummary
import com.example.util.BanglaFormat
import com.example.util.VoiceEntryTarget
import com.example.util.VoiceParser
import com.example.util.WhatsAppHelper
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar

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

    @Test
    fun bongabdoDate_formatsValidBanglaCalendarDate() {
        val cal = Calendar.getInstance().apply {
            set(2026, Calendar.APRIL, 14, 10, 0, 0)
        }
        val bongabdo = BanglaFormat.formatBongabdoDate(cal.timeInMillis)
        assertTrue(bongabdo.contains("১ বৈশাখ"))
        assertTrue(bongabdo.contains("১৪৩৩ বঙ্গাব্দ"))
    }

    @Test
    fun voiceParser_parsesBanglaCreditAndPaymentStatements() {
        val sampleCustomers = listOf(
            CustomerSummary(
                customer = CustomerEntity(id = 1, name = "করিম উদ্দিন", phone = "01711-234567"),
                totalCredit = 1000.0,
                totalPayment = 0.0,
                totalDue = 1000.0,
                transactionCount = 1,
                lastActivityMillis = 0L,
                lastPaymentMillis = null,
            ),
            CustomerSummary(
                customer = CustomerEntity(id = 2, name = "রহিমা বেগম", phone = "01819-876543"),
                totalCredit = 500.0,
                totalPayment = 0.0,
                totalDue = 500.0,
                transactionCount = 1,
                lastActivityMillis = 0L,
                lastPaymentMillis = null,
            ),
        )

        val creditEntry = VoiceParser.parseBanglaSpeech("করিমকে ৫০০ টাকা বাকি দিলাম চাল", sampleCustomers)
        assertEquals(VoiceEntryTarget.CREDIT, creditEntry.target)
        assertEquals(500.0, creditEntry.amount!!, 0.01)
        assertNotNull(creditEntry.matchedCustomer)
        assertEquals("করিম উদ্দিন", creditEntry.matchedCustomer!!.customer.name)

        val paymentEntry = VoiceParser.parseBanglaSpeech("রহিমা পাঁচশো টাকা পেলাম", sampleCustomers)
        assertEquals(VoiceEntryTarget.PAYMENT, paymentEntry.target)
        assertEquals(500.0, paymentEntry.amount!!, 0.01)
        assertEquals("রহিমা বেগম", paymentEntry.matchedCustomer!!.customer.name)

        val expenseEntry = VoiceParser.parseBanglaSpeech("৩০০ টাকা খরচ দোকান ভাড়া", sampleCustomers)
        assertEquals(VoiceEntryTarget.EXPENSE, expenseEntry.target)
        assertEquals(300.0, expenseEntry.amount!!, 0.01)
    }
}
