package com.example.domain.engine

import com.example.audio.PhonemeStatus
import com.example.audio.PhonemeWordFeedback

/**
 * Track H3 prep (6 Dec 2026): guided multi-cue shadowing session on REAL audio.
 *
 * A session chains several real-audio cues (native MP3 + published transcript,
 * fetched on-device only - copyrighted audio is never bundled). Each attempt is
 * scored honestly on two separate axes:
 *  - transcript coverage via [ShadowingCoverageScorer] (what the recognizer heard)
 *  - word-level pronunciation feedback from whisper token alignment
 *    ([PhonemeWordFeedback], model-estimated, always labelled "modellgeschätzt")
 * No fake acoustic certainty is claimed anywhere.
 */

data class ShadowingCue(
    val id: String,
    val referenceText: String,
    /** On-device reference (episode audio URL or local file key); never bundled. */
    val audioRef: String,
    val sourceLabel: String
)

data class ShadowingCueAttempt(
    val cueId: String,
    /** ASR hypothesis of the learner's repetition. */
    val hypothesis: String,
    /** Aligned pronunciation feedback from GermanPhonemeAnalyzer (may be empty). */
    val wordFeedback: List<PhonemeWordFeedback> = emptyList()
)

data class ShadowingCueResult(
    val cueId: String,
    val coverage: ShadowingCoverageReport,
    /** Up to 4 weakest FOCUS words, lowest score first. */
    val focusWords: List<PhonemeWordFeedback>,
    /** Up to 4 BORDERLINE words, lowest score first. */
    val borderlineWords: List<PhonemeWordFeedback>,
    /** Honest German verdict combining coverage and model-estimated feedback. */
    val verdictDe: String,
    /** Always-present honesty note for the pronunciation part. */
    val acousticNoteDe: String
)

data class ShadowingSessionSummary(
    val totalCues: Int,
    val completedCues: Int,
    /** Mean coverage over completed cues; 0 when none completed. */
    val overallCoveragePercent: Int,
    /** Most frequent FOCUS words across the session, capped at 5. */
    val topFocusWords: List<String>,
    val noteDe: String
)

object ShadowingSessionEngine {

    private const val MAX_WORDS_PER_BUCKET = 4
    private const val MAX_TOP_FOCUS = 5

    const val ACOUSTIC_NOTE_DE =
        "Aussprache-Hinweise sind modellgeschätzt (On-Device, zeitlich ausgerichtete " +
            "Token-Wahrscheinlichkeiten) und ersetzen keine menschliche Beurteilung."

    fun scoreCue(cue: ShadowingCue, attempt: ShadowingCueAttempt): ShadowingCueResult {
        require(attempt.cueId == cue.id) { "attempt ${attempt.cueId} does not match cue ${cue.id}" }
        val coverage = ShadowingCoverageScorer.score(cue.referenceText, attempt.hypothesis)
        val assessed = attempt.wordFeedback.filter { it.status != PhonemeStatus.UNASSESSED }
        val focus = assessed.filter { it.status == PhonemeStatus.FOCUS }
            .sortedBy { it.scorePercent ?: 0 }
            .take(MAX_WORDS_PER_BUCKET)
        val borderline = assessed.filter { it.status == PhonemeStatus.BORDERLINE }
            .sortedBy { it.scorePercent ?: 0 }
            .take(MAX_WORDS_PER_BUCKET)
        return ShadowingCueResult(
            cueId = cue.id,
            coverage = coverage,
            focusWords = focus,
            borderlineWords = borderline,
            verdictDe = verdict(coverage.coveragePercent, focus.size, assessed.isNotEmpty()),
            acousticNoteDe = if (assessed.isNotEmpty()) ACOUSTIC_NOTE_DE else "Nur erkannter Wortlaut. Ohne passende Audiodaten keine Lautbewertung."
        )
    }

    private fun verdict(coveragePercent: Int, focusCount: Int, hasAcoustic: Boolean): String {
        return when {
            coveragePercent == 100 && !hasAcoustic -> "Alle Wörter erkannt."
            coveragePercent >= 90 && !hasAcoustic -> "Fast alle Wörter erkannt."
            coveragePercent >= 90 && focusCount > 0 -> "Hohe Textabdeckung; einzelne Laute gezielt nachüben."
            coveragePercent >= 90 -> "Hohe Textabdeckung. Keine auffälligen Laut-Hinweise in den verglichenen Wörtern."
            coveragePercent >= 75 -> "Viele Wörter erkannt. Hör den Satz noch einmal."
            coveragePercent >= 50 -> "Teile des Satzes erkannt. Hör ihn langsamer und versuch es erneut."
            else -> "Wenige Wörter erkannt. Versuch es in kürzeren Abschnitten."
        }
    }

    fun summarize(results: List<ShadowingCueResult>, totalCues: Int): ShadowingSessionSummary {
        val done = results.size
        val mean = if (done == 0) 0 else results.sumOf { it.coverage.coveragePercent } / done
        val topFocus = results.flatMap { it.focusWords }
            .groupingBy { it.word.lowercase() }
            .eachCount()
            .entries
            .sortedWith(compareByDescending<Map.Entry<String, Int>> { it.value }.thenBy { it.key })
            .take(MAX_TOP_FOCUS)
            .map { it.key }
        return ShadowingSessionSummary(
            totalCues = totalCues,
            completedCues = done,
            overallCoveragePercent = mean,
            topFocusWords = topFocus,
            noteDe = if (results.isNotEmpty() && results.all { it.acousticNoteDe == ACOUSTIC_NOTE_DE }) ACOUSTIC_NOTE_DE
                else "Textabdeckung ist erkannter Wortlaut, keine Lautbewertung."
        )
    }
}
