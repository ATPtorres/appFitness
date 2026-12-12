package com.tapelog.app.data

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import java.util.Calendar

object ReminderScheduler {

    fun scheduleAll(context: Context) {
        val app = context.applicationContext
        val store = ProfileStore(app)
        val profile = runBlocking { store.profile.first() }
        schedule(app, ReminderReceiver.TYPE_TRAINING, profile.trainingReminderEnabled, profile.trainingReminderHour, profile.trainingReminderMinute)
        schedule(app, ReminderReceiver.TYPE_WEIGHIN, profile.weighInReminderEnabled, profile.weighInReminderHour, profile.weighInReminderMinute)
    }

    fun scheduleNextFromReceiver(context: Context, type: String) {
        val app = context.applicationContext
        val store = ProfileStore(app)
        val profile = runBlocking { store.profile.first() }
        when (type) {
            ReminderReceiver.TYPE_TRAINING -> schedule(app, type, profile.trainingReminderEnabled, profile.trainingReminderHour, profile.trainingReminderMinute)
            ReminderReceiver.TYPE_WEIGHIN -> schedule(app, type, profile.weighInReminderEnabled, profile.weighInReminderHour, profile.weighInReminderMinute)
        }
    }

    fun schedule(context: Context, type: String, enabled: Boolean, hour: Int, minute: Int) {
        val am = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val pending = pendingIntent(context, type)
        if (!enabled) {
            am.cancel(pending)
            return
        }
        val cal = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, hour.coerceIn(0, 23))
            set(Calendar.MINUTE, minute.coerceIn(0, 59))
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            if (timeInMillis <= System.currentTimeMillis()) add(Calendar.DAY_OF_YEAR, 1)
        }
        // Inexact is fine for daily reminders and doesn't need exact alarm permission.
        am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, cal.timeInMillis, pending)
    }

    private fun pendingIntent(context: Context, type: String): PendingIntent {
        val intent = Intent(context, ReminderReceiver::class.java).putExtra(ReminderReceiver.EXTRA_TYPE, type)
        val requestCode = if (type == ReminderReceiver.TYPE_TRAINING) 9101 else 9102
        return PendingIntent.getBroadcast(
            context, requestCode, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }
}
