package com.example

import androidx.test.core.app.ApplicationProvider
import android.content.Context
import com.example.data.curriculum.C1CurriculumRepository
import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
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
}
