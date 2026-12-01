package com.example.domain.engine

import com.example.data.local.MistakeLedgerEntity
import com.example.data.local.RepoUnitProgressEntity
import com.example.domain.model.C1Pillar
import com.example.domain.model.ContextTrack
import com.example.domain.model.PersonalizedLibraryBundle
import com.example.domain.model.PrioritizedPersonalizedExercise

internal fun prioritizePersonalizedExercises(
    library: PersonalizedLibraryBundle,
    progressMap: Map<String, RepoUnitProgressEntity>,
    pillarSnapMap: Map<C1Pillar, PillarDiagnosticSnapshot>,
    translationRiskDetected: Boolean,
    selectedTrack: ContextTrack,
    unresolvedMistakes: List<MistakeLedgerEntity>
): List<PrioritizedPersonalizedExercise> {
    val familyMap = library.scenarioFamilies.associateBy { it.id }
    return library.exercises.map { ex ->
                val prog = progressMap[ex.id]
                val blindDone = prog?.visualDone == true
                val speakDone = prog?.situationDone == true
                val transferDone = prog?.puzzleDone == true
                val doneCount = listOf(blindDone, speakDone, transferDone).count { it }
                val exSnap = pillarSnapMap[ex.mappedPillar]
    
                val skillWeight = when (ex.skill) {
                    "NATURAL_LISTENING" -> 35f
                    "SPONTANEOUS_SPEAKING" -> if (rawPrecisionTelemetry.translationRiskDetected) 42f else 33f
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
                    priorityScore = skillWeight + trackMatchBoost + incompleteBoost + pillarGapBoost + mistakeMatchBoost,
                    blindListeningDone = blindDone,
                    spontaneousSpeakingDone = speakDone,
                    transferDone = transferDone
                )
            }.sortedByDescending { it.priorityScore }
}
