package com.example.ui.screens

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.ui.BackupUiState
import com.example.ui.theme.GermanC1Theme
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/** First-launch restore offer. UNRUN: written without an Android SDK; run on CI. */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [35])
class AutoRestorePromptTest {

    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun offerShowsBothChoicesAndForwardsTaps() {
        var restore = false
        var fresh = false
        compose.setContent {
            GermanC1Theme {
                AutoRestorePromptContent(true, BackupUiState.Idle, { restore = true }, { fresh = true }, {}, {}, {}, {})
            }
        }
        compose.onNodeWithTag("backup_auto_restore_dialog_dismiss", useUnmergedTree = true).performClick()
        compose.runOnIdle { assertTrue(fresh) }
        compose.onNodeWithTag("backup_auto_restore_dialog_confirm", useUnmergedTree = true).performClick()
        compose.runOnIdle { assertTrue(restore) }
    }

    @Test
    fun nothingShownWithoutOfferAndIdleState() {
        compose.setContent {
            GermanC1Theme { AutoRestorePromptContent(false, BackupUiState.Idle, {}, {}, {}, {}, {}, {}) }
        }
        compose.onNodeWithTag("backup_auto_restore_dialog", useUnmergedTree = true).assertDoesNotExist()
    }
}
