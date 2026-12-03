package com.example.domain.engine

import com.example.data.local.MistakeLedgerEntity
import com.example.data.local.RepoUnitProgressEntity
import com.example.data.resource.Fachgebiet
import com.example.data.resource.PersonalisationProfile
import com.example.data.resource.Register
import com.example.domain.model.C1Pillar
import com.example.domain.model.ContextTrack
import com.example.domain.model.PersonalizedExercise
import com.example.domain.model.PersonalizedLibraryBundle
import com.example.domain.model.PrioritizedPersonalizedExercise

fun prioritizePersonalizedExercises(
    library: PersonalizedLibraryBundle,
    progressMap: Map<String, RepoUnitProgressEntity>,
    pillarSnapMap: Map<C1Pillar, PillarDiagnosticSnapshot>,
    translationRiskDetected: Boolean,
    selectedTrack: ContextTrack,
    unresolvedMistakes: List<MistakeLedgerEntity>,
    profile: PersonalisationProfile = PersonalisationProfile()
): List<PrioritizedPersonalizedExercise> {
    val familyMap = library.scenarioFamilies.associateBy { it.id }
    val sorted = library.exercises.map { ex ->
                val prog = progressMap[ex.id]
                val blindDone = prog?.visualDone == true
                val speakDone = prog?.situationDone == true
                val transferDone = prog?.puzzleDone == true
                val doneCount = listOf(blindDone, speakDone, transferDone).count { it }
                val exSnap = pillarSnapMap[ex.mappedPillar]

                val skillWeight = when (ex.skill) {
                    "NATURAL_LISTENING" -> 35f
                    "SPONTANEOUS_SPEAKING" -> if (translationRiskDetected) 42f else 33f
                    "SITUATIONAL_PRAGMATICS" -> 30f
                    "COLLOCATIONS_PARTICLES" -> 26f
                    "ENGINEERING_COMMUNICATION" -> if (selectedTrack == ContextTrack.ENGINEERING) 40f else 24f
                    "FOOTBALL_COACHING" -> if (selectedTrack == ContextTrack.COACHING) 40f else 24f
                    else -> 20f
                }
                val trackMatchBoost = if (ex.mappedContextTrack == selectedTrack) 22f else 0f
                val incompleteBoost = (3 - doneCount) * 15f
                val pillarGapBoost = ((100f - (exSnap?.mastery ?: 55f)) * 0.28f)
                val mistakeMatchBoost = if (unresolvedMistakes.any { m ->
                        m.pillarId == ex.mappedPillar.id ||
                            ex.errorClassifications.any { it.startsWith(m.contextSnippet.substringBefore(":"), ignoreCase = true) }
                    }
                ) 24f else 0f

                PrioritizedPersonalizedExercise(
                    exercise = ex,
                    familyTitle = familyMap[ex.scenarioFamilyId]?.title ?: ex.subskill,
                    priorityScore = skillWeight + trackMatchBoost + incompleteBoost + pillarGapBoost + mistakeMatchBoost +
                        personalisationBoost(ex, profile),
                    blindListeningDone = blindDone,
                    spontaneousSpeakingDone = speakDone,
                    transferDone = transferDone
                )
            }.sortedByDescending { it.priorityScore }

    // Sprachstil (3 Dec 2026, Instinct): the slot index doubles as the register slot, so a
    // Standard/Umgangssprache mix rotates registers across the day's picks. Exercises
    // without authored informell variants keep their standard text; an empty profile is
    // always NEUTRAL, so nothing changes for neutral setups.
    return sorted.mapIndexed { index, prioritized ->
        prioritized.copy(exercise = prioritized.exercise.inRegister(profile.registerFor(index)))
    }
}

/**
 * Field/interest pull of one exercise (3 Dec 2026, Instinct). A selected Fachgebiet whose
 * context tracks contain the exercise's track adds up to 26 (scaled by the field's share,
 * comparable to [trackMatchBoost]); explicit tags (Lane O's field banks) add up to 24 via
 * PersonalisationProfile.score. Empty profile or no match: 0, the ordering is unchanged.
 */
private fun personalisationBoost(ex: PersonalizedExercise, profile: PersonalisationProfile): Float {
    if (profile.isEmpty) return 0f
    var boost = 0f
    for (field in Fachgebiet.selected(profile.fieldIds)) {
        if (ex.mappedContextTrack.id in field.contextTrackIds) {
            boost += 26f * profile.fieldShare(field.id)
        }
    }
    boost += (profile.score(ex.tags) * 6f).coerceAtMost(24f)
    return boost
}

/**
 * The exercise as shown in one register (3 Dec 2026, Instinct): for INFORMELL the authored
 * informell variants replace the standard texts field by field; every blank variant keeps
 * the standard text. NEUTRAL/FORMELL and variant-less exercises return unchanged.
 */
fun PersonalizedExercise.inRegister(register: Register): PersonalizedExercise {
    if (register != Register.INFORMELL) return this
    return copy(
        germanInput = germanInputInformell.ifBlank { germanInput },
        speakingTask = speakingTaskInformell.ifBlank { speakingTask },
        interactionTask = interactionTaskInformell.ifBlank { interactionTask },
        transferTask = transferTaskInformell.ifBlank { transferTask }
    )
}
