package com.example.ui

import android.app.Application
import android.util.Log
import java.io.File
import androidx.lifecycle.viewModelScope
import com.example.diagnostics.FunnelLog
import com.example.domain.engine.AdaptiveRemediationPlanner
import com.example.domain.model.C1SkillDomain
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeout

internal fun MainViewModel.startSessionWithDurationImpl(minutes: Int?, onReady: () -> Unit) {
        // null = 5 Min / Lang: leave the stored daily goal and the duration override alone.
        val selectedMinutes = minutes?.coerceIn(5, 60)
        if (selectedMinutes != null) sessionDurationOverride.value = selectedMinutes
        FunnelLog.log(
            File(getApplication<Application>().filesDir, "diagnostics"),
            FunnelLog.Events.SESSION_STARTED,
            selectedMinutes?.let { mapOf("minutes" to it) } ?: emptyMap()
        )
        launchGuarded {
            // onReady must run on EVERY path out of this launch: the session screen is
            // built to render chrome over not-yet-loaded content, so a slow AI prompt
            // warm-up or its timeout must never swallow the navigation (the dead tap on
            // "Sitzung beginnen"). Failures only skip prompt pre-warming. The whole
            // warm-up lives inside one withTimeout: the first controlState.first { ... }
            // has no deadline of its own, and a stalled flow would otherwise suspend
            // here forever with the tap already dead.
            try {
                withTimeout(8_000L) {
                    if (selectedMinutes != null) diagnosticController.updateDailyGoal(selectedMinutes)
                    val currentState = controlState.first { it != null && (selectedMinutes == null || it.dailyGoalMinutes == selectedMinutes) }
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
