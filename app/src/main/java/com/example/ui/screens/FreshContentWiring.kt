package com.example.ui.screens

import android.content.Context
import com.example.Feature
import com.example.FeatureFlags
import com.example.data.local.CachedArticleBodyEntity
import com.example.domain.engine.ArticleExerciseKind
import com.example.domain.engine.GrammarDueQueue
import com.example.domain.engine.GrammarPatternStore
import com.example.domain.engine.RealTextAttachment
import com.example.domain.engine.ResourceRoiRanker
import com.example.domain.engine.StudyHistory
import com.example.domain.engine.TextLevelEstimator
import java.io.File

/**
 * Glue between the background harvest and the Text-des-Tages pool (14 Dec 2026). Kept out of MainViewModel so the worker, the
 * view model and the tests share one implementation: how a cached article becomes a pool candidate, and which learner
 * evidence the need-based switch ([Feature.NEED_BASED_CONTENT]) adds. Every function degrades to "no evidence" on failure.
 */
internal object FreshContentWiring {
    private const val MAX_CHARS = 6000

    /** Whole non-blank paragraphs up to about 6000 characters, joined by newlines. */
    fun capAtParagraphs(paragraphs: List<String>): String {
        val out = StringBuilder()
        for (p in paragraphs) {
            val t = p.trim()
            if (t.isEmpty()) continue
            if (out.isNotEmpty() && out.length + t.length > MAX_CHARS) break
            if (out.isNotEmpty()) out.append('\n')
            out.append(t)
        }
        return out.toString()
    }

    /** A cached (harvested or read) article as a pool candidate; the id prefix is what the session card uses to find it again. */
    fun candidateFor(cached: CachedArticleBodyEntity, band: TextLevelEstimator.Band?): RealTextAttachment =
        RealTextAttachment(
            id = "artikel:" + cached.url, title = cached.title, sourceName = cached.sourceName, sourceUrl = cached.url,
            text = capAtParagraphs(cached.body.lines()), band = band
        )

    /** Due grammar patterns per exercise kind; empty when the switch is off or the store cannot be read. */
    fun dueGrammarKinds(context: Context, nowMs: Long = System.currentTimeMillis()): Map<ArticleExerciseKind, Int> {
        if (!FeatureFlags.isEnabled(Feature.NEED_BASED_CONTENT)) return emptyMap()
        return runCatching {
            val states = GrammarPatternStore(File(context.applicationContext.filesDir, "fsrs")).load()
            ResourceRoiRanker.dueGrammarKinds(GrammarDueQueue.due(states, emptySet(), nowMs).map { it.pattern.id })
        }.getOrDefault(emptyMap())
    }

    /** Learner accuracy per source for need-based fetching; empty when the switch is off. */
    fun harvestSourceAccuracy(context: Context): Map<String, Double> {
        if (!FeatureFlags.isEnabled(Feature.NEED_BASED_CONTENT)) return emptyMap()
        return runCatching { StudyHistory.sourceAccuracy(StudyHistoryStore.load(context)) }.getOrDefault(emptyMap())
    }
}
