package com.example.ui.screens

import android.app.Application
import android.graphics.Bitmap
import androidx.activity.ComponentActivity
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.unit.Density
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import com.example.SonareRobolectricTestRunner
import com.example.data.settings.ContentPrefs
import com.example.domain.engine.*
import com.example.domain.model.C1SkillDomain
import com.example.ui.CoachResponseStore
import com.example.ui.CoachResponseWriteState
import com.example.ui.ds.LocalSonareReveal
import com.example.ui.theme.GermanC1Theme
import com.example.ui.theme.forceAnimationsUnderRobolectric
import java.io.File
import java.io.IOException
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.first
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(SonareRobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], application = Application::class, qualifiers = "w360dp-h820dp-xxhdpi")
class CoachResponseHostTest {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()

    @Test fun fixedControlsRealReportAndAnExactLocalRetryAfterFailure() {
        val debrief = CoachDebriefEngine.build("Heutige Übung", 15, emptyList(), sessionId = "debrief-current").copy(
            plan = listOf(CoachPlanItem(CoachPlanKind.MORE_SPEAKING, "Kurzer Dialog", "Formuliere eine Rückfrage und eine Begründung."),
                CoachPlanItem(CoachPlanKind.MORE_WRITING, "Zwei Sätze überarbeiten", "Vergleiche die beiden Fassungen."),
                CoachPlanItem(CoachPlanKind.TOPIC_CHANGE, "Anderes Thema", "Wähle ein Thema aus deinem Lernplan."),
                CoachPlanItem(CoachPlanKind.SHORTER_SESSION, "Zeit planen", "Dieser vierte Vorschlag bleibt vollständig lesbar."))
        )
        val written = mutableStateOf<CoachFeedbackRequest?>(CoachFeedbackRequest(1, true, sessionId = "other-session"))
        val state = mutableStateOf<CoachResponseWriteState>(CoachResponseWriteState.Idle)
        val ready = mutableStateOf(false)
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
        val file = compose.activity.filesDir.resolve("debrief-proof.preferences_pb")
        val store = PreferenceDataStoreFactory.create(scope = scope, produceFile = { file })
        val broken = object : DataStore<Preferences> by store {
            override suspend fun updateData(transform: suspend (t: Preferences) -> Preferences): Preferences = throw IOException("host failure")
        }
        var pending: CoachFeedbackRequest? = null
        var submitCount = 0
        var retryCount = 0
        var closed = 0
        val now = 1_700_000_000_000L
        val restore = forceAnimationsUnderRobolectric
        forceAnimationsUnderRobolectric = true
        fun node(tag: String) = compose.onNodeWithTag(tag)
        try {
            compose.setContent {
                GermanC1Theme {
                    val d = LocalDensity.current
                    CompositionLocalProvider(LocalDensity provides Density(d.density, 2f), LocalSonareReveal provides true) {
                        CoachDebriefScreen(debrief, onAccept = { error("Not accepting this form") },
                            onAdjust = { changes ->
                                val request = CoachFeedbackRequest(now, false, changes, sessionId = debrief.sessionId)
                                pending = request; submitCount++; state.value = CoachResponseWriteState.Saving(request)
                            }, onDisagree = { error("Not a note") }, onClose = { closed++ },
                            savedResponse = written.value, replyHistoryReady = ready.value, writeState = state.value,
                            onRetryResponse = {
                                val failed = state.value as CoachResponseWriteState.Failed
                                assertSame(pending, failed.request)
                                retryCount++; state.value = CoachResponseWriteState.Saving(failed.request)
                            })
                    }
                }
            }
            val back = node("debrief_back").assertIsDisplayed()
            val anchor = back.fetchSemanticsNode().boundsInRoot
            node("debrief_no_scored_tasks").performScrollTo().assertIsDisplayed()
            snap("03-coach-no-rated-work-200")
            node("debrief_accept").assertDoesNotExist()
            compose.runOnIdle { ready.value = true }
            node("debrief_response_saved").assertDoesNotExist()
            node("debrief_jump_plan").assertIsDisplayed().performClick()
            node("debrief_plan_anchor").assertIsDisplayed()
            compose.onNodeWithText("Dieser vierte Vorschlag bleibt vollständig lesbar.").performScrollTo().assertIsDisplayed()
            node("debrief_adjust").performScrollTo().performClick()
            node("debrief_save_adjustments").performScrollTo().assertIsNotEnabled()
            compose.onNodeWithText("kürzere Sessions").performScrollTo().performClick()
            node("debrief_save_adjustments").performScrollTo().performClick()
            node("debrief_response_saving").performScrollTo().assertIsDisplayed()
            node("debrief_response_saved").assertDoesNotExist()
            val request = requireNotNull(pending)
            val failed = runBlocking { runCatching { CoachResponseStore.save(broken, request) } }
            assertTrue(failed.exceptionOrNull() is IOException)
            assertEquals(emptyList<CoachFeedbackRequest>(), runBlocking { CoachResponseStore.read(store.data.first()) })
            compose.runOnIdle { state.value = CoachResponseWriteState.Failed(request) }
            node("debrief_response_retry").performScrollTo().assertIsDisplayed()
            assertEquals(anchor, back.fetchSemanticsNode().boundsInRoot)
            snap("01-coach-response-error-200")
            node("debrief_response_retry").performClick()
            node("debrief_response_saved").assertDoesNotExist()
            val saved = runBlocking { CoachResponseStore.save(store, request) }
            compose.runOnIdle {
                written.value = CoachFeedbackRequest.latestFor(saved, debrief.sessionId)
                state.value = CoachResponseWriteState.Idle
            }
            node("debrief_response_saved").performScrollTo().assertTextContains("Anpassung gespeichert: kürzere Sessions")
            assertEquals(-5, CoachFeedbackPolicy.adjustments(saved, now).goalMinutesDelta)
            assertEquals(anchor, back.fetchSemanticsNode().boundsInRoot)
            snap("02-coach-response-saved-200")
            node("debrief_change_answer").performScrollTo().performClick()
            node("debrief_adjust").performScrollTo().performClick()
            node("debrief_save_adjustments").performScrollTo().assertIsEnabled()
            compose.runOnIdle { assertEquals(1, submitCount); assertEquals(1, retryCount); assertEquals(0, closed) }
            println("SONARE_COACH_HOST_OK engineUnscored realDataStore confirmedOnlyAfterWrite retryExact=true pinnedBack=true font=200")
        } finally {
            forceAnimationsUnderRobolectric = restore
            scope.cancel()
        }
    }

