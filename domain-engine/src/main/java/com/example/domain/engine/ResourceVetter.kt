package com.example.domain.engine

import java.security.MessageDigest

/**
 * Quality gate for real texts before they reach the daily session (12 Dec 2026, resource pipeline). Pure, deterministic.
 *
 * A fetched page can be a teaser, a cookie wall, a newsletter box, a non-German page or the same story from two feeds.
 * Such texts give few or no valid exercises and waste the learner's time, so they are rejected here with a German reason
 * instead of being shown. Checks, in order:
 * 1. length: at least [MIN_CHARS] characters;
 * 2. German: share of common German function words among the first 400 words at least [MIN_FUNCTION_WORD_SHARE];
 * 3. boilerplate: at most [MAX_BOILERPLATE_SHARE] of the paragraphs carry cookie/paywall/newsletter markers;
 * 4. usable sentences: at least [MIN_USABLE_SENTENCES] sentences the extractor accepts ([ArticleExerciseExtractor.sentences]);
 * 5. duplicate: the normalized content [fingerprint] is not in the already accepted set.
 * Thresholds are priors chosen to be permissive for real articles; they are not fitted.
 */
object ResourceVetter {
    const val MIN_CHARS = 400
    const val MIN_FUNCTION_WORD_SHARE = 0.20
    const val MAX_BOILERPLATE_SHARE = 0.30
    const val MIN_USABLE_SENTENCES = 6

    data class Verdict(
        val accepted: Boolean,
        /** Short German reason; for accepted texts a summary of what passed. */
        val reasonDe: String,
        val fingerprint: String,
        val usableSentences: Int
    )

    private val WORD = Regex("[\\p{L}ÄÖÜäöüß]+")

    private val FUNCTION_WORDS = setOf(
        "der", "die", "das", "und", "ist", "nicht", "ein", "eine", "zu", "den", "von", "mit", "sich", "des", "auf", "für",
        "im", "dem", "es", "auch", "als", "an", "nach", "wie", "bei", "aus", "noch", "so", "wird", "werden", "sind", "hat",
        "haben", "oder", "aber", "wenn", "dass", "sie", "er", "wir", "ich", "einen", "einer", "eines", "einem", "über",
        "nur", "vor", "zum", "zur", "war", "kann", "um", "durch", "hatte", "sein", "mehr", "man", "schon"
    )

    private val BOILERPLATE = listOf(
        "cookie", "javascript", "jetzt abonnieren", "abo abschließen", "weiterlesen mit", "newsletter",
        "datenschutzerklärung", "alle rechte vorbehalten", "werbung", "anzeige", "melden sie sich an", "registrieren sie sich",
        "zum artikel", "mehr zum thema", "teilen auf", "artikel teilen"
    )

    fun paragraphs(text: String): List<String> = text.split('\n').map { it.trim() }.filter { it.isNotEmpty() }

    /** Stable content id: lower-case letters of the first 600 letters, SHA-256, first 16 hex chars. */
    fun fingerprint(text: String): String {
        val norm = text.lowercase().filter { it.isLetter() }.take(600)
        val digest = MessageDigest.getInstance("SHA-256").digest(norm.toByteArray(Charsets.UTF_8))
        return digest.take(8).joinToString("") { "%02x".format(it) }
    }

    fun functionWordShare(text: String): Double {
        val words = WORD.findAll(text).map { it.value.lowercase() }.take(400).toList()
        if (words.isEmpty()) return 0.0
        return words.count { it in FUNCTION_WORDS }.toDouble() / words.size
    }

    fun boilerplateShare(paragraphs: List<String>): Double {
        if (paragraphs.isEmpty()) return 1.0
        return paragraphs.count { p -> val l = p.lowercase(); BOILERPLATE.any { it in l } }.toDouble() / paragraphs.size
    }

    fun vet(text: String, alreadyAccepted: Set<String> = emptySet()): Verdict {
        val fp = fingerprint(text)
        fun reject(reason: String, usable: Int = 0) = Verdict(false, reason, fp, usable)
        if (text.trim().length < MIN_CHARS) return reject("Zu kurz für Übungen (unter $MIN_CHARS Zeichen).")
        val share = functionWordShare(text)
        if (share < MIN_FUNCTION_WORD_SHARE) return reject("Kein zusammenhängender deutscher Text erkannt.")
        val paras = paragraphs(text)
        if (boilerplateShare(paras) > MAX_BOILERPLATE_SHARE) return reject("Vor allem Hinweis-, Abo- oder Werbetext.")
        val usable = ArticleExerciseExtractor.sentences(paras).size
        if (usable < MIN_USABLE_SENTENCES) return reject("Nur $usable übungstaugliche Sätze (mindestens $MIN_USABLE_SENTENCES).", usable)
        if (fp in alreadyAccepted) return reject("Gleicher Text ist schon im Pool.", usable)
        return Verdict(true, "$usable übungstaugliche Sätze.", fp, usable)
    }
}
