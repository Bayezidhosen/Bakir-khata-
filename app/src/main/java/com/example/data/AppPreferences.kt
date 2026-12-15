package com.example.data

import android.content.Context
import java.security.MessageDigest

enum class AppThemeMode {
    LIGHT,
    DARK,
}

data class AppSettingsState(
    val themeMode: AppThemeMode = AppThemeMode.LIGHT,
    val pinEnabled: Boolean = false,
    val lastBackupMillis: Long = 0L,
    val backupReminderDays: Int = 7, // 0 = off, 1 = daily, 7 = weekly
    val dueNotificationsEnabled: Boolean = true,
)

class AppPreferences(context: Context) {
    private val prefs = context.getSharedPreferences("bakir_khata_settings", Context.MODE_PRIVATE)

    fun loadSettings(): AppSettingsState {
        val modeName = prefs.getString(KEY_THEME_MODE, AppThemeMode.LIGHT.name) ?: AppThemeMode.LIGHT.name
        val mode = runCatching { AppThemeMode.valueOf(modeName) }.getOrDefault(AppThemeMode.LIGHT)
        val pinHash = prefs.getString(KEY_PIN_HASH, null)
        return AppSettingsState(
            themeMode = mode,
            pinEnabled = !pinHash.isNullOrBlank(),
            lastBackupMillis = prefs.getLong(KEY_LAST_BACKUP_MILLIS, 0L),
            backupReminderDays = prefs.getInt(KEY_BACKUP_REMINDER_DAYS, 7),
            dueNotificationsEnabled = prefs.getBoolean(KEY_DUE_NOTIFICATIONS, true),
        )
    }

    fun setThemeMode(mode: AppThemeMode) {
        prefs.edit().putString(KEY_THEME_MODE, mode.name).apply()
    }

    fun setPin(pin: String) {
        prefs.edit().putString(KEY_PIN_HASH, hashPin(pin)).apply()
    }

    fun clearPin() {
        prefs.edit().remove(KEY_PIN_HASH).apply()
    }

    fun verifyPin(pin: String): Boolean {
        val saved = prefs.getString(KEY_PIN_HASH, null) ?: return true
        return saved == hashPin(pin)
    }

    fun updateLastBackupMillis(millis: Long = System.currentTimeMillis()) {
        prefs.edit().putLong(KEY_LAST_BACKUP_MILLIS, millis).apply()
    }

    fun setBackupReminderDays(days: Int) {
        prefs.edit().putInt(KEY_BACKUP_REMINDER_DAYS, days).apply()
    }

    fun setDueNotificationsEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_DUE_NOTIFICATIONS, enabled).apply()
    }

    fun isBackupReminderDue(nowMillis: Long = System.currentTimeMillis()): Boolean {
        val days = prefs.getInt(KEY_BACKUP_REMINDER_DAYS, 7)
        if (days <= 0) return false
        val last = prefs.getLong(KEY_LAST_BACKUP_MILLIS, 0L)
        if (last == 0L) return true
        val elapsedMillis = nowMillis - last
        return elapsedMillis >= days * MILLIS_PER_DAY
    }

    private fun hashPin(pin: String): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(pin.toByteArray(Charsets.UTF_8))
        return digest.joinToString("") { "%02x".format(it) }
    }

    companion object {
        private const val KEY_THEME_MODE = "theme_mode"
        private const val KEY_PIN_HASH = "pin_hash"
        private const val KEY_LAST_BACKUP_MILLIS = "last_backup_millis"
        private const val KEY_BACKUP_REMINDER_DAYS = "backup_reminder_days"
        private const val KEY_DUE_NOTIFICATIONS = "due_notifications_enabled"
        private const val MILLIS_PER_DAY = 24L * 60L * 60L * 1000L
    }
}
