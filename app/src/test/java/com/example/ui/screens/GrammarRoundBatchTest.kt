package com.example.ui.screens

import com.example.domain.engine.GrammarPatternStore
import java.io.File
import java.io.IOException
import java.nio.file.Files
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class GrammarRoundBatchTest {
    @Test fun finishedPatternsLandTogetherBeforeAnyObserver() {
        val directory = Files.createTempDirectory("grammar-round").toFile()
        try {
            val observations = mutableListOf<Set<String>>()
            val store = GrammarPatternStore(directory) { _, _, _ -> observations += GrammarPatternStore(directory).load().keys }
            val tally = mapOf("konjunktiv2" to (2 to 3), "praep_genitiv" to (1 to 3))
            val saved = store.recordRoundBatch(tally, 1_800_000_000_000)
            assertEquals(saved, store.load())
            assertEquals(listOf(tally.keys, tally.keys), observations)
            assertTrue(saved.values.all { it.reviews == 1 })
        } finally { directory.deleteRecursively() }
    }

    @Test fun interruptedReplacementKeepsEarlierStateAndDoesNotEmitAnyObservation() {
        val directory = Files.createTempDirectory("grammar-round-failure").toFile()
        try {
            var observations = 0
            val store = GrammarPatternStore(directory) { _, _, _ -> observations++ }
            store.recordRound("konjunktiv2", 2, 3, 1_800_000_000_000)
            val initial = store.load()
            val obstruction = File(directory, GrammarPatternStore.FILE_NAME + ".tmp")
            assertTrue(obstruction.mkdirs())
            val tally = mapOf("konjunktiv2" to (3 to 3), "praep_genitiv" to (1 to 3))
            val error = runCatching { store.recordRoundBatch(tally, 1_800_000_000_001) }.exceptionOrNull()
            assertTrue(error is IOException)
            assertEquals(initial, store.load())
            assertEquals(1, observations)
            assertTrue(obstruction.delete())
            val saved = store.recordRoundBatch(tally, 1_800_000_000_001)
            assertEquals(2, saved.getValue("konjunktiv2").reviews)
            assertEquals(1, saved.getValue("praep_genitiv").reviews)
            assertEquals(3, observations)
        } finally { directory.deleteRecursively() }
    }
}
