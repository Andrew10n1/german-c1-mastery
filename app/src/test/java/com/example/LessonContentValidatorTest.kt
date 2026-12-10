package com.example

import androidx.test.core.app.ApplicationProvider
import android.content.Context
import com.example.data.curriculum.C1CurriculumRepository
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import com.example.SonareRobolectricTestRunner
import org.robolectric.annotation.Config
import java.util.Locale

/**
 * Lesson content validator (2 Dec 2026, Instinct; spec rows L620/L679 "global bar").
 * Structural only: it cannot judge linguistic quality, which needs a teacher.
 */
@RunWith(SonareRobolectricTestRunner::class)
@Config(sdk = [35])
class LessonContentValidatorTest {
    private val context: Context = ApplicationProvider.getApplicationContext()
    private val units get() = C1CurriculumRepository(context).getAllRepoUnits()

    @Test
    fun everyUnitHasUniqueIdAndTitle() {
        val all = units
        assertTrue("No units loaded", all.isNotEmpty())
        assertTrue("Blank unit id", all.none { it.id.isBlank() })
        assertTrue("Blank unit title", all.none { it.title.isBlank() })
        assertEquals("Duplicate unit ids", all.size, all.map { it.id }.toSet().size)
    }

    @Test
    fun everyUnitCheckQuestionIsAnswerable() {
        units.forEach { unit ->
            val c = unit.content
            assertTrue("Blank check question in ${unit.id}", c.question.isNotBlank())
            assertTrue("Fewer than 2 options in ${unit.id}", c.options.size >= 2)
            assertTrue("Blank option in ${unit.id}", c.options.none { it.isBlank() })
            assertEquals(
                "Duplicate options in ${unit.id}",
                c.options.size,
                c.options.map { it.trim().lowercase(Locale.ROOT) }.toSet().size
            )
            assertTrue("correctOption out of range in ${unit.id}", c.correctOption in c.options.indices)
        }
    }

    @Test
    fun everyListeningQuizQuestionIsAnswerable() {
        units.mapNotNull { it.listeningEpisode }.forEach { episode ->
            episode.quiz.forEach { q ->
                assertTrue("Blank quiz question in ${episode.unitId}", q.question.isNotBlank())
                assertTrue("correctIndex out of range in ${episode.unitId}", q.correctIndex in q.options.indices)
                assertTrue("Blank quiz option in ${episode.unitId}", q.options.none { it.isBlank() })
            }
        }
    }
}
