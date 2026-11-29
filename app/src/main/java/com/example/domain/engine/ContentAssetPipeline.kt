package com.example.domain.engine

import com.example.data.resource.GermanLearningResource
import com.example.domain.model.C1SkillDomain
import org.json.JSONObject

/**
 * Authentic-source content pipeline (pure logic, no persistence).
 *
 * DISCOVERED -> EXTRACTED -> MAPPED -> VALIDATED -> READY, one stage per
 * pipeline step in the spec: discovery, extraction/transcription/context,
 * C1 objectives/vocabulary/tasks, native-quality review, then the asset is
 * structured content usable by many sessions. Every step is deterministic
 * and testable; the store applies the results to the database.
 *
 * Reuse rule: a READY asset is never "regenerated" for another session -
 * it is re-selected by least-recent-use, and every use is recorded.
 */
object ContentAssetPipeline {

    enum class Stage { DISCOVERED, EXTRACTED, MAPPED, VALIDATED, READY }

    /** Small projection of the reusable asset library for the Coach's Lernprofil card. */
    data class ContentAssetLibrarySummary(
        val readyCount: Int,
        val assets: List<Entry>
    ) {
        data class Entry(
            val title: String,
            val sourceName: String,
            val qualityScore: Int,
            val usageCount: Int,
            /** Explicit provenance label (Phase 6): authentic source vs AI-generated. */
            val origin: ContentOrigin = ContentOrigin.AI_GENERATED
        )
    }

    /**
     * Clear distinction between authentic source material and AI-generated
     * content (Phase 6). Assets from the discovery pipeline are AUTHENTIC;
     * anything the AI produced wholesale is AI_GENERATED and must never be
     * presented as a real-world source.
     */
    enum class ContentOrigin(val labelDe: String) {
        AUTHENTIC("Echte Quelle"),
        AI_GENERATED("KI-generiert")
    }

    enum class QualityState { PENDING, APPROVED, REJECTED }

    data class Extraction(
        val titleDe: String,
        val summaryDe: String,
        val contextDe: String,
        val wordCount: Int,
        val kind: Kind
    )

    enum class Kind { ARTICLE, LISTENING_MISSION }

    data class Objectives(
        val skillDomains: List<String>,
        val vocabulary: List<String>,
        val taskKinds: List<String>
    )

    data class Validation(
        val approved: Boolean,
        val score: Int,
        val checks: List<Check>
    )

    data class Check(val id: String, val passed: Boolean, val detailDe: String)

    // --- Stage 1: discovery -------------------------------------------------

    /** A discovered candidate; sources that must be consumed at the publisher are excluded. */
    fun discover(resource: GermanLearningResource): Boolean =
        !resource.preferOriginal && resource.url.startsWith("https://")

    // D11 (29 Nov 2026): the id used to be two 32-bit hashes — two different
    // URLs (or the same title on different sites) could collide and share an
    // assetId, merging their usage evidence. It is now the SHA-256 of the URL
    // (the same function AuthenticLessonStore.fingerprint already uses for
    // lesson ids). New assets only: existing rows are keyed by sourceUrl (the
    // @PrimaryKey) and keep their stored assetId — ingest() returns an
    // existing READY row untouched and advance() never rewrites assetId — so
    // old usage rows stay attached to the right asset. No unique index on
    // assetId and no FK usages→assets are added: a migration touching those
    // tables risks failing on shipped databases, and no code deletes assets,
    // so orphan usages cannot arise.
    fun assetId(resource: GermanLearningResource): String =
        "asset-" + AuthenticLessonStore.fingerprint(resource.url)

    // --- Stage 2: extraction -----------------------------------------------

    /**
     * Extraction works on what the source actually provides: the cached body
     * when the reader has one, otherwise the curated source context. Nothing
     * is invented here; a missing body means wordCount 0, not a guess.
     */
    fun extract(resource: GermanLearningResource, bodyText: String?): Extraction {
        val kind = if (resource.format.name == "LISTENING" || resource.format.name == "PODCAST" ||
            resource.format.name == "VIDEO"
        ) Kind.LISTENING_MISSION else Kind.ARTICLE
        val text = (bodyText ?: resource.sourceTextContextDe ?: "").trim()
        return Extraction(
            titleDe = resource.title,
            summaryDe = resource.summaryDe,
            contextDe = text.take(12_000),
            wordCount = text.split(Regex("\\s+")).count { it.isNotEmpty() },
            kind = kind
        )
    }

    // --- Stage 3: C1 mapping ------------------------------------------------

