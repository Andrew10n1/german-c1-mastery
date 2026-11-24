package com.example.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import com.example.MainActivity
import com.example.R
import com.example.data.local.AppDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/**
 * Home-screen widget: today's due review count and a one-tap entry into the
 * session. Reads directly from Room on update — no separate process needed.
 */
class TodayWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
        scope.launch {
            val due = runCatching {
                AppDatabase.getInstance(context).diagnosticDao()
                    .getDueSrsCount(System.currentTimeMillis())
            }.getOrDefault(0)
            appWidgetIds.forEach { id ->
                appWidgetManager.updateAppWidget(
                    id,
                    buildViews(context, due)
                )
            }
        }
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        if (intent.action == AppWidgetManager.ACTION_APPWIDGET_UPDATE) {
            val manager = AppWidgetManager.getInstance(context)
            val ids = manager.getAppWidgetIds(ComponentName(context, TodayWidgetProvider::class.java))
            onUpdate(context, manager, ids)
        }
    }

    private fun buildViews(context: Context, dueCount: Int): RemoteViews {
        val launch = PendingIntent.getActivity(
            context, 0,
            Intent(context, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        return RemoteViews(context.packageName, R.layout.widget_today).apply {
            setTextViewText(
                R.id.widget_due_text,
                if (dueCount > 0) "$dueCount Wiederholungen fällig" else "Heute fällig: nichts — starte frei"
            )
            setOnClickPendingIntent(R.id.widget_root, launch)
        }
    }
}
