package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.curriculum.GrammarClozeLoader
import com.example.data.curriculum.GrammarLibraryTopics
import com.example.data.curriculum.GrammarRoundBuilder
import com.example.domain.engine.GrammarDueQueue
import com.example.domain.engine.GrammarPatternCatalog
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

@RunWith(SonareRobolectricTestRunner::class)
@Config(sdk = [35])
class OfficialWeaknessPilotTest {
    @Test fun onlyReviewedStatutoryItemsReachBothPracticePatternsWithCredit() {
        val context: Context = ApplicationProvider.getApplicationContext()
        val items = GrammarClozeLoader.load(context)
        val counts = mapOf("adjektivendung" to 11, "grossschreibung" to 12)
        for ((id, count) in counts) {
            val pattern = requireNotNull(GrammarPatternCatalog.byId(id))
            assertTrue(pattern.hintDe.isEmpty())
            assertNotNull(pattern.publishedGuideId)
            assertTrue(id in GrammarDueQueue.SELF_REPORTED_SEEDS)
            assertTrue(requireNotNull(GrammarLibraryTopics.forPattern(id)).explanationDe.isEmpty())
            val bank = items.filter { it.topic == id }
            assertEquals(count, bank.size)
            assertEquals(count, bank.map { it.id }.toSet().size)
            assertEquals(count, bank.map { it.sentenceGap }.toSet().size)
            bank.forEach { item ->
                assertTrue(item.id.startsWith("amt-"))
                assertTrue(item.sourceUrl.startsWith("https://www.gesetze-im-internet.de/"))
                assertEquals("Bundesrepublik Deutschland", item.author)
                assertTrue(requireNotNull(item.sourceTitle).contains("Abs."))
                assertTrue(item.licence.contains("§ 5 Abs. 1 UrhG"))
                assertTrue(item.licence.contains("Nur die Lücke wurde gesetzt"))
                assertEquals(1, Regex("____").findAll(item.sentenceGap).count())
                assertTrue(item.answer in item.options)
                if (id == "grossschreibung") {
                    assertEquals(setOf(item.answer, item.answer.lowercase()), item.options.toSet())
                    assertTrue(item.answer.first().isUpperCase())
                } else {
                    assertEquals(setOf("e", "en", "er", "em", "es"), item.options.toSet())
                }
                val probe = GrammarClozeLoader.toQuizItem(item)
                assertTrue(!probe.isAiGenerated)
                assertEquals(item.sourceUrl, probe.sourceResourceUrl)
                assertTrue(probe.explanationDe.contains(item.author))
                assertTrue(probe.explanationDe.contains("Nur die Lücke wurde gesetzt"))
            }
            val practice = GrammarRoundBuilder.build(items, pattern, 4, seed = 19L)
            assertEquals(4, practice.size)
            practice.forEach { e ->
                assertEquals(e.answer, e.options[e.answerIndex])
                assertEquals("Bundesrepublik Deutschland", e.author)
                assertEquals("https://www.gesetze-im-internet.de/urhg/__5.html", e.licenceUrl)
                assertTrue("____" !in e.solutionSentence)
            }
        }
    }
}
