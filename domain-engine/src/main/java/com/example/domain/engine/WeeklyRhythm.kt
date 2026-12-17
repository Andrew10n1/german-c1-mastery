package com.example.domain.engine

import com.example.domain.model.C1SkillDomain

/**
 * Weekly training rhythm from the user's curriculum strategy: the week cycles
 * through skill emphases instead of training everything every day. The
 * controller adds a bounded selection bonus to beats whose primary skill
 * matches the day's focus; weakness weighting still applies on top, so a
 * serious weakness can dominate its day.
 *
 * Epoch-day arithmetic only: 1970-01-01 (epoch day 0) was a Thursday.
 */
object WeeklyRhythm {

    /** 0 = Monday ... 6 = Sunday. */
    fun weekdayIndex(epochDay: Long): Int = (((epochDay % 7) + 3) % 7).toInt()

    fun focusSkillsForEpochDay(epochDay: Long): Set<C1SkillDomain> = when (weekdayIndex(epochDay)) {
        0 -> setOf(C1SkillDomain.READING, C1SkillDomain.VOCABULARY)          // Montag: visuelle Lektüre & Wortschatz
        1 -> setOf(C1SkillDomain.LISTENING)                                  // Dienstag: Hören
        2 -> setOf(C1SkillDomain.SPEAKING, C1SkillDomain.PRAGMATICS)         // Mittwoch: Sprechen
        3 -> setOf(C1SkillDomain.TRANSFER, C1SkillDomain.PRAGMATICS)         // Donnerstag: Berufsdeutsch
        4 -> setOf(C1SkillDomain.WRITING, C1SkillDomain.GRAMMAR)             // Freitag: Schreiben & Grammatik
        5 -> setOf(C1SkillDomain.LISTENING, C1SkillDomain.TRANSFER)          // Samstag: Immersion
        else -> setOf(C1SkillDomain.RETENTION, C1SkillDomain.VOCABULARY)     // Sonntag: Wiederholung & Auswertung
    }

    fun focusLabelDe(epochDay: Long): String = when (weekdayIndex(epochDay)) {
        0 -> "Visuelle Lektüre & Wortschatz"
        1 -> "Hören"
        2 -> "Sprechen & Interaktion"
        3 -> "Berufsdeutsch"
        4 -> "Schreiben & Grammatik"
        5 -> "Immersion"
        else -> "Wiederholung & Auswertung"
    }

    /** Bounded EV/min bonus for beats serving today's focus skills. */
    const val FOCUS_EVPM_BONUS = 3.0f
}

/** Best-effort primary skill of a beat, for weekly-rhythm weighting. */
fun DailySessionBeat.primarySkill(): C1SkillDomain = when {
    beatType == DailyBeatType.ADAPTIVE_PROBE_BURST && quizProbes.firstOrNull()?.repairReview != null ->
        requireNotNull(quizProbes.first().repairReview).operation.skill
    writingPrompt != null -> C1SkillDomain.WRITING
    readingPassage != null -> C1SkillDomain.READING
    adaptiveProductionPrompts.isNotEmpty() -> adaptiveProductionPrompts.first().skill
    authenticListeningMission != null || mediaMission != null -> C1SkillDomain.LISTENING
    beatType == DailyBeatType.BLIND_LISTENING_SCENE -> C1SkillDomain.LISTENING
    beatType == DailyBeatType.NATIVE_MEDIA_IMMERSION -> C1SkillDomain.LISTENING
    beatType == DailyBeatType.SPONTANEOUS_SPEAKING -> C1SkillDomain.SPEAKING
    beatType == DailyBeatType.NATIVE_SPEED_ECHO -> C1SkillDomain.SPEAKING
    beatType == DailyBeatType.ADAPTIVE_PRODUCTION -> C1SkillDomain.SPEAKING
    beatType == DailyBeatType.SRS_VOCAB_BURST -> C1SkillDomain.VOCABULARY
    beatType == DailyBeatType.LIVE_TACTICAL_TRANSFER -> C1SkillDomain.TRANSFER
    beatType == DailyBeatType.DELAYED_TRANSFER -> C1SkillDomain.RETENTION
    personalizedExercise != null -> C1SkillDomain.PRAGMATICS
    else -> C1SkillDomain.GRAMMAR
}
