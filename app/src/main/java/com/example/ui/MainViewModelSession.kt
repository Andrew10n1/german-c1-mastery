package com.example.ui

import android.app.Application
import android.content.Context
import android.util.Log
import java.io.File
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import com.example.diagnostics.FunnelLog
import com.example.domain.engine.AdaptiveRemediationPlanner
import com.example.domain.model.C1SkillDomain
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collect
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeout
import kotlinx.coroutines.withTimeoutOrNull

internal fun MainViewModel.startSessionWithDurationImpl(minutes: Int, onReady: () -> Unit) {
        val selectedMinutes = minutes.coerceIn(5, 60)
        sessionDurationOverride.value = selectedMinutes
        FunnelLog.log(
            File(getApplication<Application>().filesDir, "diagnostics"),
            FunnelLog.Events.SESSION_STARTED,
            mapOf("minutes" to selectedMinutes)
        )
        viewModelScope.launch {
            // onReady must run on EVERY path out of this launch: the session screen is
            // built to render chrome over not-yet-loaded content, so a slow AI prompt
            // warm-up or its timeout must never swallow the navigation (the dead tap on
            // "Sitzung beginnen"). Failures only skip prompt pre-warming. The whole
            // warm-up lives inside one withTimeout: the first controlState.first { ... }
            // has no deadline of its own, and a stalled flow would otherwise suspend
            // here forever with the tap already dead.
            try {
                withTimeout(8_000L) {
                    diagnosticController.updateDailyGoal(selectedMinutes)
                    val currentState = controlState.first { it?.dailyGoalMinutes == selectedMinutes }
                        ?: return@withTimeout
                    val task = currentState.activeAdaptiveTask
                    val skill = C1SkillDomain.fromId(task?.skillId)
                    if (task != null && (skill == C1SkillDomain.SPEAKING || skill == C1SkillDomain.WRITING)) {
                        try {
                            if (diagnosticController.getAdaptiveTaskPrompts(task.taskId, task.stage, task.cycleNumber).size != 3) {
                                val plan = AdaptiveRemediationPlanner.toPlan(task)
                                    ?: return@withTimeout
                                prepareAdaptiveProductionTask(currentState, task, plan)
                                if (diagnosticController.getAdaptiveTaskPrompts(task.taskId, task.stage, task.cycleNumber).size != 3) {
                                    return@withTimeout
                                }
                            }
                            withTimeout(5_000L) {
                                controlState.first {
                                    it != null &&
                                        it.activeAdaptiveTask?.taskId == task.taskId &&
                                        it.activeAdaptiveProductionPrompts.size == 3
                                }
                            }
                        } catch (cancelled: CancellationException) {
                            if (cancelled is kotlinx.coroutines.TimeoutCancellationException) {
                                // Warm-up timed out — start anyway; prompts generate lazily in-session.
                            } else {
                                throw cancelled
                            }
                        }
                    }
                }
            } catch (cancelled: CancellationException) {
                if (cancelled !is kotlinx.coroutines.TimeoutCancellationException) {
                    throw cancelled
                }
                // Outer warm-up timed out — start anyway.
            } catch (warmUpFailure: Throwable) {
                // A warm-up bug must never take the start tap with it: log and
                // open the session; the in-session path regenerates lazily.
                Log.e("MainViewModel", "Session warm-up failed; starting anyway", warmUpFailure)
            } finally {
                prepareNewSession()
                onReady()
            }
        }
    }
