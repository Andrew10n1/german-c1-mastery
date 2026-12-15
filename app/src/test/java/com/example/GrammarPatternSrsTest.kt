package com.example

import com.example.domain.engine.FsrsPersonalizationStore
import com.example.domain.engine.FsrsScheduler
import com.example.domain.engine.GrammarDueQueue
import com.example.domain.engine.GrammarPatternCatalog
import com.example.domain.engine.GrammarPatternScheduler
import com.example.domain.engine.GrammarPatternStore
import com.example.domain.errorjournal.MistakeCategory
import com.example.domain.errorjournal.MistakeRecord
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.nio.file.Files

/** Pure tests (no Android): catalogue mapping, pattern scheduling on the shared FSRS code, due queue, file store. */
class GrammarPatternSrsTest {
    private val day = 86_400_000L
    private val t0 = 1_800_000_000_000L

    @Test fun catalogueIdsAndMarkerWordsAreUnique() {
        val ids = GrammarPatternCatalog.all.map { it.id }
        assertEquals(ids.size, ids.toSet().size)
        val words = GrammarPatternCatalog.all.flatMap { it.answerWords }
        assertEquals("a marker word belongs to two patterns", words.size, words.toSet().size)
        assertTrue(GrammarPatternCatalog.all.all { it.nameDe.isNotBlank() && (it.hintDe.isNotBlank() || it.publishedGuideId != null) })
        assertTrue(words.all { it == it.lowercase() })
    }

    @Test fun newPatternsAreCatalogued() {
        listOf("passiv", "passiv_modal", "praep_dativ").forEach { id ->
            val p = GrammarPatternCatalog.byId(id)
            assertNotNull(id, p)
            assertEquals("gram_$id", p!!.cardId)
            assertTrue(p.topicTags.isNotEmpty())
        }
        // Zustandspassiv and Wechselpräpositionen are intentionally not catalogued (no safe rule).
        assertTrue(GrammarPatternCatalog.all.none { "zustand" in it.id || "wechsel" in it.id })
    }

    @Test fun clozeItemMapsByTopicThenAnswerWord() {
        assertEquals("funktionsverbgefuege", GrammarPatternCatalog.forClozeItem("funktionsverbgefuege", "nehmen")?.id)
        assertEquals("praep_genitiv", GrammarPatternCatalog.forClozeItem("nominalstil_genitivpraeposition", "aufgrund")?.id)
        assertEquals("konjunktiv2", GrammarPatternCatalog.forClozeItem(null, "Könnte")?.id)
        assertEquals("konnektor_konzessiv", GrammarPatternCatalog.forClozeItem(null, "obwohl")?.id)
        assertEquals("konnektor_temporal", GrammarPatternCatalog.forClozeItem(null, "während")?.id)
        assertNull(GrammarPatternCatalog.forClozeItem(null, "Haus"))
        // 9 Dec 2026: Passiv and Präposition + Dativ. The topic tag wins; ambiguous words (werden, der) have no marker entry.
        assertEquals("passiv", GrammarPatternCatalog.forClozeItem("passiv_vorgang", "werden")?.id)
        assertEquals("passiv", GrammarPatternCatalog.forClozeItem(null, "wurde")?.id)
        assertEquals("passiv_modal", GrammarPatternCatalog.forClozeItem("passiv_modal", "werden")?.id)
        assertNull(GrammarPatternCatalog.forClozeItem(null, "werden"))
        assertEquals("praep_dativ", GrammarPatternCatalog.forClozeItem("praep_dativ", "der")?.id)
        assertEquals("praep_dativ", GrammarPatternCatalog.forClozeItem(null, "dem")?.id)
        assertNull(GrammarPatternCatalog.forClozeItem(null, "der"))
        assertNull(GrammarPatternCatalog.forClozeItem("unbekannt", "nehmen"))
    }

    @Test fun mistakeCategoryMappingIsClosed() {
        assertEquals("konjunktiv2", GrammarPatternCatalog.forMistake(MistakeCategory.GRAMMAR, "ich hatte", "ich hätte")?.id)
        assertEquals("konnektor_konzessiv", GrammarPatternCatalog.forMistake(MistakeCategory.WORD_CHOICE, "trotzdem es regnet", "obwohl es regnet")?.id)
        assertNull(GrammarPatternCatalog.forMistake(MistakeCategory.SPELLING, "hatte", "hätte"))
        assertNull(GrammarPatternCatalog.forMistake(MistakeCategory.WORD_ORDER, "x", "obwohl es regnet"))
        assertNull(GrammarPatternCatalog.forMistake(MistakeCategory.GRAMMAR, "der Tisch", "den Tisch"))
    }

