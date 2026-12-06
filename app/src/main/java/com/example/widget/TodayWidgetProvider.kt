package com.example.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.util.Log
import android.widget.RemoteViews
import com.example.MainActivity
import com.example.R
import com.example.data.local.AppDatabase
import com.example.data.settings.SessionProgressPrefs
import com.example.data.settings.sessionProgressDataStore
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/** One-shot widget refresh request from in-app session progress changes. */
object TodayWidgetRefresher {
    fun requestRefresh(context: Context) {
        val manager = AppWidgetManager.getInstance(context)
        val ids = manager.getAppWidgetIds(ComponentName(context, TodayWidgetProvider::class.java))
        if (ids.isNotEmpty()) {
            context.sendBroadcast(
                Intent(context, TodayWidgetProvider::class.java).setAction(AppWidgetManager.ACTION_APPWIDGET_UPDATE)
                    .putExtra(AppWidgetManager.EXTRA_APPWIDGET_IDS, ids)
            )
        }
    }
}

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
                val phaseProgress = try {
                    appContext.sessionProgressDataStore
                        .data.first()[SessionProgressPrefs.TODAY_PHASE_PROGRESS]
                } catch (cancelled: CancellationException) {
                    throw cancelled
                } catch (error: Exception) {
                    Log.e(TAG, "Could not read phase progress for widget", error)
                    null
                }
                appWidgetIds.forEach { id ->
                    appWidgetManager.updateAppWidget(id, buildViews(appContext, due, phaseProgress))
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

    private fun buildViews(context: Context, dueCount: Int?, phaseProgress: String?): RemoteViews {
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
                    dueCount > 0 -> context.resources.getQuantityString(R.plurals.widget_due_count, dueCount, dueCount)
                    else -> context.getString(R.string.widget_due_empty)
                }
            )
            setOnClickPendingIntent(R.id.widget_root, launch)
            // Phase ribbon: 7 static segments, amber up to the session's
            // completed-beat fraction, dim afterwards. Widget RemoteViews
            // cannot animate — this is the quiet, always-correct version.
            val (done, total) = phaseProgress?.split("/")?.mapNotNull { it.toIntOrNull() }?.let { it.getOrNull(0) to it.getOrNull(1) } ?: (null to null)
            val segments = listOf(
                R.id.widget_phase_1, R.id.widget_phase_2, R.id.widget_phase_3, R.id.widget_phase_4,
                R.id.widget_phase_5, R.id.widget_phase_6, R.id.widget_phase_7
            )
            val filled = if (done != null && total != null && total > 0) {
                ((done.toFloat() / total) * segments.size).toInt().coerceIn(0, segments.size)
            } else 0
            segments.forEachIndexed { index, segId ->
                // 6 Dec 2026 (Berlin, Instinct): session progress renders violet (palette B, the governing
                // accent) — the stale amber #E8A33D predates the 3 Dec violet direction.
                setInt(segId, "setBackgroundColor", if (index < filled) 0xFF8B5CF6.toInt() else 0x338B5CF6.toInt())
            }
        }
    }

    private companion object {
        const val TAG = "TodayWidgetProvider"
    }
}
