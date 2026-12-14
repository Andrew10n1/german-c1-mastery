package com.example.domain.engine

import com.example.domain.model.C1Pillar
import com.example.domain.model.C1SkillDomain

/**
 * What the planner needs to know about one native-speed clip (assets native_speed/clips.json, loaded by the app).
 * Plain data so the planner stays pure: no Android, no assets, no clock.
 */
data class TempoClipCandidate(
    val id: String,
    val show: String,
    val episodeTitle: String,
    val wordsPerMinute: Int,
    val syllablesPerSecond: Double,
    /** Confident transcript lines the clip offers for say-it-back; a clip with fewer than [TempoStepPlanner.LINES] is not offered. */
    val usableLines: Int
)

/**
 * "Echtes Tempo" as a step of the daily plan (14 Dec 2026, behind Feature.ECHTES_TEMPO_STEP): one real podcast clip,
 * a few lines heard at native speed and said back. Pure functions only. The step is scheduled when the learner's
 * listening or speaking is a measured (or stated) weakness, replaces the least important beat instead of lengthening
 * the session, and never touches repair, assessed production, Discover or a connected lesson. The clip text is a
 * Whisper machine transcript; the player labels it "Maschinell transkribiert · modellgeschätzt".
 */
object TempoStepPlanner {
    /** Lines per step: a few, so the step stays about three minutes. */
    const val LINES = 3

    /** Below this session length there is no room for one more kind of step. */
    const val MIN_GOAL_MINUTES = 12

    /** [SkillGapPlanner.WEAKNESS_PRIORITY]: the gap bonus from which a skill counts as a weakness. */
    const val GAP_THRESHOLD = 1.25f

    /** Gap from which the learner gets the slower end of the clip range. */
    const val STRONG_GAP = 3.0f

    private const val SECONDS_PER_LINE = 50
    private val skills = setOf(C1SkillDomain.LISTENING, C1SkillDomain.SPEAKING)

    /** Why the step is (not) scheduled today; [reasonDe] is shown as the beat's controller reason. */
    data class Decision(val scheduled: Boolean, val gap: Float, val reasonDe: String)

    fun decide(
        goalMinutes: Int,
        skillGapBonuses: Map<C1SkillDomain, Float>,
        fluencyFocus: Set<C1SkillDomain>,
        commanderEnabled: Boolean = false,
        commanderBeatTypes: Set<DailyBeatType> = DailyBeatType.entries.toSet(),
        hasClips: Boolean = true
    ): Decision {
        val gap = skills.maxOf { skillGapBonuses[it] ?: 0f }
        val focused = fluencyFocus.any { it in skills }
        return when {
            !hasClips -> Decision(false, gap, "Keine Clips")
            goalMinutes < MIN_GOAL_MINUTES -> Decision(false, gap, "Sitzung zu kurz")
            commanderEnabled && DailyBeatType.NATIVE_SPEED_ECHO !in commanderBeatTypes -> Decision(false, gap, "Im eigenen Mix abgewählt")
            focused -> Decision(true, gap, "Dein Schwerpunkt: Sprechen und schnelles Hören. Ein echter Clip im Originaltempo, nachsprechen.")
            gap >= GAP_THRESHOLD -> Decision(true, gap, "Hören und Sprechen sind gerade deine Lücke. Ein echter Clip im Originaltempo, nachsprechen.")
            else -> Decision(false, gap, "Keine Lücke bei Hören und Sprechen")
        }
    }

    /**
     * One clip for today. Clips with too few usable lines are skipped. A bigger gap picks from the slower end of the
     * measured tempo range, a small or no gap from the faster end; inside a window of up to five neighbours the
     * [stintOffset] rotates, so the same clip does not return every day. Deterministic for the same inputs.
     */
    fun pickClip(clips: List<TempoClipCandidate>, gap: Float, stintOffset: Int, recentIds: Set<String> = emptySet()): TempoClipCandidate? {
        val usable = clips.filter { it.usableLines >= LINES }.sortedBy { it.syllablesPerSecond }
        if (usable.isEmpty()) return null
        val fresh = usable.filter { it.id !in recentIds }.ifEmpty { usable }
        // 0.0 = slowest end, 1.0 = fastest end.
        val position = (1f - (gap / STRONG_GAP)).coerceIn(0f, 1f)
        val center = (position * (fresh.size - 1)).toInt()
        val from = (center - 2).coerceAtLeast(0)
        val to = (from + 5).coerceAtMost(fresh.size)
        val window = fresh.subList(from, to)
        return window[Math.floorMod(stintOffset, window.size)]
    }

