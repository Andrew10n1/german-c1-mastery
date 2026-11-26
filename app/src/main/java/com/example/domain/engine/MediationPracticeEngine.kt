package com.example.domain.engine

import com.example.domain.model.MediationScenarioItem

/**
 * Free-answer mediation practice (§ mediation depth): the learner writes (or
 * speaks) their own mediation of the source for the stated recipient, and the
 * engine scores it deterministically — key-info coverage against the model
 * reformulation, verbatim-translation warning against the source, recipient
 * address, register fit and clarity. Every result is an honest estimate: this
 * is word-level and register-level analysis against the task's CEFR mediation
 * descriptor, not a CEFR grade.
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
        /** True when the answer matches the register the recipient situation demands. */
        val registerOk: Boolean,
        /** False when a sentence is so long and nested that the recipient would lose the thread. */
        val clarityOk: Boolean,
        /** The CEFR mediation descriptor this task trains, as shown to the learner. */
        val descriptorDe: String,
        /** Deterministic word/register analysis — always an estimate, never a CEFR grade. */
        val isEstimate: Boolean = true,
        val noteDe: String,
    ) {
        val checklist: List<Pair<String, Boolean>>
            get() = listOf(
                "Kernaussagen der Quelle erfasst" to (coveragePercent >= 55),
                "Den Adressaten direkt angesprochen" to addressesRecipient,
                "Eigene Worte statt wörtlicher Übersetzung" to !readsLikeTranslation,
                "Angemessene Länge" to lengthOk,
                "Register passt zur Situation" to registerOk,
                "Verständliche Sätze (keine Schachtelsätze)" to clarityOk,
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

    // Register signals, matched case-sensitively on the raw answer: the formal
    // "Sie" is capitalised, informal "du/ihr" forms usually are not.
    private val FORMAL_REGISTER = Regex("\\b(Sie\\b|Ihnen\\b|Ihre[mn]?\\b|sehr geehrt|würden Sie|Könnten Sie)")
    private val INFORMAL_REGISTER = Regex("\\b(du|dir|dich|dein|deine|deinen|ihr(e|n)?|euch|eure|euren)\\b", RegexOption.IGNORE_CASE)
    private val EMPATHIC_MARKERS = Regex("\\b(leider|bitte|gerne|gern|natürlich|sicher|keine Sorge|Verständnis|verstehen|durchaus|ehrenhaft|verstehe)\\b", RegexOption.IGNORE_CASE)
    private val EXPLAIN_MARKERS = Regex("\\b(bedeutet|heißt|also|einfach gesagt|einfach ausgedrückt|genauer|grob|im Grunde|das ist wie|sinngemäß)\\b", RegexOption.IGNORE_CASE)

    private fun registerMatches(register: String, answer: String): Boolean = when (register) {
        "informell" -> INFORMAL_REGISTER.containsMatchIn(answer) || !FORMAL_REGISTER.containsMatchIn(answer)
        "formell" -> !INFORMAL_REGISTER.containsMatchIn(answer) || FORMAL_REGISTER.containsMatchIn(answer)
        "empathisch" -> EMPATHIC_MARKERS.containsMatchIn(answer)
        "fachlich-verständlich" -> EXPLAIN_MARKERS.containsMatchIn(answer)
        else -> true
    }

    /** A sentence with more than this many words counts as a Schachtelsatz. */
    private const val MAX_SENTENCE_WORDS = 28

    private fun isClear(answer: String): Boolean =
        answer.split(Regex("[.!?]+\\s*")).filter { it.isNotBlank() }
            .all { it.trim().split(Regex("\\s+")).size <= MAX_SENTENCE_WORDS }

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
        val registerOk = registerMatches(med.targetRegister, learnerText)
        val clarityOk = isClear(learnerText)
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
            !registerOk ->
                "Das Register passt nicht zur Situation: ${registerHint(med.targetRegister)}"
            !clarityOk ->
                "Verkürze die Sätze: Ab etwa 28 Wörtern verliert der Adressat den Faden. Ein Gedanke pro Satz."
            else -> "Solide Vermittlung: Kernaussagen erfasst, eigener Wortlaut, Register und Klarheit passen."
        }
        return MediationFeedback(
            coveragePercent = coverage.coveragePercent,
            missingPoints = coverage.missedWords,
            readsLikeTranslation = verbatim >= 70,
            addressesRecipient = addresses,
            lengthOk = lengthOk,
            registerOk = registerOk,
            clarityOk = clarityOk,
            descriptorDe = med.cefrDescriptor,
            noteDe = note,
        )
    }

    private fun registerHint(register: String): String = when (register) {
        "informell" -> "Die Situation verlangt das Du: sprich den Adressaten locker und direkt an."
        "formell" -> "Die Situation verlangt das Sie: bleib höflich-distanziert, kein „du“."
        "empathisch" -> "Der Adressat braucht Zuspruch: bestärke, räum mit „leider/gerne/bitte“ Gefühlen ein."
        "fachlich-verständlich" -> "Erkläre statt zu zitieren: „das bedeutet …“, kurze Beispiele, keine Fachbegriffe unübersetzt."
        else -> "Richte dich nach der Situation des Adressaten."
    }
}
