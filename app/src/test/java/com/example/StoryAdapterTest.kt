package com.example

import com.example.domain.model.ContextTrack
import com.example.domain.model.C1SkillDomain
import com.example.data.resource.GermanLearningResource
import com.example.data.resource.GermanResourceFormat
import com.example.data.resource.NativeArticle
import com.example.domain.model.TrackCharacter
import com.example.domain.model.TrackDialogueLine
import com.example.domain.model.TrackRoleplayScenario
import com.example.domain.model.TrackSpeakingStep
import com.example.ui.screens.StoryScene
import com.example.ui.screens.stableVoiceForCharacter
import com.example.ui.screens.trackScenarioToStoryScenes
import com.example.ui.screens.publisherArticleToStoryScenes
import com.example.ui.screens.voiceForSpeaker
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class StoryAdapterTest {
    private fun scenario(withSpeak: Boolean, lines: List<TrackDialogueLine>) = TrackRoleplayScenario(
        id = "sc1",
        contextTrack = ContextTrack.UNIVERSITY,
        institutionBadge = "",
        interlocutorName = "",
        interlocutorRole = "",
        initialPromptDe = "",
        options = emptyList(),
        dialogueLines = lines,
        speakingStep = if (withSpeak) TrackSpeakingStep("Sprich", "Guten Tag.") else null
    )

    @Test
    fun dialogueAndSpeakBecomeTwoScenes() {
        val scenes = trackScenarioToStoryScenes(
            scenario(true, listOf(TrackDialogueLine("Frau Berger", "Hallo.", speakerCharacterId = "char_uni_frau_berger")))
        )
        assertEquals(2, scenes.size)
        val narration = scenes[0] as StoryScene.Narration
        assertEquals("char_uni_frau_berger", narration.lines[0].speakerId)
        assertTrue(scenes[1] is StoryScene.SpeakPrompt)
    }

    @Test
    fun legacyLineHasNoSpeakerIdAndNoSpeakWithoutStep() {
        val scenes = trackScenarioToStoryScenes(scenario(false, listOf(TrackDialogueLine("X", "Hi."))))
        assertEquals(1, scenes.size)
        assertNull((scenes[0] as StoryScene.Narration).lines[0].speakerId)
    }

    @Test
    fun publisherStoryQuotesOnlyTheSuppliedArticleExcerptAndLabelsSimulation() {
        val resource = GermanLearningResource(
            id = "article-source-story-test", title = "Arbeit und Gesellschaft",
            sourceName = "Deutschlandfunk", url = "https://www.deutschlandfunk.de/arbeit-gesellschaft-100.html",
            format = GermanResourceFormat.ARTICLE, summaryDe = "Ein Artikel über Arbeit und Gesellschaft.",
            publishedAt = null, relatedSkills = setOf(C1SkillDomain.READING), accessNoteDe = "Öffentlicher Artikel"
        )
        val body = "Die Arbeitswelt verändert sich durch neue technische Möglichkeiten. " +
            "Beschäftigte und Unternehmen müssen deshalb unterschiedliche Interessen abwägen. " +
            "Der Beitrag beschreibt mehrere Perspektiven und ordnet die Entwicklung gesellschaftlich ein."
        val scenes = publisherArticleToStoryScenes(resource, NativeArticle(resource.title, body, resource.url))
        assertEquals(4, scenes.size)
        val original = scenes[0] as StoryScene.Narration
        assertEquals(body, original.lines.first().text)
        assertTrue(original.lines.first().speakerName.orEmpty().contains("ORIGINALAUSZUG"))
        assertTrue(original.lines.last().text.contains(resource.sourceName))
        val simulation = scenes[1] as StoryScene.Narration
        assertTrue(simulation.lines.first().speakerName.orEmpty().contains("SIMULATION"))
        assertTrue(simulation.lines.first().text.contains("keine Zitate"))
        val branch = scenes[2] as StoryScene.BranchPrompt
        assertTrue(branch.interlocutorName.contains("Simulation"))
        assertTrue(branch.options.all { it.reactionDe.startsWith("SIMULATION:") })
        assertTrue((scenes[3] as StoryScene.SpeakPrompt).targetSentence.contains("belegt"))
    }

    @Test
    fun publisherStoryRejectsMismatchedSourceUrl() {
        val resource = GermanLearningResource(
            id = "source-url-mismatch", title = "Arbeit", sourceName = "Deutschlandfunk",
            url = "https://www.deutschlandfunk.de/article.html", format = GermanResourceFormat.ARTICLE,
            summaryDe = "Ein Artikel.", publishedAt = null, relatedSkills = setOf(C1SkillDomain.READING),
            accessNoteDe = "Öffentlich"
        )
        val article = NativeArticle(
            resource.title,
            "Dies ist ein ausreichend langer Beispieltext, der nicht aus der ausgewählten Originalquelle stammt. ".repeat(2),
            "https://example.org/other.html"
        )
        assertTrue(runCatching { publisherArticleToStoryScenes(resource, article) }.isFailure)
    }

    @Test
    fun publisherStoryRefusesTextWithoutAUsablePublisherExcerpt() {
        val resource = GermanLearningResource(
            id = "short-source", title = "Kurzmeldung", sourceName = "Tagesschau",
            url = "https://www.tagesschau.de/inland/", format = GermanResourceFormat.ARTICLE,
            summaryDe = "Kurz.", publishedAt = null, relatedSkills = setOf(C1SkillDomain.READING),
            accessNoteDe = "Öffentlich"
        )
        assertTrue(publisherArticleToStoryScenes(resource, NativeArticle("Kurzmeldung", "Nur eine sehr kurze Meldung.", resource.url)).isEmpty())
    }

    @Test
    fun voiceKeyWinsThenHashThenNull() {
        val ch = TrackCharacter("c1", "UNIVERSITY", "A", "r", true, listOf("A"), "d", "voice_male_coach_energetic", "n")
        assertEquals("Fenrir", voiceForSpeaker("c1", listOf(ch)))
        assertEquals(stableVoiceForCharacter("zz"), voiceForSpeaker("zz", listOf(ch)))
        assertNull(voiceForSpeaker(null, listOf(ch)))
    }
}
