package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.onAllNodesWithTag
import com.example.data.curriculum.FieldBankKind
import com.example.data.curriculum.FieldBankLoader
import com.example.data.resource.PersonalisationProfile
import com.example.ui.NaturalnessCoachUiState
import com.example.ui.theme.GermanC1Theme
import com.example.ui.theme.LocalVibePalette
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Szene des Tages in the real Heute screen and the persona chips in the real Sprechen screen (Lane M, 3 Dec 2026, Instinct). */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w390dp-h844dp-xxhdpi")
class LaneMSceneShotTest : ScreenCoverageBase() {
    private fun bank(kind: FieldBankKind) = java.io.File("src/main/assets/${kind.assetName}")
        .let { f -> if (f.exists()) f else java.io.File("app/src/main/assets/${kind.assetName}") }
        .let { FieldBankLoader.parse(it.readText(), kind) }

    private val lawIt = PersonalisationProfile(fields = mapOf("LAW" to 50, "IT_SOFTWARE" to 50))
    private val autoCoach = PersonalisationProfile(fields = mapOf("ENGINEERING_AUTOMOTIVE" to 50, "FOOTBALL_COACHING" to 50))

    private fun sprechen(name: String, p: PersonalisationProfile) = runTestBlock {
        val personas = FieldBankLoader.pickDistinct(bank(FieldBankKind.PERSONAS), p, 4).mapIndexed { i, it ->
            com.example.audio.FieldPersona(it.id, it.json.optString("badgeDe"), it.json.optString("roleDe"),
                it.text("systemPromptDe", p.registerFor(i)))
        }.distinctBy { it.badgeDe }
        val state = realState(returning = true)
        compose.setContent {
            GermanC1Theme {
                Box(Modifier.fillMaxSize().background(LocalVibePalette.current.canvasBg)) {
                    SpeakHomeScreen(
                        controlState = state, naturalnessState = NaturalnessCoachUiState.Idle,
                        onCoachNaturalness = { _, _ -> }, onSaveCorrection = { _, _ -> }, onResetCoach = {},
                        fieldPersonas = personas
                    )
                }
            }
        }
        settle()
        assertTrue(compose.onAllNodesWithTag("live_persona_flow").fetchSemanticsNodes().isNotEmpty())
        shot(name)
    }

    @Test fun sprechenLawIt() = sprechen("lane_m_sprechen_law_it", lawIt)
    @Test fun sprechenAutoCoaching() = sprechen("lane_m_sprechen_auto_coaching", autoCoach)
}

/** Same Heute screen on a tall frame so Szene des Tages is in view (Lane M, 3 Dec 2026, Instinct). */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w390dp-h1500dp-xxhdpi")
class LaneMSceneTallShotTest : ScreenCoverageBase() {
    private fun bank(kind: FieldBankKind) = java.io.File("src/main/assets/${kind.assetName}")
        .let { f -> if (f.exists()) f else java.io.File("app/src/main/assets/${kind.assetName}") }
        .let { FieldBankLoader.parse(it.readText(), kind) }

    private val lawIt = PersonalisationProfile(fields = mapOf("LAW" to 50, "IT_SOFTWARE" to 50))
    private val autoCoach = PersonalisationProfile(fields = mapOf("ENGINEERING_AUTOMOTIVE" to 50, "FOOTBALL_COACHING" to 50))

    private fun heute(name: String, p: PersonalisationProfile) = runTestBlock {
        val scene = HeuteScene.from(FieldBankLoader.dailyPick(bank(FieldBankKind.SCENARIOS), p, 20000L)!!)
        val state = realState(returning = true)
        compose.setContent {
            GermanC1Theme {
                Box(Modifier.fillMaxSize().background(LocalVibePalette.current.canvasBg)) {
                    CoachHomeScreen(
                        controlState = state, learningObservations = emptyList(), onStartSession = {},
                        personalisationMix = p.mixLabel(), personalisationScene = scene
                    )
                }
            }
        }
        settle()
        assertTrue(compose.onAllNodesWithTag("heute_scene_of_day").fetchSemanticsNodes().isNotEmpty())
        shot(name)
    }

    @Test fun heuteLawIt() = heute("lane_m_heute_full_law_it", lawIt)
    @Test fun heuteAutoCoaching() = heute("lane_m_heute_full_auto_coaching", autoCoach)
}
