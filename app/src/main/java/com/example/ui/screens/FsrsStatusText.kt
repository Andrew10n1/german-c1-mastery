package com.example.ui.screens

import com.example.domain.engine.FsrsFitRecord
import com.example.domain.engine.FsrsPersonalizationStatus
import com.example.domain.engine.FsrsPersonalizer
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

/**
 * German wording for the FSRS personaliser status (7 Dec 2026, M3 follow-up). Pure Kotlin: no
 * Compose, no I/O, so the sentences are unit-tested. It states only what the status model
 * knows; it never claims a learning benefit.
 */
internal data class FsrsStatusLines(
    val headline: String,
    val reviews: String,
    val activeWeights: String,
    val lastRun: String,
    /** Held-out result of the last pass; null when that pass had nothing scoreable. */
    val heldOut: String?
)

internal object FsrsStatusText {
    fun stageLabel(stage: FsrsPersonalizer.Stage): String = when (stage) {
        FsrsPersonalizer.Stage.NONE -> "keine Anpassung"
        FsrsPersonalizer.Stage.LIGHT -> "Stufe 1 (ab ${FsrsPersonalizer.STAGE1_MIN} Wiederholungen)"
        FsrsPersonalizer.Stage.MEDIUM -> "Stufe 2 (ab ${FsrsPersonalizer.STAGE2_MIN} Wiederholungen)"
        FsrsPersonalizer.Stage.FULL -> "Stufe 3 (ab ${FsrsPersonalizer.STAGE3_MIN} Wiederholungen)"
    }

    fun format(status: FsrsPersonalizationStatus, timeZone: TimeZone = TimeZone.getDefault()): FsrsStatusLines {
        val headline = when {
            status.personalised -> "Persönliche Werte aktiv"
            status.paused -> "Standardwerte aktiv, Anpassung pausiert"
            else -> "Standardwerte aktiv"
        }
        val count = status.reviewCount
        val countText = if (count == 1) "1 Wiederholung im Protokoll" else "$count Wiederholungen im Protokoll"
        val next = status.reviewsToNextStage
        val nextStage = when (status.availableStage) {
            FsrsPersonalizer.Stage.NONE -> FsrsPersonalizer.Stage.LIGHT
            FsrsPersonalizer.Stage.LIGHT -> FsrsPersonalizer.Stage.MEDIUM
            else -> FsrsPersonalizer.Stage.FULL
        }
        val reviews = if (next == null) {
            "$countText. Höchste Stufe erreicht."
        } else {
            "$countText. Noch $next bis ${stageLabel(nextStage)}."
        }
        val activeStage = status.activeStage
        val active = when {
            !status.personalised -> "Aktive Werte: Standardwerte"
            activeStage == null -> "Aktive Werte: angepasst (Stufe nicht gespeichert)"
            else -> "Aktive Werte stammen aus: ${stageLabel(activeStage)}"
        }
        val run = status.lastRun
        val lastRun = if (run == null) {
            "Noch kein Lauf. Der Abgleich läuft höchstens einmal täglich, wenn das Gerät lädt und ruht."
        } else {
            "Letzter Lauf: ${formatTime(run.atMs, timeZone)}, ${outcome(run)}"
        }
        return FsrsStatusLines(headline, reviews, active, lastRun, heldOut(run))
    }

    private fun outcome(run: FsrsFitRecord): String = when {
        run.accepted -> "neue Werte übernommen"
        run.stage == FsrsPersonalizer.Stage.NONE -> "zu wenige Wiederholungen, nichts geändert"
        else -> "keine Verbesserung, Werte unverändert"
    }

    private fun heldOut(run: FsrsFitRecord?): String? {
        if (run == null) return null
        val before = run.heldOutLossBefore ?: return null
        val after = run.heldOutLossAfter ?: return null
        return "Prüfung an zurückgehaltenen Wiederholungen (niedriger ist besser): " +
            "bisherige Werte ${number(before)}, neue Werte ${number(after)}"
    }

    private fun number(v: Double): String = String.format(Locale.GERMANY, "%.4f", v)

    private fun formatTime(ms: Long, timeZone: TimeZone): String {
        val f = SimpleDateFormat("dd.MM.yyyy HH:mm", Locale.GERMANY)
        f.timeZone = timeZone
        return f.format(Date(ms))
    }
}
