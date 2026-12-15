package com.example.util

import android.content.Context
import android.content.Intent
import android.net.Uri

object WhatsAppHelper {

    fun buildReminderMessage(customerName: String, dueAmount: Double): String {
        val formattedDue = BanglaFormat.formatTaka(dueAmount)
        return "আসসালামু আলাইকুম $customerName, আশা করি ভালো আছেন। " +
            "আমাদের দোকানে আপনার বর্তমান বাকি $formattedDue টাকা। " +
            "সময় সুযোগমতো পরিশোধ করলে কৃতজ্ঞ থাকব। ধন্যবাদ।"
    }

    fun openWhatsAppReminder(
        context: Context,
        phoneNumber: String,
        customerName: String,
        dueAmount: Double,
    ): Boolean {
        val message = buildReminderMessage(customerName, dueAmount)
        val normalizedPhone = BanglaFormat.normalizeBdPhoneForWhatsApp(phoneNumber)
        val encodedMsg = Uri.encode(message)

        val waUrl = if (normalizedPhone.isNotBlank()) {
            "https://wa.me/$normalizedPhone?text=$encodedMsg"
        } else {
            "https://wa.me/?text=$encodedMsg"
        }

        val waIntent = Intent(Intent.ACTION_VIEW, Uri.parse(waUrl)).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }

        // Try WhatsApp or WhatsApp Business directly first if installed, otherwise generic view/share
        val packageManager = context.packageManager
        val directPackages = listOf("com.whatsapp", "com.whatsapp.w4b")
        for (pkg in directPackages) {
            val targeted = Intent(waIntent).setPackage(pkg)
            if (targeted.resolveActivity(packageManager) != null) {
                context.startActivity(targeted)
                return true
            }
        }

        if (waIntent.resolveActivity(packageManager) != null) {
            context.startActivity(waIntent)
            return true
        }

        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, message)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return runCatching {
            val chooser = Intent.createChooser(shareIntent, "বার্তা পাঠান").apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(chooser)
            true
        }.getOrDefault(false)
    }
}
