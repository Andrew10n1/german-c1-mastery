package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.SonareRobolectricTestRunner
import com.example.domain.engine.FsrsFitRecord
import com.example.domain.engine.FsrsPersonalizationStatus
import com.example.domain.engine.FsrsPersonalizer
import com.example.domain.engine.FsrsWeights
import com.example.ui.BackupUiState
import com.example.ui.ProfileBackupActions
import com.example.ui.ds.SkillAccent
import com.example.ui.ds.SonareColor
import com.example.ui.theme.GermanC1Theme
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Preview renders (11 Dec 2026): the restyled settings groups. Not a gate; writes PNGs like the other preview tests. */
@RunWith(SonareRobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w411dp-h891dp-xxhdpi")
class SettingsSurfacesShotTest : BeatShotTestBase() {
    @Test
    fun settingsGroups() {
        val status = FsrsPersonalizationStatus.build(
            420, FsrsWeights.DEFAULT.copy(growth = 1.4f),
            FsrsFitRecord(FsrsPersonalizer.Stage.MEDIUM, true, 1_796_652_300_000L, 0.3445, 0.3301), null, false
        )
        compose.setContent {
            GermanC1Theme {
                Column(
                    Modifier.fillMaxSize().background(SonareColor.Canvas).verticalScroll(rememberScrollState()).padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    ProfileHubRow("Sicherung", "Export und Import in eine Datei", SkillAccent.Lesen, "hub_preview", {})
                    RetentionSettingGroup(retention = 0.9f, onChange = {})
                    FsrsPersonalizerStatusGroup(status = status, onReset = {}, onAllowFitting = {})
                    ProfileBackupGroup(
                        BackupUiState.Message("Die Datei ist beschädigt. Es wurde nichts verändert.", true),
                        ProfileBackupActions({ _, _ -> }, {}, {}, {}, {}, {}, {}, { _, _ -> })
                    )
                }
            }
        }
        settle()
        shot("preview_settings_groups")
    }
}
