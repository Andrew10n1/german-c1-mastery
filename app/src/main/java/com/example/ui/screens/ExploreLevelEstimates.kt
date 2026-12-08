package com.example.ui.screens

import androidx.compose.runtime.compositionLocalOf
import com.example.domain.engine.TextLevelEstimator

/**
 * Text-level estimates for Entdecken cards (8 Dec 2026). Feed summaries are far under the estimator's 40-word floor, so the
 * estimate only exists for articles whose full text is already in the local article cache; nothing here fetches anything.
 * Pure and deterministic ([TextLevelEstimator] priors, labelled "Schätzung" wherever shown).
 */
internal object ExploreLevelEstimates {
    /** Cached bodies per URL are read in chunks of this size (SQLite allows 999 bound variables). */
    const val URL_CHUNK = 400

    /** URL to band for every body long enough to estimate; shorter or blank bodies are left out (no guess). */
    fun compute(bodiesByUrl: Map<String, String>, ranks: Map<String, Int>): Map<String, TextLevelEstimator.Band> {
        if (ranks.isEmpty()) return emptyMap()
        val out = LinkedHashMap<String, TextLevelEstimator.Band>()
        for ((url, body) in bodiesByUrl) {
            TextLevelEstimator.estimate(body, ranks)?.let { out[url] = it.band }
        }
        return out
    }

    /** The only wording used on cards; always says "Schätzung". */
    fun labelDe(band: TextLevelEstimator.Band): String = "Niveau (Schätzung): ${band.labelDe}"

    /** Same line plus the learner-relative hint once enough exercises were answered; the "Schätzung" part is always kept. */
    fun labelDe(band: TextLevelEstimator.Band, hint: com.example.domain.engine.LevelCalibration.Hint?): String =
        if (hint == null) labelDe(band) else "${labelDe(band)} · ${hint.labelDe}"
}

/** URL to estimated band for Entdecken cards; empty (the default) shows no level line. Provided by the host screen. */
internal val LocalExploreLevels = compositionLocalOf<Map<String, TextLevelEstimator.Band>> { emptyMap() }
