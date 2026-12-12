package com.tapelog.app.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import com.tapelog.app.MainActivity
import com.tapelog.app.R

class LastRoutineWidget : AppWidgetProvider() {
    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        appWidgetIds.forEach { id ->
            val views = RemoteViews(context.packageName, R.layout.widget_simple_action)
            views.setTextViewText(R.id.widget_title, "Última rutina")
            views.setTextViewText(R.id.widget_subtitle, "Abrir rutinas")
            val intent = Intent(context, MainActivity::class.java).apply {
                action = ACTION_OPEN_ROUTINES
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
            val pending = PendingIntent.getActivity(context, 1002, intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
            views.setOnClickPendingIntent(R.id.widget_root, pending)
            appWidgetManager.updateAppWidget(id, views)
        }
    }

    companion object {
        const val ACTION_OPEN_ROUTINES = "com.tapelog.app.action.OPEN_ROUTINES"
    }
}
