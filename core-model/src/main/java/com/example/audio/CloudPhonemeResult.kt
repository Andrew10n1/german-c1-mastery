package com.example.audio

// Cloud pronunciation-assessment types shared by :ai-gemini (GeminiC1Service
// produces them) and :audio-app (GermanPhonemeAnalyzer consumes them). They
// live in :core-model so neither module depends on the other (1 Dec 2026,
// Instinct).

data class CloudPhonemeResult(
    val overallPronunciationPercent: Int,
    val flaggedWords: List<String>,
    val categoryScores: Map<String, Int>,
    val actionableTipDe: String,
    val alignmentEvents: List<PhonemeAlignmentEvent>,
    val confidence: Float
)

data class PhonemeAlignmentEvent(
    val word: String,
    val phoneme: String,
    val expectedIpa: String,
    val observedSound: String,
    val observation: String,
    val startMs: Int,
    val endMs: Int,
    val scorePercent: Int,
    val confidence: Float,
    val errorLabel: String?
)
