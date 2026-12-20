package com.local.abs30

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
import com.local.abs30.data.ReminderSettings
import com.local.abs30.data.Stats
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.ZonedDateTime

/**
 * Training reminder. One alarm is planned at a time: when it rings, the notification is shown (unless a session
 * is already done today) and the next one is planned. The alarm is planned again after a reboot, an app update,
 * and a change of time or time zone.
 */
class ReminderReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val app = context.applicationContext as AbsApp
        val pending = goAsync()
        app.appScope.launch {
            try {
                if (intent.action == ACTION_REMIND) {
                    val trainedToday = app.repo.logs().first().any { Stats.isValid(it) && it.epochDay == LocalDate.now().toEpochDay() }
                    if (!trainedToday) show(context)
                }
                schedule(context, app.repo.reminder())
            } finally {
                pending.finish()
            }
        }
    }

    companion object {
        const val ACTION_REMIND = "com.local.abs30.REMIND"
        private const val CHANNEL = "rappel"
        private const val NOTIFICATION_ID = 30

        fun canNotify(context: Context): Boolean =
            (Build.VERSION.SDK_INT < 33 || ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED) &&
                NotificationManagerCompat.from(context).areNotificationsEnabled()

        /** Plans the next reminder, or cancels it when the reminder is off. */
        fun schedule(context: Context, settings: ReminderSettings) {
            val alarms = context.getSystemService(AlarmManager::class.java) ?: return
            val intent = PendingIntent.getBroadcast(
                context, 0, Intent(context, ReminderReceiver::class.java).setAction(ACTION_REMIND),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
            alarms.cancel(intent)
            val next = settings.next(ZonedDateTime.now()) ?: return
            val at = next.toInstant().toEpochMilli()
            // Exact if the phone allows it, otherwise Android may deliver it a few minutes late.
            if (Build.VERSION.SDK_INT < 31 || alarms.canScheduleExactAlarms()) alarms.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, intent)
            else alarms.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, intent)
        }

        private fun show(context: Context) {
            if (!canNotify(context)) return
            val manager = context.getSystemService(NotificationManager::class.java)
            manager.createNotificationChannel(NotificationChannel(CHANNEL, "Rappel d'entraînement", NotificationManager.IMPORTANCE_DEFAULT))
            val open = PendingIntent.getActivity(
                context, 0, Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
            val notification = NotificationCompat.Builder(context, CHANNEL)
                .setSmallIcon(R.drawable.ic_notification)
                .setContentTitle("C'est l'heure de ta séance 💪")
                .setContentText("Quelques minutes d'abdos pour garder ta flamme allumée.")
                .setSubText(context.getString(R.string.launcher_name))
                .setContentIntent(open)
                .setAutoCancel(true)
                .build()
            try {
                NotificationManagerCompat.from(context).notify(NOTIFICATION_ID, notification)
            } catch (_: SecurityException) {
                // Permission withdrawn between the check and the call: nothing to show.
            }
        }
    }
}
