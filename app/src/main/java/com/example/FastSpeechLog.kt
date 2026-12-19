package com.example

import android.content.Context
import com.example.domain.weeklyletter.WeeklyRecapComposer.FastSpeechAttempt

/**
 * Checked Schnell-Diktat lines (12 Dec 2026, weekly recap): one entry per "Prüfen" with time, speed and words
 * understood. Device-local SharedPreferences, newest [MAX] kept; the weekly recap reads it to show whether fast native
 * speech is being understood better. Stores counts only, never the typed text.
 */
object FastSpeechLog {
    private const val PREFS = "fast_speech_log"
    private const val KEY = "entries"
    const val MAX = 600

    fun record(context: Context, attempt: FastSpeechAttempt) {
        val prefs = context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val lines = (prefs.getString(KEY, "").orEmpty().lines().filter { it.isNotBlank() } + encode(attempt)).takeLast(MAX)
        prefs.edit().putString(KEY, lines.joinToString("\n")).apply()
    }

    fun load(context: Context): List<FastSpeechAttempt> = entries(context).mapNotNull(::decode)

    /** A damaged result is not evidence that the learner did no dictation. */
    fun loadStrict(context: Context): List<FastSpeechAttempt> = entries(context).map { checkNotNull(decode(it)) }

    private fun entries(context: Context) = context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        .getString(KEY, "").orEmpty().lines().filter { it.isNotBlank() }

    fun encode(a: FastSpeechAttempt): String = "${a.atMs},${a.speed},${a.correctWords},${a.totalWords}"

    fun decode(raw: String): FastSpeechAttempt? {
        val p = raw.split(',')
        if (p.size != 4) return null
        return FastSpeechAttempt(
            atMs = p[0].trim().toLongOrNull() ?: return null,
            speed = p[1].trim().toFloatOrNull() ?: return null,
            correctWords = p[2].trim().toIntOrNull() ?: return null,
            totalWords = p[3].trim().toIntOrNull() ?: return null,
        ).takeIf { it.atMs > 0 && it.usable }
    }
}

/**
 * Own-use records of everyday expressions, read from the Alltagsdeutsch drill's device prefs ("alltag_progress",
 * value "seenDays,usedDays,lastDay,lastUsedDay" in epoch days). Read-only; empty until that drill has been used.
 */
object AlltagUseReader {
    private const val PREFS = "alltag_progress"

    fun load(context: Context): List<com.example.domain.weeklyletter.WeeklyRecapComposer.PhraseUse> =
        values(context).mapNotNull { decode(it as? String) }

    fun loadStrict(context: Context): List<com.example.domain.weeklyletter.WeeklyRecapComposer.PhraseUse> =
        values(context).map { checkNotNull(decode(it as? String)) }

    private fun values(context: Context) = context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE).all.values

    fun decode(raw: String?): com.example.domain.weeklyletter.WeeklyRecapComposer.PhraseUse? {
        val p = raw?.split(',')?.map { it.trim().toLongOrNull() ?: return null } ?: return null
        if (p.size != 4 || p[0] !in 0..Int.MAX_VALUE.toLong() || p[1] !in 0..Int.MAX_VALUE.toLong()) return null
        val uses = p[1].toInt()
        val lastDay = p[3]
        if (uses > 0 && lastDay < 0) return null
        return com.example.domain.weeklyletter.WeeklyRecapComposer.PhraseUse(usedDays = uses, lastUsedEpochDay = lastDay)
    }
}
