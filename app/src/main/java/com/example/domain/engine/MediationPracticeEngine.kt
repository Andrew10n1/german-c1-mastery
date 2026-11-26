package com.example.domain.engine

import com.example.domain.model.MediationScenarioItem

/**
 * Free-answer mediation practice (§ mediation depth): the learner writes (or
 * speaks) their own mediation of the source for the stated recipient, and the
 * engine scores it deterministically — key-info coverage against the model
 * reformulation, verbatim-translation warning against the source, recipient
 * address and sensible length. Honest boundary: this is word-level coverage,
 * not a CEFR grade.
 */
object MediationPracticeEngine {

    data class MediationFeedback(
        val coveragePercent: Int,
        /** Model words the answer did not convey (capped, in order). */
        val missingPoints: List<String>,
        /** True when the answer copies long verbatim stretches from the source instead of mediating. */
        val readsLikeTranslation: Boolean,
        val addressesRecipient: Boolean,
        val lengthOk: Boolean,
        val noteDe: String,
    ) {
        val checklist: List<Pair<String, Boolean>>
            get() = listOf(
                "Kernaussagen der Quelle erfasst" to (coveragePercent >= 55),
                "Den Adressaten direkt angesprochen" to addressesRecipient,
                "Eigene Worte statt wörtlicher Übersetzung" to !readsLikeTranslation,
                "Angemessene Länge" to lengthOk,
            )

        val passed: Boolean get() = checklist.all { it.second }
    }

    private val ADDRESS_MARKERS = listOf("sie", "du", "ihnen", "dir", "ihr", "euch")

    /** Function words and short tokens say nothing about translation vs. mediation;
     *  the verbatim check looks at content words only. */
    private val STOPWORDS = setOf(
        "der", "die", "das", "den", "dem", "des", "ein", "eine", "einen", "einem", "einer", "eines",
        "und", "oder", "aber", "ist", "sind", "war", "waren", "hat", "haben", "hatte", "wird", "werden",
        "nicht", "auch", "noch", "schon", "nur", "wie", "was", "wann", "dass", "sich", "sie", "er",
        "es", "wir", "ihr", "mit", "für", "von", "vom", "zum", "zur", "im", "in", "am", "an", "auf",
        "bei", "aus", "über", "um", "zu", "nach", "vor", "dann", "als", "so", "man", "mehr", "sehr",
        "ihre", "ihren", "seine", "seine", "diese", "dieser", "dieses", "hier", "dort", "wenn", "können",
    )

    private fun contentTokens(text: String): List<String> =
        ShadowingCoverageScorer.tokenize(text).filter { it.length >= 4 && it !in STOPWORDS }

    fun evaluate(med: MediationScenarioItem, learnerText: String): MediationFeedback {
        val coverage = ShadowingCoverageScorer.score(med.targetReformulationModel, learnerText)
        val answerTokens = ShadowingCoverageScorer.tokenize(learnerText)
        val answerContent = contentTokens(learnerText)
        val sourceContent = contentTokens(med.sourceMaterial).toSet()
        val verbatim = if (sourceContent.isEmpty()) 0
        else answerContent.count { it in sourceContent } * 100 / answerContent.size.coerceAtLeast(1)
        val addresses = ADDRESS_MARKERS.any { it in answerTokens } ||
            ShadowingCoverageScorer.tokenize(med.recipientContext).any { it in answerTokens }
        val lengthOk = answerTokens.size in 12..150
        val note = when {
            answerTokens.isEmpty() ->
                "Schreibe (oder sprich) deine Vermittlung für den genannten Adressaten – bewerte sie danach hier."
            coverage.coveragePercent < 40 ->
                "Wichtige Kernaussagen fehlen: Bringt die Quelle entscheidendes mit, was der Adressat braucht."
            verbatim >= 70 ->
                "Das klingt nach wörtlicher Übersetzung. Vermittle: Fasse zusammen, wähle aus, sprich den Adressaten direkt an."
            !addresses ->
                "Sprich den Adressaten direkt an („Sie/du …“) – Vermittlung ist ein Gespräch, kein Bericht."
            !lengthOk ->
                "Halte die Länge im Rahmen: kurz genug für die Situation, vollständig genug für die Kernaussagen."
            else -> "Solide Vermittlung: Kernaussagen erfasst, eigener Wortlaut, Adressat klar angesprochen."
        }
        return MediationFeedback(
            coveragePercent = coverage.coveragePercent,
            missingPoints = coverage.missedWords,
            readsLikeTranslation = verbatim >= 70,
            addressesRecipient = addresses,
            lengthOk = lengthOk,
            noteDe = note,
        )
    }
}
