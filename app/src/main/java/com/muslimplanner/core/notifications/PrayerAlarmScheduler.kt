package com.muslimplanner.core.notifications

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import com.muslimplanner.MainActivity
import com.muslimplanner.core.prayer.CalculatedPrayerTime
import com.muslimplanner.domain.model.PrayerType
import com.muslimplanner.feature.today.titleRu
import java.time.Instant

object PrayerAlarmScheduler {
    const val CHANNEL_ID = "prayer_reminders"
    private const val EXTRA_PRAYER = "prayer_name"
    private const val EXTRA_CITY = "city_name"
    private const val MAX_ALARMS = 10

    fun ensureChannel(context: Context) {
        val nm = context.getSystemService(NotificationManager::class.java) ?: return
        if (nm.getNotificationChannel(CHANNEL_ID) != null) return
        nm.createNotificationChannel(
            NotificationChannel(
                CHANNEL_ID,
                "Время намаза",
                NotificationManager.IMPORTANCE_HIGH,
            ).apply {
                description = "Локальные напоминания о наступлении времени намаза"
            },
        )
    }

    fun scheduleUpcoming(context: Context, cityName: String, times: List<CalculatedPrayerTime>) {
        ensureChannel(context)
        cancelAll(context)
        val am = context.getSystemService(AlarmManager::class.java) ?: return
        val now = Instant.now()
        val canExact = PrayerNotificationCapabilityChecker.inspect(context).canRequestExactAlarms
        times.filter { it.scheduledAt.isAfter(now) }
            .take(MAX_ALARMS)
            .forEachIndexed { index, item ->
                val pi = pendingIntent(context, index, item.prayerType.titleRu, cityName)
                val triggerAt = item.scheduledAt.toEpochMilli()
                if (canExact) {
                    am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pi)
                } else {
                    am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pi)
                }
            }
    }

    fun cancelAll(context: Context) {
        val am = context.getSystemService(AlarmManager::class.java) ?: return
        repeat(MAX_ALARMS) { index ->
            am.cancel(pendingIntent(context, index, "", ""))
        }
    }

    private fun pendingIntent(context: Context, index: Int, prayerName: String, cityName: String): PendingIntent {
        val intent = Intent(context, PrayerAlarmReceiver::class.java)
            .putExtra(EXTRA_PRAYER, prayerName)
            .putExtra(EXTRA_CITY, cityName)
        return PendingIntent.getBroadcast(
            context,
            2000 + index,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }
}

class PrayerAlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (!PrayerNotificationCapabilityChecker.inspect(context).canPostNotifications) return
        PrayerAlarmScheduler.ensureChannel(context)
        val prayer = intent.getStringExtra("prayer_name").orEmpty().ifBlank { "Намаз" }
        val city = intent.getStringExtra("city_name").orEmpty()
        val openIntent = PendingIntent.getActivity(
            context,
            0,
            Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        val notification = NotificationCompat.Builder(context, PrayerAlarmScheduler.CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
            .setContentTitle("Время намаза: $prayer")
            .setContentText(if (city.isNotBlank()) "Наступило время молитвы ($city)" else "Наступило время молитвы")
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(openIntent)
            .build()
        context.getSystemService(NotificationManager::class.java)?.notify(prayer.hashCode(), notification)
    }
}
