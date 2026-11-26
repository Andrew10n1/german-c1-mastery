package com.example.ui.screens

import com.example.domain.model.ContextTrack
import com.example.domain.model.TrackCharacter
import com.example.domain.model.TrackRoleplayScenario
import com.example.domain.model.TrackStoryArc

/**
 * Adapter from the content lane's coaching-track scenarios to the story
 * player's scene model. Pure functions, no Android types, so it is unit
 * testable.
 *
 * One scenario becomes: a narration/dialogue scene (all dialogue lines, each
 * bound to its stable character id) and, when the scenario has a speaking
 * step, a speak-prompt scene. Scenes carry no illustration yet: there is no
 * per-scene art, characters appear through their portrait chips.
 */
fun trackScenarioToStoryScenes(
    scenario: TrackRoleplayScenario,
    sceneImageUrl: String? = null,
    arc: TrackStoryArc? = null
): List<StoryScene> {
    val scenes = mutableListOf<StoryScene>()
    // Arc continuity: from the second beat on, open with a one-line recap so
    // the beats read as one connected story with the recurring character.
    val arcBeatIndex = arc?.beats?.indexOf(scenario.id) ?: -1
    if (arc != null && arcBeatIndex > 0) {
        scenes += StoryScene.Narration(
            id = "${scenario.id}_arc_recap",
            imageUrl = sceneImageUrl,
            lines = listOf(
                StoryLine(
                    speakerName = null,
                    text = "Rückblick – ${arc.arcTitleDe}: ${arc.arcSummaryDe} " +
                        "(Szene ${arcBeatIndex + 1} von ${arc.beats.size} mit ${arc.recurringCharacterDe}).",
                    speakerId = null
                )
            )
        )
    }
    if (scenario.dialogueLines.isNotEmpty()) {
        scenes += StoryScene.Narration(
            id = "${scenario.id}_dialogue",
            imageUrl = sceneImageUrl,
            lines = scenario.dialogueLines.map { line ->
                StoryLine(
                    speakerName = line.speakerName.ifBlank { null },
                    text = line.textDe,
                    speakerId = line.speakerCharacterId.ifBlank { null }
                )
            }
        )
    }
    if (scenario.options.isNotEmpty()) {
        // Coaches and trainers work on a first-name basis; university and
        // workplace scenes keep the formal Sie (assumption, stated in docs).
        val formalRegister = scenario.contextTrack != ContextTrack.COACHING
        scenes += StoryScene.BranchPrompt(
            id = "${scenario.id}_branch",
            imageUrl = sceneImageUrl,
            promptDe = scenario.initialPromptDe,
            interlocutorName = scenario.interlocutorName,
            formalRegister = formalRegister,
            options = scenario.options.map { option ->
                StoryBranchOption(
                    id = option.id,
                    textDe = option.textDe,
                    quality = option.quality,
                    reactionDe = option.counterpartReactionDe,
                    rationaleDe = option.technicalRationaleDe
                )
            }
        )
    }
    scenario.speakingStep?.let { step ->
        if (step.targetSentenceDe.isNotBlank()) {
            scenes += StoryScene.SpeakPrompt(
                id = "${scenario.id}_speak",
                imageUrl = sceneImageUrl,
                targetSentence = step.targetSentenceDe,
                verdict = null,
                verdictSummaryDe = null
            )
        }
    }
    return scenes
}

/**
 * TTS voice for a speaker: the curated voiceKey slot wins, then the stable
 * per-character hash voice, then null (default voice) when the line has no
 * character binding.
 */
fun voiceForSpeaker(speakerId: String?, characters: List<TrackCharacter>): String? {
    if (speakerId.isNullOrBlank()) return null
    val key = characters.firstOrNull { it.characterId == speakerId }?.voiceKey
    return key?.let(::voiceForVoiceKey) ?: stableVoiceForCharacter(speakerId)
}
