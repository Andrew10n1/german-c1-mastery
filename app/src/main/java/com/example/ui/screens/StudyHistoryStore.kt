package com.example.ui.screens

import android.content.Context
import com.example.domain.engine.RealTextAttachment
import com.example.domain.engine.ResourceVetter
import com.example.domain.engine.StudyHistory
import com.example.domain.engine.StudyRecord

/**
 * Own small SharedPreferences file with the cross-day study history of real sources (12 Dec 2026, resource pipeline):
 * content fingerprint, source name, medium, last day and right/wrong counts. No text, no answers. Read by the Text des
 * Tages warm-up (no repeats within [StudyHistory.REPEAT_BLOCK_DAYS] days, per-source difficulty), written by the card.
 */
internal object StudyHistoryStore {
    private const val FILE = "sonare_study_history"
    private const val KEY = "records"
    private val lock = Any()

    fun load(context: Context): List<StudyRecord> = runCatching {
        StudyHistory.decode(context.applicationContext.getSharedPreferences(FILE, Context.MODE_PRIVATE).getString(KEY, null))
    }.getOrDefault(emptyList())

    fun recordAnswer(context: Context, text: RealTextAttachment, correct: Boolean, epochDay: Long = todayEpochDay()) {
        runCatching {
            synchronized(lock) {
                val prefs = context.applicationContext.getSharedPreferences(FILE, Context.MODE_PRIVATE)
                val updated = StudyHistory.recordAnswer(
                    StudyHistory.decode(prefs.getString(KEY, null)),
                    ResourceVetter.fingerprint(text.text), text.sourceName, text.media, epochDay, correct
                )
                prefs.edit().putString(KEY, StudyHistory.encode(updated)).apply()
            }
        }
    }

    private fun todayEpochDay(): Long {
        val now = System.currentTimeMillis()
        return Math.floorDiv(now + java.util.TimeZone.getDefault().getOffset(now), 86_400_000L)
    }
}
