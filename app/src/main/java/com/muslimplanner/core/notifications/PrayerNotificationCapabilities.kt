package com.muslimplanner.core.notifications

import android.Manifest
import android.app.AlarmManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat

/**
 * Notification permission and exact-alarm access are independent Android
 * controls. A granted notification permission never implies exact-alarm access.
 */
enum class PrayerNotificationPermissionStatus {
    GRANTED,
    RUNTIME_PERMISSION_REQUIRED,
    DISABLED_IN_SYSTEM_SETTINGS,
}

/**
 * `ALLOWED` means the app may request an exact alarm. Android can still defer
 * or constrain delivery in exceptional power-management circumstances, so it
 * is intentionally not named a delivery guarantee.
 */
enum class PrayerExactAlarmPermissionStatus {
    ALLOWED,
    SPECIAL_ACCESS_REQUIRED,
    ALARM_SERVICE_UNAVAILABLE,
}

data class PrayerNotificationCapabilities(
    val notificationPermission: PrayerNotificationPermissionStatus,
    val exactAlarmPermission: PrayerExactAlarmPermissionStatus,
) {
    val canPostNotifications: Boolean
        get() = notificationPermission == PrayerNotificationPermissionStatus.GRANTED

    val canRequestExactAlarms: Boolean
        get() = exactAlarmPermission == PrayerExactAlarmPermissionStatus.ALLOWED
}

object PrayerNotificationCapabilityChecker {
    fun inspect(context: Context): PrayerNotificationCapabilities = PrayerNotificationCapabilities(
        notificationPermission = notificationPermission(context),
        exactAlarmPermission = exactAlarmPermission(context),
    )

    /**
     * On Android 12+ this opens the system screen for special exact-alarm
     * access. Calling code should only surface it after the user chooses to
     * improve reminder timeliness; it does not grant access by itself.
     */
    fun exactAlarmSettingsIntent(context: Context): Intent? {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return null
        return Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM).apply {
            data = Uri.parse("package:${context.packageName}")
        }
    }

    private fun notificationPermission(context: Context): PrayerNotificationPermissionStatus {
        if (
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS,
            ) != PackageManager.PERMISSION_GRANTED
        ) {
            return PrayerNotificationPermissionStatus.RUNTIME_PERMISSION_REQUIRED
        }

        return if (NotificationManagerCompat.from(context).areNotificationsEnabled()) {
            PrayerNotificationPermissionStatus.GRANTED
        } else {
            PrayerNotificationPermissionStatus.DISABLED_IN_SYSTEM_SETTINGS
        }
    }

    private fun exactAlarmPermission(context: Context): PrayerExactAlarmPermissionStatus {
        val alarmManager = context.getSystemService(AlarmManager::class.java)
            ?: return PrayerExactAlarmPermissionStatus.ALARM_SERVICE_UNAVAILABLE
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) {
            return PrayerExactAlarmPermissionStatus.ALLOWED
        }
        return if (alarmManager.canScheduleExactAlarms()) {
            PrayerExactAlarmPermissionStatus.ALLOWED
        } else {
            PrayerExactAlarmPermissionStatus.SPECIAL_ACCESS_REQUIRED
        }
    }
}
