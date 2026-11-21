package com.example.domain.engine

import com.example.domain.model.AdaptiveProductionPrompt
import com.example.domain.model.AuthenticListeningMission
import com.example.domain.model.C1Pillar
import com.example.domain.model.C1SkillDomain

/**
 * Authentic Learning Session engine, Phase A.
 *
 * Turns one authentic listening mission from the repo bundle into a complete
 * multi-skill session (the strategy doc's media-to-language pipeline):
 * listening with comprehension probes, speaking/writing production, and a
 * precision challenge built from the mission's key collocations. Everything
 * is deterministic per epoch day, so a day has one stable lesson with no
 * persistence and no network; Gemini-backed generation is Phase B.
 *
 * Selection scores weakness overlap first (a weak pillar's mission wins),
 * then the weekly-rhythm focus. Inside the best-scoring tier it rotates
 * deterministically: the tier order is reshuffled per week and the day's
 * index walks through it, so consecutive days bring different missions
 * without any persistence or network.
 */
data class AuthenticLessonPlan(
    val missionId: String,
    val epochDay: Long,
    val title: String,
    val sourceName: String,
    val beats: List<DailySessionBeat>
)

object AuthenticLessonEngine {

    fun selectMission(
        missions: List<AuthenticListeningMission>,
        focusSkills: Set<C1SkillDomain>,
        weakPillars: Set<C1Pillar>,
        epochDay: Long
    ): AuthenticListeningMission? {
        if (missions.isEmpty()) return null
        val best = missions.maxOf { score(it, focusSkills, weakPillars) }
        val tier = missions.filter { score(it, focusSkills, weakPillars) == best }
        if (tier.size == 1) return tier.first()
        // Stable order within a week (reshuffled weekly), day index rotates
        // through the tier: with the same learner state, consecutive days of
        // one week always pick different missions.
        val week = Math.floorDiv(epochDay, 7L)
        val order = tier.sortedBy { tiebreak(it.id, week) }
        val index = (Math.floorMod(epochDay, tier.size.toLong())).toInt()
        return order[index]
    }

    private fun score(
        mission: AuthenticListeningMission,
        focusSkills: Set<C1SkillDomain>,
        weakPillars: Set<C1Pillar>
    ): Int {
        var s = 0
        if (mission.mappedPillar in weakPillars) s += 4
        // Listening missions primarily train listening; speaking reaction and
        // writing transfer add production value on those focus days.
        if (C1SkillDomain.LISTENING in focusSkills) s += 3
        if (C1SkillDomain.SPEAKING in focusSkills && mission.speakingReactionPromptDe.isNotBlank()) s += 2
        if (C1SkillDomain.WRITING in focusSkills && mission.writingTransferPromptDe.isNotBlank()) s += 2
        return s
    }

    private fun tiebreak(id: String, seed: Long): Long {
        // Fibonacci hashing so adjacent seeds reshuffle the order instead of
        // shifting every candidate by the same small delta.
        val mixed = (id.hashCode().toLong() * 0x9E3779B97F4A7C15uL.toLong()) xor
            (seed * 0x2545F4914F6CDD1DL)
        return if (mixed == Long.MIN_VALUE) 0L else kotlin.math.abs(mixed)
    }

