package com.example.domain.speaking

import com.example.ai.AIProvider
import com.example.domain.speaking.SpeakingPartner.Correction
import com.example.domain.speaking.SpeakingPartner.Turn

/**
 * Screen-independent state machine for one speaking-partner conversation.
 * The UI feeds it recognised text ([onLearnerSpoke]) and speaks [PartnerState.lastPartnerText]
 * with TextToSpeech. Nothing here touches Android, so it is unit-testable.
 * A silent or empty recognition never counts as a turn.
 */
class SpeakingPartnerSession(
    val scenario: SpeakingPartner.Scenario,
    private val provider: AIProvider?,
    private val level: String = "C1",
    private val focusLabels: List<String> = emptyList(),
    private val maxTurns: Int = SpeakingPartner.DEFAULT_MAX_TURNS
) {
    enum class Phase { NotStarted, WaitingForLearner, PartnerThinking, Finished }

    data class PartnerState(
        val phase: Phase,
        val history: List<Turn>,
        val lastPartnerText: String?,
        val corrections: List<Correction>,
        val aiUsed: Boolean
    )

    private val history = mutableListOf<Turn>()
    private val corrections = mutableListOf<Correction>()
    private var aiUsed = false
    private var phase = Phase.NotStarted

    fun state() = PartnerState(phase, history.toList(), history.lastOrNull { !it.fromLearner }?.text, corrections.toList(), aiUsed)

    /** Partner opens the conversation. */
    suspend fun start(): PartnerState {
        if (phase != Phase.NotStarted) return state()
        history += Turn(false, scenario.openingDe)
        phase = Phase.WaitingForLearner
        return state()
    }

    suspend fun onLearnerSpoke(recognised: String): PartnerState {
        val text = recognised.trim()
        if (phase != Phase.WaitingForLearner || text.isEmpty()) return state()
        history += Turn(true, text)
        if (SpeakingPartner.isFinished(history, maxTurns)) {
            phase = Phase.Finished
            // Still collect the correction for the last turn, but no further question is needed.
            collect(SpeakingPartner.reply(provider, scenario, history, level, focusLabels))
            return state()
        }
        phase = Phase.PartnerThinking
        val r = SpeakingPartner.reply(provider, scenario, history, level, focusLabels)
        collect(r)
        history += Turn(false, r.replyDe)
        phase = Phase.WaitingForLearner
        return state()
    }

    private fun collect(r: SpeakingPartner.PartnerReply) {
        if (r.source == "gemini") aiUsed = true
        corrections += r.corrections
    }

    fun finishEarly(): PartnerState { phase = Phase.Finished; return state() }

    fun summary() = SpeakingPartner.summarize(history, corrections, aiUsed)
}
