package com.example.domain.engine

import com.example.data.curriculum.C1CurriculumRepository
import com.example.data.local.AiGeneratedSlideEntity
import com.example.domain.model.C1Pillar
import com.example.domain.model.VisualDiagramType
import com.example.domain.model.VisualLessonModule
import com.example.domain.model.VisualSlide
import kotlin.math.roundToInt

internal fun enrichVisualModule(
    curriculum: C1CurriculumRepository,
    pillar: C1Pillar,
        aiSlides: List<AiGeneratedSlideEntity>,
        prunedIds: Set<String>,
        snapshotVisits: Int = 0
    ): VisualLessonModule {
        // WS08: rotate through every module mapped to this pillar (nominalisierung, relativsatz,
        // passiv, adjektiv, …) instead of always resolving the first, so each grammar topic
        // actually reaches the session queue across days. The rotated module owns the slides:
        // rotating only the shell kept serving the first module's content.
        val pillarModules = curriculum.getModulesForPillar(pillar)
        val base = if (pillarModules.size > 1) pillarModules[snapshotVisits % pillarModules.size]
        else curriculum.getModuleForPillar(pillar)
        val keptBaseSlides = base.slides.filterNot { it.id in prunedIds }.ifEmpty { base.slides }
        val convertedAi = aiSlides.mapIndexed { idx, entity ->
            val diagram = runCatching { VisualDiagramType.valueOf(entity.diagramTypeName) }
                .getOrElse { base.keyVisualDiagram }
            VisualSlide(
                id = entity.id,
                pillar = pillar,
                slideIndex = keptBaseSlides.size + idx + 1,
                totalSlides = keptBaseSlides.size + aiSlides.size,
                headline = entity.headline,
                subheadline = entity.subheadline,
                diagramType = diagram,
                formulaBefore = entity.formulaBefore,
                formulaAfter = entity.formulaAfter,
                highlightRule = entity.highlightRule,
                keyInsight = entity.keyInsight,
                microExampleDe = entity.microExampleDe,
                microExampleGloss = entity.microExampleGloss,
                commonTrap = entity.commonTrap,
                checkpoint = null,
                isAiSynthesized = true
            )
        }
        val allSlides = (keptBaseSlides + convertedAi).mapIndexed { i, sl ->
            sl.copy(slideIndex = i + 1, totalSlides = keptBaseSlides.size + convertedAi.size)
        }
        return base.copy(slides = allSlides)
    }

internal fun prioritizeVisualModules(
    snapshots: List<PillarDiagnosticSnapshot>,
    aiSlidesByPillar: Map<String, List<AiGeneratedSlideEntity>>,
    prunedIdSet: Set<String>,
    evpmBeatMultipliers: Map<*, Float>,
    curriculum: C1CurriculumRepository
): List<PrioritizedModule> {
    return snapshots.mapIndexed { index, snap ->
                val enrichedModule = enrichVisualModule(curriculum, snap.pillar, aiSlidesByPillar[snap.pillar.id].orEmpty(), prunedIdSet, snap.attemptsCount)
                val badge = when {
                    snap.isParetoVital20 -> "80/20 VITAL ROI"
                    snap.unresolvedMistakesCount > 0 -> "FIX ${snap.unresolvedMistakesCount} MISTAKES"
                    snap.aiSlidesAddedCount > 0 -> "AI ADAPTED"
                    snap.statusTag == PillarStatusTag.MASTERED -> "MASTERED (LOW ROI)"
                    else -> "TIER L${snap.targetDifficultyTier}"
                }
                val reason = buildString {
                    append("ROI ${snap.roiScore.roundToInt()} pts · Tier L${snap.targetDifficultyTier}/4 · ")
                    if (snap.unresolvedMistakesCount > 0) {
                        append("${snap.unresolvedMistakesCount} active mistake(s) queued.")
                    } else if (snap.isParetoVital20) {
                        append("Captures ${snap.roiSharePercent}% of immediate C1 exam upside.")
                    } else {
                        append("Mastery ${snap.mastery.roundToInt()}% (±${snap.confidenceSigma.roundToInt()}%).")
                    }
                    // Surface the EVPM feedback loop to the learner: when calibration has
                    // enough evidence that a beat type over- or under-delivers, say so
                    // instead of keeping the multiplier invisible. A module is drilled
                    // through production beats, so its note uses the strongest deviation
                    // among the calibrated beat types.
                    val beatMultipliers = evpmBeatMultipliers
                    val multiplier = beatMultipliers.entries
                        .maxByOrNull { kotlin.math.abs(it.value - 1f) }?.value
                    if (multiplier != null && multiplier >= 1.1f) {
                        append(" · This drill type beats its prediction — rising in your plan.")
                    } else if (multiplier != null && multiplier <= 0.9f) {
                        append(" · Underperforming vs. prediction — re-priced, not dropped.")
                    }
                }
                PrioritizedModule(
                    module = enrichedModule,
                    masteryPercent = snap.mastery.roundToInt(),
                    targetDifficultyTier = snap.targetDifficultyTier,
                    roiScore = snap.roiScore,
                    isParetoVital20 = snap.isParetoVital20,
                    priorityRank = index + 1,
                    badgeLabel = badge,
                    controllerReason = reason,
                    slidesCompleted = snap.visualSlidesCompleted,
                    aiSlidesCount = snap.aiSlidesAddedCount
                )
            }
}
