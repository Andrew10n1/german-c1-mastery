package com.example.ui.screens

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.Density
import com.example.data.backup.BackupHeader
import com.example.data.backup.BackupPreview
import com.example.data.backup.PreviewLine
import com.example.ui.BackupUiState
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class BackupPreviewLayoutDeviceTest {
    @get:Rule val compose = createComposeRule()

    @Test fun replacementPreviewKeepsBothDecisionsVisibleAtDoubleFontSize() {
        var cancel = 0
        var writes = 0
        val preview = BackupPreview(
            BackupHeader(1, 0L, "test", 1, "Testgerät", encrypted = false),
            (1..7).map { PreviewLine("Übungsergebnisse aus Abschnitt $it", it, it * 10) },
            listOf("Lesezeichen", "Notizen", "Leseposition"), "Testprofil", ""
        )
        compose.setContent {
            val base = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(base.density, 2f)) {
                AutoRestorePromptContent(false, BackupUiState.Preview(preview), {}, {}, { writes++ }, { cancel++ }, {}, {})
            }
        }
        compose.onNodeWithTag("backup_preview_dialog_confirm", useUnmergedTree = true).assertIsDisplayed()
        compose.onNodeWithTag("backup_preview_dialog_dismiss", useUnmergedTree = true).assertIsDisplayed().performClick()
        assertEquals(1, cancel)
        assertEquals(0, writes)
    }
}
