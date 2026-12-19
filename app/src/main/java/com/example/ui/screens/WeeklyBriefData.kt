package com.example.ui.screens

import android.content.Context
import com.example.data.local.AppDatabase
import com.example.data.settings.ErrorJournalStore
import com.example.data.settings.errorJournalDataStore
import com.example.domain.weeklyletter.WeeklyBriefFacts
import com.example.domain.weeklyletter.WeeklyBriefWindow
import com.example.domain.weeklyletter.WeeklyLetter
import com.example.domain.weeklyletter.WeeklyLetterComposer
import kotlinx.coroutines.flow.first

/** Loading is separate from the recap, so a failed activity source can't become a quiet week. */
internal class LocalWeeklyBriefData(
    private val context: Context,
    private val db: AppDatabase = AppDatabase.getInstance(context),
) {
    suspend fun readLetter(window: WeeklyBriefWindow): WeeklyLetter {
        val journal = ErrorJournalStore.readJournal(context.errorJournalDataStore)
        check(journal is ErrorJournalStore.JournalRead.Ready && journal.unreadableRows == 0) {
            "The journal is not complete"
        }
        val results = db.diagnosticDao().getScoredLearningObservationsInWindow(window.startMs, window.asOfMs)
        val stages = db.authenticLessonDao().observeStages().first().filter { it.status == "COMPLETED" }
        val words = db.savedVocabularyDao().observeWords().first()
        val facts = WeeklyBriefFacts.assemble(window,
            results.map { WeeklyBriefFacts.SessionResult(it.sessionId, it.createdAt, it.isValid && it.scorePercent != null) },
            stages.map { WeeklyBriefFacts.Stage(it.completedAt, it.estimatedMinutes) },
            words.map { WeeklyBriefFacts.SavedWord(it.word.createdAt, it.nextReviewAt) },
            journal.records,
        ) { journalCategoryLabel(it.category) }
        return WeeklyLetterComposer.compose(facts)
    }
}