    @Test fun unknownPriorBytesAreNotErasedBySaveAndSameRequestIsIdempotent() = runBlocking {
        val file = compose.activity.filesDir.resolve("coach-history-proof.preferences_pb")
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
        val store = PreferenceDataStoreFactory.create(scope = scope, produceFile = { file })
        val request = CoachFeedbackRequest(120L, false, disagreementDe = "Anmerkung: | ö; ~", sessionId = "s-proof")
        try {
            CoachResponseStore.save(store, request)
            assertEquals(listOf(request), CoachResponseStore.save(store, request))
            val old = "1|110|0|mehr Schreiben|alte Notiz|s-old"
            val bad = "$old~defekt"
            store.edit { it[ContentPrefs.COACH_FEEDBACK_REQUESTS] = bad }
            assertTrue(runCatching { CoachResponseStore.save(store, request) }.isFailure)
            assertEquals(bad, store.data.first()[ContentPrefs.COACH_FEEDBACK_REQUESTS])
        } finally { scope.cancel() }
    }

    private fun snap(name: String) {
        val out = System.getProperty("sonare.host.coachFrames") ?: return
        compose.runOnIdle {
            val view = compose.activity.window.decorView
            val frame = Bitmap.createBitmap(view.width, view.height, Bitmap.Config.ARGB_8888)
            view.draw(android.graphics.Canvas(frame))
            File(out, "$name.png").outputStream().use { check(frame.compress(Bitmap.CompressFormat.PNG, 100, it)) }
            frame.recycle()
        }
    }
}
