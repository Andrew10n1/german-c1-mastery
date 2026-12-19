package com.example.ui.screens

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.assertTextEquals
import com.example.data.curriculum.AussprachePracticeItem
import com.example.ui.theme.GermanC1Theme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import com.example.SonareRobolectricTestRunner
import org.robolectric.annotation.Config

/** UX slice A5a (7 Dec 2026): the Aussprache screen no longer promises recording or comparison. */
@RunWith(SonareRobolectricTestRunner::class)
@Config(sdk = [35], application = android.app.Application::class)
class AussprachePracticeCopyTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private val item = AussprachePracticeItem(
        id = "w1", wordDe = "Straße", ipa = "ˈʃtʁaːsə", focus = "ss_s", assetPath = "aussprache/mp3/x.mp3",
        durationSec = 1f, audioChecked = "per Spracherkennung geprüft, nicht von Menschen angehört",
        audioAuthor = "Autor", audioLicense = "CC BY-SA 4.0", audioSource = "commons", ipaSource = "wiktionary", isCut = false
    )

    @Test
    fun titleAndQaNoteAreHonest() {
        compose.setContent {
            GermanC1Theme { AussprachePracticeScreen(items = listOf(item), onBack = {}) }
        }
        compose.waitForIdle()
        compose.onNodeWithText("Wörter hören, Laute lesen.").assertExists()
        compose.onNodeWithTag("aussprache_qa_note").assertExists()
        compose.onNodeWithText("Straße").assertExists()
    }

    @Test
    fun replacingStoppingAndFilteringDiscardLateAudioEvents() {
        val second = item.copy(id = "w2", wordDe = "Österreich", focus = "oe", assetPath = "y.mp3")
        val callbacks = mutableListOf<(PronunciationAudioEvent) -> Unit>()
        val engine = object : PronunciationAudio {
            override fun play(path: String, onEvent: (PronunciationAudioEvent) -> Unit) { callbacks += onEvent }
            override fun stop() { }
        }
        compose.setContent { GermanC1Theme { PronunciationBankRoom(listOf(item, second), {}, engine) } }
        val firstPlay = compose.onNodeWithTag("aussprache_play_w1").performScrollTo()
        val secondPlay = compose.onNodeWithTag("aussprache_play_w2")
        firstPlay.performClick()
        compose.onNodeWithTag("aussprache_status_w1").assertTextEquals("Audio lädt …")
        secondPlay.performScrollTo().performClick()
        compose.runOnIdle {
            callbacks[0](PronunciationAudioEvent.FAILED)
            callbacks[1](PronunciationAudioEvent.STARTED)
        }
        compose.onNodeWithTag("aussprache_audio_error_w1").assertDoesNotExist()
        compose.onNodeWithTag("aussprache_status_w2").assertTextEquals("Wird abgespielt")
        secondPlay.performScrollTo().performClick()
        compose.runOnIdle { callbacks[1](PronunciationAudioEvent.STARTED) }
        compose.onNodeWithTag("aussprache_status_w2").assertDoesNotExist()
        firstPlay.performScrollTo().performClick()
        compose.onNodeWithTag("aussprache_filter_oe").performScrollTo().performClick()
        compose.runOnIdle { callbacks[2](PronunciationAudioEvent.STARTED) }
        compose.onNodeWithTag("aussprache_status_w1").assertDoesNotExist()
        compose.onNodeWithTag("aussprache_play_w1").assertDoesNotExist()
        secondPlay.performScrollTo().performClick()
        compose.runOnIdle { callbacks[3](PronunciationAudioEvent.FAILED) }
        compose.onNodeWithTag("aussprache_audio_error_w2").assertExists()
        compose.onNodeWithText(second.wordDe).assertExists()
    }

    @Test
    fun missingAssetLeavesTheRealIpaAndNoPlayingIndicator() {
        compose.setContent { GermanC1Theme { AussprachePracticeScreen(items = listOf(item), onBack = {}) } }
        compose.onNodeWithTag("aussprache_play_w1").performScrollTo().performClick()
        compose.onNodeWithTag("aussprache_audio_error_w1").assertExists()
        compose.onNodeWithTag("aussprache_status_w1").assertDoesNotExist()
        compose.onNodeWithText("[ˈʃtʁaːsə]").assertExists()
    }

}
