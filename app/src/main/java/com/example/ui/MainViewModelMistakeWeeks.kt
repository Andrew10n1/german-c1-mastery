package com.example.ui

import com.example.data.local.AppDatabase
import com.example.data.settings.ErrorJournalStore
import com.example.data.settings.errorJournalDataStore
import com.example.domain.engine.ListeningTime
import com.example.domain.engine.MistakeTrends
import com.example.domain.engine.MistakeWeekLog
import com.example.domain.engine.ProgressSeries
import kotlinx.coroutines.Dispatchers
import java.util.TimeZone

/**
 * 12 Dec 2026 (Fehlermuster): one snapshot of every error pattern's running total per week, so the insights screen can
 * show whether a pattern comes up less often over the weeks. Called once per ViewModel start; the current week's lines are
 * replaced, so the stored value is the week's latest. Best effort: a failure only leaves a gap in the curve.
 */
fun MainViewModel.recordMistakeWeek() {
    val app = getApplication<android.app.Application>()
    launchGuarded(Dispatchers.IO) {
        runCatching {
            val ledger = AppDatabase.getInstance(app).diagnosticDao().getMistakeLedgerOnce()
            val journal = ErrorJournalStore.readJournal(app.errorJournalDataStore)
            if (journal !is ErrorJournalStore.JournalRead.Ready || journal.unreadableRows != 0) return@runCatching
            val patterns = MistakeTrends.patterns(ledger, journal.records)
            if (patterns.isEmpty()) return@runCatching
            val now = System.currentTimeMillis()
            val week = ProgressSeries.weekStart(ProgressSeries.epochDay(now, TimeZone.getDefault()))
            MistakeWeekLog(ListeningTime.progressDir(app.filesDir)).record(week, patterns)
        }
    }
}
