package com.example.ui.screens

import android.content.Context
import androidx.compose.runtime.compositionLocalOf
import com.example.domain.engine.LevelCalibration
import com.example.domain.engine.ModalCalibration
import com.example.domain.engine.TextLevelEstimator

/**
 * Own small SharedPreferences file for the learner's per-band exercise counters (8 Dec 2026). Excluded from backup like the
 * other learner state. Counters only: no answers, no text. Sources: the gap exercises under articles
 * (reading), listening-comprehension answers and spoken-attempt scores (10 Dec 2026); the Fehler-Journal and vocabulary are not read.
 */
internal object LevelCalibrationStore {
    private const val FILE = "sonare_level_calibration"
    private const val KEY = "stats_v1"
    private val lock = Any()

    fun loadModal(context: Context): ModalCalibration.Stats = runCatching {
        ModalCalibration.decode(context.applicationContext.getSharedPreferences(FILE, Context.MODE_PRIVATE).getString(KEY, null))
    }.getOrDefault(ModalCalibration.Stats())

    /** Reading counters (the pooled counters of all skills while reading has too little evidence of its own). */
    fun load(context: Context): LevelCalibration.Stats =
        ModalCalibration.statsFor(loadModal(context), ModalCalibration.Modality.READING)

    fun record(
        context: Context,
        band: TextLevelEstimator.Band,
        correct: Boolean,
        modality: ModalCalibration.Modality = ModalCalibration.Modality.READING
    ) {
        runCatching {
            synchronized(lock) {
                val prefs = context.applicationContext.getSharedPreferences(FILE, Context.MODE_PRIVATE)
                // The stored string may still be the reading-only legacy form; decode() reads both.
                val next = ModalCalibration.record(ModalCalibration.decode(prefs.getString(KEY, null)), modality, band, correct)
                prefs.edit().putString(KEY, ModalCalibration.encode(next)).apply()
            }
        }
    }
}

/** The learner's counters for Entdecken; empty (the default) means no "für dich" hint and no "Für mich passend" chip. */
internal val LocalLevelCalibration = compositionLocalOf { LevelCalibration.Stats() }
