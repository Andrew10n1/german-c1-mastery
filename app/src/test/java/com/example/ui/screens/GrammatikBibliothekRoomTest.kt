package com.example.ui.screens

import android.app.Application
import androidx.activity.ComponentActivity
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.unit.Density
import com.example.SonareRobolectricTestRunner
import com.example.data.curriculum.GrammarClozeLoader
import com.example.data.curriculum.GrammarLibraryTopics
import com.example.ui.theme.GermanC1Theme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

@RunWith(SonareRobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class, qualifiers = "w320dp-h780dp-xxhdpi")
class GrammatikBibliothekRoomTest {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()

    @Test fun doubleTypeKeepsTheFilteredShelfAndExampleRetrySeparateFromTopicContent() {
        val topics = GrammarLibraryTopics.all
        val bank = GrammarClozeLoader.load(compose.activity.application)
        val topic = topics.first { t -> t.patternIds.isNotEmpty() && GrammarLibraryTopics.entry(t, bank).examples.firstOrNull()?.sourceUrl?.startsWith("https://") == true }
        val loaded = mutableStateOf(false)
        var retries = 0
        var exits = 0
        val opened = mutableListOf<String>()
        val entry = GrammarLibraryTopics.entry(topic, bank)
        compose.setContent {
            val density = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(density.density, 2f)) {
                GermanC1Theme {
                    val items = if (loaded.value) bank else emptyList()
                    GrammatikBibliothekScreen(topics.map { GrammarLibraryTopics.entry(it, items) }, { exits++ },
                        onOpenUrl = { opened += it },
                        onRetryExamples = if (loaded.value) null else { { retries++; loaded.value = true } })
                }
            }
        }
        val search = compose.onNodeWithTag("grammar_library_search")
        search.performTextInput(topic.titleDe)
        compose.onNodeWithTag("grammar_topic_toggle_${topic.id}").assertIsDisplayed().performClick()
        compose.onNodeWithTag("grammar_topic_examples_error").assertExists()
        compose.onNodeWithTag("grammar_topic_examples_retry").performScrollTo().performClick()
        compose.onNodeWithTag("grammar_topic_examples_error").assertDoesNotExist()
        compose.onNodeWithTag("grammar_topic_credit_${topic.id}_0").assertExists()
        compose.onNodeWithTag("grammar_topic_credit_${topic.id}_0_original").performScrollTo().performClick()
        compose.runOnIdle { assertEquals(listOf(entry.examples.first().sourceUrl), opened); assertEquals(1, retries) }
        compose.runOnIdle { compose.activity.onBackPressedDispatcher.onBackPressed(); assertEquals(0, exits) }
        search.assertTextContains(topic.titleDe).assertIsDisplayed()
        compose.onNodeWithTag("grammar_library_clear").performClick().assertDoesNotExist()
    }

    @Test fun openingFromAMistakeReturnsDirectlyToThatMistake() {
        val topic = GrammarLibraryTopics.all.first()
        var exits = 0
        compose.setContent {
            GermanC1Theme { GrammatikBibliothekScreen(listOf(GrammarLibraryTopics.entry(topic, emptyList())), { exits++ }, openTopicId = topic.id) }
        }
        compose.onNodeWithTag("grammar_library_shelf").assertDoesNotExist()
        compose.onNodeWithTag("laneh-back").performClick()
        compose.runOnIdle { assertEquals(1, exits) }
    }
}
