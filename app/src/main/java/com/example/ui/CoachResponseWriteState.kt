package com.example.ui

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import com.example.data.settings.ContentPrefs
import com.example.domain.engine.CoachFeedbackRequest
import com.example.domain.engine.MasterControlState

sealed interface CoachResponseWriteState {
    data object Idle : CoachResponseWriteState
    data class Saving(val request: CoachFeedbackRequest) : CoachResponseWriteState
    data class Failed(val request: CoachFeedbackRequest) : CoachResponseWriteState
}

/** A preview is current only when it was built from this exact set of saved replies. */
data class CoachPlanReceipt(val plan: MasterControlState, val responses: List<CoachFeedbackRequest>)

internal enum class CoachHistoryRead { Loading, Ready, Failed }

internal object CoachResponseStore {
    fun read(prefs: Preferences): List<CoachFeedbackRequest> =
        checkNotNull(CoachFeedbackRequest.decodeAllChecked(prefs[ContentPrefs.COACH_FEEDBACK_REQUESTS]))

    suspend fun save(store: DataStore<Preferences>, request: CoachFeedbackRequest): List<CoachFeedbackRequest> {
        require(!request.sessionId.isNullOrBlank())
        val saved = store.edit { prefs ->
            val history = read(prefs)
            if (request !in history) prefs[ContentPrefs.COACH_FEEDBACK_REQUESTS] = CoachFeedbackRequest.encodeAll(history + request)
        }
        return read(saved)
    }
}
