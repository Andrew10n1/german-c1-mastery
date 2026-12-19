package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.domain.alltag.AlltagListening
import com.example.domain.alltag.AlltagPackParser
import com.example.domain.alltag.AlltagProgress
import com.example.domain.lebenstag.LifeDayParser
import com.example.domain.lebenstag.LifeDayPlanner
import com.example.domain.lebenstag.LifeDayProgress
import com.example.domain.lebenstag.LifeDayRecap
import com.example.domain.lebenstag.LifeSceneOutcome
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/** Lebenstage (13 Dec 2026): the days asset, its links into the Alltag packs, and the day planner. */
@RunWith(SonareRobolectricTestRunner::class)
@Config(sdk = [35])
class LifeDaysTest {
    private val context: Context = ApplicationProvider.getApplicationContext()
    private val book by lazy { LifeDayParser.parse(context.assets.open(LifeDayParser.ASSET).bufferedReader().use { it.readText() }) }
    private val lib by lazy { AlltagPackParser.parse(context.assets.open(AlltagPackParser.ASSET).bufferedReader().use { it.readText() }) }

    @Test fun assetHasTheFourDaysOfTheRealWeekAndSaysItIsKiWritten() {
        assertEquals(listOf("schicht", "training", "spieltag", "stuttgart"), book.days.map { it.id })
        assertEquals("ki", book.authorship)
        assertTrue(book.note.contains("KI-geschrieben"))
        assertEquals((1..7).toSet(), book.days.flatMap { it.weekdays }.toSet())
        val ids = book.days.flatMap { d -> d.scenes.map { it.id } }
        assertEquals(ids.size, ids.toSet().size)
    }

    @Test fun everySceneIsPlayableAndLinkedToRealPacks() {
        val situations = lib.packs.flatMap { p -> p.situations.map { it.id } }.toSet()
        val functions = lib.functions.map { it.id }.toSet()
        book.days.forEach { d ->
            assertTrue("${d.id} has a listening break", d.scenes.any { it.isListening })
            assertTrue("${d.id} has at least 5 speaking scenes", d.speakingScenes.size >= 5)
            d.scenes.forEach { s ->
                assertTrue("${s.id} pack", s.pack in AlltagListening.PACK_FEEDS.keys)
                if (!s.isListening) {
                    assertTrue("${s.id} situation ${s.situation}", s.situation in situations)
                    assertTrue("${s.id} functions", s.functions.isNotEmpty() && s.functions.all { it in functions })
                    assertTrue("${s.id} lines", s.lines.size >= 2 && s.lines.all { it.text.isNotBlank() && it.who.isNotBlank() })
                    assertNotNull("${s.id} gist", s.gist)
                    assertTrue("${s.id} task", s.task.isNotBlank() && s.partnerRole.isNotBlank())
                    val targets = LifeDayPlanner.targets(s, lib, { AlltagProgress() }, today = 20_000)
                    assertEquals("${s.id} gets two real phrases", LifeDayPlanner.PHRASES_PER_SCENE, targets.size)
                }
            }
        }
        // Swabian lines (with a Hochdeutsch version) in at least 8 scenes.
        assertTrue(book.days.flatMap { it.scenes }.count { it.hasDialect } >= 8)
    }

    @Test fun suggestedDayMirrorsTheWeekdayAndMovesOnOnceFinished() {
        val none: (String) -> LifeDayProgress = { LifeDayProgress() }
        assertEquals("schicht", LifeDayPlanner.suggested(book, 1, 100, none)?.id)
        assertEquals("training", LifeDayPlanner.suggested(book, 2, 100, none)?.id)
        assertEquals("spieltag", LifeDayPlanner.suggested(book, 6, 100, none)?.id)
        assertEquals("stuttgart", LifeDayPlanner.suggested(book, 7, 100, none)?.id)
        val schicht = book.day("schicht")!!
        val done = LifeDayProgress(schicht.scenes.map { it.id }.toSet(), lastDay = 100, finishedRuns = 1)
        val next = LifeDayPlanner.suggested(book, 1, 100) { if (it == "schicht") done else LifeDayProgress() }
        assertFalse(next?.id == "schicht")
    }

