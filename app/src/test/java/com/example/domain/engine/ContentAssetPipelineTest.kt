package com.example.domain.engine

import com.example.data.resource.GermanLearningResource
import com.example.data.resource.GermanResourceFormat
import com.example.domain.model.C1SkillDomain
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ContentAssetPipelineTest {

    private fun article(body: String = "") = GermanLearningResource(
        id = "r1",
        title = "Digitalisierung der Verwaltung",
        sourceName = "Deutsche Welle",
        url = "https://example.org/artikel",
        format = GermanResourceFormat.ARTICLE,
        summaryDe = "Wie Behörden digitalisieren.",
        publishedAt = null,
        relatedSkills = setOf(C1SkillDomain.READING, C1SkillDomain.VOCABULARY),
        accessNoteDe = "Frei zugänglich",
        sourceTextContextDe = null,
        podcastFeedId = null
    ).let { it to body.ifEmpty {
        // >= 120 words so the length check passes; repeated content words feed the vocabulary stage.
        ("Die Verwaltung der Digitalisierung bleibt eine Herausforderung, weil die Verwaltung " +
            "Digitalisierung_Prozesse der Ministerien und die Ministerien der Verwaltung langsam " +
            "modernisieren. Herausforderungen der Digitalisierung betreffen jede Verwaltung und " +
            "alle Ministerien, deshalb modernisieren die Ministerien die Verwaltung digital. ") +
            ("Sätze mit weiteren Wörtern folgen hier. ".repeat(20))
    } }

    @Test
    fun `discovery rejects non-https and consume-at-publisher sources`() {
        val (resource, _) = article()
        assertTrue(ContentAssetPipeline.discover(resource))
        assertFalse(
            ContentAssetPipeline.discover(
                resource.copy(url = "http://insecure.example", preferOriginal = true)
            )
        )
    }

    @Test
    fun `extraction counts real words and classifies listening missions`() {
        val (resource, body) = article()
        val articleExtraction = ContentAssetPipeline.extract(resource, body)
        assertEquals(ContentAssetPipeline.Kind.ARTICLE, articleExtraction.kind)
        assertTrue(articleExtraction.wordCount > 120)

        val podcast = resource.copy(format = GermanResourceFormat.PODCAST)
        val missionExtraction = ContentAssetPipeline.extract(podcast, null)
        assertEquals(ContentAssetPipeline.Kind.LISTENING_MISSION, missionExtraction.kind)
        assertEquals(0, missionExtraction.wordCount)
    }

    @Test
    fun `mapping yields objectives, salient vocabulary and task kinds`() {
        val (resource, body) = article()
        val extraction = ContentAssetPipeline.extract(resource, body)
        val objectives = ContentAssetPipeline.mapObjectives(
            extraction, resource, setOf(C1SkillDomain.READING)
        )
        assertTrue(objectives.skillDomains.contains("READING"))
        assertTrue(objectives.vocabulary.isNotEmpty())
        assertTrue(objectives.vocabulary.all { it.length >= 6 })
        assertEquals(5, objectives.taskKinds.size)
    }

    @Test
    fun `validation approves a substantial german article and rejects a stub`() {
        val (resource, body) = article()
        val extraction = ContentAssetPipeline.extract(resource, body)
        val objectives = ContentAssetPipeline.mapObjectives(extraction, resource, emptySet())
        val validation = ContentAssetPipeline.validate(extraction, objectives, resource)
        assertTrue(validation.approved)
        assertEquals(100, validation.score)

        val stub = ContentAssetPipeline.extract(resource, "Zu kurz.")
        val stubValidation = ContentAssetPipeline.validate(
            stub, ContentAssetPipeline.mapObjectives(stub, resource, emptySet()), resource
        )
        assertFalse(stubValidation.approved)
        assertTrue(stubValidation.checks.any { !it.passed && it.id == "length" })
    }

    @Test
    fun `asset json carries the schema and all pipeline stages`() {
        val (resource, body) = article()
        val extraction = ContentAssetPipeline.extract(resource, body)
        val objectives = ContentAssetPipeline.mapObjectives(extraction, resource, emptySet())
        val validation = ContentAssetPipeline.validate(extraction, objectives, resource)
        val json = ContentAssetPipeline.toAssetJson("asset-1", resource, extraction, objectives, validation)
        val parsed = org.json.JSONObject(json)
        assertEquals("a-content-asset/1", parsed.getString("schema"))
        assertEquals("Deutsche Welle", parsed.getString("sourceName"))
        assertEquals(5, parsed.getJSONArray("taskKinds").length())
        assertTrue(parsed.getInt("qualityScore") == 100)
    }

    @Test
    fun `reuse selection prefers the least recently used fitting asset`() {
        val candidates = listOf(9L to "old", 5L to "recent", 1L to "oldest")
        val skills = mapOf(
            "old" to listOf("READING"),
            "recent" to listOf("SPEAKING"),
            "oldest" to listOf("LISTENING")
        )
        assertEquals(
            "old",
            ContentAssetPipeline.pickReusable(candidates, setOf(C1SkillDomain.READING), skills)
        )
        // No fitting asset with the focus skills -> no pick, never a wrong reuse.
        assertEquals(
            null,
            ContentAssetPipeline.pickReusable(candidates, setOf(C1SkillDomain.PRAGMATICS), skills)
        )
        // Empty focus means any asset, ordered by least-recent use.
        assertEquals(
            "oldest",
            ContentAssetPipeline.pickReusable(candidates, emptySet(), skills)
        )
    }
}
