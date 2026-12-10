package com.example.data.curriculum

import android.content.Context
import android.util.Log
import org.json.JSONObject

/**
 * Real Schreiben model texts with provenance (10 Dec 2026, owner directive item 7b).
 *
 * Every text is taken verbatim from a real, linked source; edits against the source are declared in
 * [SchreibenModelltext.editsDe]. Licence and attribution are recorded per text so a later public
 * build can re-check each item. Honesty rules are enforced here: a text without a licence, without
 * an https source, with an unknown genre or with undeclared status is dropped and listed in
 * [SchreibenModelltexteReal.skipped].
 */
data class SchreibenModelltext(
    val id: String,
    /** One of [GENRES]: leserbrief, eroerterung, gutachten. */
    val genre: String,
    val titleDe: String,
    val topicDe: String,
    val textDe: String,
    val authorDe: String,
    val sourceDe: String,
    val sourceUrl: String,
    val publishedOn: String,
    val retrievedOn: String,
    val licenseName: String,
    val licenseNoteDe: String,
    val attributionDe: String,
    /** "" when the text is verbatim; otherwise says exactly what was changed. */
    val editsDe: String,
    val examFitDe: String
)

data class SchreibenModelltexteReal(
    val noticeDe: String,
    val reviewStatus: String,
    val texts: List<SchreibenModelltext>,
    /** "id: reason" for every text the parser refused. Empty for a healthy asset. */
    val skipped: List<String>
) {
    companion object {
        val EMPTY = SchreibenModelltexteReal("", "", emptyList(), emptyList())
        val GENRES = setOf("leserbrief", "eroerterung", "gutachten")
    }

    fun byGenre(genre: String): List<SchreibenModelltext> = texts.filter { it.genre == genre }
}

object SchreibenModelltexteRealLoader {
    private const val TAG = "SchreibenModelltexte"
    const val FILE = "c1_schreiben_modelltexte_real.json"
    private val DATE = Regex("^\\d{4}-\\d{2}(-\\d{2})?$")

    fun load(context: Context?): Result<SchreibenModelltexteReal> {
        if (context == null) return Result.failure(IllegalStateException("no context"))
        return runCatching {
            val raw = context.assets.open(FILE).bufferedReader().use { it.readText() }
            parse(JSONObject(raw))
        }.onFailure { runCatching { Log.w(TAG, "$FILE unusable: ${it.message}") } }
    }

    fun parse(root: JSONObject): SchreibenModelltexteReal {
        val skipped = mutableListOf<String>()
        val texts = mutableListOf<SchreibenModelltext>()
        val arr = root.optJSONArray("texts")
        if (arr != null) for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            runCatching { parseText(o, texts.map { it.id }.toSet()) }
                .onSuccess { texts += it }
                .onFailure { skipped += "${o.optString("id", "?")}: ${it.message}" }
        }
        skipped.forEach { runCatching { Log.w(TAG, "skipped $it") } }
        return SchreibenModelltexteReal(
            root.optString("noticeDe"),
            root.optString("reviewStatus"),
            texts,
            skipped
        )
    }

    private fun JSONObject.optNonBlank(key: String): String? =
        if (isNull(key)) null else optString(key).trim().takeIf { it.isNotEmpty() }

    private fun parseText(o: JSONObject, seenIds: Set<String>): SchreibenModelltext {
        val id = o.getString("id").trim()
        require(id.isNotEmpty()) { "empty id" }
        require(id !in seenIds) { "duplicate id" }
        val genre = o.getString("genre").trim()
        require(genre in SchreibenModelltexteReal.GENRES) { "unknown genre $genre" }
        val text = o.getString("textDe").trim()
        require(text.length in 200..8000) { "textDe length out of range" }
        val sourceUrl = o.getString("sourceUrl").trim()
        require(sourceUrl.startsWith("https://")) { "sourceUrl must be https" }
        val licenseName = o.optNonBlank("licenseName") ?: error("licenseName missing")
        val licenseNote = o.optNonBlank("licenseNoteDe") ?: error("licenseNoteDe missing")
        if (licenseName == "Alle Rechte vorbehalten") {
            require(licenseNote.contains("öffentlich", ignoreCase = true)) {
                "all-rights-reserved texts must record the public-version consequence"
            }
        }
        val attribution = o.optNonBlank("attributionDe") ?: error("attributionDe missing")
        val author = o.optNonBlank("authorDe") ?: error("authorDe missing")
        require(attribution.contains(author.substringBefore(","))) { "attribution must name the author" }
        val published = o.optNonBlank("publishedOn") ?: error("publishedOn missing")
        val retrieved = o.optNonBlank("retrievedOn") ?: error("retrievedOn missing")
        require(DATE.matches(published) && DATE.matches(retrieved)) { "dates must be yyyy-MM or yyyy-MM-dd" }
        require(retrieved >= published) { "retrievedOn before publishedOn" }
        return SchreibenModelltext(
            id = id,
            genre = genre,
            titleDe = o.optNonBlank("titleDe") ?: error("titleDe missing"),
            topicDe = o.optNonBlank("topicDe") ?: error("topicDe missing"),
            textDe = text,
            authorDe = author,
            sourceDe = o.optNonBlank("sourceDe") ?: error("sourceDe missing"),
            sourceUrl = sourceUrl,
            publishedOn = published,
            retrievedOn = retrieved,
            licenseName = licenseName,
            licenseNoteDe = licenseNote,
            attributionDe = attribution,
            editsDe = o.optString("editsDe").trim(),
            examFitDe = o.optNonBlank("examFitDe") ?: error("examFitDe missing")
        )
    }
}
