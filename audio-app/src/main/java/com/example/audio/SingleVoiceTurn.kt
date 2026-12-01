package com.example.audio

import com.example.ai.GeminiSpeechTurn

/**
 * Builds the single-voice TTS turn for the "Anhören" feature.
 *
 * Gemini 3.8 TTS treats input text strictly as a verbatim transcript: inline
 * directions ("Lies ... vor:") are spoken aloud. Delivery instructions belong
 * in speech_metadata (style), so the phrase itself must be the only text.
 */
private const val SINGLE_VOICE_STYLE =
    "Lies diesen deutschen Satz klar, idiomatisch und mit natürlicher Betonung vor"

fun buildSingleVoiceTurn(phrase: String): GeminiSpeechTurn =
    GeminiSpeechTurn(
        text = phrase,
        speaker = "single",
        style = SINGLE_VOICE_STYLE
    )
