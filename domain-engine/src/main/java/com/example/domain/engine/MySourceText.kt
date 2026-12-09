package com.example.domain.engine

import java.net.URI
import java.util.Locale

/**
 * "Meine Quellen" (8 Dec 2026): pure rules for text the learner pastes or fetches from their own link.
 * Nothing here calls a network or a model: cleaning, paragraph split, a stopword-ratio language check and
 * URL screening. The https/public-host safety of the actual fetch stays in PublicLearningSourceFetch.
 */
object MySourceText {
    const val MIN_WORDS = 40
    const val MAX_CHARS = 60_000
    const val MAX_URL_LENGTH = 2000
    const val MAX_TITLE_CHARS = 80

    sealed interface UrlCheck {
        data class Ok(val url: String, val host: String) : UrlCheck
        data class Bad(val messageDe: String) : UrlCheck
    }

    sealed interface Verdict {
        data class Ok(val words: Int, val germanShare: Double) : Verdict
        data class TooShort(val words: Int) : Verdict
        data object NotGerman : Verdict
    }

    /** One input line, no whitespace, that starts like a link: treated as a URL rather than as text. */
    fun looksLikeUrl(input: String): Boolean {
        val t = input.trim()
        if (t.isEmpty() || t.any { it.isWhitespace() }) return false
        return t.startsWith("http://", true) || t.startsWith("https://", true) || t.startsWith("www.", true)
    }

    fun checkUrl(input: String): UrlCheck {
        var t = input.trim()
        if (t.startsWith("www.", true)) t = "https://$t"
        if (t.length > MAX_URL_LENGTH) return UrlCheck.Bad("Der Link ist zu lang.")
        if (t.startsWith("http://", true)) {
            return UrlCheck.Bad("Nur https-Links werden geladen. Bitte den Link mit https:// verwenden.")
        }
        if (!t.startsWith("https://", true)) return UrlCheck.Bad("Das sieht nicht wie ein https-Link aus.")
        val uri = try { URI(t) } catch (e: Exception) { return UrlCheck.Bad("Der Link ist ungültig.") }
        val host = uri.host?.lowercase(Locale.ROOT)
        if (host.isNullOrBlank() || !host.contains('.')) return UrlCheck.Bad("Der Link ist ungültig.")
        if (uri.userInfo != null) return UrlCheck.Bad("Links mit Benutzername oder Passwort werden nicht geladen.")
        if (uri.port != -1 && uri.port != 443) return UrlCheck.Bad("Nur der Standard-Port 443 wird geladen.")
        return UrlCheck.Ok(t, host.removePrefix("www."))
    }

    /** Result of [prepare]: cleaned text plus whether it was cut at [MAX_CHARS]. */
    data class Cleaned(val text: String, val truncated: Boolean)

    /** Unifies line breaks, drops control and zero-width characters, collapses runs of blanks, caps the length at a paragraph. */
    fun prepare(raw: String): Cleaned {
        val cleaned = raw.replace("\r\n", "\n").replace('\r', '\n').replace(' ', ' ')
            .filter { c -> c == '\n' || c == '\t' || (!c.isISOControl() && c !in ZERO_WIDTH) }
            .lines().joinToString("\n") { it.replace(Regex("[ \\t]+"), " ").trim() }
            .replace(Regex("\n{3,}"), "\n\n").trim()
        if (cleaned.length <= MAX_CHARS) return Cleaned(cleaned, false)
        val cut = cleaned.substring(0, MAX_CHARS)
        val at = cut.lastIndexOf("\n\n").takeIf { it > MAX_CHARS / 2 } ?: cut.lastIndexOf(' ').takeIf { it > 0 } ?: MAX_CHARS
        return Cleaned(cut.substring(0, at).trim(), true)
    }

