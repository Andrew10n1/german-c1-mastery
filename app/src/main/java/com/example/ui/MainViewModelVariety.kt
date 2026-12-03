package com.example.ui

import androidx.lifecycle.viewModelScope
import com.example.data.settings.SessionVarietyLogStore
import com.example.data.settings.sessionVarietyLogDataStore
import com.example.domain.engine.DailySessionBeat
import com.example.domain.engine.SessionContentEntry
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/**
 * Session variety, 3 Dec 2026, Instinct (owner direction: sessions feel repetitive).
 *
 * Logs every completed session beat's format, topic id and item id — never personal
 * data — into the rolling [com.example.domain.engine.SessionVarietyLog], persisted
 * by [SessionVarietyLogStore]. The planner reads the same log for its novelty
 * bonus and finished-anchor exclusion.
 */

/** Load the persisted variety log once at ViewModel start. */
fun MainViewModel.loadSessionVarietyLog() {
    val store = getApplication<android.app.Application>().sessionVarietyLogDataStore
    viewModelScope.launch(Dispatchers.IO) {
        runCatching { _sessionContentLog.value = SessionVarietyLogStore.load(store) }
    }
}

/** Record one completed beat in the variety log and refresh the in-memory copy. */
fun MainViewModel.recordVarietyBeat(beat: DailySessionBeat, todayEpochDay: Long) {
    val entry = SessionContentEntry(
        epochDay = todayEpochDay,
        beatType = beat.beatType.name,
        topicId = beat.sessionAnchorId
            ?: beat.readingPassage?.id
            ?: beat.authenticListeningMission?.id
            ?: beat.mediaMission?.id
            ?: "",
        itemId = beat.readingPassage?.id
            ?: beat.authenticListeningMission?.id
            ?: beat.mediaMission?.id
            ?: beat.id
    )
    if (entry.beatType.isBlank()) return
    val store = getApplication<android.app.Application>().sessionVarietyLogDataStore
    viewModelScope.launch(Dispatchers.IO) {
        runCatching {
            _sessionContentLog.value = SessionVarietyLogStore.record(store, listOf(entry), todayEpochDay)
        }
    }
}