    /**
     * Learning objectives come from the resource's own mapped skills plus
     * salient content words from the extraction (length >= 6, not stopword
     * like). Task kinds follow the session's five-beat cycle.
     */
    fun mapObjectives(
        extraction: Extraction,
        resource: GermanLearningResource,
        focusSkills: Set<C1SkillDomain>
    ): Objectives {
        val skills = (resource.relatedSkills + focusSkills.intersect(resource.relatedSkills))
            .map { it.name }.distinct()
        val stop = setOf("durch", "weil", "damit", "wurde", "haben", "sind", "einem", "eine", " einer", "unter", "über", "after", "about")
        val vocabulary = extraction.contextDe
            .lowercase()
            .replace(Regex("[^a-zäöüß\\s-]"), " ")
            .split(Regex("\\s+"))
            .filter { it.length >= 6 && it !in stop }
            .groupingBy { it }
            .eachCount()
            .filter { it.value >= 2 }
            .keys
            .take(12)
            .sorted()
        val taskKinds = when (extraction.kind) {
            Kind.ARTICLE -> listOf("ENTDECKEN", "VERSTEHEN", "HOEREN", "PRODUZIEREN", "VERFEINERN")
            Kind.LISTENING_MISSION -> listOf("HOEREN", "VERSTEHEN", "PRODUZIEREN", "VERFEINERN")
        }
        return Objectives(skillDomains = skills, vocabulary = vocabulary, taskKinds = taskKinds)
    }

    // --- Stage 4: native-quality review / content validation ----------------

    /**
     * Deterministic review before an asset becomes reusable: real German text,
     * substantial length, provenance, objectives present. Every failed check
     * names itself; nothing subjective is scored.
     */
    fun validate(extraction: Extraction, objectives: Objectives, resource: GermanLearningResource): Validation {
        val checks = listOf(
            Check(
                "provenance", resource.sourceName.isNotBlank() && resource.url.startsWith("https://"),
                "Quelle und URL vorhanden"
            ),
            Check(
                "length", extraction.wordCount >= 120,
                "Mindestumfang (>= 120 Wörter): ${extraction.wordCount}"
            ),
            Check(
                "german", containsGerman(extraction.contextDe),
                "Text enthält deutsche Morphologie (Umlaute/Komposita)"
            ),
            Check(
                "objectives", objectives.skillDomains.isNotEmpty(),
                "C1-Lernziele zugeordnet: ${objectives.skillDomains.size}"
            ),
            Check(
                "tasks", objectives.taskKinds.isNotEmpty(), "Aufgabentypen zugeordnet"
            )
        )
        val score = checks.count { it.passed } * 20
        return Validation(approved = checks.all { it.passed }, score = score, checks = checks)
    }

    private fun containsGerman(text: String): Boolean {
        if (text.isBlank()) return false
        val markers = Regex("[äöüß]|(?:^|\\s)(?:der|die|das|und|ist|nicht|sich|wird|eine?)\\b", RegexOption.IGNORE_CASE)
        return markers.containsMatchIn(text)
    }

    // --- Stage 5: structured reusable payload ("Ä" asset) -------------------

    fun toAssetJson(
        assetId: String,
        resource: GermanLearningResource,
        extraction: Extraction,
        objectives: Objectives,
        validation: Validation
    ): String = JSONObject().apply {
        put("assetId", assetId)
        put("kind", extraction.kind.name)
        put("titleDe", extraction.titleDe)
        put("summaryDe", extraction.summaryDe)
        put("contextDe", extraction.contextDe)
        put("wordCount", extraction.wordCount)
        put("sourceName", resource.sourceName)
        put("sourceUrl", resource.url)
        put("licenceUrl", resource.licenceUrl ?: "")
        put("skillDomains", org.json.JSONArray(objectives.skillDomains))
        put("vocabulary", org.json.JSONArray(objectives.vocabulary))
        put("taskKinds", org.json.JSONArray(objectives.taskKinds))
        put("qualityScore", validation.score)
        put("qualityChecks", org.json.JSONArray(validation.checks.map { c -> JSONObject().put("id", c.id).put("passed", c.passed).put("detailDe", c.detailDe) }))
        put("schema", "a-content-asset/1")
    }.toString()

    /** Reuse selection: least-recently used READY asset that fits the focus skills. */
    fun pickReusable(
        candidates: List<Pair<Long, String>>,
        focusSkills: Set<C1SkillDomain>,
        skillsByAssetId: Map<String, List<String>>
    ): String? = candidates
        .filter { (_, id) ->
            val skills = skillsByAssetId[id].orEmpty()
            focusSkills.isEmpty() || skills.any { focusSkills.any { f -> f.name == it } }
        }
        .minByOrNull { it.first }?.second
}
