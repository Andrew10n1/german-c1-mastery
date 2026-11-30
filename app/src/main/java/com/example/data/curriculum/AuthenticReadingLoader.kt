package com.example.data.curriculum

import android.content.Context
import android.util.Log
import com.example.data.resource.GermanLearningResource
import com.example.data.resource.GermanResourceFormat
import com.example.data.resource.ResourceOrigin
import com.example.domain.model.AuthenticAnchorAvailability
import com.example.domain.model.AuthenticReadingAnchor
import com.example.domain.model.AuthenticSourceRef
import com.example.domain.model.C1SkillDomain
import com.example.domain.model.SourceComprehensionItem
import com.example.domain.model.SourceGrammarPattern
import com.example.domain.model.SourceVocabularyItem
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

/**
 * Loads and validates the 46-unit authentic-reading mapping
 * (`assets/c1_authentic_readings.json`, owner directive 1 Dec 2026).
 *
 * Fail-closed throughout:
 * - A missing/unreadable asset yields an empty mapping; every unit then keeps its
 *   current behavior and the UI labels the state honestly instead of crashing.
 * - A structurally invalid entry is dropped with a logged reason; it never
 *   reaches a screen.
 * - Nothing here fabricates source metadata: what the research did not verify
 *   stays UNRESOLVED in the data.
 */
object AuthenticReadingLoader {
    const val ASSET_NAME = "c1_authentic_readings.json"
    private const val TAG = "AuthenticReadingLoader"

    data class LoadReport(
        val anchors: Map<String, AuthenticReadingAnchor>,
        val issues: List<String>
    )

    /** Unit-id -> anchor. Empty when the mapping asset does not exist yet. */
    fun load(context: Context? = null): LoadReport {
        val raw = readAssetOrNull(context, ASSET_NAME)
            ?: return LoadReport(emptyMap(), listOf("$ASSET_NAME not present; mapping pending"))
        return parse(raw)
    }

