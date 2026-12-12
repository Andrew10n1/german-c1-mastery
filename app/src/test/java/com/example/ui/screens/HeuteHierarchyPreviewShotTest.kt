package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import com.example.SonareRobolectricTestRunner
import com.example.data.local.DailyActivityEntity
import com.example.domain.engine.DailyBeatType
import com.example.ui.theme.GermanC1Theme
import com.example.ui.theme.LocalVibePalette
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Preview renders of the Heute hierarchy pass (12 Dec 2026): a four-beat queue so the step rail has all its
 * states, at 390dp and 320dp, with and without an interrupted session. Not a gate; it only writes images.
 */
abstract class HeuteHierarchyPreviewBase : BeatShotTestBase() {
    protected fun show(resume: Boolean, done: Set<String>, minutes: Int) {
        val lead = ExamStageTestState.leadBeat()
        val queue = listOf(
            lead,
            lead.copy(id = "b2", beatType = DailyBeatType.BLIND_LISTENING_SCENE, title = "Hörszene"),
            lead.copy(id = "b3", beatType = DailyBeatType.SPONTANEOUS_SPEAKING, title = "Spontan sprechen"),
            lead.copy(id = "b4", beatType = DailyBeatType.ADAPTIVE_PRODUCTION, title = "Schreiben")
        )
        val state = ExamStageTestState.controlState(queue, minutesToday = minutes, goalMinutes = 25)
            .copy(streakDays = 4)
        val today = currentLocalEpochDay()
        val activity = (0 until 4).map { DailyActivityEntity(today - it, 2, 0L) }
        compose.setContent {
            GermanC1Theme {
                Box(Modifier.fillMaxSize().background(LocalVibePalette.current.canvasBg)) {
                    CoachHomeScreen(
                        controlState = state,
                        learningObservations = emptyList(),
                        onStartSession = {},
                        resumeAvailable = resume,
                        completedBeatIds = done,
                        dailyActivity = activity
                    )
                }
            }
        }
        settle()
    }
}

@RunWith(SonareRobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w390dp-h1000dp-xxhdpi")
class HeuteHierarchyPreviewShotTest : HeuteHierarchyPreviewBase() {
    @Test fun resume390() { show(resume = true, done = setOf("lead"), minutes = 10); shot("hierarchy_resume_390") }
    @Test fun fresh390() { show(resume = false, done = emptySet(), minutes = 0); shot("hierarchy_fresh_390") }
}

@RunWith(SonareRobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w320dp-h640dp-xxhdpi")
class HeuteHierarchyNarrowPreviewShotTest : HeuteHierarchyPreviewBase() {
    @Test fun resume320() { show(resume = true, done = setOf("lead"), minutes = 10); shot("hierarchy_resume_320") }
    @Test fun fresh320() { show(resume = false, done = emptySet(), minutes = 0); shot("hierarchy_fresh_320") }
}