    @Test fun articleExercisesMapByKind() {
        fun ex(kind: com.example.domain.engine.ArticleExerciseKind, answer: String) = com.example.domain.engine.ArticleExercise(
            "x", "Es regnet, _____ wir gehen.", "Es regnet, $answer wir gehen.", listOf(answer, "und"), 0, answer, kind = kind
        )
        assertEquals("konnektor_konzessiv", GrammarPatternCatalog.forArticleExercise(ex(com.example.domain.engine.ArticleExerciseKind.CONNECTOR, "obwohl"))?.id)
        assertNull(GrammarPatternCatalog.forArticleExercise(ex(com.example.domain.engine.ArticleExerciseKind.WORD_ORDER, "obwohl")))
        assertNull(GrammarPatternCatalog.forArticleExercise(ex(com.example.domain.engine.ArticleExerciseKind.GAP, "Haus")))
    }

    @Test fun cardIdRoundTrips() {
        GrammarPatternCatalog.all.forEach { assertEquals(it, GrammarPatternCatalog.byCardId(it.cardId)) }
        assertNull(GrammarPatternCatalog.byCardId("pron_abc"))
        assertNull(GrammarPatternCatalog.byCardId("gram_nope"))
    }

    @Test fun roundGrades() {
        assertEquals(3, GrammarPatternScheduler.gradeForRound(3, 3))
        assertEquals(2, GrammarPatternScheduler.gradeForRound(2, 3))
        assertEquals(2, GrammarPatternScheduler.gradeForRound(1, 2))
        assertEquals(1, GrammarPatternScheduler.gradeForRound(1, 3))
        assertEquals(1, GrammarPatternScheduler.gradeForRound(0, 3))
        assertNull(GrammarPatternScheduler.gradeForRound(0, 0))
    }

    @Test fun schedulingUsesTheSharedFsrsScheduler() {
        val first = GrammarPatternScheduler.review(null, "konjunktiv2", 3, t0)
        val direct = FsrsScheduler.next(null, null, 3, 0f, 0.90f)
        assertEquals(direct.stabilityDays, first.stabilityDays, 0f)
        assertEquals(t0 + (direct.intervalDays * day).toLong(), first.dueMs)
        assertEquals(1, first.reviews)
        // A successful review after the interval grows stability; a lapse shrinks it and counts.
        val second = GrammarPatternScheduler.review(first, "konjunktiv2", 3, first.dueMs)
        assertTrue(second.stabilityDays > first.stabilityDays)
        val lapse = GrammarPatternScheduler.review(second, "konjunktiv2", 1, second.dueMs)
        assertTrue(lapse.stabilityDays < second.stabilityDays)
        assertEquals(1, lapse.lapses)
        assertEquals(3, lapse.reviews)
    }

    @Test fun dueQueueOrdersByForgettingAndSeedsNewPatterns() {
        val a = GrammarPatternScheduler.review(null, "konjunktiv2", 3, t0)
        val b = GrammarPatternScheduler.review(null, "praep_genitiv", 1, t0)
        val states = mapOf(a.patternId to a, b.patternId to b)
        // Nothing due right after the reviews.
        assertTrue(GrammarDueQueue.due(states, emptySet(), t0).isEmpty())
        // A month later both are due; the lapsed pattern (lower stability) has the lower recall and comes first.
        val later = GrammarDueQueue.due(states, setOf("funktionsverbgefuege"), t0 + 30 * day)
        assertEquals(listOf("praep_genitiv", "konjunktiv2", "funktionsverbgefuege"), later.map { it.pattern.id })
        assertTrue(later[0].retrievability!! < later[1].retrievability!!)
        assertTrue(later[2].isNew)
        assertNull(later[2].retrievability)
        // Seeds without any state are due; unseeded, unreviewed patterns are not.
        assertEquals(listOf("konjunktiv2"), GrammarDueQueue.due(emptyMap(), setOf("konjunktiv2"), t0).map { it.pattern.id })
        assertTrue(GrammarDueQueue.due(emptyMap(), emptySet(), t0).isEmpty())
        // The available filter and limit apply.
        assertEquals(1, GrammarDueQueue.due(states, emptySet(), t0 + 30 * day, limit = 1).size)
        assertEquals(listOf("konjunktiv2"), GrammarDueQueue.due(states, emptySet(), t0 + 30 * day, available = setOf("konjunktiv2")).map { it.pattern.id })
        assertEquals(2, GrammarDueQueue.count(states, emptySet(), t0 + 30 * day))
    }

