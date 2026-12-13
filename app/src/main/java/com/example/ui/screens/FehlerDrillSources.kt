package com.example.ui.screens

import android.content.Context
import com.example.data.curriculum.GrammarClozeLoader
import com.example.data.resource.LiveTextPool
import com.example.domain.errorjournal.DrillSourceSentence

/**
 * Real sentences for the Fehler-Drill (12 Dec 2026): the bundled cloze banks (Wikipedia, Wikinews, Tatoeba, UD German-GSD,
 * each with its source) and the live texts of the day (articles and transcripts). No sentence is written here.
 */
internal fun fehlerDrillSources(context: Context): List<DrillSourceSentence> {
    val cloze = runCatching { GrammarClozeLoader.load(context) }.getOrDefault(emptyList())
        .filter { it.sentenceGap.contains("____") }
        .map { DrillSourceSentence(it.sentenceGap.replace("____", it.answer), it.sourceTitle?.takeIf { t -> t.isNotBlank() } ?: it.source) }
    val live = LiveTextPool.snapshot().flatMap { t ->
        t.text.split(Regex("(?<=[.!?])\\s+")).map { it.trim() }.filter { it.length in 25..180 }
            .map { DrillSourceSentence(it, t.sourceName) }
    }
    return (cloze + live).distinctBy { it.sentence }
}
