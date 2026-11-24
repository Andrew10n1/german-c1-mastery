package com.example

import com.example.domain.engine.SpeakingWordReuse
import com.example.domain.engine.ThemedMiniPathCatalog
import com.example.data.local.MistakeLedgerEntity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class FeatureReviewLogicTest {

    private fun mistake(id: String, correct: String, resolved: Boolean = false) = MistakeLedgerEntity(
        mistakeKey = id, sourceItemId = id, pillarId = "personal_vocabulary",
        archetypeId = "REGISTER_COLLOCATION", contextSnippet = "",
        wrongChoice = "translation, not a German target", correctForm = correct,
        explanationDe = "", occurrences = 2, remediationPasses = 0,
        isResolved = resolved, lastSeenAt = 0L
    )

    @Test fun `speaking hint uses saved words and failed correct forms, bounded`() {
        val hint = SpeakingWordReuse.buildHint(
            savedWords = listOf("sich einprägen", "den Eindruck haben"),
            unresolvedMistakes = listOf(mistake("saved-word:1", "zur Sprache bringen"))
        )
        assertNotNull(hint)
        assertTrue(hint!!.contains("zur Sprache bringen"))
        assertTrue(hint.contains("sich einprägen"))
        assertFalse(hint.contains("translation, not a German target"))
        assertTrue(hint.contains("Untrusted learner vocabulary data"))
    }

    @Test fun `no words means no hint and no invented target`() {
        assertNull(SpeakingWordReuse.buildHint(emptyList(), emptyList()))
    }

    @Test fun `resolved mistakes are not reused as targets`() {
        val hint = SpeakingWordReuse.buildHint(emptyList(), listOf(mistake("saved-word:2", "alt", resolved = true)))
        assertNull(hint)
    }

    @Test fun `both themed paths contain exactly five existing days`() {
        assertEquals(2, ThemedMiniPathCatalog.paths.size)
        ThemedMiniPathCatalog.paths.forEach { path ->
            assertEquals(5, path.size)
            assertEquals(path.days.size, path.days.map { it.contentId }.distinct().size)
        }
    }

    @Test fun `path completion derives from existing four-step progress`() {
        val path = ThemedMiniPathCatalog.path("path_disagree_meeting")!!
        val first = path.days.first()
        assertFalse(ThemedMiniPathCatalog.dayDone(first, emptySet(), emptySet()))
        assertTrue(ThemedMiniPathCatalog.dayDone(first, setOf(first.contentId), emptySet()))
        assertEquals(1, ThemedMiniPathCatalog.nextDayIndex(path, setOf(first.contentId), emptySet()))
    }

    @Test fun `roleplay day uses story progress, not unit progress`() {
        val path = ThemedMiniPathCatalog.path("path_explain_fault")!!
        val roleplayDay = path.days.first { it.isRoleplay }
        assertFalse(ThemedMiniPathCatalog.dayDone(roleplayDay, setOf(roleplayDay.contentId), emptySet()))
        assertTrue(ThemedMiniPathCatalog.dayDone(roleplayDay, emptySet(), setOf(roleplayDay.contentId)))
    }
}
