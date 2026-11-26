package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ui.ds.DsCard
import com.example.ui.ds.DsGhostAction
import com.example.ui.ds.DsHeroCard
import com.example.ui.ds.DsIconChip
import com.example.ui.ds.DsMood
import com.example.ui.ds.DsScreen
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
    onBack: () -> Unit,
    accentStyle: AccentStyle = AccentStyle.DEFAULT,
    modules: List<com.example.domain.model.VisualLessonModule> = emptyList(),
    quizPool: List<com.example.domain.model.C1QuizItem> = emptyList(),
    onQuizAnswer: (com.example.domain.model.C1QuizItem, Int) -> Unit,
    onCheckpointAnswer: (com.example.domain.model.C1Pillar, Int, Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalVibePalette.current
    var checkModule by remember { mutableStateOf<com.example.domain.model.VisualLessonModule?>(null) }
    DsScreen(modifier = modifier) {
        // Redesign 26 Nov 2026 (Instinct): compact header instead of an art hero, so the
        // practice choices start in the first viewport.
        com.example.ui.ds.DsScreenHeader(
            kicker = "Üben",
            title = "Wähle deinen Fokus",
            subtitle = "Gezielte Impulse für dein C1."
        )

        // Upgrade point 4: collocations and active vocabulary come back in review,
        // then get reused in an unfamiliar situation. Nothing invented — entries
        // trace to the registry's authored sources; empty or broken data shows nothing.
        val reviewContext = LocalContext.current
        val collocationReview = remember(reviewContext) {
            runCatching {
                val bundle = com.example.data.curriculum.RepoBundleLoader.load(reviewContext)
                val expansion = com.example.data.curriculum.YearExpansionLoader.load(reviewContext)
                val rankJson = reviewContext.assets.open("de_frequency_ranks.json").bufferedReader().use { it.readText() }
                val ranker = com.example.domain.vocabulary.VocabularyFrequencyRanker.fromAssetJson(rankJson)
                val entries = com.example.domain.vocabulary.CollocationRegistry.fromSources(
                    bundle.repoVocabCards, expansion.authenticListeningMissions
                )
                // API-24-safe local-midnight epoch day (no java.time: minSdk 24, no desugaring)
                val epochDay = java.util.Calendar.getInstance().run {
                    set(java.util.Calendar.HOUR_OF_DAY, 0)
                    set(java.util.Calendar.MINUTE, 0)
                    set(java.util.Calendar.SECOND, 0)
                    set(java.util.Calendar.MILLISECOND, 0)
                    timeInMillis / 86_400_000L
                }
                val reviewSet = com.example.domain.vocabulary.CollocationReviewBuilder.dailyReview(entries, ranker, epochDay)
                val transfer = com.example.domain.vocabulary.CollocationReviewBuilder.transferTask(reviewSet, epochDay)
                reviewSet to transfer
            }.getOrNull()
        }
        collocationReview?.takeIf { it.first.isNotEmpty() }?.let { (reviewSet, transfer) ->
            DsCard(modifier = Modifier.testTag("uben_collocation_review")) {
                DsSectionHeader(title = "Kollokationen im Review")
                Text(
                    "Wendekombinationen aus deinem Kurs – heute wieder dran, dann in neuer Situation.",
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.textSecondary
                )
                reviewSet.forEach { entry ->
                    Column(modifier = Modifier.padding(top = DsSpace.sm), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            entry.expression,
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = palette.textPrimary
                        )
                        val meta = listOfNotNull(entry.typeDe, entry.domainDe).joinToString(" · ")
                        if (meta.isNotBlank()) {
                            Text(meta, style = MaterialTheme.typography.labelSmall, color = palette.textSecondary)
                        }
                        entry.naturalExampleDe?.let {
                            Text(it, style = MaterialTheme.typography.bodySmall, color = palette.textSecondary)
                        }
                    }
                }
                transfer?.let { task ->
                    Spacer(modifier = Modifier.height(DsSpace.sm))
                    Text(
                        task.promptDe,
                        style = MaterialTheme.typography.bodyMedium,
                        color = palette.textPrimary,
                        modifier = Modifier.testTag("uben_collocation_transfer")
                    )
                }
            }
        }

        DsCard(
            onClick = onSpontaneousSpeaking,
            contentPadding = DsSpace.md,
            modifier = Modifier.testTag("uben_spontaneous_speaking")
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(DsSpace.md),
                verticalAlignment = Alignment.CenterVertically
            ) {
                DsIconChip(icon = AppIcon.SPEAK, mood = DsMood.PRIMARY, size = 48.dp)
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(DsSpace.xs)) {
                    Text(
                        "SPOTLIGHT",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = palette.accentFor(DsMood.PRIMARY)
                    )
                    Text(
                        "Spontan sprechen",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = palette.textPrimary
                    )
                    Text(
                        "Frei antworten und Feedback bekommen",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.textSecondary
                    )
                }
                DsIconChip(icon = AppIcon.PLAY, mood = DsMood.NEUTRAL, size = 34.dp)
            }
        }

        DsSectionHeader(title = "Weitere Bereiche")
        val categories = listOf(
            Category("Hören", AppIcon.LISTENING, "uben_listening", onListening, "Szenen und Podcasts"),
            Category("Lesen", AppIcon.READING, "uben_reading", onReading, "Texte mit Aufgaben"),
            Category("Dialoge", AppIcon.CONVERSATION, "uben_dialogue", onDialogue, "Gespräche durchspielen"),
            Category("Schreiben", AppIcon.WRITING, "uben_writing", onWriting, "Entwurf und Korrektur"),
            Category("Grammatik", AppIcon.GRAMMAR, "uben_grammar", onGrammar, "Strukturen gezielt üben")
        )
        categories.chunked(2).forEach { rowCategories ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(DsSpace.sm)
            ) {
                rowCategories.forEach { category ->
                    DsCard(
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 112.dp)
                            .testTag(category.testTag),
                        onClick = category.onClick,
                        contentPadding = DsSpace.md
                    ) {
                        DsIconChip(icon = category.icon, mood = DsMood.SECONDARY, size = 42.dp)
                        Text(
                            text = category.title,
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = palette.textPrimary,
                            maxLines = 1
                        )
                        Text(
                            text = category.caption,
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.textSecondary,
                            maxLines = 2
                        )
                    }
                }
                if (rowCategories.size == 1) {
                    androidx.compose.foundation.layout.Spacer(Modifier.weight(1f))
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
            DsCard(modifier = Modifier.testTag("uben_module_check_list")) {
                DsSectionHeader(title = "Modul-Check")
                Text("Kurze Aufgaben aus deinem Modul – echtes Können, kein Prüfungsergebnis.",
                    style = MaterialTheme.typography.bodySmall, color = palette.textSecondary)
                modules.take(4).forEach { module ->
                    DsGhostAction(
                        text = module.title,
                        onClick = { checkModule = module },
                        testTag = "uben_module_${module.id}"
                    )
                }
            }
        }

        DsGhostAction(text = "Zurück zu Heute", onClick = onBack)
    }
}

private data class Category(
    val title: String,
    val icon: AppIcon,
    val testTag: String,
    val onClick: () -> Unit,
    val caption: String = ""
)
