package com.example

import com.example.data.resource.GermanLearningResource
import com.example.data.resource.GermanResourceFormat
import com.example.domain.engine.AuthenticArticleLessonEngine
import com.example.domain.engine.DailyBeatType
import com.example.domain.engine.SessionPhase
import com.example.domain.model.AuthenticListeningMission
import com.example.domain.model.C1Pillar
import com.example.domain.model.C1QuizItem
import com.example.domain.model.C1SkillDomain
import com.example.domain.model.ContextTrack
import com.example.domain.model.ErrorArchetype
import com.example.domain.model.VisualDiagramType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Article track of the Authentic Learning Session engine: deterministic
 * five-beat cycle (Entdecken → Verstehen → Hören → Produzieren → Verfeinern)
 * anchored on one authentic article source per day.
 */
class AuthenticArticleLessonEngineTest {

    private fun resource(
        id: String,
        format: GermanResourceFormat = GermanResourceFormat.ARTICLE,
        preferOriginal: Boolean = false,
        skills: Set<C1SkillDomain> = setOf(C1SkillDomain.READING)
    ) = GermanLearningResource(
        id = id,
        title = "Beitrag $id",
        sourceName = "Quelle-$id",
        url = "https://example.de/$id",
        format = format,
        summaryDe = "Zusammenfassung $id",
        publishedAt = null,
        relatedSkills = skills,
        accessNoteDe = "Öffentlich zugänglich",
        roleDe = "Rolle $id",
        sessionUseDe = "Nutzung $id",
        preferOriginal = preferOriginal
    )

    private fun probe(id: String) = C1QuizItem(
        id = id,
        pillar = C1Pillar.SATZGEFUEGE,
        difficulty = 3,
        archetype = ErrorArchetype.WORD_ORDER_KLAMMER,
        promptDe = "Frage $id",
        contextSnippet = "Kontext $id",
        options = listOf("a", "b", "c", "d"),
        correctIndex = 1,
        visualDiagram = VisualDiagramType.SENTENCE_BRACKET_ARCH,
        explanationDe = "Erklärung",
        explanationEn = "Explanation",
        trapNote = "Falle"
    )

    private fun mission(id: String, pillar: C1Pillar) = AuthenticListeningMission(
        id = id,
        title = "Hörbeitrag $id",
        sourceName = "Deutschlandfunk",
        sourceType = "PODCAST",
        podcastFeedId = "dlf",
        externalUrl = "https://example.de/$id",
        audioUrl = "https://example.de/$id.mp3",
        segmentStartSec = 0,
        segmentEndSec = 300,
        contextTrack = ContextTrack.GENERAL,
        mappedPillar = pillar,
        difficulty = "C1.1",
        goetheExamPartTag = "",
        listeningMissionDe = "Hören und zusammenfassen.",
        keyCollocationsToCatch = listOf("in Betracht ziehen", "Rechnung tragen"),
        spokenFeaturesNoteDe = "Natürliche Reduktionen.",
        comprehensionProbes = listOf(probe("${id}_q1")),
        speakingReactionPromptDe = "Reagieren Sie.",
        writingTransferPromptDe = "Übertragen Sie schriftlich.",
        transcriptDe = "Transkript $id",
        transcriptEn = "Transcript $id",
        transcriptOrigin = "PUBLISHER",
        publishedAt = 0L
    )

    private val articles = listOf(
        resource("a1"), resource("a2"), resource("a3"), resource("a4")
    )
    private val missions = listOf(
        mission("m1", C1Pillar.SATZGEFUEGE),
        mission("m2", C1Pillar.KONJUNKTIV),
        mission("m3", C1Pillar.NOMINALISIERUNG)
    )

    @Test
    fun `preferOriginal and non-article sources are never selected`() {
        val locked = resource("locked", preferOriginal = true)
        val video = resource("vid", format = GermanResourceFormat.VIDEO)
        val podcast = resource("pod", format = GermanResourceFormat.PODCAST)
        val pick = AuthenticArticleLessonEngine.selectArticle(
            listOf(locked, video, podcast), setOf(C1SkillDomain.READING), 20780L
        )
        assertNull(pick)
    }

    @Test
    fun `selection is deterministic per day and rotates across days`() {
        val day1 = AuthenticArticleLessonEngine.selectArticle(articles, emptySet(), 20780L)
        val day1Again = AuthenticArticleLessonEngine.selectArticle(articles, emptySet(), 20780L)
        assertEquals(day1!!.id, day1Again!!.id)
        val picks = (20780L..20785L).mapNotNull {
            AuthenticArticleLessonEngine.selectArticle(articles, emptySet(), it)?.id
        }.toSet()
        assertTrue("One week should surface more than one article", picks.size > 1)
    }

    @Test
    fun `sunday has no new article lesson`() {
        // 20786 = Sunday 2026-11-29
        val plan = AuthenticArticleLessonEngine.todaysLesson(
            articles, missions, setOf(C1SkillDomain.RETENTION), emptySet(), 20786L
        )
        assertNull(plan)
        assertFalse(AuthenticArticleLessonEngine.articleTrackOwnsDay(20786L))
    }

