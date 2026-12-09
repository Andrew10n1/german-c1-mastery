package com.example.domain.engine

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

/** One saved word as a flashcard, already reduced to plain strings. Source credit always travels with the card. */
data class AnkiCard(
    val front: String,
    val back: String,
    val example: String,
    /** Source title and link, e.g. "Tagesschau (https://...)"; empty only when the word had no source. */
    val sourceCredit: String,
    /** Next FSRS review time in epoch ms, or null when the card was never scheduled. */
    val dueAtMs: Long?,
    val tags: List<String>
)

/**
 * Anki text import (8 Dec 2026): tab-separated, UTF-8 without BOM, with the file headers Anki reads
 * (`#separator:tab`, `#html:false`, `#tags column:6`). Columns: Vorderseite, Rückseite, Beispiel, Quelle, Fällig (FSRS), Tags.
 * A field that contains a tab, a line break or a double quote is wrapped in double quotes with inner quotes doubled, which is what
 * Anki's importer expects. Pure JVM, no Android.
 */
object AnkiExport {
    const val TAGS_COLUMN = 6
    val HEADER_LINES = listOf("#separator:tab", "#html:false", "#tags column:$TAGS_COLUMN")

    fun field(raw: String): String {
        val s = raw.replace("\r\n", "\n").replace('\r', '\n')
        val needsQuotes = s.any { it == '\t' || it == '\n' || it == '"' }
        return if (needsQuotes) "\"" + s.replace("\"", "\"\"") + "\"" else s
    }

    /** Anki tags are space separated, so a space inside one tag becomes an underscore. Blank tags are dropped. */
    fun tag(raw: String): String = raw.trim().replace(Regex("\\s+"), "_")

    fun dueDate(ms: Long?): String {
        if (ms == null) return ""
        val f = SimpleDateFormat("yyyy-MM-dd", Locale.ROOT)
        f.timeZone = TimeZone.getTimeZone("UTC")
        return f.format(Date(ms))
    }

    fun row(c: AnkiCard): String = listOf(
        field(c.front), field(c.back), field(c.example), field(c.sourceCredit), field(dueDate(c.dueAtMs)),
        field(c.tags.map { tag(it) }.filter { it.isNotEmpty() }.distinct().joinToString(" "))
    ).joinToString("\t")

    /** Cards with a blank front are skipped (Anki rejects them); the caller counts them with [exportable]. */
    fun exportable(cards: List<AnkiCard>): List<AnkiCard> = cards.filter { it.front.isNotBlank() }

    fun build(cards: List<AnkiCard>): String = buildString {
        HEADER_LINES.forEach { append(it).append('\n') }
        exportable(cards).forEach { append(row(it)).append('\n') }
    }

    fun fileName(now: Long): String {
        val f = SimpleDateFormat("yyyy-MM-dd", Locale.ROOT)
        return "sonare-wortschatz-${f.format(Date(now))}.tsv"
    }

    fun summaryDe(count: Int): String = if (count == 1) "1 Karte exportiert" else "$count Karten exportiert"
}
