package com.example.domain.engine

/**
 * Nacherzählen delivery facts (8 Dec 2026): tempo, filler words and sentence count of a spoken retelling. Rules only, no model,
 * no grade, and nothing about the learner's grammar. Each recorded take brings its own measured speaking time (from the
 * speech recogniser's start/end of speech), so tempo is words per measured speaking minute over the takes that have one.
 * Sentences are counted only when the recogniser wrote sentence punctuation; many do not, and then the count is unknown
 * rather than guessed.
 */
object RetellDelivery {
    const val ASK_MIN_SENTENCES = 4
    const val ASK_MAX_SENTENCES = 6
    /** Below this much measured speech the words-per-minute figure is too noisy to show. */
    const val MIN_MEASURED_SEC = 5f
    private val WORD = Regex("[\\p{L}ÄÖÜäöüß]+")
    private val SENTENCE_END = Regex("[.!?…]+")

    /** One recogniser take: its text, its measured speaking time if the recogniser reported one, and fillers found in it. */
    data class Take(val text: String, val durationSec: Float?, val fillers: List<String>)

    enum class LengthCheck { BELOW, IN_RANGE, ABOVE, UNKNOWN }

    data class Result(
        val words: Int,
        /** Null when the recogniser wrote no sentence punctuation (count not knowable). */
        val sentences: Int?,
        val lengthCheck: LengthCheck,
        /** Null when no take had a measured duration, or too little speech was measured. */
        val wordsPerMinute: Int?,
        val measuredSeconds: Float,
        val fillers: List<String>
    )

    fun wordCount(text: String): Int = WORD.findAll(text).count()

    /** Sentences split at . ! ? … ; null when the text has no such punctuation. A trailing fragment counts as a sentence. */
    fun sentenceCount(text: String): Int? {
        if (!SENTENCE_END.containsMatchIn(text)) return null
        return text.split(SENTENCE_END).count { wordCount(it) > 0 }
    }

    fun lengthCheck(sentences: Int?): LengthCheck = when {
        sentences == null -> LengthCheck.UNKNOWN
        sentences < ASK_MIN_SENTENCES -> LengthCheck.BELOW
        sentences > ASK_MAX_SENTENCES -> LengthCheck.ABOVE
        else -> LengthCheck.IN_RANGE
    }

    /** [fullText] is the whole retelling when the screen holds it separately from [takes] (takes are not saved over rotation). */
    fun analyze(takes: List<Take>, fullText: String? = null): Result {
        val text = (fullText ?: takes.joinToString(" ") { it.text.trim() }).trim()
        val measured = takes.filter { (it.durationSec ?: 0f) > 0f }
        val seconds = measured.sumOf { (it.durationSec ?: 0f).toDouble() }.toFloat()
        val wpm = if (seconds >= MIN_MEASURED_SEC) {
            (measured.sumOf { wordCount(it.text) } * 60f / seconds).toInt().coerceIn(0, 240)
        } else null
        val sentences = sentenceCount(text)
        return Result(wordCount(text), sentences, lengthCheck(sentences), wpm, seconds, takes.flatMap { it.fillers })
    }
}