    @Test
    fun `listening focus days belong to the mission track`() {
        // 20781 = Tuesday 2026-11-24 (Hören), 20785 = Saturday 2026-11-28 (Immersion)
        assertFalse(AuthenticArticleLessonEngine.articleTrackOwnsDay(20781L))
        assertFalse(AuthenticArticleLessonEngine.articleTrackOwnsDay(20785L))
        // 20780 = Monday 2026-11-23 (Lesen & Wortschatz)
        assertTrue(AuthenticArticleLessonEngine.articleTrackOwnsDay(20780L))
    }

    @Test
    fun `assembled lesson carries the seven-beat cycle`() {
        val plan = AuthenticArticleLessonEngine.assemble(articles.first(), missions.first(), emptySet(), 20780L)
        assertEquals(7, plan.beats.size)
        assertEquals(listOf(0, 1, 2, 3, 4, 5, 6), plan.beats.map { it.authenticLessonStageOrdinal })
        assertEquals(7, plan.beats.map { it.authenticLessonStageId }.toSet().size)
        assertEquals(46, plan.beats.sumOf { it.estimatedMinutes })
        assertTrue(plan.beats.all { it.authenticLessonId == plan.beats.first().authenticLessonId })
        assertEquals(
            listOf(
                SessionPhase.DISCOVER,
                SessionPhase.INPUT,
                SessionPhase.LANGUAGE,
                SessionPhase.LISTEN,
                SessionPhase.PRODUCE,
                SessionPhase.REFINE,
                SessionPhase.RETAIN
            ),
            plan.beats.map { it.sessionPhase }
        )
        val types = plan.beats.map { it.beatType }
        assertTrue(DailyBeatType.NATIVE_MEDIA_IMMERSION in types)
        assertEquals(2, types.count { it == DailyBeatType.SPONTANEOUS_SPEAKING })
    }

    @Test
    fun `understand beat keeps the extraction honesty notice and source link`() {
        val plan = AuthenticArticleLessonEngine.assemble(articles.first(), missions.first(), emptySet(), 20780L)
        val understand = plan.beats[1]
        val prompt = understand.adaptiveProductionPrompts.first()
        assertEquals(C1SkillDomain.READING, prompt.skill)
        assertTrue(prompt.contextDe.contains("Bilder, Tabellen oder interaktive Elemente können fehlen"))
        assertEquals("https://example.de/a1", prompt.sourceResourceUrl)
        assertEquals("a1", prompt.sourceResourceId)
        assertTrue(prompt.instructionDe.contains("Kernaussage"))
    }

    @Test
    fun `listen beat never claims to belong to the article`() {
        val plan = AuthenticArticleLessonEngine.assemble(articles.first(), missions.first(), emptySet(), 20780L)
        val listen = plan.beats[3]
        assertEquals(missions.first().id, listen.authenticListeningMission?.id)
        assertEquals(1, listen.quizProbes.size)
        assertTrue(listen.controllerReason.contains("eigenständiger Beitrag"))
        assertTrue(listen.adaptiveProductionPrompts.first().contextDe.contains("keine Abschrift zum Artikel"))
        assertFalse(listen.controllerReason.contains("zum Artikel passend"))
    }

    @Test
    fun `produce beat carries a spontaneous challenge follow-up`() {
        val plan = AuthenticArticleLessonEngine.assemble(articles.first(), missions.first(), emptySet(), 20780L)
        val produce = plan.beats[4]
        val instruction = produce.adaptiveProductionPrompts.first().instructionDe
        assertTrue(instruction.contains("Gegenfrage"))
        assertTrue(instruction.contains("ohne Vorbereitung"))
        assertEquals(articles.first().id, produce.adaptiveProductionPrompts.first().sourceResourceId)
    }

    @Test
    fun `refine beat activates mission collocations and saved words`() {
        val plan = AuthenticArticleLessonEngine.assemble(articles.first(), missions.first(), emptySet(), 20780L)
        val refine = plan.beats[5]
        val prompt = refine.adaptiveProductionPrompts.first()
        assertTrue(prompt.contextDe.contains("in Betracht ziehen"))
        assertTrue(prompt.contextDe.contains("gespeichert"))
        assertTrue(prompt.instructionDe.contains("offiziellen E-Mail"))
        assertEquals(articles.first().id, prompt.sourceResourceId)
    }

    @Test
    fun `lesson works without a paired mission`() {
        val plan = AuthenticArticleLessonEngine.assemble(articles.first(), null, emptySet(), 20780L)
        assertEquals(6, plan.beats.size)
        assertNull(plan.pairedMissionId)
        val refine = plan.beats.first { it.authenticLessonStageOrdinal == SessionPhase.REFINE.ordinal }
        assertFalse(refine.adaptiveProductionPrompts.first().contextDe.contains("Zielkollokationen aus dem Hörbeitrag"))
    }

