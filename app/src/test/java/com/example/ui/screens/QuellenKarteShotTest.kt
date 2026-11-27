package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performSemanticsAction
import com.example.ui.theme.GermanC1Theme
import com.example.ui.theme.LocalVibePalette
import org.junit.Assert.assertNotNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Render proof for the relocated "Quellen & Lizenzen" card on Entdecken: it must draw at
 * phone width, list the feeds and open a provider when a row is tapped.
 */
abstract class QuellenKarteBase : RealContentBase() {

    @Test
    fun quellenCardRendersAndOpensASource() = runTestBlock {
        var opened: String? = null
        compose.setContent {
            GermanC1Theme {
                Box(Modifier.fillMaxSize().background(LocalVibePalette.current.canvasBg)) {
                    QuellenUndLizenzenCard(onOpen = { opened = it })
                }
            }
        }
        settle()
        compose.onNodeWithText("QUELLEN & LIZENZEN").assertIsDisplayed()
        shot("entdecken_quellen_390")
        compose.onAllNodesWithTag("quelle_Quarks").onFirst().performSemanticsAction(SemanticsActions.OnClick)
        compose.runOnIdle { assertNotNull("tapping a source must open it", opened) }
    }
}

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w390dp-h844dp-xxhdpi")
class QuellenKarteShotTest : QuellenKarteBase()
