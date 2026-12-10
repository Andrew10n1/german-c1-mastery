package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.curriculum.C1CurriculumRepository
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import com.example.SonareRobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(SonareRobolectricTestRunner::class)
@Config(sdk = [35])
class RegeneratedBanksIntegrityTest {
    private val context: Context = ApplicationProvider.getApplicationContext()
    private fun repo() = C1CurriculumRepository(context)

    @Test fun speakingBankRetainsPhoneticGuidance() {
        val prompts = repo().getSpeakingPrompts()
        assertTrue("Speaking bank should keep its 12 core prompts plus track prompts", prompts.size >= 12)
        assertEquals(prompts.size, prompts.map { it.id }.toSet().size)
        prompts.forEach { p ->
            assertTrue(p.targetSentence.isNotBlank())
            assertTrue(p.contextBrief.isNotBlank())
            assertTrue(p.phoneticFocusWords.isNotEmpty())
            p.phoneticFocusWords.forEach { w ->
                assertTrue(w.ipa.isNotBlank() && w.tipDe.isNotBlank())
                assertTrue("Focus word not in target: ${w.word}", p.targetSentence.contains(w.word, true))
            }
            assertTrue(p.audioPromptSpeed in 0.7f..1.2f)
        }
    }

    @Test fun assessmentsHaveActualSourcesAndBothProductionModes() {
        val tasks = repo().getAssessmentTasks()
        assertEquals(18, tasks.size)
        assertEquals(tasks.size, tasks.map { it.taskId }.toSet().size)
        tasks.forEach { t ->
            assertTrue(t.sourceReading.length > 200)
            assertTrue(t.sourceListening.contains("keine Audioaufnahme"))
            assertTrue(t.sourceListening.length > 140)
            assertEquals(setOf("SPEAKING", "WRITING"), t.parts.map { it.kind }.toSet())
            assertTrue(t.parts.all { it.rubricDescriptors.size >= 3 })
            assertTrue(t.modelResponse.length > 250)
        }
    }

    @Test fun assessmentWritingPartsReachExistingWritingPool() {
        val r = repo()
        val prompts = r.getWritingPrompts().associateBy { it.id }
        r.getAssessmentTasks().forEach { task ->
            val prompt = prompts["awp_${task.taskId}"]
            assertNotNull(prompt)
            assertTrue(prompt!!.promptDe.contains(task.sourceReading))
            assertTrue(prompt.promptDe.contains(task.sourceListening))
            assertEquals(task.modelResponse, prompt.modelResponse)
            assertTrue(prompt.modelResponse.trim().split(Regex("\\s+")).size >= prompt.minWords)
            assertTrue(prompt.goethePart.isBlank())
        }
    }

    @Test fun dialogueBriefsStayOutsideLearnerPracticePools() {
        val r = repo()
        val briefs = r.getOwnedDialogueBriefsForAudit()
        assertEquals(7, briefs.size)
        assertTrue(briefs.all { it.speakers.size >= 2 && it.requirements.isNotEmpty() })
        val learnerIds = r.getAllExercises().map { it.id }.toSet() +
            r.getSpeakingPrompts().map { it.id } + r.getWritingPrompts().map { it.id }
        assertTrue(briefs.none { it.id in learnerIds })
    }
}
