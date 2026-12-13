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
    correction: com.example.domain.errorjournal.MistakeCorrection? = null,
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
                    correction = correction,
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

/** The learner rejects a model-made correction (12 Dec 2026): the matching journal record is removed. */
fun MainViewModel.journalReject(category: MistakeCategory, wrongForm: String, correctForm: String) {
    val store = getApplication<android.app.Application>().errorJournalDataStore
    val key = com.example.domain.errorjournal.ErrorJournalEngine.keyOf(category, wrongForm.trim(), correctForm.trim())
    launchGuarded(Dispatchers.IO) {
        runCatching { ErrorJournalStore.remove(store, key) }
    }
}
