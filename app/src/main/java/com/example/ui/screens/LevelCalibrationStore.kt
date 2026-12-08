package com.example.ui.screens

import android.content.Context
import androidx.compose.runtime.compositionLocalOf
import com.example.domain.engine.LevelCalibration
import com.example.domain.engine.TextLevelEstimator

/**
 * Own small SharedPreferences file for the learner's per-band exercise counters (8 Dec 2026). Excluded from backup like the
 * other learner state. Counters only: no answers, no text. Source today: the gap exercises under articles
 * ([ArticleExercisesSection]); the Fehler-Journal and vocabulary are not read.
 */
internal object LevelCalibrationStore {
    private const val FILE = "sonare_level_calibration"
    private const val KEY = "stats_v1"
    private val lock = Any()

    fun load(context: Context): LevelCalibration.Stats = runCatching {
        LevelCalibration.decode(context.applicationContext.getSharedPreferences(FILE, Context.MODE_PRIVATE).getString(KEY, null))
    }.getOrDefault(LevelCalibration.Stats())

    fun record(context: Context, band: TextLevelEstimator.Band, correct: Boolean) {
        runCatching {
            synchronized(lock) {
                val prefs = context.applicationContext.getSharedPreferences(FILE, Context.MODE_PRIVATE)
                val next = LevelCalibration.record(LevelCalibration.decode(prefs.getString(KEY, null)), band, correct)
                prefs.edit().putString(KEY, LevelCalibration.encode(next)).apply()
            }
        }
    }
}

/** The learner's counters for Entdecken; empty (the default) means no "für dich" hint and no "Für mich passend" chip. */
internal val LocalLevelCalibration = compositionLocalOf { LevelCalibration.Stats() }
