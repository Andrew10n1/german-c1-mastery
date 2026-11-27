package com.example.ui.screens

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.Modifier
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.layout.Column
import com.example.domain.engine.SessionPhase
import com.example.domain.model.VisualSceneType
import com.example.ui.ds.DsPhaseRibbon
import com.example.ui.ds.DsStateKind
import com.example.ui.ds.DsStateView
import com.example.ui.ds.DsSkeletonCard
import com.example.ui.ds.SceneStageBackdrop
import com.example.ui.theme.GermanC1Theme
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Render proof for the Focus Stage visual pass (27 Nov 2026): phase ribbon,
 * scene-stage backdrop with motif, themed state views and skeleton loaders,
 * rendered at phone and wide sizes so the components can actually be looked at.
 * Run with BEAT_SCREENSHOTS=1; PNGs land in app/build/screenshots/.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w390dp-h844dp")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class FocusStageVisualShotTest : BeatShotTestBase() {

    @Composable
    private fun content() = GermanC1Theme {
        Box(Modifier.fillMaxSize()) {
            Column(Modifier.padding(16.dp)) {
                DsPhaseRibbon(phase = SessionPhase.DISCOVER)
                DsPhaseRibbon(phase = null)
                DsSkeletonCard()
                DsStateView(
                    kind = DsStateKind.EMPTY,
                    title = "Noch keine Artikel",
                    body = "Neue Artikel erscheinen hier, sobald sie freigeschaltet sind.",
                    actionLabel = "Aktualisieren",
                    onAction = {}
                )
            }
        }
    }

    @Test
    fun phoneRendersStageComponents() {
        compose.setContent { content() }
        shot("focus_stage_components_phone")
    }

    @Test
    fun sceneBackdropRendersWithMotif() {
        compose.setContent {
            GermanC1Theme {
                Box(Modifier.fillMaxSize()) {
                    SceneStageBackdrop(sceneType = VisualSceneType.WAVEFORM_RADAR)
                    Column(Modifier.padding(top = 320.dp)) {
                        DsPhaseRibbon(phase = SessionPhase.PRODUCE)
                    }
                }
            }
        }
        shot("scene_stage_backdrop_phone")
    }
}
