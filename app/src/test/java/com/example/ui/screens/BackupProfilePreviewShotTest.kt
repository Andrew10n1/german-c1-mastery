package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.unit.dp
import com.example.data.backup.BackupHeader
import com.example.data.backup.BackupPreview
import com.example.data.backup.BackupPreviewBuilder
import com.example.data.backup.LocalProfile
import com.example.data.backup.PreviewLine
import com.example.domain.model.ContextTrack
import com.example.ui.BackupUiState
import com.example.ui.ProfileBackupActions
import com.example.ui.ds.Immersive
import com.example.ui.theme.GermanC1Theme
import com.example.ui.theme.LocalVibePalette
import org.junit.Test
import org.junit.runner.RunWith
import com.example.SonareRobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Preview renders for the local profile card and the "Sicherung" group (7 Dec 2026). Like
 * PremiumPreviewShotTest this is not a gate: it writes PNGs under app/build/screenshots when
 * BEAT_SCREENSHOTS is set (BeatShotTestBase skips it otherwise) and asserts only that the tagged
 * pieces render. Dialog windows are not part of the decor view, so the preview dialog is rendered by
 * its body on a sheet-coloured surface.
 *
 * UNRUN: written without an Android SDK.
 */
@RunWith(SonareRobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w411dp-h891dp-xxhdpi")
class BackupProfilePreviewShotTest : BeatShotTestBase() {

    private val named = LocalProfile(displayName = "Andrew Müller", avatarInitials = "", createdAtMs = 1_796_644_800_000L)

    private val header = BackupHeader(1, 1_796_644_800_000L, "1.2.6", 26, "Pixel 7", encrypted = true)

    private val preview = BackupPreview(
        header = header,
        lines = listOf(
            PreviewLine("Gespeicherte Wörter", 3, 31),
            PreviewLine("Wiederholungskarten", 0, 118),
            PreviewLine("Lerntage", 2, 64),
            PreviewLine("Übungsergebnisse", 5, 412),
            PreviewLine("Schreibabgaben", 0, 9),
            PreviewLine("Lektionen", 1, 40),
            PreviewLine("Gesprächsrunden", 0, 22)
        ),
        otherAreasDe = BackupPreviewBuilder.OTHER_AREAS_DE,
        incomingProfileName = "Andrew",
        currentProfileName = ""
    )

    private fun page(content: @androidx.compose.runtime.Composable () -> Unit) {
        compose.setContent {
            GermanC1Theme {
                Box(Modifier.fillMaxSize().background(LocalVibePalette.current.canvasBg)) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) { content() }
                }
            }
        }
        compose.waitForIdle()
    }

    @Test
    fun profileCards() {
        page {
            ProfileIdentityCard(profile = named, onEdit = {})
            ProfileIdentityCard(profile = named.copy(avatarInitials = "AX"), onEdit = {})
            ProfileIdentityCard(profile = LocalProfile.EMPTY, onEdit = {})
        }
        compose.onNodeWithTag("profile_identity_card", useUnmergedTree = true).assertIsDisplayed()
        shot("backup_profile_cards")
    }

    @Test
    fun backupGroupIdle() {
        page { ProfileBackupGroup(state = BackupUiState.Idle, actions = ProfileBackupActions.NONE) }
        compose.onNodeWithTag("backup_export_btn", useUnmergedTree = true).assertIsDisplayed()
        compose.onNodeWithTag("backup_import_btn", useUnmergedTree = true).assertIsDisplayed()
        shot("backup_group_idle")
    }

    @Test
    fun backupGroupWorking() {
        page { ProfileBackupGroup(state = BackupUiState.Working("Sicherung wird verschlüsselt …"), actions = ProfileBackupActions.NONE) }
        shot("backup_group_working")
    }

    @Test
    fun backupGroupSuccessAndError() {
        page {
            ProfileBackupGroup(
                state = BackupUiState.Message("Sicherung gespeichert und geprüft. Ohne deine Passphrase lässt sie sich nicht öffnen.", false),
                actions = ProfileBackupActions.NONE
            )
            ProfileBackupGroup(
                state = BackupUiState.Message(
                    "Die Passphrase stimmt nicht, oder die Datei wurde verändert. Es wurde nichts verändert.", true
                ),
                actions = ProfileBackupActions.NONE
            )
        }
        shot("backup_group_messages")
    }

    @Test
    fun previewBody() {
        page {
            Box(Modifier.clip(RoundedCornerShape(16.dp)).background(Immersive.Surface2).padding(24.dp)) {
                BackupPreviewBody(preview)
            }
        }
        compose.onNodeWithTag("backup_preview_body", useUnmergedTree = true).assertIsDisplayed()
        shot("backup_preview_body")
    }

    @Test
    fun profileScreenTopWithCardAndBackup() {
        compose.setContent {
            GermanC1Theme {
                Box(Modifier.fillMaxSize().background(LocalVibePalette.current.canvasBg)) {
                    ProfileScreen(
                        dailyGoalMinutes = 30,
                        selectedTrack = ContextTrack.GENERAL,
                        isAutoRotateTrack = true,
                        selectedInterests = emptySet(),
                        learnerProfile = "",
                        learnerDataDeletionError = null,
                        pendingOfflineAssessmentCount = 0,
                        offlineAssessmentQueueError = null,
                        onSelectGoal = {},
                        onSelectTrack = {},
                        onToggleInterest = {},
                        onSaveLearnerProfile = {},
                        onRetryOfflineAssessments = {},
                        onDeleteAllLearnerData = {},
                        localProfile = named,
                        backupState = BackupUiState.Idle,
                        backupActions = ProfileBackupActions.NONE
                    )
                }
            }
        }
        compose.waitForIdle()
        compose.onNodeWithTag("profile_identity_card", useUnmergedTree = true).assertIsDisplayed()
        shot("backup_profile_screen_top")
    }
}
