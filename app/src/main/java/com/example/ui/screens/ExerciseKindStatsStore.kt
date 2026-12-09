package com.example.ui.screens

import android.content.Context
import com.example.domain.engine.ArticleExerciseKind
import com.example.domain.engine.ExerciseTypeSelector

/**
 * Own small SharedPreferences file (excluded from backup) with the last [ExerciseTypeSelector.WINDOW] right/wrong results per
 * exercise kind, as a string of 0/1. Counters only: no answers, no text. Read by [ArticleExercisesSection] to avoid kinds the learner
 * already gets right (8 Dec 2026).
 */
internal object ExerciseKindStatsStore {
    private const val FILE = "sonare_exercise_kind_stats"
    private val lock = Any()

    /** Accuracy per kind, only for kinds with enough attempts. */
    fun accuracies(context: Context): Map<ArticleExerciseKind, Double> = runCatching {
        val prefs = context.applicationContext.getSharedPreferences(FILE, Context.MODE_PRIVATE)
        buildMap {
            ArticleExerciseKind.values().forEach { k ->
                ExerciseTypeSelector.accuracy(prefs.getString(k.name, null))?.let { put(k, it) }
            }
        }
    }.getOrDefault(emptyMap())

    fun record(context: Context, kind: ArticleExerciseKind, correct: Boolean) {
        runCatching {
            synchronized(lock) {
                val prefs = context.applicationContext.getSharedPreferences(FILE, Context.MODE_PRIVATE)
                prefs.edit().putString(kind.name, ExerciseTypeSelector.appendResult(prefs.getString(kind.name, null), correct)).apply()
            }
        }
    }
}
