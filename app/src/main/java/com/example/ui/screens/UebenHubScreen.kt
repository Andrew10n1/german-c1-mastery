package com.example.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import com.example.ui.ds.DsCard
import com.example.ui.ds.DsGhostAction
import com.example.ui.ds.DsGlowButton
import com.example.ui.ds.DsHeroCard
import com.example.ui.ds.DsIconChip
import com.example.ui.ds.DsMood
import com.example.ui.ds.DsSectionHeader
import com.example.ui.ds.DsSpace
import com.example.ui.ds.accentFor
import com.example.ui.icons.AppIcon
import com.example.ui.theme.AccentStyle
import com.example.ui.theme.LocalVibePalette
import com.example.ui.theme.heroArtFor
import com.example.ui.theme.particleDrift

/**
 * Üben — practice hub (MASTER-SPEC §47.6). Targeted training instead of today's
 * session. Select an activity and start immediately; practice still produces
 * learning evidence used by future session planning.
 */
@Composable
fun UebenHubScreen(
    onSpontaneousSpeaking: () -> Unit,
    onListening: () -> Unit,
    onReading: () -> Unit,
    onWriting: () -> Unit,
    onGrammar: () -> Unit,
    onDialogue: () -> Unit,
    onBack: () -> Unit = {},
    accentStyle: AccentStyle = AccentStyle.DEFAULT,
    modules: List<com.example.domain.model.VisualLessonModule> = emptyList(),
    quizPool: List<com.example.domain.model.C1QuizItem> = emptyList(),
    onQuizAnswer: (com.example.domain.model.C1QuizItem, Int) -> Unit = { _, _ -> },
    onCheckpointAnswer: (com.example.domain.model.C1Pillar, Int, Boolean) -> Unit = { _, _, _ -> },
    modifier: Modifier = Modifier
) {
    val palette = LocalVibePalette.current
    var checkModule by remember { mutableStateOf<com.example.domain.model.VisualLessonModule?>(null) }
    Column(
        modifier = modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(DsSpace.screenX),
        verticalArrangement = Arrangement.spacedBy(DsSpace.md)
    ) {
        DsHeroCard(mood = DsMood.PRIMARY, topArt = heroArtFor(accentStyle),
            modifier = Modifier.particleDrift(color = palette.primaryAccent, count = 10, seed = 204)) {
            Text("ÜBEN", style = MaterialTheme.typography.labelSmall, color = palette.accentFor(DsMood.PRIMARY))
            Text("Woran möchtest du heute arbeiten?", style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold), color = palette.textPrimary)
            Text("Gezielt üben, unabhängig von deiner Tages-Session. Deine Ergebnisse fließen trotzdem in deinen Coach ein.", style = MaterialTheme.typography.bodySmall, color = palette.textSecondary)
        }

        DsCard {
            DsSectionHeader(title = "Spontan sprechen")
            Text("Reagiere ohne Vorbereitung. Denk auf Deutsch.", style = MaterialTheme.typography.bodyMedium, color = palette.textPrimary)
            DsGlowButton(text = "Jetzt starten", onClick = onSpontaneousSpeaking, mood = DsMood.PRIMARY,
                testTag = "uben_spontaneous_speaking")
        }

        DsSectionHeader(title = "Weitere Bereiche")
        val categories = listOf(
            Category("Hören", "Audio verstehen", AppIcon.LISTENING, onListening),
            Category("Lesen", "Text analysieren", AppIcon.READING, onReading),
            Category("Dialoge", "Gesprächstraining", AppIcon.CONVERSATION, onDialogue),
            Category("Schreiben", "Ausdruck verfeinern", AppIcon.WRITING, onWriting),
            Category("Sprachgefühl & Grammatik", "Natürlich formulieren, Strukturen automatisieren", AppIcon.GRAMMAR, onGrammar)
        )
        categories.forEach { category ->
            DsCard(modifier = Modifier.clickable(onClick = category.onClick)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(DsSpace.sm),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    DsIconChip(icon = category.icon, mood = DsMood.SECONDARY)
                    Column(modifier = Modifier.weight(1f)) {
                        Text(category.title, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = palette.textPrimary)
                        Text(category.subtitle, style = MaterialTheme.typography.bodySmall, color = palette.textSecondary)
                    }
                }
            }
        }

        // Later item 3: short module check — real ability, not exam prep.
        if (checkModule != null) {
            val check = remember(checkModule, quizPool) {
                com.example.domain.engine.ModuleCheckEngine.build(checkModule!!, quizPool)
            }
            com.example.ui.components.ModuleCheckCard(
                check = check,
                onQuizAnswer = onQuizAnswer,
                onCheckpointAnswer = onCheckpointAnswer,
                onFinished = { checkModule = null }
            )
            DsGhostAction(text = "Check beenden", onClick = { checkModule = null })
        } else if (modules.isNotEmpty()) {
            DsCard {
                DsSectionHeader(title = "Modul-Check")
                Text("Kurze Aufgaben aus deinem Modul – echtes Können, kein Prüfungsergebnis.",
                    style = MaterialTheme.typography.bodySmall, color = palette.textSecondary)
                modules.take(4).forEach { module ->
                    DsGhostAction(text = module.title, onClick = { checkModule = module })
                }
            }
        }

        DsGhostAction(text = "Zurück zu Heute", onClick = onBack)
    }
}

private data class Category(val title: String, val subtitle: String, val icon: AppIcon, val onClick: () -> Unit)
