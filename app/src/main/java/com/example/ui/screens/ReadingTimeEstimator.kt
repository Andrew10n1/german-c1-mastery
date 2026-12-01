package com.example.ui.screens

import kotlin.math.ceil

private val readingTimeWhitespace = Regex("\\s+")

/** Estimates reading duration at 200 words per minute, rounded up and clamped to at least one minute. */
internal fun estimateReadingTimeMinutes(text: String): Int {
    val words = text.split(readingTimeWhitespace).count { it.isNotBlank() }
    return maxOf(1, ceil(words / 200.0).toInt())
}
