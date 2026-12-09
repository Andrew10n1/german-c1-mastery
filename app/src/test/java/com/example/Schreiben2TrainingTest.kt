package com.example

import com.example.data.curriculum.GoetheMockLoader
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/** Standalone Schreiben Teil 2 training tasks (5 Dec 2026, Instinct; +10 on 9 Dec 2026): 28 gap-fill letters, written by Instinct, not human-reviewed. */
class Schreiben2TrainingTest {
    private val dir = listOf("src/main/assets", "app/src/main/assets").map { File(it) }.first { it.isDirectory }
    private val tasks by lazy { GoetheMockLoader.parseSchreiben2Training(File(dir, GoetheMockLoader.SCHREIBEN2_TRAINING_FILE).readText()) }

    @Test fun twentyEightTasksLoadWithTenGapsEach() {
        assertEquals(28, tasks.size)
        assertEquals(28, tasks.map { it.id }.toSet().size)
        tasks.forEach { assertEquals(it.id, 10, it.task.items.size) }
    }

    @Test fun everyGapMarkerAppearsOnceAndEveryItemHasAnAnswer() {
        tasks.forEach { t ->
            assertTrue(t.id, t.task.letter2De.contains("__(0)__"))
            t.task.items.forEach { item ->
                val marker = if (item.n < 10) "__(0${item.n})__" else "__(${item.n})__"
                assertEquals("${t.id} $marker", 1, Regex(Regex.escape(marker)).findAll(t.task.letter2De).count())
                assertTrue("${t.id} gap ${item.n}", item.answers.isNotEmpty() && item.answers.all { it.isNotBlank() })
            }
        }
    }

    @Test fun tasksAreLabelledAsWrittenByInstinct() {
        tasks.forEach {
            assertTrue(it.id, it.task.authorship.contains("Instinct"))
            assertTrue(it.id, it.task.authorship.contains("nicht von Menschen"))
        }
    }

    @Test fun malformedTaskIsSkippedNotTheFile() {
        val json = """{"tasks":[{"id":"bad","instruction":"x"},{"id":"ok","topicDe":"t","instruction":"i","letter_1":"a","letter_2":"b __(01)__","items":[{"n":1,"answer":["x"]}]}]}"""
        assertEquals(listOf("ok"), GoetheMockLoader.parseSchreiben2Training(json).map { it.id })
    }
}
