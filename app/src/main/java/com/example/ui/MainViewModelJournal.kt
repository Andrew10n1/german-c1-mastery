package com.example.ui

import androidx.lifecycle.viewModelScope
import com.example.data.settings.ErrorJournalStore
import com.example.data.settings.errorJournalDataStore
import com.example.domain.errorjournal.MistakeCategory
import com.example.domain.errorjournal.MistakeObservation
import com.example.domain.errorjournal.MistakeSkill
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/**
 * Fehler-Journal write path — Lane H, 3 Dec 2026 (Instinct).
 *
 * Small helpers that real mistake sources call (pilot quiz picks, puzzle, writing
 * feedback, dictation misses). Blank or identical wrong/correct pairs are ignored,
 * so callers can pass raw results without pre-checking.
 */
fun MainViewModel.journalMistake(
    category: MistakeCategory,
    skill: MistakeSkill,
    wrongForm: String,
    correctForm: String,
    context: String = "",
) {
    val wrong = wrongForm.trim()
    val correct = correctForm.trim()
    if (wrong.isEmpty() || correct.isEmpty() || wrong.equals(correct, ignoreCase = true)) return
    val store = getApplication<android.app.Application>().errorJournalDataStore
    launchGuarded(Dispatchers.IO) {
        runCatching {
            ErrorJournalStore.record(
                store,
                MistakeObservation(
                    category = category,
                    skill = skill,
                    wrongForm = wrong,
                    correctForm = correct,
                    context = context.trim(),
                    observedAtEpochSec = System.currentTimeMillis() / 1000,
                ),
            )
        }
    }
}

/** A correct production of [correctForm]: retires matching open patterns after a streak. */
fun MainViewModel.journalCorrectForm(correctForm: String) {
    if (correctForm.isBlank()) return
    val store = getApplication<android.app.Application>().errorJournalDataStore
    launchGuarded(Dispatchers.IO) {
        runCatching { ErrorJournalStore.markCorrectForm(store, correctForm) }
    }
}

/**
 * A finished Gesprächspartner (KI) conversation as SPEAKING evidence (12 Dec 2026). Only sessions with enough KI-checked
 * turns carry a score; the evaluator name marks it as model-graded ("gemini"), so SkillAbilityEstimator weights it as an
 * AI rubric (reliability 0.6) and the confidence stays moderate. Spontaneous conversation is the speaking the owner most
 * wants measured, so it counts as SPEAKING, not WRITING, even when a turn was typed.
 */
fun MainViewModel.recordPartnerSession(result: com.example.PartnerSessionResult) {
    val score = result.scorePercent ?: return
    launchGuarded {
        runCatching {
            diagnosticController.recordLearningObservation(
                observationId = "partner-" + java.util.UUID.randomUUID(),
                taskType = "CONVERSATION_PARTNER",
                itemVersion = result.scenarioId,
                pillar = null,
                scorePercent = score,
                dimensionsJson = org.json.JSONObject()
                    .put("errorFreeTurns", result.errorFreeTurns)
                    .put("naturalTurns", result.naturalTurns)
                    .put("checkedTurns", result.checkedTurns)
                    .toString(),
                rawEvidenceJson = org.json.JSONObject()
                    .put("learnerTurns", result.learnerTurns)
                    .put("corrections", result.corrections.size)
                    .toString(),
                evaluatorVersion = "gemini-" + com.example.ConversationPartner.PROMPT_ID,
                confidence = 0.5f,
                isValid = true,
                promptId = result.scenarioId,
                skillDomain = com.example.domain.model.C1SkillDomain.SPEAKING
            )
        }
    }
}
