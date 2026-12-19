package com.example.ui

import com.example.ui.components.WordLookupUiState

/** A local write belongs to the exact visible lookup which was accepted by the learner. */
internal class TappedWordSaveAttempt private constructor(
    private val lookupId: Int,
    val pending: WordLookupUiState.Ready
) {
    sealed interface Result {
        data object Saved : Result
        data class Failed(val message: String) : Result
        data object Cancelled : Result
    }

    fun finish(currentLookupId: Int, current: WordLookupUiState, result: Result): WordLookupUiState.Ready? {
        if (lookupId != currentLookupId || current !== pending) return null
        return pending.copy(
            saved = result == Result.Saved,
            saving = false,
            saveError = (result as? Result.Failed)?.message
        )
    }

    companion object {
        fun begin(lookupId: Int, state: WordLookupUiState): TappedWordSaveAttempt? {
            val ready = state as? WordLookupUiState.Ready ?: return null
            if (ready.saved || ready.saving) return null
            return TappedWordSaveAttempt(lookupId, ready.copy(saving = true, saveError = null))
        }
    }
}
