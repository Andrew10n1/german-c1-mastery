package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.ui.components.visuallearning.MascotTyping
import com.example.ui.ds.PaletteB
import com.example.ui.theme.GermanC1Theme
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Render-only comparison (3 Dec 2026, Instinct): mascot in the current amber vs a calm violet
 * variant, compact (as on Heute) and full size, on the Palette B night background.
 * Changes no default. Gated like the other beat shots.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w390dp-h844dp-xxhdpi")
class MascotVariantShotTest : BeatShotTestBase() {
    @Test
    fun mascotAmberVsViolet() {
        compose.setContent {
            GermanC1Theme {
                Column(
                    modifier = Modifier.fillMaxSize().background(PaletteB.BgBase).padding(24.dp),
                    verticalArrangement = Arrangement.spacedBy(28.dp)
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(32.dp), verticalAlignment = Alignment.Top) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text("Aktuell (Bernstein)", color = PaletteB.TextSecondary)
                            MascotTyping(showTerminal = false, compact = true)
                        }
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text("Variante (Violett)", color = PaletteB.TextSecondary)
                            MascotTyping(showTerminal = false, compact = true, fur = PaletteB.AccentVioletLight, furDeep = PaletteB.PrimaryFill)
                        }
                    }
                    Text("Aktuell (Bernstein)", color = PaletteB.TextSecondary)
                    MascotTyping()
                    Text("Variante (Violett)", color = PaletteB.TextSecondary)
                    MascotTyping(fur = PaletteB.AccentVioletLight, furDeep = PaletteB.PrimaryFill)
                }
            }
        }
        settle()
        shot("mascot_amber_vs_violet_390")
    }
}

/** Render-only: Fux version A (current detailed) vs version B (flat editorial). */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w390dp-h844dp-xxhdpi")
class FoxAvsBShotTest : BeatShotTestBase() {
    @Test
    fun foxAvsB() {
        compose.setContent {
            GermanC1Theme {
                Column(
                    modifier = Modifier.fillMaxSize().background(PaletteB.BgBase).padding(24.dp),
                    verticalArrangement = Arrangement.spacedBy(36.dp)
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(48.dp), verticalAlignment = Alignment.Top) {
                        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                            Text("A  detailliert (aktuell)", color = PaletteB.TextSecondary)
                            MascotTyping(showTerminal = false, compact = true)
                        }
                        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                            Text("B  flach, editorial", color = PaletteB.TextSecondary)
                            com.example.ui.components.visuallearning.FoxFlat(
                                fur = PaletteB.AccentVioletLight, muzzle = PaletteB.TextPrimary, ink = PaletteB.BgBase
                            )
                        }
                    }
                    Text("Auf Heute, neben der Streak-Zeile", color = PaletteB.TextSecondary)
                    Row(horizontalArrangement = Arrangement.spacedBy(48.dp), verticalAlignment = Alignment.CenterVertically) {
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                            MascotTyping(showTerminal = false, compact = true)
                            Text("7 Tage in Folge", color = PaletteB.AccentVioletLight)
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                            com.example.ui.components.visuallearning.FoxFlat(
                                fur = PaletteB.AccentVioletLight, muzzle = PaletteB.TextPrimary, ink = PaletteB.BgBase, size = 48.dp
                            )
                            Text("7 Tage in Folge", color = PaletteB.AccentVioletLight)
                        }
                    }
                }
            }
        }
        settle()
        shot("fox_a_vs_b_390")
    }
}
