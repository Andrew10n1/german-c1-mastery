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
    onStartDrill: () -> Unit,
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
            var reviewOpen by remember { mutableStateOf(false) }
            val drillMinutes = (3 + (reviewSet.size * 3 + 1) / 2).coerceIn(4, 15)
            DsCard(modifier = Modifier.testTag("uben_collocation_review"), contentPadding = 0.dp) {
                com.example.ui.components.DOMAIN_HEROES["BUSINESS_CORPORATE"]?.let { hero ->
                    com.example.ui.components.DomainHeroBand(
                        hero = hero,
                        title = "Kollokationen",
                        height = 212.dp,
                        badge = "HEUTE IM REVIEW",
                        contentDescription = "Team am Besprechungstisch – Wendungen wiederholen",
                        action = {
                            com.example.ui.ds.DsGlowButton(
                                text = "Drill starten · $drillMinutes Min",
                                onClick = onStartDrill,
                                icon = AppIcon.PLAY,
                                testTag = "uben_drill_start"
                            )
                        }
                    )
                }
                Column(
                    modifier = Modifier.padding(DsSpace.md),
                    verticalArrangement = Arrangement.spacedBy(DsSpace.xs)
                ) {
                    Text(
                        "${reviewSet.size} Wendungen · erst abrufen, dann selbst anwenden",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.textSecondary
                    )
                    if (!reviewOpen) {
                        Text(
                            reviewSet.first().expression,
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = palette.textPrimary
                        )
                    } else {
                        Text(
                            "Wendekombinationen aus deinem Kurs – heute wieder dran, dann in neuer Situation.",
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.textSecondary
                        )
                        reviewSet.forEach { entry ->
                            Column(modifier = Modifier.padding(top = DsSpace.xs), verticalArrangement = Arrangement.spacedBy(2.dp)) {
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
                            Spacer(modifier = Modifier.height(DsSpace.xs))
                            Text(
                                task.promptDe,
                                style = MaterialTheme.typography.bodyMedium,
                                color = palette.textPrimary,
                                modifier = Modifier.testTag("uben_collocation_transfer")
                            )
                        }
                    }
                    DsGhostAction(
                        text = if (reviewOpen) "Weniger anzeigen" else "Alle Wendungen & Transferaufgabe",
                        onClick = { reviewOpen = !reviewOpen },
                        testTag = "uben_collocation_toggle"
                    )
                }
            }
        }

        DsCard(
            onClick = onSpontaneousSpeaking,
            contentPadding = 0.dp,
            modifier = Modifier.testTag("uben_spontaneous_speaking")
        ) {
            com.example.ui.components.DOMAIN_HEROES["CULTURE_ARTS"]?.let { hero ->
                com.example.ui.components.DomainHeroBand(
                    hero = hero,
                    title = "Spontan sprechen",
                    height = 132.dp,
                    badge = "HEUTE IM FOKUS",
                    contentDescription = "Gesprächsszene – spontan sprechen"
                )
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(DsSpace.md),
                horizontalArrangement = Arrangement.spacedBy(DsSpace.md),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        "Frei antworten und Feedback bekommen",
                        style = MaterialTheme.typography.bodyMedium,
                        color = palette.textPrimary
                    )
                    Text(
                        "Ohne Vorbereitung · C1",
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.textSecondary
                    )
                }
                DsIconChip(icon = AppIcon.PLAY, mood = DsMood.PRIMARY, size = 48.dp)
            }
        }

        DsSectionHeader(title = "Weitere Bereiche")
        val categories = listOf(
            Category("Hören", AppIcon.LISTENING, "uben_listening", onListening, "Szenen und Podcasts", "PSYCHOLOGY_SOCIETY"),
            Category("Lesen", AppIcon.READING, "uben_reading", onReading, "Texte mit Aufgaben", "ACADEMIC_RESEARCH"),
            Category("Dialoge", AppIcon.CONVERSATION, "uben_dialogue", onDialogue, "Gespräche durchspielen", "POLITICS_SOCIETY"),
            Category("Schreiben", AppIcon.WRITING, "uben_writing", onWriting, "Entwurf und Korrektur", "LEGAL_ADMINISTRATIVE"),
            Category("Grammatik", AppIcon.GRAMMAR, "uben_grammar", onGrammar, "Strukturen gezielt üben", "SCIENCE_TECHNOLOGY")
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
                            .heightIn(min = 132.dp)
                            .testTag(category.testTag),
                        onClick = category.onClick,
                        contentPadding = 0.dp
                    ) {
                        com.example.ui.components.DOMAIN_HEROES[category.heroKey]?.let { hero ->
                            androidx.compose.foundation.Image(
                                painter = androidx.compose.ui.res.painterResource(hero.resId),
                                contentDescription = category.title,
                                contentScale = androidx.compose.ui.layout.ContentScale.Crop,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(52.dp)
                            )
                        }
                        Column(
                            modifier = Modifier.padding(DsSpace.md),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            DsIconChip(icon = category.icon, mood = DsMood.SECONDARY, size = 36.dp)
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
        } else {
            DsCard(modifier = Modifier.testTag("uben_module_check_empty")) {
                com.example.ui.ds.DsStateView(
                    kind = com.example.ui.ds.DsStateKind.EMPTY,
                    title = "Keine Module verfügbar",
                    body = "Die Übungsmodule konnten nicht geladen werden."
                )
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
    val caption: String = "",
    val heroKey: String = ""
)
