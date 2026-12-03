package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.components.visuallearning.FoxFlat
import com.example.ui.ds.PaletteB
import com.example.ui.theme.GermanC1Theme
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Render-only proposal for the owner (3 Dec 2026, Instinct): the flat editorial
 * fox (concept B) as the face of the AI coach. Three spots, each 390dp:
 * 1. Coach chat: Fux avatar (~36dp) next to the coach bubble.
 * 2. Rückblick/debrief: Fux next to the "Dein Coach" message.
 * 3. AI thinking state: "Der Coach denkt …" row with the avatar.
 * Colours are render tokens only (AccentVioletLight/TextPrimary/BgBase) - the
 * colour call stays open. The "Entwurf wird bewertet" card, Heute, welcome and
 * streak are deliberately NOT shown. Nothing in the app changes.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w390dp-h844dp-xxhdpi")
class FoxCoachShotTest : BeatShotTestBase() {

    @Composable
    private fun CoachFox(size: androidx.compose.ui.unit.Dp = 36.dp) {
        FoxFlat(fur = PaletteB.AccentVioletLight, muzzle = PaletteB.TextPrimary, ink = PaletteB.BgBase, size = size)
    }

    @Composable
    private fun CoachBubble(text: String, modifier: Modifier = Modifier) {
        Text(
            text,
            style = MaterialTheme.typography.bodyMedium,
            color = PaletteB.TextPrimary,
            modifier = modifier
                .clip(RoundedCornerShape(16.dp))
                .background(PaletteB.CardSurface)
                .padding(horizontal = 14.dp, vertical = 10.dp)
        )
    }

    @Composable
    private fun Screen(title: String, content: @Composable () -> Unit) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(PaletteB.BgBase)
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text(title, style = MaterialTheme.typography.labelSmall, color = PaletteB.TextSecondary, letterSpacing = 2.sp)
            content()
        }
    }

    @Test
    fun coachChat() {
        compose.setContent {
            GermanC1Theme {
                Screen("COACH") {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                        Text(
                            "Wie klingt das natürlicher?",
                            style = MaterialTheme.typography.bodyMedium,
                            color = PaletteB.TextPrimary,
                            modifier = Modifier
                                .clip(RoundedCornerShape(16.dp))
                                .background(PaletteB.ElevatedSurface)
                                .padding(horizontal = 14.dp, vertical = 10.dp)
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.Top) {
                        CoachFox()
                        CoachBubble("Sag es langsamer und mit „vielleicht“: „Vielleicht könnten wir das morgen klären.“", Modifier.weight(1f))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.Top) {
                        CoachFox()
                        CoachBubble("So wirkt der Satz weniger wie ein Vorwurf.", Modifier.weight(1f))
                    }
                }
            }
        }
        settle()
        shot("fox_coach_chat_390")
    }

    @Test
    fun coachDebrief() {
        compose.setContent {
            GermanC1Theme {
                Screen("DEIN COACH") {
                    Text(
                        "Rückblick",
                        style = MaterialTheme.typography.headlineMedium.copy(fontFamily = com.example.ui.ds.InstrumentSerifFamily),
                        color = PaletteB.TextPrimary
                    )
                    Text("86 % BESTWERT · Session geschafft", style = MaterialTheme.typography.labelSmall, color = PaletteB.AccentVioletLight)
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.Top) {
                        CoachFox(40.dp)
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text("Dein Coach", style = MaterialTheme.typography.labelSmall, color = PaletteB.TextSecondary, fontWeight = FontWeight.Bold)
                            CoachBubble("Du liest Argumentationstexte jetzt deutlich schneller.")
                        }
                    }
                }
            }
        }
        settle()
        shot("fox_coach_debrief_390")
    }

    @Test
    fun coachThinking() {
        compose.setContent {
            GermanC1Theme {
                Screen("COACH") {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                        Text(
                            "Und im Konjunktiv II?",
                            style = MaterialTheme.typography.bodyMedium,
                            color = PaletteB.TextPrimary,
                            modifier = Modifier
                                .clip(RoundedCornerShape(16.dp))
                                .background(PaletteB.ElevatedSurface)
                                .padding(horizontal = 14.dp, vertical = 10.dp)
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                        CoachFox()
                        Text("Der Coach denkt …", style = MaterialTheme.typography.bodySmall, color = PaletteB.TextSecondary)
                    }
                }
            }
        }
        settle()
        shot("fox_coach_thinking_390")
    }
}
