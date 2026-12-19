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
        val saved: Boolean = false,
        val saving: Boolean = false,
        val saveError: String? = null
    ) : WordLookupUiState
    data class Failed(val word: String, val message: String) : WordLookupUiState
}

/** Sentence-level translation for the tap-vocab sheet ("Satz verstehen"). */
sealed interface SentenceTranslationUiState {
    data object Hidden : SentenceTranslationUiState
    data class Loading(val sentence: String) : SentenceTranslationUiState
    data class Ready(val sentence: String, val translation: String) : SentenceTranslationUiState
    data class Failed(val sentence: String, val messageDe: String) : SentenceTranslationUiState
}
