package com.example.ui

import com.example.domain.engine.WritingRevisionLoop
import com.example.domain.engine.WritingRevisionRound

/** The exact text and task an assessment is allowed to describe. */
data class WritingAssessmentTarget(
    val topic: String,
    val draft: String,
    val isRevision: Boolean,
    val originalDraft: String? = null
)

/** Small main-thread state machine shared by the writing room and the session. */
internal class WritingAttemptLifecycle {
    data class Attempt(
        val id: Int,
        val target: WritingAssessmentTarget,
        val previous: WritingRevisionRound?
    )

    sealed interface Start {
        data class Ready(val attempt: Attempt) : Start
        data class Refused(val germanMessage: String) : Start
        data object Ignored : Start
    }

    private var serial = 0
    private var active: Attempt? = null
    private var failed: Attempt? = null
    private var scored: Pair<WritingAssessmentTarget, WritingRevisionRound>? = null
    private val revisionLoop = WritingRevisionLoop()

    fun start(target: WritingAssessmentTarget): Start {
        if (active != null) return Start.Ignored
        val old = scored
        if (old?.first == target) return Start.Ignored
        failed = null
        if (target.draft.isBlank()) return Start.Refused("Bitte gib einen deutschen Absatz zur Diagnose ein.")
        val previous = if (target.isRevision) {
            val original = target.originalDraft
            val sameCycle = original != null && old != null && old.first.topic == target.topic &&
                (old.first.originalDraft ?: old.first.draft) == original
            val round = old?.second?.takeIf { sameCycle }
            if (round == null) return Start.Refused(
                "Die Bewertung der ersten Fassung fehlt. Lass zuerst den Entwurf bewerten. Deine Überarbeitung bleibt erhalten."
            )
            if (round.roundNumber >= WritingRevisionLoop.DEFAULT_MAX_ROUNDS) return Start.Refused(
                "Für diesen Schreibzyklus sind alle Bewertungsrunden ausgeschöpft."
            )
            if (revisionLoop.isUnchanged(round.draft, target.draft)) return Start.Refused(
                "Ändere den zuletzt bewerteten Text, bevor du eine weitere Bewertung startest."
            )
            round
        } else null
        return Start.Ready(activate(target, previous))
    }

    fun retry(topic: String?): Attempt? {
        val prior = failed ?: return null
        if (active != null || (!topic.isNullOrBlank() && prior.target.topic != topic)) return null
        return activate(prior.target, prior.previous)
    }

    private fun activate(target: WritingAssessmentTarget, previous: WritingRevisionRound?): Attempt {
        failed = null
        return Attempt(++serial, target, previous).also { active = it }
    }

    fun accepts(attempt: Attempt): Boolean = active?.id == attempt.id

    fun fail(attempt: Attempt): Boolean {
        if (!accepts(attempt)) return false
        active = null
        failed = attempt
        return true
    }

    fun succeed(attempt: Attempt, round: WritingRevisionRound): Boolean {
        if (!accepts(attempt)) return false
        active = null
        failed = null
        scored = attempt.target to round
        return true
    }

    fun reset() {
        active = null
        failed = null
        scored = null
    }
}
