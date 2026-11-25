package com.example.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.content.Intent
import android.util.Log
import android.widget.RemoteViews
import com.example.MainActivity
import com.example.R
import com.example.data.local.AppDatabase
import kotlinx.coroutines.CancellationException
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
        val result = goAsync()
        val appContext = context.applicationContext
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
        scope.launch {
            try {
                val due = try {
                    AppDatabase.getInstance(appContext).diagnosticDao()
                        .getDueSrsCount(System.currentTimeMillis())
                } catch (cancelled: CancellationException) {
                    throw cancelled
                } catch (error: Exception) {
                    Log.e(TAG, "Could not load due review count for widget", error)
                    null
                }
                appWidgetIds.forEach { id ->
                    appWidgetManager.updateAppWidget(id, buildViews(appContext, due))
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                Log.e(TAG, "Could not update learning widget", error)
            } finally {
                result.finish()
            }
        }
    }

    private fun buildViews(context: Context, dueCount: Int?): RemoteViews {
        val launch = PendingIntent.getActivity(
            context, 0,
            Intent(context, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        return RemoteViews(context.packageName, R.layout.widget_today).apply {
            setTextViewText(
                R.id.widget_due_text,
                when {
                    dueCount == null -> context.getString(R.string.widget_error)
                    dueCount > 0 -> context.getString(R.string.widget_due_count, dueCount)
                    else -> context.getString(R.string.widget_due_empty)
                }
            )
            setOnClickPendingIntent(R.id.widget_root, launch)
        }
    }

    private companion object {
        const val TAG = "TodayWidgetProvider"
    }
}