    @Test fun journalSeedsSkipMasteredAndUnmappableRecords() {
        fun rec(cat: MistakeCategory, wrong: String, right: String, mastered: Boolean = false) = MistakeRecord(
            key = "$cat:$wrong->$right", category = cat, wrongForm = wrong, correctForm = right, exampleContext = "",
            occurrences = 2, skills = emptySet(), firstSeenEpochSec = 0, lastSeenEpochSec = 0, mastered = mastered
        )
        val seeds = GrammarDueQueue.seedsFromJournal(
            listOf(
                rec(MistakeCategory.GRAMMAR, "ich hatte", "ich hätte"),
                rec(MistakeCategory.GRAMMAR, "weil trotzdem", "obwohl", mastered = true),
                rec(MistakeCategory.SPELLING, "x", "y")
            )
        )
        assertEquals(setOf("konjunktiv2"), seeds)
    }

    @Test fun storePersistsReportsToObserverAndSurvivesGarbage() {
        val dir = Files.createTempDirectory("gram").toFile()
        try {
            val seen = mutableListOf<Triple<String, Long, Int>>()
            val store = GrammarPatternStore(dir) { id, t, g -> seen += Triple(id, t, g) }
            assertTrue(store.load().isEmpty())
            val s = store.recordRound("konjunktiv2", 3, 3, t0)
            assertNotNull(s)
            assertEquals(listOf(Triple("gram_konjunktiv2", t0, 3)), seen)
            store.recordRound("praep_genitiv", 0, 3, t0 + 1)
            assertNull(store.recordRound("konjunktiv2", 0, 0, t0 + 2))
            assertNull(store.recordRound("unbekannt", 1, 1, t0 + 2))
            assertEquals(2, seen.size)
            assertEquals(1, seen[1].third)
            val reloaded = GrammarPatternStore(dir).load()
            assertEquals(setOf("konjunktiv2", "praep_genitiv"), reloaded.keys)
            assertEquals(s, reloaded["konjunktiv2"])
            File(dir, GrammarPatternStore.FILE_NAME).appendText("kaputt\nkonjunktiv2\tx\t1\t2\t3\t4\t5\nunbekannt\t1\t1\t1\t1\t1\t1\n")
            assertEquals(setOf("konjunktiv2", "praep_genitiv"), GrammarPatternStore(dir).load().keys)
            assertFalse(File(dir, GrammarPatternStore.FILE_NAME + ".tmp").exists())
        } finally { dir.deleteRecursively() }
    }

    @Test fun grammarReviewsJoinTheSharedObservationStream() {
        val dir = Files.createTempDirectory("gramfsrs").toFile()
        try {
            val fsrs = FsrsPersonalizationStore(dir)
            val store = GrammarPatternStore(dir) { id, t, g -> fsrs.appendReview(id, t, g) }
            store.recordRound("konnektor_konzessiv", 2, 3, t0)
            val log = fsrs.loadReviews()
            assertEquals(1, log.size)
            assertEquals("gram_konnektor_konzessiv", log[0].cardId)
            assertEquals(2, log[0].grade)
        } finally { dir.deleteRecursively() }
    }
}

class SelfReportedSeedsTest {
    @org.junit.Test
    fun everySelfReportedSeedIsARealCataloguePattern() {
        val ids = com.example.domain.engine.GrammarPatternCatalog.all.map { it.id }.toSet()
        org.junit.Assert.assertTrue(com.example.domain.engine.GrammarDueQueue.SELF_REPORTED_SEEDS.all { it in ids })
    }

    @org.junit.Test
    fun seedsOfferNewPatternsWithoutAnyJournalEntry() {
        val due = com.example.domain.engine.GrammarDueQueue.due(
            emptyMap(), com.example.domain.engine.GrammarDueQueue.SELF_REPORTED_SEEDS, 0L
        )
        org.junit.Assert.assertEquals(com.example.domain.engine.GrammarDueQueue.SELF_REPORTED_SEEDS, due.map { it.pattern.id }.toSet())
        org.junit.Assert.assertTrue(due.all { it.isNew })
    }
}
