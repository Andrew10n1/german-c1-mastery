package com.example.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import com.example.R
import com.example.ui.ds.DsGhostAction
import com.example.ui.ds.DsIconChip
import com.example.ui.ds.DsMood
import com.example.ui.ds.DsScreen
import com.example.ui.ds.DsSectionHeader
import com.example.ui.ds.DsSpace
import com.example.ui.icons.AppIcon
import com.example.ui.theme.AccentStyle
import com.example.ui.theme.DsArticleTitle
import com.example.domain.vocabulary.CollocationEntry
import com.example.domain.vocabulary.CollocationReviewBuilder
import com.example.ui.theme.LocalVibePalette
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Trainieren — practice hub (MASTER-SPEC §47.6). Targeted training instead of today's
 * session. Select an activity and start immediately; practice still produces
 * learning evidence used by future session planning.
 *
 * TRAIN (experience direction §05 / move 12, 29 Nov 2026): user-facing
 * "Üben" renamed to "Trainieren" (hub kicker below). Internal identifiers
 * (UebenHubScreen, uben_* testTags, route constants) are NOT renamed.
 * "Die Übungsmodule konnten nicht geladen werden." is deliberately
 * unchanged: "Trainingsmodule" exists nowhere in the repo, and renaming
 * the compound would invent a German string.
 *
 * Redesign 29 Nov 2026 (directive §3.5, worker W5): one task, one focus.
 * The dashboard-grid composition is deleted — no 2-column grid of equal
 * cards. Dominant element: the one collocation sentence due for review
 * (large Spectral), with its drill action. Everything else is a quiet
 * single-column list of text-led rows; nothing competes with the task.
 *
 * Visual-first de-text pass 29 Nov 2026: the review block's card box is
 * removed — the due sentence sits on the bare canvas with a quiet rule
 * under it; the header subtitle and the redundant review intros are cut.
 * The German itself (expressions, examples, transfer prompt) is untouched.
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
    onOpenExam: () -> Unit = {},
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
            kicker = "Trainieren",
            title = "Wähle deinen Fokus"
        )

        // Upgrade point 4: collocations and active vocabulary come back in review,
        // then get reused in an unfamiliar situation. Nothing invented — entries
        // trace to the registry's authored sources; empty or broken data shows nothing.
        val reviewContext = LocalContext.current
        // (Bug scan A-01, 29 Nov 2026.) The bundle/expansion/rank loads used
        // to run in remember() during composition — full asset parses on the
        // main thread. They now load on Dispatchers.IO into state; the card
        // below is hidden until the review lands.
        var collocationReview by remember { mutableStateOf<Pair<List<CollocationEntry>, CollocationReviewBuilder.TransferTask?>?>(null) }
        LaunchedEffect(reviewContext) {
            collocationReview = withContext(Dispatchers.IO) {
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
        }
        collocationReview?.takeIf { it.first.isNotEmpty() }?.let { (reviewSet, transfer) ->
            var reviewOpen by remember { mutableStateOf(false) }
            val drillMinutes = (3 + (reviewSet.size * 3 + 1) / 2).coerceIn(4, 15)
            // One task, one focus: the review is text-led — no hero image
            // band competing with the sentence. The due expression is the
            // dominant element on the whole hub. Visual-first 29 Nov 2026:
            // no card box around it — the sentence sits on the bare canvas.
            Column(
                modifier = Modifier.testTag("uben_collocation_review"),
                verticalArrangement = Arrangement.spacedBy(DsSpace.sm)
            ) {
                Text(
                    "KOLLOKATIONEN · HEUTE IM REVIEW",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = palette.primaryAccent
                )
                Text(
                    "${reviewSet.size} Wendungen",
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.textSecondary
                )
                if (!reviewOpen) {
                    // One problem at a time: the first due expression, set
                    // large in Spectral with its example sentence.
                    Text(
                        reviewSet.first().expression,
                        style = DsArticleTitle,
                        color = palette.textPrimary
                    )
                    reviewSet.first().naturalExampleDe?.let {
                        Text(it, style = MaterialTheme.typography.bodySmall, color = palette.textSecondary)
                    }
                } else {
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
                com.example.ui.ds.DsGlowButton(
                    text = "Drill starten · $drillMinutes Min",
                    onClick = onStartDrill,
                    icon = AppIcon.PLAY,
                    testTag = "uben_drill_start"
                )
                DsGhostAction(
                    text = if (reviewOpen) "Weniger anzeigen" else "Alle Wendungen & Transferaufgabe",
                    onClick = { reviewOpen = !reviewOpen },
                    testTag = "uben_collocation_toggle"
                )
            }
            // Quiet rule, not a box edge: closes the focal block before
            // the quiet list of areas below.
            Spacer(modifier = Modifier.height(DsSpace.md))
            HorizontalDivider(color = palette.borderStroke)
        }

        // Featured speaking scene: the training hub's one immersive entry point.
        // Other exercises remain quiet rows so this action has a clear hierarchy.
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(248.dp)
                .clip(RoundedCornerShape(24.dp))
                .clickable(role = Role.Button, onClick = onSpontaneousSpeaking)
                .testTag("uben_spontaneous_speaking")
        ) {
            Image(
                painter = painterResource(R.drawable.photo_speak_munich),
                contentDescription = "Gesprächsszene in einem Münchner Café",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxWidth().height(248.dp)
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(248.dp)
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(Color.Transparent, Color(0xB8000000), Color(0xED111214))
                        )
                    )
            )
            Column(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .fillMaxWidth()
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    "DEIN TRAINING · 01",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = palette.goldAccent
                )
                Text(
                    "Spontan sprechen",
                    style = MaterialTheme.typography.headlineMedium.copy(
                        fontWeight = FontWeight.SemiBold
                    ),
                    color = Color(0xFFF7F1E6)
                )
                Text(
                    "Ohne Vorbereitung · C1",
                    style = MaterialTheme.typography.bodySmall,
                    color = Color(0xFFD8CCB6)
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "Szene beginnen",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = Color(0xFFF7F1E6),
                        modifier = Modifier.weight(1f)
                    )
                    Text("↗", style = MaterialTheme.typography.headlineSmall, color = palette.goldAccent)
                }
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
        // Dashboard grid deleted (directive §4.2): the areas are one quiet
        // single-column list of text-led rows, not equal cards in two columns.
        // heroKey stays on Category for callers; no image is rendered here.
        Column(verticalArrangement = Arrangement.spacedBy(DsSpace.xs)) {
            categories.forEach { category ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 56.dp)
                        .clickable(role = Role.Button, onClick = category.onClick)
                        .testTag(category.testTag)
                        .padding(vertical = DsSpace.xs),
                    horizontalArrangement = Arrangement.spacedBy(DsSpace.md),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    DsIconChip(icon = category.icon, mood = DsMood.SECONDARY, size = 36.dp)
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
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
        }

        // Bug-scan fix E-P1-1 (29 Nov 2026): the exam simulation was registered
        // but reachable from nowhere in the app — this row opens it.
        DsGhostAction(
            text = "Prüfungssimulation starten",
            onClick = onOpenExam,
            testTag = "uben_exam"
        )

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
            // Quiet list, not a card: the module check is one row per module.
            var showAllModules by remember { mutableStateOf(false) }
            Column(modifier = Modifier.testTag("uben_module_check_list")) {
                DsSectionHeader(title = "Modul-Check")
                Text("Kurze Aufgaben aus deinem Modul – echtes Können, kein Prüfungsergebnis.",
                    style = MaterialTheme.typography.bodySmall, color = palette.textSecondary)
                val visibleModules = if (showAllModules) modules else modules.take(4)
                visibleModules.forEach { module ->
                    DsGhostAction(
                        text = module.title,
                        onClick = { checkModule = module },
                        testTag = "uben_module_${module.id}"
                    )
                }
                if (modules.size > 4) {
                    DsGhostAction(
                        text = if (showAllModules) "Weniger Module anzeigen" else "Alle ${modules.size} Module anzeigen",
                        onClick = { showAllModules = !showAllModules },
                        testTag = "uben_module_show_all"
                    )
                }
            }
        } else {
            Column(modifier = Modifier.testTag("uben_module_check_empty")) {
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
