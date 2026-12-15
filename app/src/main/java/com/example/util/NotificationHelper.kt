package com.example.util

import android.Manifest
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R

object NotificationHelper {
    const val CHANNEL_ID = "bakir_khata_due_reminders"
    private const val EXTRA_CUSTOMER_NAME = "extra_customer_name"
    private const val EXTRA_DUE_AMOUNT = "extra_due_amount"
    private const val EXTRA_NOTIFICATION_ID = "extra_notification_id"

    fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "বাকি আদায় ও ব্যাকআপ তাগাদা",
                NotificationManager.IMPORTANCE_DEFAULT,
            ).apply {
                description = "ক্রেতার বাকি পরিশোধের তারিখ এবং ব্যাকআপ মনে করানোর নোটিফিকেশন"
            }
            val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            nm.createNotificationChannel(channel)
        }
    }

    fun hasNotificationPermission(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS,
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    fun scheduleDueNotification(
        context: Context,
        customerId: Long,
        customerName: String,
        dueAmount: Double,
        dueDateMillis: Long,
    ) {
        ensureChannel(context)
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val intent = Intent(context, DueReminderReceiver::class.java).apply {
            putExtra(EXTRA_CUSTOMER_NAME, customerName)
            putExtra(EXTRA_DUE_AMOUNT, dueAmount)
            putExtra(EXTRA_NOTIFICATION_ID, customerId.toInt())
        }
        val pending = PendingIntent.getBroadcast(
            context,
            customerId.toInt(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val triggerAt = maxOf(System.currentTimeMillis() + 5_000L, dueDateMillis)
        alarmManager.set(AlarmManager.RTC_WAKEUP, triggerAt, pending)
    }

    fun showDueNotificationNow(
        context: Context,
        notificationId: Int,
        title: String,
        body: String,
    ) {
        if (!hasNotificationPermission(context)) return
        ensureChannel(context)

        val tapIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val tapPending = PendingIntent.getActivity(
            context,
            notificationId,
            tapIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setContentIntent(tapPending)
            .setAutoCancel(true)
            .build()

        NotificationManagerCompat.from(context).notify(notificationId, notification)
    }
}

class DueReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val name = intent.getStringExtra("extra_customer_name") ?: return
        val amount = intent.getDoubleExtra("extra_due_amount", 0.0)
        val id = intent.getIntExtra("extra_notification_id", 1001)
        val formatted = BanglaFormat.formatTaka(amount)
        NotificationHelper.showDueNotificationNow(
            context = context,
            notificationId = id,
            title = "বাকি আদায়ের তারিখ হয়েছে: $name",
            body = "$name-এর কাছে বর্তমান বাকি $formatted টাকা। আজই যোগাযোগ করতে পারেন।",
        )
    }
}