    @Test
    fun `article-only journey uses phase ordinals and one source across every stage`() {
        val article = articles.first()
        val plan = AuthenticArticleLessonEngine.assemble(article, null, emptySet(), 20780L)
        assertEquals(listOf(0, 1, 2, 4, 5, 6), plan.beats.map { it.authenticLessonStageOrdinal })
        assertEquals(
            listOf(
                SessionPhase.DISCOVER,
                SessionPhase.INPUT,
                SessionPhase.LANGUAGE,
                SessionPhase.PRODUCE,
                SessionPhase.REFINE,
                SessionPhase.RETAIN
            ),
            plan.beats.map { it.sessionPhase }
        )
        assertTrue(plan.beats.all {
            it.adaptiveProductionPrompts.first().sourceResourceId == article.id
        })
        assertTrue(plan.beats.all { it.authenticLessonId == plan.beats.first().authenticLessonId })
        assertEquals(38, plan.beats.sumOf { it.estimatedMinutes })
    }

    @Test
    fun `weak pillar steers the paired mission`() {
        val pick = AuthenticArticleLessonEngine.selectPairedMission(
            missions, articles.first(), emptySet(), setOf(C1Pillar.KONJUNKTIV), 20780L
        )
        assertEquals(C1Pillar.KONJUNKTIV, pick!!.mappedPillar)
    }

    @Test
    fun `no eligible articles means no plan`() {
        val plan = AuthenticArticleLessonEngine.todaysLesson(
            listOf(resource("locked", preferOriginal = true)),
            missions, setOf(C1SkillDomain.READING), emptySet(), 20780L
        )
        assertNull(plan)
    }

    @Test
    fun `article image propagates to article-anchored beats with credit defaulting to source name`() {
        val withImage = resource("img").copy(imageUrl = "https://example.de/img/teaser.jpg")
        val plan = AuthenticArticleLessonEngine.assemble(withImage, missions.first(), emptySet(), 20780L)
        val staged = plan.beats.filter { it.authenticLessonStageId != null }
        assertTrue(staged.isNotEmpty())
        val articleBeats = staged.filter { it.beatType != DailyBeatType.NATIVE_MEDIA_IMMERSION }
        assertTrue(articleBeats.isNotEmpty())
        articleBeats.forEach {
            assertEquals("https://example.de/img/teaser.jpg", it.anchorImageUrl)
            assertEquals("Quelle-img", it.anchorImageCreditDe)
        }
        // The listening beat is anchored to the mission's own source, so it
        // must not wear the article's image (honest attribution); the
        // renderer falls back to the icon band.
        staged.filter { it.beatType == DailyBeatType.NATIVE_MEDIA_IMMERSION }.forEach {
            assertNull(it.anchorImageUrl)
            assertNull(it.anchorImageCreditDe)
        }
    }

    @Test
    fun `no article image means no anchor image and no credit`() {
        val plan = AuthenticArticleLessonEngine.assemble(articles.first(), missions.first(), emptySet(), 20780L)
        plan.beats.forEach {
            assertNull(it.anchorImageUrl)
            assertNull(it.anchorImageCreditDe)
        }
    }

    @Test
    fun `busy day compresses the lesson to a 20 minute listening-speaking-retrieval core`() {
        val plan = AuthenticArticleLessonEngine.assemble(
            articles.first(), missions.first(), emptySet(), 20780L, busyDay = true
        )
        // Doc: busy days preserve listening, speaking and vocabulary retrieval
        // first - the visual-discovery and full-reading beats drop out.
        assertEquals(3, plan.beats.size)
        assertTrue(plan.beats.none { it.beatType == DailyBeatType.SPONTANEOUS_SPEAKING && it.authenticLessonStageOrdinal == 0 })
        assertTrue(plan.beats.sumOf { it.estimatedMinutes } <= 20)
        assertTrue(plan.beats.any { it.beatType == DailyBeatType.NATIVE_MEDIA_IMMERSION })
        plan.beats.forEach {
            assertTrue(it.controllerReason.startsWith("Kurztag-Version"))
        }
        // Stage ordinals stay stable so renderer and store keys do not shift.
        assertEquals(listOf(3, 4, 5), plan.beats.map { it.authenticLessonStageOrdinal })
    }

    @Test
    fun `source role without trailing punctuation renders as a terminated sentence`() {
        // Fixture roleDe is "Rolle <id>" with no period; the context line must
        // not concatenate with the following sentence on screen.
        val plan = AuthenticArticleLessonEngine.assemble(articles.first(), missions.first(), emptySet(), 20780L)
        val discover = plan.beats.first { it.authenticLessonStageOrdinal == 0 }
        val context = discover.adaptiveProductionPrompts.first().contextDe
        assertTrue(context.contains("Rolle a1. Den vollständigen Beitrag"))
    }

    @Test
    fun `different days produce different beat ids`() {
        val a = AuthenticArticleLessonEngine.assemble(articles.first(), missions.first(), emptySet(), 20780L)
        val b = AuthenticArticleLessonEngine.assemble(articles.first(), missions.first(), emptySet(), 20781L)
        assertNotEquals(a.beats.first().id, b.beats.first().id)
    }
}
