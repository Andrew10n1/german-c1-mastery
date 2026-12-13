package com.example.ui.screens

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import com.example.SonareRobolectricTestRunner
import com.example.domain.alltag.AlltagExample
import com.example.domain.alltag.AlltagExpression
import com.example.domain.alltag.AlltagFunction
import com.example.domain.alltag.AlltagLibrary
import com.example.domain.alltag.AlltagPack
import com.example.domain.alltag.AlltagSense
import com.example.domain.alltag.AlltagSituation
import com.example.ui.theme.GermanC1Theme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/** Alltagsdeutsch (12 Dec 2026): the native-phrase drill from basic version to own sentence, wired to the journal hooks. */
@RunWith(SonareRobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w390dp-h2400dp-normal-notlong-notround-420dpi")
class AlltagsdeutschScreenTest {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()

    private val lib = AlltagLibrary(
        packs = listOf(AlltagPack("arbeit", "Arbeit", listOf(AlltagSituation("arbeit_kollegen", "Unter Kollegen")))),
        functions = listOf(AlltagFunction("nicht_verstehen", "Etwas nicht verstehen")),
        expressions = listOf(
            AlltagExpression(
                "ad-schlauch", "auf dem Schlauch stehen", "redewendung", "Redewendung", "ugs.", listOf("arbeit"),
                listOf("arbeit_kollegen"), listOf("nicht_verstehen"), "https://de.wiktionary.org/wiki/auf_dem_Schlauch_stehen",
                listOf(AlltagSense("einen Sachverhalt nur langsam erfassen", listOf("verstehen"),
                    listOf(AlltagExample("Jetzt stehe ich voll auf dem Schlauch! Wie meinst du das?"))))
            )
        )
    )

    @Test fun drillGoesFromBasicVersionToOwnSentenceAndCountsUse() {
        val used = mutableListOf<String>()
        val missed = mutableListOf<String>()
        compose.setContent {
            GermanC1Theme {
                AlltagsdeutschScreen(
                    onBack = {}, onUsedPhrase = { used += it }, onMissedPhrase = { w, _, _ -> missed += w },
                    loadLibrary = { lib }
                )
            }
        }
        compose.waitForIdle()
        compose.onNodeWithTag("alltag_drill_plain").assertTextContains("verstehen", substring = true)
        compose.onNodeWithTag("alltag_drill_mine").performTextInput("Ich verstehe das jedoch nicht.")
        compose.onNodeWithTag("alltag_drill_reveal").performScrollTo().performClick()
        compose.waitForIdle()
        compose.onNodeWithTag("alltag_drill_expression").assertTextContains("auf dem Schlauch stehen")
        compose.onNodeWithText("Klingt geschrieben: jedoch", substring = true).assertExists()
        compose.onNodeWithTag("alltag_drill_reuse").performScrollTo().performTextInput("Sorry, ich steh grad halt total auf dem Schlauch.")
        compose.onNodeWithTag("alltag_drill_check").performScrollTo().performClick()
        compose.waitForIdle()
        compose.onNodeWithTag("alltag_drill_result").performScrollTo().assertIsDisplayed()
        assertEquals(listOf("auf dem Schlauch stehen"), used)
        assertEquals(emptyList<String>(), missed)
    }

    @Test fun ownSentenceFindsTheNativePhraseThroughItsPlainSynonym() {
        compose.setContent { GermanC1Theme { AlltagsdeutschScreen(onBack = {}, loadLibrary = { lib }) } }
        compose.waitForIdle()
        compose.onNodeWithTag("alltag_tab_eigen").performClick()
        compose.onNodeWithTag("alltag_own").performTextInput("Ich verstehe das nicht.")
        compose.onNodeWithTag("alltag_own_check").performScrollTo().performClick()
        compose.waitForIdle()
        compose.onNodeWithText("statt „verstehen“: auf dem Schlauch stehen").performScrollTo().assertIsDisplayed()
    }
}
