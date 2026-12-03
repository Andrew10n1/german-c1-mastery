package com.example.ui.screens

import com.example.domain.model.ContextTrack
import com.example.domain.model.TrackCharacter
import com.example.domain.model.TrackRoleplayScenario
import com.example.domain.model.TrackStoryArc
import com.example.domain.model.TrackBranchQuality
import com.example.data.resource.GermanLearningResource
import com.example.data.resource.NativeArticle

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
 * Source-led Story Mode. Only the opening excerpt is publisher text; every
 * later character, question and response is an explicitly marked simulation.
 */
fun publisherArticleToStoryScenes(resource: GermanLearningResource, article: NativeArticle): List<StoryScene> {
    require(article.sourceUrl == resource.url) { "Publisher article URL does not match the selected resource." }
    val excerpt = publisherArticleExcerpt(article.text) ?: return emptyList()
    val publisher = resource.sourceName.ifBlank { "Originalquelle" }
    return listOf(
        StoryScene.Narration(
            id = "${resource.id}_publisher_excerpt",
            imageUrl = resource.imageUrl?.takeIf { it.startsWith("https://") },
            lines = listOf(
                StoryLine("ORIGINALAUSZUG · $publisher", excerpt),
                StoryLine("QUELLENANGABE", "Beitrag: ${article.title}. Quelle: $publisher. Der Auszug stammt aus dem veröffentlichten Artikeltext.")
            )
        ),
        StoryScene.Narration(
            id = "${resource.id}_simulation_setup",
            imageUrl = resource.imageUrl?.takeIf { it.startsWith("https://") },
            lines = listOf(
                StoryLine("SIMULATION", "Ab hier beginnt eine Lernsimulation. Gesprächsfiguren, Fragen und Reaktionen sind von Sonare formuliert und keine Zitate aus dem Artikel."),
                StoryLine("GESPRÄCHSPARTNER · SIMULATION", "Du hast den Beitrag gelesen. Welche Aussage kannst du tatsächlich belegen, und wo beginnt deine eigene Einordnung?")
            )
        ),
        StoryScene.BranchPrompt(
            id = "${resource.id}_source_branch",
            imageUrl = resource.imageUrl?.takeIf { it.startsWith("https://") },
            promptDe = "Du ordnest den Beitrag in einem Gespräch ein. Wie formulierst du deine erste Reaktion?",
            interlocutorName = "Gesprächspartner · Simulation",
            formalRegister = true,
            options = listOf(
                StoryBranchOption(
                    id = "${resource.id}_source_branch_overclaim",
                    textDe = "Der Beitrag beweist eindeutig, dass meine gesamte Einschätzung richtig ist.",
                    quality = TrackBranchQuality.DEFENSIVE,
                    reactionDe = "SIMULATION: Dein Gegenüber fragt, welche konkrete Textstelle diese weitreichende Aussage belegt.",
                    rationaleDe = "Die Antwort behauptet mehr, als ein einzelner Auszug belegen kann."
                ),
                StoryBranchOption(
                    id = "${resource.id}_source_branch_c1",
                    textDe = "Der Auszug belegt …; daraus lässt sich vorsichtig … ableiten. Offen bleibt jedoch …",
                    quality = TrackBranchQuality.EXECUTIVE_C1,
                    reactionDe = "SIMULATION: Dein Gegenüber bittet dich, den belegten Punkt und die offene Frage genauer zu erläutern.",
                    rationaleDe = "Beleg, Schlussfolgerung und verbleibende Unsicherheit werden getrennt."
                ),
                StoryBranchOption(
                    id = "${resource.id}_source_branch_vague",
                    textDe = "Das Thema ist kompliziert. Dazu kann man eigentlich nichts sagen.",
                    quality = TrackBranchQuality.INFORMAL_WEAK,
                    reactionDe = "SIMULATION: Dein Gegenüber fragt nach einer konkreten Aussage, die du trotzdem aus dem Text entnehmen kannst.",
                    rationaleDe = "Die Antwort vermeidet eine begründete Position, obwohl der Auszug ausgewertet werden kann."
                )
            )
        ),
        StoryScene.SpeakPrompt(
            id = "${resource.id}_source_speak",
            imageUrl = resource.imageUrl?.takeIf { it.startsWith("https://") },
            targetSentence = "Der Auszug belegt …; daraus lässt sich … ableiten, offen bleibt jedoch …",
            verdict = null,
            verdictSummaryDe = null
        )
    )
}

private fun publisherArticleExcerpt(articleText: String): String? {
    val paragraph = articleText.split(Regex("\\n\\s*\\n"))
        .asSequence()
        .map { it.trim().removePrefix("## ").trim() }
        .firstOrNull { it.length >= 180 }
        ?: articleText.lineSequence().map { it.trim().removePrefix("## ").trim() }
            .firstOrNull { it.length >= 180 }
        ?: return null
    if (paragraph.length <= 620) return paragraph
    val bounded = paragraph.take(620)
    val boundary = maxOf(bounded.lastIndexOf(". "), bounded.lastIndexOf("? "), bounded.lastIndexOf("! "))
    return if (boundary >= 280) paragraph.substring(0, boundary + 1)
    else paragraph.substring(0, bounded.lastIndexOf(' ').takeIf { it >= 280 } ?: 520).trimEnd() + " …"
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
