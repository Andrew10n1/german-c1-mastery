package com.example.ui.screens

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.data.backup.BackupHeader
import com.example.data.backup.BackupPreview
import com.example.data.backup.LocalProfile
import com.example.data.backup.PreviewLine
import com.example.ui.BackupUiState
import com.example.ui.ProfileBackupActions
import com.example.ui.theme.GermanC1Theme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/**
 * Behaviour of the profile card and the Sicherung dialogs, driven through callbacks (no real file
 * picker). UNRUN: written without an Android SDK; run on CI.
 */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [35])
class ProfileBackupSectionTest {

    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private val header = BackupHeader(1, 1_796_644_800_000L, "1.2.6", 26, "Pixel 7", encrypted = false)
    private val preview = BackupPreview(
        header = header,
        lines = listOf(PreviewLine("Gespeicherte Wörter", 3, 31)),
        otherAreasDe = listOf("Fehler-Journal"),
        incomingProfileName = "Andrew",
        currentProfileName = ""
    )

    @Test
    fun cardShowsNameAndCreationDate() {
        compose.setContent {
            GermanC1Theme {
                ProfileIdentityCard(LocalProfile("Andrew Müller", "", 1_796_644_800_000L), onEdit = {})
            }
        }
        compose.onNodeWithText("Andrew Müller").assertExists()
        compose.onNodeWithText("Profil erstellt am", substring = true).assertExists()
        compose.onNodeWithText("Ändern").assertExists()
    }

    @Test
    fun emptyCardInvitesToSetAName() {
        var edited = false
        compose.setContent { GermanC1Theme { ProfileIdentityCard(LocalProfile.EMPTY, onEdit = { edited = true }) } }
        compose.onNodeWithText("Dein Name").assertExists()
        compose.onNodeWithText("Kein Sonare-Konto nötig.").assertExists()
        compose.onNodeWithTag("profile_edit_btn", useUnmergedTree = true).performClick()
        compose.runOnIdle { assertTrue(edited) }
    }

    @Test
    fun editDialogSavesNameAndInitials() {
        var saved: Pair<String, String>? = null
        compose.setContent {
            GermanC1Theme { ProfileEditDialog(LocalProfile.EMPTY, onSave = { n, i -> saved = n to i }, onDismiss = {}) }
        }
        compose.onNodeWithText("Android-Sicherung oder Geräteübertragung", substring = true).assertExists()
        compose.onNodeWithTag("profile_name_field").performTextInput("Andrew")
        compose.onNodeWithTag("profile_edit_dialog_confirm").performClick()
        compose.runOnIdle { assertEquals("Andrew" to "", saved) }
    }

    @Test
    fun groupDistinguishesAndroidFromExportAndShowsBothButtons() {
        compose.setContent { GermanC1Theme { ProfileBackupGroup(BackupUiState.Idle, ProfileBackupActions.NONE) } }
        compose.onNodeWithText("Android kann getrennt davon", substring = true).assertExists()
        compose.onNodeWithText("nicht die Passphrase der exportierten Datei", substring = true).assertExists()
        compose.onNodeWithText("eigene Texte, Schreibabgaben und Diskussionen", substring = true).assertExists()
        compose.onNodeWithTag("backup_export_btn", useUnmergedTree = true).assertIsEnabled()
        compose.onNodeWithTag("backup_import_btn", useUnmergedTree = true).assertIsEnabled()
    }

    @Test
    fun buttonsAreDisabledWhileWorking() {
        compose.setContent {
            GermanC1Theme { ProfileBackupGroup(BackupUiState.Working("Sicherung wird erstellt …"), ProfileBackupActions.NONE) }
        }
        compose.onNodeWithText("Sicherung wird erstellt …").assertExists()
        compose.onNodeWithTag("backup_export_btn", useUnmergedTree = true).assertIsNotEnabled()
        compose.onNodeWithTag("backup_import_btn", useUnmergedTree = true).assertIsNotEnabled()
    }

    @Test
    fun errorMessageIsShownAndCanBeDismissed() {
        var dismissed = false
        compose.setContent {
            GermanC1Theme {
                ProfileBackupGroup(
                    BackupUiState.Message("Die Datei ist beschädigt, die Prüfsumme stimmt nicht. Es wurde nichts verändert.", true),
                    ProfileBackupActions({ _, _ -> }, {}, {}, {}, {}, { dismissed = true }, {}, { _, _ -> })
                )
            }
        }
        compose.onNodeWithTag("backup_message", useUnmergedTree = true).assertExists()
        compose.onNodeWithTag("backup_message_dismiss", useUnmergedTree = true).performClick()
        compose.runOnIdle { assertTrue(dismissed) }
    }