    /** Parse from a raw JSON string so JVM tests can exercise fixtures directly. */
    fun parse(raw: String): LoadReport {
        val issues = mutableListOf<String>()
        val anchors = mutableMapOf<String, AuthenticReadingAnchor>()
        val root = runCatching { JSONObject(raw) }.getOrElse {
            return LoadReport(emptyMap(), listOf("$ASSET_NAME is not valid JSON: ${it.message}"))
        }
        val arr: JSONArray = root.optJSONArray("units") ?: run {
            issues += "root field 'units' missing"
            return LoadReport(emptyMap(), issues)
        }
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            val unitId = o.optString("unitId").trim()
            if (unitId.isBlank()) {
                issues += "entry $i: missing unitId"
                continue
            }
            val primary = o.optJSONObject("primary")?.let(::parseSourceRef)
            val availability = AuthenticAnchorAvailability.from(o.optString("availability"))
            when {
                availability == AuthenticAnchorAvailability.UNRESOLVED -> {
                    // Explicitly unresolved: allowed, rendered as an honest state.
                    anchors[unitId] = AuthenticReadingAnchor(
                        unitId = unitId,
                        anchorType = o.optString("anchorType", "article"),
                        primary = primary ?: AuthenticSourceRef("", "", ""),
                        availability = availability,
                        summaryDe = o.optString("summaryDe")
                    )
                }
                primary == null || !primary.isStructurallyUsable -> {
                    issues += "$unitId: primary source unusable (title/publisher/https url required)"
                }
                else -> {
                    val fallback = o.optJSONObject("fallback")?.let(::parseSourceRef)
                        ?.takeIf { it.isStructurallyUsable }
                    if (fallback == null && o.optJSONObject("fallback") != null) {
                        issues += "$unitId: fallback dropped (unusable)"
                    }
                    val comprehension = o.optJSONArray("comprehension").toComprehension()
                        .filter { item ->
                            item.isStructurallyValid.also {
                                if (!it) issues += "$unitId: invalid comprehension item dropped (${item.question.take(40)})"
                            }
                        }
                    anchors[unitId] = AuthenticReadingAnchor(
                        unitId = unitId,
                        anchorType = o.optString("anchorType", "article"),
                        primary = primary,
                        fallback = fallback,
                        availability = availability,
                        summaryDe = o.optString("summaryDe"),
                        objectives = o.optJSONArray("objectives").toStringList(),
                        vocabulary = o.optJSONArray("vocabulary").toVocabulary(),
                        grammarPatterns = o.optJSONArray("grammarPatterns").toGrammarPatterns(),
                        comprehension = comprehension,
                        speakingPromptDe = o.optString("speakingPromptDe"),
                        writingPromptDe = o.optString("writingPromptDe"),
                        verifiedAt = o.optString("verifiedAt").takeIf { it.isNotBlank() }
                    )
                }
            }
        }
        return LoadReport(anchors, issues)
    }

    private fun parseSourceRef(o: JSONObject) = AuthenticSourceRef(
        title = o.optString("title"),
        publisher = o.optString("publisher"),
        url = o.optString("url"),
        publishedAt = o.optString("publishedAt").takeIf { it.isNotBlank() },
        wordCount = o.optInt("wordCount", 0)
    )

    private fun JSONArray?.toStringList(): List<String> =
        if (this == null) emptyList() else (0 until length()).mapNotNull { optString(it).takeIf(String::isNotBlank) }

    private fun JSONArray?.toVocabulary(): List<SourceVocabularyItem> =
        if (this == null) emptyList() else (0 until length()).mapNotNull { idx ->
            optJSONObject(idx)?.let {
                SourceVocabularyItem(
                    expression = it.optString("expression"),
                    contextSentenceDe = it.optString("contextSentenceDe"),
                    meaningDe = it.optString("meaningDe"),
                    registerDe = it.optString("registerDe")
                ).takeIf { v -> v.expression.isNotBlank() && v.contextSentenceDe.isNotBlank() }
            }
        }

    private fun JSONArray?.toGrammarPatterns(): List<SourceGrammarPattern> =
        if (this == null) emptyList() else (0 until length()).mapNotNull { idx ->
            optJSONObject(idx)?.let {
                SourceGrammarPattern(it.optString("pattern"), it.optString("exampleDe"))
                    .takeIf { g -> g.pattern.isNotBlank() }
            }
        }

    private fun JSONArray?.toComprehension(): List<SourceComprehensionItem> =
        if (this == null) emptyList() else (0 until length()).mapNotNull { idx ->
            optJSONObject(idx)?.let {
                SourceComprehensionItem(
                    type = it.optString("type").ifBlank { "Verständnis" },
                    question = it.optString("question"),
                    options = it.optJSONArray("options").toStringList(),
                    correctIndex = it.optInt("correctIndex", -1),
                    explanationDe = it.optString("explanationDe")
                )
            }
        }

    /**
     * Bridge into the existing authentic-content pipeline: the anchor becomes a
     * catalog resource that NativeArticleRepository fetches, extracts, caches and
     * fails honestly on — the same reader, vocabulary capture and evidence flow
     * Entdecken already uses. Never a second reader.
     */
    fun toLearningResource(anchor: AuthenticReadingAnchor): GermanLearningResource {
        val source = anchor.primary
        val availabilityNote = when (anchor.availability) {
            AuthenticAnchorAvailability.VERIFIED ->
                "Verlagstext, live geprüft${anchor.verifiedAt?.let { " am $it" } ?: ""}. Wird in der App gelesen."
            AuthenticAnchorAvailability.PARTIAL ->
                "Auszug in der App lesbar; den vollständigen Text gibt es beim Anbieter."
            AuthenticAnchorAvailability.PAYWALLED ->
                "Zugangsbeschränkt beim Anbieter. Kein Auszug in der App; Original und Alternative öffnen."
            AuthenticAnchorAvailability.UNRESOLVED ->
                "Für diese Einheit wird die authentische Quelle noch kuratiert."
        }
        return GermanLearningResource(
            id = resourceIdFor(anchor.unitId),
            title = source.title,
            sourceName = source.publisher,
            url = source.url,
            format = GermanResourceFormat.ARTICLE,
            summaryDe = anchor.summaryDe,
            publishedAt = source.publishedAt,
            relatedSkills = setOf(C1SkillDomain.READING),
            accessNoteDe = availabilityNote,
            origin = ResourceOrigin.CURATED,
            roleDe = "Lektüre-Anker der Einheit",
            // Paywalled sources never get a text-reduced copy: the repository's
            // preferOriginal guard turns them into the honest external-open state.
            preferOriginal = anchor.availability == AuthenticAnchorAvailability.PAYWALLED
        )
    }

    fun resourceIdFor(unitId: String): String = "unit_anchor_$unitId"

    /** Null (not an exception) when the asset does not exist: pre-migration state. */
    private fun readAssetOrNull(context: Context?, fileName: String): String? {
        if (context != null) {
            runCatching {
                return context.assets.open(fileName).bufferedReader().use { it.readText() }
            }.onFailure { Log.i(TAG, "$fileName not in assets: ${it.message}") }
        }
        val candidates = listOf(
            File("app/src/main/assets/$fileName"),
            File("src/main/assets/$fileName"),
            File("/app/applet/app/src/main/assets/$fileName")
        )
        return candidates.firstOrNull { it.exists() }?.readText()
    }
}