    @Test fun progressResumesTodayRestartsTomorrowAndCountsFinishedRuns() {
        val day = book.day("training")!!
        var p = LifeDayProgress()
        p = LifeDayPlanner.recordScene(p, day, day.scenes[0].id, 50, LifeSceneOutcome.Practiced)
        p = LifeDayPlanner.recordScene(p, day, day.scenes[1].id, 50, LifeSceneOutcome.Practiced)
        assertEquals(2, LifeDayPlanner.resumeIndex(day, p, 50))
        assertEquals(0, LifeDayPlanner.resumeIndex(day, p, 51))
        assertEquals(p, LifeDayProgress.decode(p.encode()))
        day.scenes.drop(2).forEach { p = LifeDayPlanner.recordScene(p, day, it.id, 50, LifeSceneOutcome.Practiced) }
        assertEquals(1, p.finishedRuns)
        // Replaying a finished scene the same day does not count a second run.
        p = LifeDayPlanner.recordScene(p, day, day.scenes[0].id, 50, LifeSceneOutcome.Practiced)
        assertEquals(1, p.finishedRuns)
        // Next day starts fresh.
        p = LifeDayPlanner.recordScene(p, day, day.scenes[0].id, 51, LifeSceneOutcome.Practiced)
        assertEquals(setOf(day.scenes[0].id), p.doneScenes)
    }

    @Test fun handPickedPhrasesExistComeFirstAndMasteredOnesStepAside() {
        book.days.flatMap { it.speakingScenes }.forEach { s ->
            assertTrue("${s.id} has 3+ hand-picked phrases", s.phrases.size >= 3)
            assertEquals("${s.id} phrases all exist in the packs", s.phrases.size, LifeDayPlanner.curated(s, lib).size)
        }
        val scene = book.day("schicht")!!.scenes.first { it.id == "schicht_meister" }
        val first = LifeDayPlanner.targets(scene, lib, { AlltagProgress() }, today = 20_000)
        assertTrue(first.all { it.expression in scene.phrases })
        val mastered = first.map { it.id }.toSet()
        val next = LifeDayPlanner.targets(scene, lib, { if (it in mastered) AlltagProgress(3, 3, 20_000, 20_000) else AlltagProgress() }, today = 20_000)
        assertTrue(next.none { it.id in mastered })
    }

    @Test fun recapCountsOnlyWhatHappened() {
        val day = book.day("spieltag")!!
        val r = LifeDayRecap.of(day, setOf(day.scenes[0].id), replies = 1, phrasesUsed = listOf("a", "a"), gistRight = 1, gistAsked = 2, scores = listOf(40, 80))
        assertEquals(1, r.scenesDone)
        assertEquals(listOf("a"), r.phrasesUsed)
        assertEquals(60, r.averageNaturalness)
        assertEquals(null, LifeDayRecap.of(day, emptySet(), 0, emptyList(), 0, 0, emptyList()).averageNaturalness)
    }

    @Test fun navigatingPastAnUntouchedSceneDoesNotCreatePracticeEvidence() {
        val day = book.days.first()
        val id = day.scenes.first().id
        val legacy = LifeDayProgress.decode("50;3;$id")
        assertEquals(setOf(id), legacy.doneScenes)
        assertTrue(legacy.practiced.isEmpty())
        val skip = LifeDayPlanner.recordScene(LifeDayPlanner.restart(legacy, 50), day, id, 50, LifeSceneOutcome.Skipped)
        assertEquals(setOf(id), skip.skipped)
        assertTrue(skip.practiced.isEmpty())
        assertEquals(1, LifeDayPlanner.resumeIndex(day, skip, 50))
        val actual = LifeDayPlanner.recordScene(skip, day, id, 50, LifeSceneOutcome.Practiced)
        assertEquals(setOf(id), actual.practiced)
        assertTrue(actual.skipped.isEmpty())
        assertEquals(actual, LifeDayProgress.decode(actual.encode()))
    }

}
