package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.ds.PaletteB
import com.example.ui.theme.GermanC1Theme
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Render-only colour boards for the owner (3 Dec 2026, Instinct). Each board shows
 * AKTUELL vs VORSCHLAG side by side for one open colour item. Nothing in the app
 * changes; the boards render only here. Board 3 (Fux amber vs violet) already
 * exists as mascot_amber_violet.png from the r62 run and is not repeated.
 *
 * Item 1: grammar-role colours on a Satz-Chirurgie example, current fixed role
 * palette (with amber/yellow) vs the proposed violet/blue/lavender/teal/white set.
 * Item 2: secondary text token, current E9EAFF vs proposed softer grey-lavender.
 * Item 4: session error card, coral F47D6D vs neutral secondary.
 * Item 5: paper mode's remaining warm tokens vs violet-based replacements.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w390dp-h844dp-xxhdpi")
class ColourOptionsShotTest : BeatShotTestBase() {

    // Current fixed grammar-role palette (ImprintRepoDiagrams.grammarRoleColor).
    private val currentRoleColors = linkedMapOf(
        "Subjekt" to Color(0xFF9EC1FF),
        "Prädikat" to Color(0xFFE8A33D),
        "Objekt" to Color(0xFFFFB4A2),
        "Angabe" to Color(0xFF8FE3B0),
        "Konnektor" to Color(0xFFFFD479),
        "Nominalstil" to Color(0xFFD7B4FF)
    )

    // Proposed set per owner: violet, blue, lavender, teal, white - no amber.
    private val proposedRoleColors = linkedMapOf(
        "Subjekt" to Color(0xFF9EC1FF),          // blue (unchanged)
        "Prädikat" to PaletteB.AccentVioletLight, // violet 9D8CFF
        "Objekt" to Color(0xFF7FD8CE),           // teal
        "Angabe" to Color(0xFFC9B8FF),           // lavender
        "Konnektor" to PaletteB.TextPrimary,     // white F2F3FF
        "Nominalstil" to Color(0xFFD7B4FF)       // existing lavender (unchanged)
    )

