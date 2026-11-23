package com.example

import com.example.domain.model.ContextTrack
import com.example.domain.model.TrackCharacter
import com.example.domain.model.TrackDialogueLine
import com.example.domain.model.TrackRoleplayScenario
import com.example.domain.model.TrackSpeakingStep
import com.example.ui.screens.StoryScene
import com.example.ui.screens.stableVoiceForCharacter
import com.example.ui.screens.trackScenarioToStoryScenes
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
    fun voiceKeyWinsThenHashThenNull() {
        val ch = TrackCharacter("c1", "UNIVERSITY", "A", "r", true, listOf("A"), "d", "voice_male_coach_energetic", "n")
        assertEquals("Fenrir", voiceForSpeaker("c1", listOf(ch)))
        assertEquals(stableVoiceForCharacter("zz"), voiceForSpeaker("zz", listOf(ch)))
        assertNull(voiceForSpeaker(null, listOf(ch)))
    }
}
