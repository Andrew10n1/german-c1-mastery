package com.example.ui.screens

import android.content.Context
import com.example.domain.engine.ExerciseFeedback
import com.example.domain.engine.ExerciseFeedbackStore
import com.example.domain.engine.TextLevelEstimator

/**
 * Own small SharedPreferences file for the one-tap exercise feedback (8 Dec 2026): tallies per estimator band and the ids of
 * items flagged "Unklar". Counters and ids only, no answers, no text. Like [LevelCalibrationStore] it is excluded from Android
 * backup and from the Sonare snapshot (see backup_rules.xml): it is a derived calibration signal, not learner progress, and
 * "Alle Lerndaten löschen" clears it. Easy/hard also nudge the level counters via [LevelCalibrationStore].
 */
internal object ExerciseFeedbackPrefs {
    const val FILE = "sonare_exercise_feedback"
    private const val KEY_TALLY = "tally_v1"
    private const val KEY_FLAGGED = "flagged_v1"
    private val lock = Any()

    private fun prefs(context: Context) = context.applicationContext.getSharedPreferences(FILE, Context.MODE_PRIVATE)

    fun load(context: Context): ExerciseFeedback.Stats = runCatching {
        val p = prefs(context)
        ExerciseFeedback.Stats(
            ExerciseFeedback.decodeTallies(p.getString(KEY_TALLY, null)),
            ExerciseFeedback.decodeFlagged(p.getString(KEY_FLAGGED, null))
        )
    }.getOrDefault(ExerciseFeedback.Stats())

    /** Loads the flagged ids into the in-memory [ExerciseFeedbackStore]; call once at startup (idempotent). */
    fun warm(context: Context) {
        runCatching { ExerciseFeedbackStore.replaceFlagged(load(context).flagged) }
    }

    fun record(context: Context, itemId: String, band: TextLevelEstimator.Band?, rating: ExerciseFeedback.Rating) {
        runCatching {
            synchronized(lock) {
                val p = prefs(context)
                val next = ExerciseFeedback.record(load(context), itemId, band, rating)
                p.edit()
                    .putString(KEY_TALLY, ExerciseFeedback.encodeTallies(next))
                    .putString(KEY_FLAGGED, ExerciseFeedback.encodeFlagged(next.flagged))
                    .apply()
                ExerciseFeedbackStore.replaceFlagged(next.flagged)
            }
            val signal = ExerciseFeedback.calibrationSignal(rating)
            if (band != null && signal != null) LevelCalibrationStore.record(context, band, signal)
        }
    }
}
