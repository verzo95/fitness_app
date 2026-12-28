package com.barbell.app

import android.app.AlarmManager
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

private const val CHANNEL_ID = "rest"
private const val NOTIFICATION_ID = 1

/** Lets Android wake the phone when the rest is over, also if the app is closed or the phone locked. */
class RestAlarm(private val context: Context) {
    private val alarms = context.getSystemService(AlarmManager::class.java)
    private val notifications = context.getSystemService(NotificationManager::class.java)

    /** Replaces the current alarm. Null only cancels it. */
    fun set(endsAt: Long?) {
        notifications.cancel(NOTIFICATION_ID)
        val intent = PendingIntent.getBroadcast(
            context,
            0,
            Intent(context, RestOverReceiver::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        if (endsAt == null) {
            alarms.cancel(intent)
        } else {
            alarms.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, endsAt, intent)
        }
    }
}

class RestOverReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val notifications = context.getSystemService(NotificationManager::class.java)
        notifications.createNotificationChannel(
            NotificationChannel(CHANNEL_ID, "Rest timer", NotificationManager.IMPORTANCE_HIGH).apply {
                enableVibration(true)
            },
        )
        val openApp = PendingIntent.getActivity(
            context,
            0,
            context.packageManager.getLaunchIntentForPackage(context.packageName),
            PendingIntent.FLAG_IMMUTABLE,
        )
        notifications.notify(
            NOTIFICATION_ID,
            Notification.Builder(context, CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_barbell)
                .setContentTitle("Rest is over")
                .setContentText("Time for your next set.")
                .setCategory(Notification.CATEGORY_ALARM)
                .setContentIntent(openApp)
                .setAutoCancel(true)
                .build(),
        )
    }
}
