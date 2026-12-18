package com.example.ui.screens

import android.graphics.Bitmap
import androidx.activity.ComponentActivity
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.example.data.resource.GermanLearningResource
import com.example.data.resource.GermanResourceFormat
import com.example.data.resource.NativeArticle
import com.example.ui.ArticleReaderUiState
import com.example.ui.components.LocalInAppWebArticleEnabled
import com.example.ui.components.WordLookupUiState
import com.example.ui.theme.GermanC1Theme
import com.example.ui.theme.staticFramesRequestedByTestRunner
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** Real reader with local fixtures and no provider contact. Cache screenshots do not leave the guest. */
@RunWith(AndroidJUnit4::class)
class EditorialReaderCityDeviceTest {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()

    @Test fun keepReaderControlsFixedFromLoadingThroughFailureAndReady() {
        val restoreStatic = staticFramesRequestedByTestRunner
        staticFramesRequestedByTestRunner = false
        compose.mainClock.autoAdvance = false
        val syntheticUrl = "https://example.invalid/city-reader-fixture"
        val resource = GermanLearningResource("qa-reader-city", "Eine synthetische Meldung", "QA", syntheticUrl,
            GermanResourceFormat.ARTICLE, "Eine lokale synthetische Vorschau.", null, emptySet(), "Nur Test")
        val article = NativeArticle("Eine synthetische Meldung", "Hier steht ein kurzer Absatz. Er gehört nur zum lokalen Test.\n\nDer zweite Absatz bleibt im Lesetext.", syntheticUrl)
        val contentState = mutableStateOf<ArticleReaderUiState>(ArticleReaderUiState.Idle)
        val external = mutableListOf<String>()
        val dir = InstrumentationRegistry.getInstrumentation().targetContext.cacheDir.resolve("sonare-reader-city-witness")
        check(dir.isDirectory || dir.mkdirs())
        fun frame(name: String) {
            val bitmap = compose.onRoot().captureToImage().asAndroidBitmap()
            dir.resolve("$name.png").outputStream().use { assertTrue(bitmap.compress(Bitmap.CompressFormat.PNG, 100, it)) }
        }
        val controls = listOf("article_close_btn", "article_context_btn")
        fun controlBounds() = controls.map { compose.onNodeWithTag(it).assertIsDisplayed().fetchSemanticsNode().boundsInRoot }
        try {
            compose.setContent {
                GermanC1Theme {
                    CompositionLocalProvider(LocalInAppWebArticleEnabled provides false) {
                        val state by remember { contentState }
                        EditorialCityCameraHost(if (state == ArticleReaderUiState.Idle) EditorialCityRoom.DISCOVER else EditorialCityRoom.READING_ROOM) {
                            if (state == ArticleReaderUiState.Idle) {
                                Button(onClick = { contentState.value = ArticleReaderUiState.Loading(resource) },
                                    modifier = Modifier.testTag("qa_open_reader_city")) { Text("Artikel öffnen") }
                            } else {
                                ArticleReaderOverlay(state, WordLookupUiState.Idle, onWordTapped = { _,_,_,_ -> },
                                    onSaveTappedWord = {}, onDismissWordSheet = {},
                                    onClose = { contentState.value = ArticleReaderUiState.Idle },
                                    onOpenOriginal = { external += it }, onRetry = {})
                            }
                        }
                    }
                }
            }
            compose.mainClock.advanceTimeByFrame()
            compose.onNodeWithTag("qa_open_reader_city").performClick()
            compose.mainClock.advanceTimeBy(120)
            val fixed = controlBounds()
            compose.onNodeWithTag("article_loading_state").assertIsDisplayed()
            frame("01-loading-mid")
            compose.mainClock.advanceTimeBy(600)
            assertEquals(fixed, controlBounds())
            compose.runOnIdle { contentState.value = ArticleReaderUiState.Failed("Nicht als Volltext verfügbar", resource) }
            compose.mainClock.advanceTimeBy(64)
            compose.onNodeWithTag("article_failed_state").assertIsDisplayed()
            assertEquals(fixed, controlBounds())
            frame("02-failed")
            compose.runOnIdle { contentState.value = ArticleReaderUiState.Ready(article, resource, fromCache = true) }
            compose.mainClock.advanceTimeBy(160)
            compose.onNodeWithText(article.title).assertIsDisplayed()
            assertEquals(fixed, controlBounds())
            frame("03-ready")
            compose.onNodeWithTag("article_open_original_btn").performClick()
            compose.runOnIdle { assertEquals(listOf(syntheticUrl), external) }
            compose.onNodeWithTag("article_close_btn").performClick()
            compose.mainClock.advanceTimeBy(650)
            compose.onNodeWithTag("qa_open_reader_city").assertIsDisplayed()
            println("SONARE_CITY_READER_WITNESS=PASS controls=fixed loading=true failed=true ready=true return=true")
        } finally {
            staticFramesRequestedByTestRunner = restoreStatic
            compose.mainClock.autoAdvance = true
        }
    }
}
