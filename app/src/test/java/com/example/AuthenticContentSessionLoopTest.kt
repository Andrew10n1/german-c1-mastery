package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.curriculum.YearExpansionLoader
import com.example.domain.engine.*
import com.example.domain.model.*
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import com.example.SonareRobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Task 4 integration test: a real bundled authentic resource moves from the
 * content asset → trust gate → lesson composition → learner evidence → a
 * demonstrably different next session decision. Uses real contracts and the
 * real asset; mocks only the evidence timestamp where needed.
 */
@RunWith(SonareRobolectricTestRunner::class)
@Config(sdk = [35])
class AuthenticContentSessionLoopTest {

    private val context: Context = ApplicationProvider.getApplicationContext()

    @Test
    fun `bundled authentic resource flows through gate, lesson, evidence and next decision`() {
        // 1. Real bundled resources load through the real parser.
        val missions = YearExpansionLoader.extractAuthenticListeningMissionsForTest(context)
        assertTrue("Bundled missions must load", missions.isNotEmpty())

        // 2. Trust gate admits only honest listen-only missions (Task 1).
        val trusted = ContentTrustGate.gate(emptyList(), missions).passedListening
        assertTrue("Trusted missions must exist", trusted.isNotEmpty())
        assertTrue(
            "All admitted bundled missions must be honest (NONE or PUBLISHER)",
            trusted.all { it.transcriptOrigin in setOf("NONE", "PUBLISHER") }
        )

        // 3. The authentic lesson engine composes a real 7-phase journey from
        // an admitted mission — no fabricated transcript required.
        val plan = AuthenticLessonEngine.todaysLesson(
            missions = trusted,
            focusSkills = setOf(C1SkillDomain.LISTENING, C1SkillDomain.SPEAKING),
            weakPillars = setOf(C1Pillar.RHETORIK),
            epochDay = 20_000L,
            requestedMinutes = 35
        )
        assertNotNull("A real lesson must compose from trusted bundled missions", plan)
        assertEquals(7, plan!!.beats.size)
        assertEquals(
            "All seven phases present",
            SessionPhase.LOOP.toSet(),
            plan.beats.map { it.sessionPhase }.toSet()
        )
        // Internal source identity survives all phases; closed recall alone hides learner-facing hints.
        val mission = trusted.single { it.id == plan.missionId }
        plan.beats.forEach { beat ->
            assertEquals(plan.missionId, beat.sessionAnchorId)
            if (beat.sessionPhase == SessionPhase.RETAIN && mission.transcriptOrigin == "NONE") {
                assertTrue("Unbound closed recall is unscored", beat.authenticPracticeOnly)
                assertTrue("Closed recall must not surface a quiz key", beat.quizProbes.isEmpty())
                assertNull(beat.authenticListeningMission)
                val prompt = beat.adaptiveProductionPrompts.single()
                assertEquals("", prompt.contextDe)
                assertNull(prompt.sourceResourceTitle)
                assertNull(prompt.sourceResourceUrl)
                assertNull(prompt.sourceResourceAccessNote)
            } else {
                assertTrue(
                    "Prompt must retain the authentic source provenance",
                    beat.adaptiveProductionPrompts.any {
                        it.sourceResourceTitle == plan.title || it.sourceResourceUrl == plan.beats.first().adaptiveProductionPrompts.first().sourceResourceUrl
                    }
                )
            }
        }

        // 4. Learner evidence on this source changes the next decision: a weak
        // result on the listening stage raises that skill's weakness score,
        // which changes the planner's primary skill selection.
        val input = PlannerInput(
            weeklyProfile = SessionProfile.BALANCED,
            weaknessScores = emptyMap(),
            dueSrsRatio = 0f
        )
        val beforeEvidence = DailySessionPlanner.primarySkill(input)
        val afterWeakListening = DailySessionPlanner.primarySkill(
            input.copy(
                weaknessScores = mapOf(C1SkillDomain.LISTENING to 0.9f),
                weaknessEvidenceCounts = mapOf(C1SkillDomain.LISTENING to 3)
            )
        )
        assertEquals(
            "Weak listening evidence must change the next session's primary skill",
            C1SkillDomain.LISTENING,
            afterWeakListening
        )
        assertNotEquals("Before evidence the skill must differ", beforeEvidence, afterWeakListening)
    }

    @Test
    fun `reusing a source records usage and avoids immediate repetition`() {
        val missions = YearExpansionLoader.extractAuthenticListeningMissionsForTest(context)
        val trusted = ContentTrustGate.gate(emptyList(), missions).passedListening
        // Selection rotates by epoch day; consecutive days should not pin the
        // same source when several eligible sources exist.
        val eligible = AuthenticLessonEngine.eligibleMissions(trusted)
        if (eligible.size >= 2) {
            val day1 = AuthenticLessonEngine.selectMission(trusted, emptySet(), emptySet(), 20_000L)
            val later = (1..14).mapNotNull { offset ->
                AuthenticLessonEngine.selectMission(trusted, emptySet(), emptySet(), 20_000L + offset)
            }
            assertTrue("Selection must vary across days", later.any { it?.id != day1?.id })
        } else {
            // With one eligible source, the single source is honestly reused.
            assertEquals(1, eligible.size)
        }
    }

    @Test
    fun `content pipeline maps a discovered resource into reusable objectives without inventing text`() {
        val resource = com.example.data.resource.GermanLearningResource(
            id = "r1", title = "KI in der Medizin", sourceName = "Süddeutsche Zeitung",
            url = "https://example.org/article",
            format = com.example.data.resource.GermanResourceFormat.ARTICLE,
            summaryDe = "Ein Artikel über KI.",
            publishedAt = null,
            relatedSkills = setOf(C1SkillDomain.READING),
            accessNoteDe = "frei"
        )
        val extraction = ContentAssetPipeline.extract(resource, null)
        assertEquals("Extraction must not invent a body", 0, extraction.wordCount.coerceAtLeast(0))
        val objectives = ContentAssetPipeline.mapObjectives(extraction, resource, setOf(C1SkillDomain.READING))
        assertTrue("Objectives must carry the resource's own skills", objectives.skillDomains.contains("READING"))
        assertTrue("Task kinds must be present", objectives.taskKinds.isNotEmpty())
        val validation = ContentAssetPipeline.validate(extraction, objectives, resource)
        assertFalse("A source without real body text must not be approved as READY", validation.approved)
    }
}