    fun buildBeat(clip: TempoClipCandidate, decision: Decision, stintOffset: Int, targetPillar: C1Pillar): DailySessionBeat {
        val seconds = LINES * SECONDS_PER_LINE
        return DailySessionBeat(
            id = "beat_tempo_${clip.id}_$stintOffset",
            sectorNumber = 0,
            beatType = DailyBeatType.NATIVE_SPEED_ECHO,
            title = "Echtes Tempo: ${clip.show}",
            controllerReason = decision.reasonDe,
            estimatedMinutes = SessionActivityDurationEstimator.ceilMinutes(seconds),
            playableDurationSeconds = seconds,
            targetPillar = targetPillar,
            evPerMinute = 0f,
            adaptation = BeatAdaptationSpec(
                adaptationBadge = "ECHTES TEMPO",
                modifiedConstraintDe = "Hören, im Originaltempo nachsprechen, $LINES Zeilen. Text: maschinell transkribiert, modellgeschätzt.",
                targetLatencySeconds = 8,
                recommendedAudioRate = 1.0f,
                scaffoldingLevel = 1
            ),
            sessionPhase = SessionPhase.PRODUCE,
            nativeSpeedClipId = clip.id
        )
    }

    /** Whether [beat] may be swapped out for the tempo step. Urgent slots, the Discover beat and lesson stages stay. */
    private fun replaceable(beat: DailySessionBeat): Boolean =
        beat.remediationPlan == null &&
            !SessionLengthPlanner.isDueReviewBeat(beat) &&
            beat.adaptiveTask == null &&
            beat.authenticLessonId == null &&
            !beat.id.startsWith("beat_probe_repair") &&
            beat.beatType != DailyBeatType.ADAPTIVE_PRODUCTION &&
            beat.beatType != DailyBeatType.NATIVE_SPEED_ECHO &&
            beat.sessionPhase != SessionPhase.DISCOVER &&
            beat.adaptation?.adaptationBadge?.contains("ANTI-ÜBERSETZUNG") != true

    /**
     * Puts [tempo] into an already sequenced queue without making the session longer: it takes the place of the
     * replaceable beat with the lowest EVPM that covers the new step's time and whose phase another beat also holds, and sits
     * after the last Listen beat, else at the end. Returns [beats] unchanged when the queue already has a tempo step,
     * is a connected lesson, is too short, or has nothing replaceable.
     */
    fun insert(beats: List<DailySessionBeat>, tempo: DailySessionBeat): List<DailySessionBeat> {
        if (beats.size < 3) return beats
        if (beats.any { it.beatType == DailyBeatType.NATIVE_SPEED_ECHO || it.authenticLessonId != null || it.repoUnit != null }) return beats
        fun phaseOf(b: DailySessionBeat) = b.sessionPhase ?: StintSequenceOptimizer.naturalPhase(b)
        val tempoSeconds = SessionActivityDurationEstimator.estimateSeconds(tempo)
        val victim = beats
            .filter {
                replaceable(it) &&
                    it.estimatedMinutes >= tempo.estimatedMinutes &&
                    SessionActivityDurationEstimator.estimateSeconds(it) >= tempoSeconds &&
                    beats.count { o -> phaseOf(o) == phaseOf(it) } > 1
            }
            .minByOrNull { it.evPerMinute }
            ?: return beats
        val without = beats.filter { it.id != victim.id }
        val at = (without.indexOfLast { phaseOf(it) == SessionPhase.LISTEN } + 1).takeIf { it > 0 } ?: without.size
        return (without.take(at) + tempo + without.drop(at)).mapIndexed { i, b -> b.copy(sectorNumber = i + 1) }
    }

    /** The whole step in one call: decide, pick, build, insert. [beats] is returned unchanged when nothing is scheduled. */
    fun apply(
        beats: List<DailySessionBeat>,
        clips: List<TempoClipCandidate>,
        goalMinutes: Int,
        skillGapBonuses: Map<C1SkillDomain, Float>,
        fluencyFocus: Set<C1SkillDomain>,
        stintOffset: Int,
        targetPillar: C1Pillar,
        commanderEnabled: Boolean = false,
        commanderBeatTypes: Set<DailyBeatType> = DailyBeatType.entries.toSet(),
        recentClipIds: Set<String> = emptySet()
    ): List<DailySessionBeat> {
        val decision = decide(goalMinutes, skillGapBonuses, fluencyFocus, commanderEnabled, commanderBeatTypes, clips.isNotEmpty())
        if (!decision.scheduled) return beats
        val clip = pickClip(clips, decision.gap, stintOffset, recentClipIds) ?: return beats
        return insert(beats, buildBeat(clip, decision, stintOffset, targetPillar))
    }
}
