package com.example.ui.screens

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import com.example.data.curriculum.AussprachePracticeItem
import com.example.ui.theme.GermanC1Theme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import com.example.SonareRobolectricTestRunner
import org.robolectric.annotation.Config

/** UX slice A5a (7 Dec 2026): the Aussprache screen no longer promises recording or comparison. */
@RunWith(SonareRobolectricTestRunner::class)
@Config(sdk = [35])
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
}
