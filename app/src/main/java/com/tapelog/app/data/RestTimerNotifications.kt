package com.tapelog.app.data

import android.Manifest
import android.annotation.SuppressLint
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioAttributes
import android.media.RingtoneManager
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.tapelog.app.MainActivity
import com.tapelog.app.domain.WorkoutRestAlerts

object RestTimerNotifications {
    private const val PREFS = "workout_rest_timer"
    private const val KEY_END_AT = "end_at"
    private const val KEY_SESSION_ID = "session_id"
    private const val CHANNEL_ID = "workout_rest_v2"
    private const val NOTIFICATION_ID = 4102
    private const val ALARM_REQUEST_BASE = 4200
    private const val OPEN_APP_REQUEST = 4104
    private const val STOP_REQUEST = 4110
    internal const val ACTION_ALARM = "com.tapelog.app.REST_TIMER"
    internal const val ACTION_STOP = "com.tapelog.app.REST_TIMER_STOP"

    fun createChannel(context: Context) {
        val manager = context.getSystemService(NotificationManager::class.java)
        val sound = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
            ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
        val channel = NotificationChannel(
            CHANNEL_ID,
            "Descansos de entrenamiento",
            NotificationManager.IMPORTANCE_HIGH,
        ).apply {
            description = "Avisos repetidos cuando termina el descanso entre series"
            enableVibration(true)
            vibrationPattern = longArrayOf(0L, 400L, 180L, 400L, 180L, 700L)
            enableLights(true)
            lockscreenVisibility = android.app.Notification.VISIBILITY_PUBLIC
            setSound(
                sound,
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_ALARM)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build(),
            )
        }
        manager.createNotificationChannel(channel)
    }

    /**
     * Programa el aviso principal y dos repeticiones (15 s y 30 s después). Así el usuario
     * detecta el final del descanso aunque no mire el teléfono; cualquier acción lo cancela.
     */
    fun schedule(context: Context, sessionId: Long, endAt: Long) {
        val app = context.applicationContext
        cancel(app)
        app.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putLong(KEY_END_AT, endAt)
            .putLong(KEY_SESSION_ID, sessionId)
            .apply()
        WorkoutRestAlerts.alertTimes(endAt).forEachIndexed { index, at ->
            scheduleAt(app, index, at)
        }
    }

    fun cancel(context: Context) {
        val app = context.applicationContext
        val alarm = app.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        repeat(WorkoutRestAlerts.BURST_COUNT) { index ->
            alarm.cancel(alarmIntent(app, index))
        }
        app.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().clear().apply()
        NotificationManagerCompat.from(app).cancel(NOTIFICATION_ID)
    }

    fun reschedule(context: Context) {
        val app = context.applicationContext
        val prefs = app.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val endAt = prefs.getLong(KEY_END_AT, 0L)
        val sessionId = prefs.getLong(KEY_SESSION_ID, -1L)
        if (endAt <= 0L || sessionId <= 0L) return
        val alarm = app.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        repeat(WorkoutRestAlerts.BURST_COUNT) { index -> alarm.cancel(alarmIntent(app, index)) }
        if (endAt <= System.currentTimeMillis()) {
            deliver(app, sessionId, 0)
            return
        }
        WorkoutRestAlerts.alertTimes(endAt).forEachIndexed { index, at ->
            scheduleAt(app, index, at)
        }
    }

    fun onAlarm(context: Context, index: Int = 0) {
        val app = context.applicationContext
        val prefs = app.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val endAt = prefs.getLong(KEY_END_AT, 0L)
        val sessionId = prefs.getLong(KEY_SESSION_ID, -1L)
        if (endAt <= 0L || sessionId <= 0L) return
        if (!WorkoutRestAlerts.isDue(endAt, index, System.currentTimeMillis())) {
            scheduleAt(app, index, endAt + index * WorkoutRestAlerts.INTERVAL_MILLIS)
            return
        }
        deliver(app, sessionId, index)
    }

    @SuppressLint("MissingPermission") // canScheduleExactAlarms() se comprueba antes.
    private fun scheduleAt(context: Context, index: Int, at: Long) {
        if (at <= System.currentTimeMillis()) return
        val alarm = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val pending = alarmIntent(context, index)
        val exactAllowed = Build.VERSION.SDK_INT < Build.VERSION_CODES.S || alarm.canScheduleExactAlarms()
        if (exactAllowed) {
            alarm.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pending)
        } else {
            alarm.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pending)
        }
    }

    private fun deliver(context: Context, sessionId: Long, index: Int) {
        createChannel(context)
        vibrate(context)
        postNotification(context, index)
        if (index >= WorkoutRestAlerts.BURST_COUNT - 1) {
            context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().clear().apply()
        }
    }

    private fun vibrate(context: Context) {
        val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            context.getSystemService(VibratorManager::class.java)?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        } ?: return
        if (!vibrator.hasVibrator()) return
        runCatching {
            vibrator.vibrate(VibrationEffect.createWaveform(longArrayOf(0L, 400L, 180L, 400L), -1))
        }
    }

    private fun postNotification(context: Context, index: Int) {
        if (Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) return

        val openApp = PendingIntent.getActivity(
            context,
            OPEN_APP_REQUEST,
            Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val stop = PendingIntent.getBroadcast(
            context,
            STOP_REQUEST,
            Intent(context, RestTimerReceiver::class.java).setAction(ACTION_STOP),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
            .setContentTitle("Descanso terminado")
            .setContentText(if (index == 0) "Ya puedes continuar con tu siguiente serie." else "Sigue el aviso hasta que estés listo.")
            .setContentIntent(openApp)
            .setDeleteIntent(stop)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setOnlyAlertOnce(false)
            .setAutoCancel(true)
            .addAction(0, "Detener aviso", stop)
            .build()
        runCatching { NotificationManagerCompat.from(context).notify(NOTIFICATION_ID, notification) }
    }

    private fun alarmIntent(context: Context, index: Int): PendingIntent {
        val intent = Intent(context, RestTimerReceiver::class.java)
            .setAction(ACTION_ALARM)
            .putExtra("alert_index", index)
        return PendingIntent.getBroadcast(
            context,
            ALARM_REQUEST_BASE + index,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }
}

class RestTimerReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        when (intent?.action) {
            RestTimerNotifications.ACTION_STOP -> RestTimerNotifications.cancel(context)
            else -> RestTimerNotifications.onAlarm(context, intent?.getIntExtra("alert_index", 0) ?: 0)
        }
    }
}

class RestTimerBootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        when (intent?.action) {
            Intent.ACTION_BOOT_COMPLETED,
            Intent.ACTION_TIME_CHANGED,
            Intent.ACTION_TIMEZONE_CHANGED,
            Intent.ACTION_MY_PACKAGE_REPLACED,
            -> {
                RestTimerNotifications.reschedule(context)
                ReminderScheduler.scheduleAll(context)
            }
        }
    }
}