    /**
     * Blank-line separated blocks; a text without blank lines is split per line. A leading "## " (the heading mark that
     * NativeArticleRepository leaves in extracted articles) is dropped.
     */
    fun paragraphs(text: String): List<String> {
        val blocks = text.split(Regex("\n{2,}")).map { it.trim() }.filter { it.isNotEmpty() }
        val parts = if (blocks.size == 1 && blocks[0].contains('\n')) {
            blocks[0].split('\n').map { it.trim() }.filter { it.isNotEmpty() }
        } else blocks
        return parts.map { it.removePrefix("## ").trim() }.filter { it.isNotEmpty() }
    }

    fun wordCount(text: String): Int = tokens(text).size

    /**
     * Stopword-ratio check. German passes when at least 15 % of the words are common German function words (at least 6 distinct)
     * and that share is clearly above the English one. Short texts are reported as too short before the language is judged.
     */
    fun assess(text: String): Verdict {
        val words = tokens(text)
        if (words.size < MIN_WORDS) return Verdict.TooShort(words.size)
        val de = words.count { it in GERMAN_STOPWORDS }
        val deDistinct = words.filter { it in GERMAN_STOPWORDS }.toSet().size
        val en = words.count { it in ENGLISH_STOPWORDS }
        val deShare = de.toDouble() / words.size
        val enShare = en.toDouble() / words.size
        val isGerman = deShare >= 0.15 && deDistinct >= 6 && deShare > enShare * 1.5
        return if (isGerman) Verdict.Ok(words.size, deShare) else Verdict.NotGerman
    }

    fun rejectionMessageDe(verdict: Verdict): String? = when (verdict) {
        is Verdict.Ok -> null
        is Verdict.TooShort -> "Der Text ist zu kurz (${verdict.words} Wörter). Für Übungen braucht Sonare mindestens $MIN_WORDS Wörter."
        Verdict.NotGerman -> "Dieser Text scheint nicht auf Deutsch zu sein. Meine Quellen nimmt nur deutsche Texte."
    }

    /** First non-empty line, shortened at a word boundary; "Eingefügter Text" if nothing usable. */
    fun titleFrom(text: String): String {
        val first = text.lineSequence().map { it.removePrefix("## ").trim() }.firstOrNull { it.isNotEmpty() }
            ?: return "Eingefügter Text"
        if (first.length <= MAX_TITLE_CHARS) return first
        val cut = first.substring(0, MAX_TITLE_CHARS)
        return cut.substring(0, cut.lastIndexOf(' ').takeIf { it > 20 } ?: MAX_TITLE_CHARS).trimEnd(',', ';', ':', '-') + " …"
    }

    private val ZERO_WIDTH = setOf('\u200B', '\u200C', '\u200D', '\u2060', '\uFEFF', '\u00AD')

    private fun tokens(text: String): List<String> =
        Regex("[\\p{L}]+(?:['’-][\\p{L}]+)*").findAll(text).map { it.value.lowercase(Locale.ROOT) }.toList()

    private val GERMAN_STOPWORDS = setOf(
        "der", "die", "das", "den", "dem", "des", "ein", "eine", "einen", "einem", "einer", "eines",
        "und", "oder", "aber", "nicht", "ist", "sind", "war", "waren", "wird", "werden", "wurde", "wurden",
        "hat", "haben", "hatte", "hatten", "sein", "ich", "du", "er", "sie", "es", "wir", "ihr", "mich", "sich",
        "mit", "von", "zu", "zum", "zur", "für", "auf", "an", "im", "in", "am", "auch", "als", "wie", "bei",
        "nach", "über", "aus", "um", "wenn", "dass", "noch", "nur", "so", "dann", "kann", "man", "mehr",
        "sehr", "durch", "vor", "gegen", "ohne", "bis", "diese", "dieser", "dieses", "dies", "weil", "schon"
    )

    private val ENGLISH_STOPWORDS = setOf(
        "the", "and", "of", "to", "in", "is", "are", "was", "were", "it", "that", "this", "with", "for", "on",
        "as", "be", "by", "at", "or", "from", "an", "not", "have", "has", "had", "you", "he", "she", "they",
        "we", "his", "her", "their", "which", "but", "will", "would", "can", "about", "there", "what", "when"
    )
}