    @Test
    fun previewListsBeforeAndAfterAndNeedsAnExplicitConfirm() {
        var confirmed = false
        var cancelled = false
        compose.setContent {
            GermanC1Theme {
                ProfileBackupGroup(
                    BackupUiState.Preview(preview),
                    ProfileBackupActions({ _, _ -> }, {}, {}, { confirmed = true }, { cancelled = true }, {}, {}, { _, _ -> })
                )
            }
        }
        compose.onNodeWithText("Gespeicherte Wörter").assertExists()
        compose.onNodeWithText("3 → 31").assertExists()
        compose.runOnIdle { assertFalse("nothing is applied before the learner confirms", confirmed) }
        compose.onNodeWithTag("backup_preview_dialog_dismiss").performClick()
        compose.runOnIdle { assertTrue(cancelled); assertFalse(confirmed) }
        compose.onNodeWithTag("backup_preview_dialog_confirm").performClick()
        compose.runOnIdle { assertTrue(confirmed) }
    }

    @Test
    fun restartNoticeOffersTheRestart() {
        var restarted = false
        compose.setContent {
            GermanC1Theme {
                ProfileBackupGroup(
                    BackupUiState.RestartRequired,
                    ProfileBackupActions({ _, _ -> }, {}, {}, {}, {}, {}, { restarted = true }, { _, _ -> })
                )
            }
        }
        compose.onNodeWithText("Die App startet jetzt neu, damit alles aus der Sicherung geladen wird.").assertExists()
        compose.onNodeWithTag("backup_restart_dialog_confirm").performClick()
        compose.runOnIdle { assertTrue(restarted) }
    }

    @Test
    fun exportWithoutPassphraseContinuesWithNull() {
        var result: String? = "unset"
        compose.setContent { GermanC1Theme { ExportPassphraseDialog(onDismiss = {}, onContinue = { result = it }) } }
        compose.onNodeWithTag("backup_export_dialog_confirm").performClick()
        compose.runOnIdle { assertNull(result) }
    }

    @Test
    fun exportRefusesAShortOrMismatchedPassphrase() {
        var result: String? = "unset"
        compose.setContent { GermanC1Theme { ExportPassphraseDialog(onDismiss = {}, onContinue = { result = it }) } }

        compose.onNodeWithTag("backup_passphrase_field").performTextInput("kurz")
        compose.onNodeWithTag("backup_passphrase_repeat_field").performTextInput("kurz")
        compose.onNodeWithTag("backup_export_dialog_confirm").performClick()
        compose.onNodeWithText("Die Passphrase braucht mindestens 8 Zeichen.").assertExists()
        compose.runOnIdle { assertEquals("unset", result) }

        compose.onNodeWithTag("backup_passphrase_field").performTextInput("langgenug")
        compose.onNodeWithTag("backup_export_dialog_confirm").performClick()
        compose.onNodeWithText("Die beiden Eingaben stimmen nicht überein.").assertExists()
        compose.runOnIdle { assertEquals("unset", result) }
    }

    @Test
    fun exportAcceptsAMatchingPassphrase() {
        var result: String? = null
        compose.setContent { GermanC1Theme { ExportPassphraseDialog(onDismiss = {}, onContinue = { result = it }) } }
        compose.onNodeWithTag("backup_passphrase_field").performTextInput("Käse-Straße 1")
        compose.onNodeWithTag("backup_passphrase_repeat_field").performTextInput("Käse-Straße 1")
        compose.onNodeWithTag("backup_export_dialog_confirm").performClick()
        compose.runOnIdle { assertEquals("Käse-Straße 1", result) }
    }

    @Test
    fun importPassphraseDialogShowsTheWrongPassphraseMessage() {
        var submitted: String? = null
        compose.setContent {
            GermanC1Theme {
                ImportPassphraseDialog(
                    errorDe = "Die Passphrase stimmt nicht, oder die Datei wurde verändert. Es wurde nichts verändert.",
                    onSubmit = { submitted = it },
                    onCancel = {}
                )
            }
        }
        compose.onNodeWithTag("backup_import_passphrase_error").assertExists()
        compose.onNodeWithTag("backup_import_passphrase_field").performTextInput("geheim")
        compose.onNodeWithTag("backup_import_passphrase_dialog_confirm").performClick()
        compose.runOnIdle { assertEquals("geheim", submitted) }
    }
}
