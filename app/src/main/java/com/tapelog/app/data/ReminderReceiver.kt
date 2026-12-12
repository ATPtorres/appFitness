package com.tapelog.app.data

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import com.tapelog.app.MainActivity

class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val type = intent.getStringExtra(EXTRA_TYPE) ?: return
        val (title, text, id) = when (type) {
            TYPE_TRAINING -> Triple("Hora de entrenar", "Registra tu sesión en TapeLog.", NOTIF_ID_TRAINING)
            TYPE_WEIGHIN -> Triple("Registro corporal", "Registra tu peso y medidas en TapeLog.", NOTIF_ID_WEIGHIN)
            else -> return
        }
        ensureChannel(context)
        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pending = PendingIntent.getActivity(
            context, id, openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_popup_reminder)
            .setContentTitle(title)
            .setContentText(text)
            .setAutoCancel(true)
            .setContentIntent(pending)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .build()
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        nm.notify(id, notification)

        // Reprogramar para el día siguiente
        ReminderScheduler.scheduleNextFromReceiver(context, type)
    }

    companion object {
        const val CHANNEL_ID = "tapelog_reminders"
        const val EXTRA_TYPE = "reminder_type"
        const val TYPE_TRAINING = "training"
        const val TYPE_WEIGHIN = "weighin"
        const val NOTIF_ID_TRAINING = 4101
        const val NOTIF_ID_WEIGHIN = 4102

        fun ensureChannel(context: Context) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
                val channel = NotificationChannel(CHANNEL_ID, "Recordatorios", NotificationManager.IMPORTANCE_DEFAULT)
                nm.createNotificationChannel(channel)
            }
        }
    }
}
