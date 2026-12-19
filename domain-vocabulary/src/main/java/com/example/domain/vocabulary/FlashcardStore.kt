package com.example.domain.vocabulary

import android.content.Context
import com.example.domain.model.C1VocabCard
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Leitner state per card in SharedPreferences (no DB migration). Format: id -> "box,dueDay". */
class FlashcardStore(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences("flashcards_v1", Context.MODE_PRIVATE)

    fun load(): Map<String, CardState> = runCatching {
        prefs.all.mapNotNull { (k, v) ->
            val p = (v as? String)?.split(",") ?: return@mapNotNull null
            val box = p.getOrNull(0)?.toIntOrNull() ?: return@mapNotNull null
            val due = p.getOrNull(1)?.toLongOrNull() ?: return@mapNotNull null
            k to CardState(box, due)
        }.toMap()
    }.getOrDefault(emptyMap())

    fun save(id: String, state: CardState) {
        prefs.edit().putString(id, "${state.box},${state.dueDay}").apply()
    }

    fun saveChecked(id: String, state: CardState): Boolean =
        prefs.edit().putString(id, "${state.box},${state.dueDay}").commit()
}

/**
 * One write path for a reviewed flashcard (TRACK C, 6 Dec 2026): the Leitner write
 * (box/dueDay in [FlashcardStore]) and the FSRS write (the shared SRS/mastery state via
 * [srsWriter]) behind a single call, replacing the two separate writes every session
 * used to do itself. During the migration BOTH models stay readable: [load] still
 * returns the Leitner map for the session queue and due counts, and the shared SRS
 * keeps its own per-card state — nothing is moved or deleted, only unified behind
 * this repository.
 */
class FlashcardReviewRepository(
    private val store: FlashcardStore,
    /** The shared SRS/FSRS write: (card, quality 1-4) — the app's onRateCard bridge. */
    private val srsWriter: (C1VocabCard, Int) -> Unit
) {
    /** Leitner states, unchanged — the session queue and due badges keep reading them. */
    fun load(): Map<String, CardState> = store.load()

    /**
     * Records one review in both models and returns the new Leitner state.
     * Library cards keep their original card id/pillar on the FSRS side
     * (FlashcardEngine.srsCardFor), so one card stays one schedule across surfaces.
     */
    fun recordReview(
        card: Flashcard,
        grade: CardGrade,
        today: Long,
        currentStates: Map<String, CardState>,
        libraryById: Map<String, C1VocabCard>
    ): CardState {
        val next = FlashcardEngine.nextState(currentStates[card.id], grade, today)
        store.save(card.id, next)
        srsWriter(FlashcardEngine.srsCardFor(card, libraryById), FlashcardEngine.srsQuality(grade))
        return next
    }
}

/** The shared schedule is authoritative. An auxiliary mirror failure must not replay an already saved review. */
data class ConfirmedFlashcardReview(val localState: CardState, val sharedDueAt: Long?, val mirrorSaved: Boolean)

class ConfirmedFlashcardReviewer(
    private val store: FlashcardStore,
    private val sharedWriter: (suspend (C1VocabCard, Int, String) -> Long)?
) {
    suspend fun save(card: Flashcard, grade: CardGrade, today: Long, previous: CardState?,
        libraryById: Map<String, C1VocabCard>, attemptId: String): ConfirmedFlashcardReview {
        val local = FlashcardEngine.nextState(previous, grade, today)
        val due = sharedWriter?.invoke(FlashcardEngine.srsCardFor(card, libraryById), FlashcardEngine.srsQuality(grade), attemptId)
        val mirrored = withContext(Dispatchers.IO) {
            try { store.saveChecked(card.id, local) }
            catch (cancelled: CancellationException) { throw cancelled }
            catch (_: Exception) { false }
        }
        check(mirrored || due != null) { "Local review could not be saved" }
        return ConfirmedFlashcardReview(local, due, mirrored)
    }
}
