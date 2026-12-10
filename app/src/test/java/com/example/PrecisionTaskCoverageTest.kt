package com.example

import androidx.test.core.app.ApplicationProvider
import android.content.Context
import com.example.data.curriculum.C1CurriculumRepository
import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import com.example.SonareRobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(SonareRobolectricTestRunner::class)
@Config(sdk = [35])
class PrecisionTaskCoverageTest {
    @Test fun allThreeTaskTypesReachTheActualQuizPoolWithBalancedKeys() {
        val context: Context = ApplicationProvider.getApplicationContext()
        val root = JSONObject(context.assets.open("c1_precision_tasks.json").bufferedReader().use { it.readText() })
        val items = root.getJSONArray("items")
        val source = (0 until items.length()).map { items.getJSONObject(it) }
        assertEquals(28, source.size)
        assertEquals(setOf("LUECKENTEXT", "WORTBILDUNG", "PRAEPOSITIONEN"), source.map { it.getString("taskType") }.toSet())
        val actual = C1CurriculumRepository(context).getAllQuizItems().associateBy { it.id }
        source.forEach { task ->
            val loaded = requireNotNull(actual[task.getString("id")])
            assertTrue(loaded.isAiGenerated)
            assertTrue(loaded.contextSnippet.startsWith("KI-generiert"))
            assertEquals(4, loaded.options.distinct().size)
            assertEquals(task.getInt("correctIndex"), loaded.correctIndex)
            assertTrue(loaded.explanationDe.isNotBlank())
        }
        (0..3).forEach { answer -> assertEquals(7, source.count { it.getInt("correctIndex") == answer }) }
    }
    @Test fun visualMicroChecksNoLongerExposeOneAnswerPositionOrALongestAnswerRule() {
        val context: Context = ApplicationProvider.getApplicationContext()
        val root = JSONObject(context.assets.open("c1_repo_bundle.json").bufferedReader().use { it.readText() })
        val decks = root.getJSONObject("visualLessonDecks")
        val checks = decks.keys().asSequence().map { decks.getJSONObject(it).getJSONObject("microCheck") }.toList()
        assertEquals(46, checks.size)
        val positionCounts = (0..2).map { answer -> checks.count { it.getInt("correctIndex") == answer } }
        assertTrue("Unbalanced microCheck answers: $positionCounts", positionCounts.max() - positionCounts.min() <= 1)
        val correctIsLongest = checks.count { check ->
            val options = check.getJSONArray("options")
            options.getString(check.getInt("correctIndex")).length == (0 until options.length()).maxOf { options.getString(it).length }
        }
        assertTrue("The longest answer must not be a reliable shortcut", correctIsLongest < checks.size / 2)
    }

    @Test fun newWritingTextTypesReachTheActualWritingPool() {
        val context: Context = ApplicationProvider.getApplicationContext()
        val prompts = C1CurriculumRepository(context).getWritingPrompts().filter { it.id.startsWith("c1_texttype_") }
        assertEquals(11, prompts.size)
        assertTrue(prompts.any { it.writingType == "FORUMSBEITRAG" })
        assertTrue(prompts.any { it.writingType == "EROERTERUNG" })
        assertTrue(prompts.any { it.writingType == "KOMMENTAR" })
        prompts.forEach {
            assertTrue(it.minWords >= 300)
            assertTrue(it.promptDe.startsWith("KI-generiert"))
            assertTrue(it.modelResponse.contains("kein vollständiger"))
            assertTrue(it.requiredRegister.isNotBlank())
        }
    }

}
