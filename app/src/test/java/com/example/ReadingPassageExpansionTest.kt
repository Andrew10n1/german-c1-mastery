package com.example

import androidx.test.core.app.ApplicationProvider
import com.example.data.curriculum.YearExpansionLoader
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import com.example.SonareRobolectricTestRunner
import org.robolectric.annotation.Config

/** Content-depth guard (item 9): the Lesen library must include the expansion pack. */
@RunWith(SonareRobolectricTestRunner::class)
@Config(sdk = [35])
class ReadingPassageExpansionTest {

    @Test
    fun `base pack plus expansion yields at least 12 passages`() {
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        val base = YearExpansionLoader.extractPassagesForTest(context, "c1_reading_passages.json")
        val expanded = YearExpansionLoader.extractPassagesForTest(context, "c1_reading_passages_expansion.json")
        assertEquals("expansion pack must load 4 passages", 4, expanded.size)
        assertTrue(
            "total passages must exceed the base 8",
            base.size + expanded.size >= 12
        )
        assertEquals(
            "passage ids must not collide between packs",
            (base.map { it.id } + expanded.map { it.id }).distinct().size,
            base.size + expanded.size
        )
    }

    @Test
    fun `every expansion passage carries the full task set`() {
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        val expanded = YearExpansionLoader.extractPassagesForTest(context, "c1_reading_passages_expansion.json")
        expanded.forEach { p ->
            assertEquals("6 comprehension tasks per passage", 6, p.comprehensionTasks.size)
            p.comprehensionTasks.forEach { t ->
                assertEquals("4 options per task", 4, t.options.size)
                assertTrue(t.correctIndex in 0..3)
                assertTrue(t.explanation.isNotBlank())
            }
            assertTrue("wordCount matches text", kotlin.math.abs(p.wordCount - p.text.split("\\s+".toRegex()).size) < 30)
        }
    }
}
