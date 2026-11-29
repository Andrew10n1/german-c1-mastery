package com.example.domain.engine

import com.example.data.local.AppDatabase
import com.example.data.local.ContentAssetEntity
import com.example.data.local.ContentAssetDao
import com.example.data.resource.GermanLearningResource
import com.example.domain.model.C1SkillDomain
import org.json.JSONArray
import org.json.JSONObject

/**
 * Applies the ContentAssetPipeline to the durable asset library.
 *
 * The library is append-only in stage terms: a source discovered once is
 * extracted, mapped, validated and then reused by every following session
 * that fits its objectives. Sessions record usage instead of generating
 * disposable replacements.
 */
class ContentAssetStore(private val dao: ContentAssetDao, private val now: () -> Long = System::currentTimeMillis) {

    /** Runs discovery -> READY for one resource. Returns true when the asset is reusable. */
    suspend fun ingest(
        resource: GermanLearningResource,
        bodyText: String?,
        focusSkills: Set<C1SkillDomain>
    ): ContentAssetEntity? {
        if (!ContentAssetPipeline.discover(resource)) return null
        val sourceUrl = resource.url
        val assetId = ContentAssetPipeline.assetId(resource)
        val extraction = ContentAssetPipeline.extract(resource, bodyText)
        val objectives = ContentAssetPipeline.mapObjectives(extraction, resource, focusSkills)
        val validation = ContentAssetPipeline.validate(extraction, objectives, resource)
        val stage = if (validation.approved) ContentAssetPipeline.Stage.READY else ContentAssetPipeline.Stage.VALIDATED
        val t = now()
        val existing = dao.byUrl(sourceUrl)
        if (existing != null && existing.stage == ContentAssetPipeline.Stage.READY.name) {
            // A ready asset is never re-validated into a different state.
            return existing
        }
        if (existing == null) {
            dao.upsert(
                ContentAssetEntity(
                    sourceUrl = sourceUrl, assetId = assetId, kind = extraction.kind.name,
                    title = resource.title, sourceName = resource.sourceName,
                    stage = ContentAssetPipeline.Stage.DISCOVERED.name,
                    extractionJson = "", objectivesJson = "", tasksJson = "", validationJson = "",
                    qualityScore = 0, qualityState = ContentAssetPipeline.QualityState.PENDING.name,
                    usageCount = 0, lastUsedAt = 0, discoveredAt = t, updatedAt = t
                )
            )
        }
        dao.advance(
            sourceUrl = sourceUrl, stage = stage.name,
            extractionJson = JSONObject()
                .put("titleDe", extraction.titleDe)
                .put("summaryDe", extraction.summaryDe)
                .put("contextDe", extraction.contextDe)
                .put("wordCount", extraction.wordCount)
                .toString(),
            objectivesJson = JSONObject()
                .put("skillDomains", JSONArray(objectives.skillDomains))
                .put("vocabulary", JSONArray(objectives.vocabulary))
                .put("taskKinds", JSONArray(objectives.taskKinds))
                .toString(),
            tasksJson = JSONArray(objectives.taskKinds).toString(),
            validationJson = JSONObject()
                .put("approved", validation.approved)
                .put("score", validation.score)
                .put("checks", JSONArray(validation.checks.map { c -> JSONObject().put("id", c.id).put("passed", c.passed).put("detailDe", c.detailDe) }))
                .toString(),
            qualityScore = validation.score,
            qualityState = if (validation.approved) ContentAssetPipeline.QualityState.APPROVED.name
            else ContentAssetPipeline.QualityState.REJECTED.name,
            now = t
        )
        return dao.byUrl(sourceUrl)
    }

    /** Records that a session actually used an asset (once per asset and day). */
    suspend fun recordUsage(asset: ContentAssetEntity, epochDay: Long, sessionKind: String): Boolean =
        dao.recordUsage(asset, epochDay, sessionKind, now())

    suspend fun reusableFor(focusSkills: Set<C1SkillDomain>): List<ContentAssetEntity> {
        val ready = dao.reusable()
        if (focusSkills.isEmpty()) return ready
        return ready.filter { asset ->
            // D31 (29 Nov 2026): skill matching used to be a substring search
            // over the serialized objectivesJson — a skill name appearing
            // inside another string value (a vocabulary item, task text)
            // false-positived the asset as relevant for a skill it was never
            // mapped to. Parse the skillDomains array and match against the
            // parsed set; malformed JSON matches nothing.
            val domains = runCatching {
                JSONObject(asset.objectivesJson).optJSONArray("skillDomains")
                    ?.let { arr -> (0 until arr.length()).map { arr.optString(it) }.toSet() }
                    ?: emptySet()
            }.getOrDefault(emptySet())
            focusSkills.any { it.name in domains }
        }
    }
}
