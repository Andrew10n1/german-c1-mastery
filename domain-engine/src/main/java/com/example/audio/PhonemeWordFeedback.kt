package com.example.audio

enum class PhonemeStatus {
    UNASSESSED,
    CLEAR,
    BORDERLINE,
    FOCUS
}

data class PhonemeWordFeedback(
    val word: String,
    val targetPhonemeSpan: String,
    val ipaSymbol: String,
    val category: GermanPhonemeCategory,
    val status: PhonemeStatus,
    val tipDe: String,
    val scorePercent: Int?,
    val startMs: Int? = null,
    val endMs: Int? = null
)