    @Composable
    private fun BoardShell(title: String, dark: Boolean = true, content: @Composable () -> Unit) {
        val bg = if (dark) PaletteB.BgBase else Color(0xFFEEE9DF)
        val fg = if (dark) PaletteB.TextPrimary else Color(0xFF0E1513)
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(bg)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(title, style = MaterialTheme.typography.titleSmall, color = fg, fontWeight = FontWeight.Bold)
            content()
        }
    }

    @Composable
    private fun HalfLabels() {
        Row(modifier = Modifier.fillMaxWidth()) {
            Text("AKTUELL", style = MaterialTheme.typography.labelSmall, color = PaletteB.TextSecondary, modifier = Modifier.weight(1f))
            Text("VORSCHLAG", style = MaterialTheme.typography.labelSmall, color = PaletteB.TextSecondary, modifier = Modifier.weight(1f))
        }
    }

    @Composable
    private fun RoleBoard(roles: LinkedHashMap<String, Color>, modifier: Modifier = Modifier) {
        Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                buildAnnotatedString {
                    append("„Die Forscherin ")
                    withStyle(SpanStyle(color = roles.getValue("Prädikat"), fontWeight = FontWeight.Bold)) { append("präsentiert") }
                    append(" heute ")
                    withStyle(SpanStyle(color = roles.getValue("Objekt"), fontWeight = FontWeight.Bold)) { append("die Ergebnisse") }
                    append(", ")
                    withStyle(SpanStyle(color = roles.getValue("Konnektor"), fontWeight = FontWeight.Bold)) { append("weil") }
                    append(" ")
                    withStyle(SpanStyle(color = roles.getValue("Subjekt"), fontWeight = FontWeight.Bold)) { append("sie") }
                    append(" stabil bleiben.“")
                },
                style = MaterialTheme.typography.bodyMedium,
                color = PaletteB.TextPrimary
            )
            roles.forEach { (label, color) ->
                Text(
                    label,
                    style = MaterialTheme.typography.labelMedium,
                    color = color,
                    textDecoration = TextDecoration.Underline
                )
            }
        }
    }

    @Test
    fun board1GrammarRoles() {
        compose.setContent {
            GermanC1Theme {
                BoardShell("1 · Grammatik-Rollen (Satz-Chirurgie)") {
                    HalfLabels()
                    Row(modifier = Modifier.fillMaxWidth()) {
                        RoleBoard(currentRoleColors, Modifier.weight(1f))
                        RoleBoard(proposedRoleColors, Modifier.weight(1f))
                    }
                }
            }
        }
        settle()
        shot("colour_board_1_roles_390")
    }

    @Composable
    private fun TextHeavyHalf(secondary: Color, modifier: Modifier = Modifier) {
        Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text("Rückblick", style = MaterialTheme.typography.headlineSmall, color = PaletteB.TextPrimary)
            Text(
                "Du liest Argumentationstexte jetzt deutlich schneller. " +
                    "Konjunktiv II im Hören klappt, wenn das Signalwort früh kommt. " +
                    "Nominalisierungen erkennst du inzwischen sicher.",
                style = MaterialTheme.typography.bodyMedium,
                color = PaletteB.TextPrimary
            )
            Text("17 von 20 Min · 4 Schritte", style = MaterialTheme.typography.bodySmall, color = secondary)
            Text("Grammatisch richtig: Statt „weil die Daten sich…“", style = MaterialTheme.typography.bodySmall, color = secondary)
            Text("Fokus Hören und Konjunktiv II · 12 Minuten Ziel", style = MaterialTheme.typography.bodySmall, color = secondary)
            Text("Zuletzt: Satz-Chirurgie, 3 von 4 Schritten ohne Hinweis", style = MaterialTheme.typography.bodySmall, color = secondary)
        }
    }

    @Test
    fun board2SecondaryText() {
        compose.setContent {
            GermanC1Theme {
                BoardShell("2 · Sekundärtext (E9EAFF vs B7BAD8)") {
                    HalfLabels()
                    Row(modifier = Modifier.fillMaxWidth()) {
                        TextHeavyHalf(PaletteB.TextSecondary, Modifier.weight(1f))
                        TextHeavyHalf(Color(0xFFB7BAD8), Modifier.weight(1f))
                    }
                }
            }
        }
        settle()
        shot("colour_board_2_secondary_390")
    }

    @Composable
    private fun ErrorCardHalf(messageColor: Color, modifier: Modifier = Modifier) {
        Column(
            modifier = modifier
                .clip(RoundedCornerShape(16.dp))
                .background(PaletteB.CardSurface)
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text("Session nicht geladen", style = MaterialTheme.typography.titleSmall, color = PaletteB.TextPrimary, fontWeight = FontWeight.Bold)
            Text(
                "Die Session konnte nicht gestartet werden. Prüfe deine Verbindung und versuche es erneut.",
                style = MaterialTheme.typography.bodySmall,
                color = messageColor
            )
            Text("Erneut versuchen", style = MaterialTheme.typography.labelMedium, color = PaletteB.AccentVioletLight)
        }
    }

    @Test
    fun board4ErrorCard() {
        compose.setContent {
            GermanC1Theme {
                BoardShell("4 · Fehlerkarte (Koralle F47D6D vs neutral)") {
                    HalfLabels()
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ErrorCardHalf(Color(0xFFF47D6D), Modifier.weight(1f))
                        ErrorCardHalf(PaletteB.TextSecondary, Modifier.weight(1f))
                    }
                }
            }
        }
        settle()
        shot("colour_board_4_error_390")
    }

    @Composable
    private fun TokenRow(name: String, currentHex: String, current: Color, proposedHex: String, proposed: Color) {
        val ink = Color(0xFF0E1513)
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1.3f)) {
                Text(name, style = MaterialTheme.typography.labelMedium, color = ink, fontWeight = FontWeight.Bold)
            }
            Row(modifier = Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
                Box(modifier = Modifier.size(28.dp).clip(CircleShape).background(current))
                Text(" $currentHex", style = MaterialTheme.typography.labelSmall, color = ink, fontSize = 10.sp)
            }
            Row(modifier = Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
                Box(modifier = Modifier.size(28.dp).clip(CircleShape).background(proposed))
                Text(" $proposedHex", style = MaterialTheme.typography.labelSmall, color = ink, fontSize = 10.sp)
            }
        }
    }

    @Test
    fun board5PaperTokens() {
        compose.setContent {
            GermanC1Theme {
                BoardShell("5 · Papier-Modus: restliche Warmtöne vs Violett", dark = false) {
                    Row(modifier = Modifier.fillMaxWidth()) {
                        Text("", modifier = Modifier.weight(1.3f))
                        Text("AKTUELL", style = MaterialTheme.typography.labelSmall, color = Color(0xFF5F584A), modifier = Modifier.weight(1f))
                        Text("VORSCHLAG", style = MaterialTheme.typography.labelSmall, color = Color(0xFF5F584A), modifier = Modifier.weight(1f))
                    }
                    TokenRow("primaryAccent", "7C5110", Color(0xFF7C5110), "6A4CE0", Color(0xFF6A4CE0))
                    TokenRow("goldAccent", "6B5412", Color(0xFF6B5412), "8B5CF6", PaletteB.AccentViolet)
                    TokenRow("heroSecondaryAccent", "F5D9A8", Color(0xFFF5D9A8), "C9B8FF", Color(0xFFC9B8FF))
                    TokenRow("ambientGlow", "147C5110", Color(0xFF7C5110), "147A5CFF", PaletteB.PrimaryFill)
                    Text(
                        "ambientGlow liegt bei 8% Deckkraft auf dem Cream-Grund.",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color(0xFF5F584A)
                    )
                }
            }
        }
        settle()
        shot("colour_board_5_paper_390")
    }
}
