package com.example.domain.engine

/** An explicitly accepted final transcript tied to its stage; not acoustic/phonetic evidence. */
class AcceptedAuthenticSpeech internal constructor(val stageId: String, val text: String)

/** Process-local state for one explicit microphone take. Never restore accepted audio as typed input. */
data class AuthenticSpeechTake(val stageId: String) {
    enum class State { Idle, Capturing, WaitingForFinal, Review, Accepted, Unavailable }
    private var generation = 0L
    var state = State.Idle
        private set
    var finalizedText = ""
        private set

    fun begin(allowed: Boolean): Long? {
        invalidate()
        state = if (allowed) State.Capturing else State.Unavailable
        return generation.takeIf { allowed }
    }

    fun awaitFinal(token: Long): Boolean {
        if (token != generation || state != State.Capturing) return false
        state = State.WaitingForFinal
        return true
    }

    fun final(token: Long, text: String): Boolean {
        if (token != generation || state !in setOf(State.Capturing, State.WaitingForFinal)) return false
        finalizedText = text.trim()
        state = if (finalizedText.isBlank()) State.Unavailable else State.Review
        return state == State.Review
    }

    fun accept(token: Long, displayedStageId: String): AcceptedAuthenticSpeech? {
        if (token != generation || displayedStageId != stageId || state != State.Review) return null
        state = State.Accepted
        return AcceptedAuthenticSpeech(stageId, finalizedText)
    }

    fun invalidate() {
        ++generation
        finalizedText = ""
        state = State.Idle
    }
}