    fun assembleFromMission(
        mission: AuthenticListeningMission,
        epochDay: Long
    ): AuthenticLessonPlan {
        val listeningBeat = DailySessionBeat(
            id = "beat_authlesson_listen_${mission.id}_$epochDay",
            sectorNumber = 0,
            beatType = DailyBeatType.NATIVE_MEDIA_IMMERSION,
            title = "Authentisches Hören: ${mission.title}",
            controllerReason = "Lektion des Tages aus ${mission.sourceName} · Mehrfachhören mit Transkriptkontrolle",
            estimatedMinutes = 8,
            targetPillar = mission.mappedPillar,
            evPerMinute = 19f,
            adaptation = BeatAdaptationSpec(
                adaptationBadge = "AUTHENTIC LESSON · ${mission.sourceName.uppercase()}",
                modifiedConstraintDe = "Erst ohne Transkript hören und Notizen machen, dann mit Transkript prüfen, zuletzt die Kernaussagen laut zusammenfassen.",
                targetLatencySeconds = 9,
                recommendedAudioRate = 1.0f,
                scaffoldingLevel = 1
            ),
            authenticListeningMission = mission,
            quizProbes = mission.comprehensionProbes
        )

        val productionPrompts = mutableListOf(
            AdaptiveProductionPrompt(
                promptId = "authspeak_${mission.id}_$epochDay",
                promptIndex = 0,
                skill = C1SkillDomain.SPEAKING,
                titleDe = "Reaktion: ${mission.title}",
                contextDe = "Quelle: ${mission.sourceName}. ${mission.spokenFeaturesNoteDe}",
                instructionDe = mission.speakingReactionPromptDe,
                targetObjectiveDe = "Spontan und zusammenhängend reagieren, ohne zu übersetzen.",
                sourceResourceTitle = mission.sourceName,
                sourceResourceUrl = mission.externalUrl
            )
        )
        if (mission.writingTransferPromptDe.isNotBlank()) {
            productionPrompts.add(
                AdaptiveProductionPrompt(
                    promptId = "authwrite_${mission.id}_$epochDay",
                    promptIndex = 1,
                    skill = C1SkillDomain.WRITING,
                    titleDe = "Transfer schriftlich: ${mission.title}",
                    contextDe = "Quelle: ${mission.sourceName}.",
                    instructionDe = mission.writingTransferPromptDe,
                    targetObjectiveDe = "Gehörtes schriftlich in einen eigenen Kontext übertragen.",
                    sourceResourceTitle = mission.sourceName,
                    sourceResourceUrl = mission.externalUrl
                )
            )
        }
        val productionBeat = DailySessionBeat(
            id = "beat_authlesson_produce_${mission.id}_$epochDay",
            sectorNumber = 0,
            beatType = DailyBeatType.SPONTANEOUS_SPEAKING,
            title = "Darüber sprechen: ${mission.title}",
            controllerReason = "Spontane Reaktion und Transfer zum Gehörten · ${mission.sourceName}",
            estimatedMinutes = 7,
            targetPillar = mission.mappedPillar,
            evPerMinute = 17f,
            adaptation = BeatAdaptationSpec(
                adaptationBadge = "AUTHENTIC LESSON · REAKTION",
                modifiedConstraintDe = "Antworten Sie ohne Vorbereitung, nutzen Sie mindestens zwei Kollokationen aus dem Beitrag und beziehen Sie Position.",
                targetLatencySeconds = 8,
                recommendedAudioRate = 1.0f,
                scaffoldingLevel = 1
            ),
            authenticListeningMission = mission,
            adaptiveProductionPrompts = productionPrompts
        )

        val precisionBeat = DailySessionBeat(
            id = "beat_authlesson_precision_${mission.id}_$epochDay",
            sectorNumber = 0,
            beatType = DailyBeatType.ADAPTIVE_PRODUCTION,
            title = "Präzision: Kollokationen aus ${mission.sourceName}",
            controllerReason = "Zielkollokationen aktiv einsetzen statt nur verstehen",
            estimatedMinutes = 4,
            targetPillar = mission.mappedPillar,
            evPerMinute = 15f,
            adaptation = BeatAdaptationSpec(
                adaptationBadge = "AUTHENTIC LESSON · PRÄZISION",
                modifiedConstraintDe = "Bilden Sie zu jeder Zielkollokation einen eigenen Satz im passenden Register und reformulieren Sie einen davon schriftlich präziser.",
                targetLatencySeconds = 8,
                recommendedAudioRate = 1.0f,
                scaffoldingLevel = 1
            ),
            authenticListeningMission = mission,
            adaptiveProductionPrompts = listOf(
                AdaptiveProductionPrompt(
                    promptId = "authprec_${mission.id}_$epochDay",
                    promptIndex = 0,
                    skill = C1SkillDomain.SPEAKING,
                    titleDe = "Kollokationen aktivieren: ${mission.title}",
                    contextDe = "Zielkollokationen: ${mission.keyCollocationsToCatch.joinToString(", ")}",
                    instructionDe = "Verwenden Sie jede Zielkollokation in einem eigenen vollständigen Satz zum Thema des Beitrags.",
                    targetObjectiveDe = "Vom Erkennen zum aktiven, präzisen Gebrauch.",
                    sourceResourceTitle = mission.sourceName,
                    sourceResourceUrl = mission.externalUrl
                )
            )
        )

        return AuthenticLessonPlan(
            missionId = mission.id,
            epochDay = epochDay,
            title = mission.title,
            sourceName = mission.sourceName,
            beats = listOf(listeningBeat, productionBeat, precisionBeat).mapIndexed { index, beat ->
                val key = AuthenticLessonStore.lessonKey(epochDay, mission.id)
                beat.copy(authenticLessonId = key, authenticLessonStageId = "${key}_stage_$index",
                    authenticLessonStageOrdinal = index)
            }
        )
    }

    fun todaysLesson(
        missions: List<AuthenticListeningMission>,
        focusSkills: Set<C1SkillDomain>,
        weakPillars: Set<C1Pillar>,
        epochDay: Long
    ): AuthenticLessonPlan? {
        // Sunday is the review/adaptive day in the weekly rhythm: no new
        // authentic lesson, the existing SRS and mistake-repair beats dominate.
        if (WeeklyRhythm.weekdayIndex(epochDay) == 6) return null
        val mission = selectMission(missions, focusSkills, weakPillars, epochDay) ?: return null
        return assembleFromMission(mission, epochDay)
    }
}
