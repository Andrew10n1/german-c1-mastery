package com.example.ui.screens

import android.content.Context
import com.example.BuildConfig

/** QA-only, local public-domain playback fixtures. Not reviewed colloquial course material. */
internal data class RetellTransferItem(
    val id: String,
    val clipId: String,
    val sentenceIndex: Int,
    val question: String,
    val choices: List<String>,
    val correct: Int,
    val hint: String,
    val speak: String,
)

/** Disposable fixture state. No real item can gain evidence through this QA path. */
internal class StudioTransferFixture private constructor(context: Context) {
    private val prefs = context.getSharedPreferences("qa_retell_transfer_v1", Context.MODE_PRIVATE)
    val dueAtMs: Long get() = prefs.getLong("due_ms", 0L)
    fun pick(item: RetellTransferItem): Int? = prefs.getInt(item.id, -1).takeIf { it in item.choices.indices }
    fun saveFirstChoice(item: RetellTransferItem, index: Int): Boolean {
        if (item !in items || index !in item.choices.indices || pick(item) != null) return false
        return prefs.edit().putInt(item.id, index).commit()
    }

    fun scheduleLater(nowMs: Long): Boolean {
        if (pick(first) == null || dueAtMs > 0L) return false
        return prefs.edit().putLong("due_ms", nowMs + DELAY_MS).commit()
    }

    fun current(nowMs: Long): RetellTransferItem = if (dueAtMs in 1..nowMs) recheck else first

    companion object {
        private const val DELAY_MS = 60_000L // Compressed device-only delay, not a study cadence.
        val first = RetellTransferItem(
            id = "qa-retell-qualifier-exposition",
            clipId = "freud_ueber_psychoanalyse_s03_01",
            sentenceIndex = 0,
            question = "Warum war die erste Darstellung so einfach?",
            choices = listOf("Der Vortragende wollte seine Erklärung kürzen.", "Der Vortragende hält die Aussage immer für richtig.", "Der Vortragende wechselt zu einem anderen Thema."),
            correct = 0,
            hint = "Er nennt einen Grund für die Vereinfachung und schränkt zugleich ein, wie allgemein die Aussage gilt.",
            speak = "Eine Kollegin schlägt Dienstag vor. Der Termin passt, aber du kannst erst nach dem letzten Test zusagen. Sag ihr das in einem Satz.",
        )
        val recheck = RetellTransferItem(
            id = "qa-retell-qualifier-fiction",
            clipId = "kafka_strafkolonie_s01_04",
            sentenceIndex = 1,
            question = "Worauf stützt der Reisende seinen Einwand?",
            choices = listOf("Er hat noch keinen Brief geschrieben.", "Ihm fehlt die Erfahrung mit solchen Verfahren.", "Der Kommandant hat den Brief nicht gelesen."),
            correct = 1,
            hint = "Der Reisende widerspricht der Einschätzung seines Einflusses. Er begründet das mit seiner fehlenden Sachkenntnis.",
            speak = "Eine Kollegin erwartet, dass du allein entscheidest. Sag, was du beitragen kannst und wo du ihren Rat brauchst.",
        )
        private val items = setOf(first, recheck)
        fun create(context: Context): StudioTransferFixture? = if (BuildConfig.DEBUG) StudioTransferFixture(context) else null
    }
}
