package com.example.ui.components

import com.example.domain.vocabulary.ContextualWordMeaning

/** Tap-word lookup sheet state, owned by the components module that renders it. */
sealed interface WordLookupUiState {
    data object Idle : WordLookupUiState
    data class Loading(val word: String, val sentence: String) : WordLookupUiState
    data class Ready(
        val word: String,
        val sentence: String,
        val meaning: ContextualWordMeaning,
        val saved: Boolean = false
    ) : WordLookupUiState
    data class Failed(val word: String, val message: String) : WordLookupUiState
}
