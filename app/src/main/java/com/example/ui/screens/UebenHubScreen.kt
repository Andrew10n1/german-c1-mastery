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
import androidx.compose.foundation.layout.size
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
import androidx.compose.ui.unit.sp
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
    onGrammar: () -> Unit,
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
    // 4 Dec 2026 redesign worker 2: skill backdrop + target scene header.
    com.example.ui.ds.ImmersiveHubFrame(accent = com.example.ui.ds.HubAccent.Ueben, modifier = modifier) {
        com.example.ui.ds.ImmersiveHubHeader(
            kicker = "Trainieren",
            title = "Wähle deinen Fokus",
            scene = com.example.ui.ds.HubSceneKind.Ueben,
            accent = com.example.ui.ds.HubAccent.Ueben,
            onBack = onBack,
            backTag = "uben_back_header",
            height = 240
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
                    color = com.example.ui.ds.PaletteB.AccentVioletLight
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
                com.example.ui.ds.ImmersiveButton(
                    text = "Drill starten · $drillMinutes Min",
                    onClick = onStartDrill,
                    tag = "uben_drill_start",
                    accent = com.example.ui.ds.HubAccent.Ueben
                )
                com.example.ui.ds.ImmersiveButton(
                    text = if (reviewOpen) "Weniger" else "Alle Wendungen",
                    onClick = { reviewOpen = !reviewOpen },
                    primary = false,
                    tag = "uben_collocation_toggle"
                )
            }
            // Quiet rule, not a box edge: closes the focal block before
            // the quiet list of areas below.
            Spacer(modifier = Modifier.height(DsSpace.md))
            HorizontalDivider(color = palette.borderStroke)
        }

        // 2 Dec 2026 (Instinct, Andrew 11:08): Studio is the one place for the four
        // skill rooms (Sprechen, Hören, Lesen, Schreiben) and the exam. This hub no
        // longer repeats them: it holds the collocation drill, Grammatik and the
        // module checks, i.e. the Lehrwerk that Studio links to.
        DsSectionHeader(title = "Lehrwerk")
        val categories = listOf(
            Category("Grammatik", AppIcon.GRAMMAR, "uben_grammar", onGrammar, "Strukturen gezielt üben", "SCIENCE_TECHNOLOGY")
        )
        // Dashboard grid deleted (directive §4.2): the areas are one quiet
        // single-column list of text-led rows, not equal cards in two columns.
        // heroKey stays on Category for callers; no image is rendered here.
        // 4 Dec 2026 redesign worker 2: each area is a scene tile (Grammatik: sentence blocks, the verb moves to
        // position 2), not an icon row. Tag, title and caption are unchanged.
        Column(verticalArrangement = Arrangement.spacedBy(DsSpace.sm)) {
            categories.forEach { category ->
                com.example.ui.ds.GlassPanel(
                    onClick = category.onClick,
                    modifier = Modifier.testTag(category.testTag),
                    contentPadding = 0.dp
                ) {
                    Row(Modifier.fillMaxWidth().padding(start = 20.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1.25f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = category.title,
                                style = com.example.ui.ds.daylightSerif(28.sp).copy(fontWeight = FontWeight.SemiBold),
                                color = androidx.compose.ui.graphics.Color.White,
                                maxLines = 1,
                                softWrap = false
                            )
                            Text(
                                text = category.caption,
                                style = MaterialTheme.typography.bodyMedium,
                                color = androidx.compose.ui.graphics.Color.White.copy(alpha = 0.82f),
                                maxLines = 2
                            )
                        }
                        com.example.ui.ds.HubScene(
                            com.example.ui.ds.HubSceneKind.Grammatik,
                            com.example.ui.ds.HubAccent.Grammatik,
                            Modifier.weight(1f).height(140.dp)
                        )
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
            com.example.ui.ds.ImmersiveButton(text = "Check beenden", onClick = { checkModule = null }, primary = false, tag = "uben_check_end")
        } else if (modules.isNotEmpty()) {
            // Quiet list, not a card: the module check is one row per module.
            var showAllModules by remember { mutableStateOf(false) }
            Column(modifier = Modifier.testTag("uben_module_check_list")) {
                DsSectionHeader(title = "Modul-Check")
                val visibleModules = if (showAllModules) modules else modules.take(4)
                visibleModules.forEach { module ->
                    com.example.ui.ds.GlassListRow(
                        title = module.title,
                        onClick = { checkModule = module },
                        modifier = Modifier.padding(bottom = DsSpace.sm),
                        tag = "uben_module_${module.id}"
                    )
                }
                if (modules.size > 4) {
                    com.example.ui.ds.ImmersiveButton(
                        text = if (showAllModules) "Weniger Module anzeigen" else "Alle ${modules.size} Module anzeigen",
                        onClick = { showAllModules = !showAllModules },
                        primary = false,
                        tag = "uben_module_show_all"
                    )
                }
            }
        } else {
            Column(modifier = Modifier.testTag("uben_module_check_empty")) {
                com.example.ui.ds.DsStateView(
                    kind = com.example.ui.ds.DsStateKind.EMPTY,
                    title = "Keine Module verfügbar",
                    body = "Das hat gerade nicht geklappt. Versuch es gleich nochmal.",
                    visual = { com.example.ui.ds.DaylightEmptyVisual(com.example.ui.ds.EmptyVisualKind.WORDS) }
                )
            }
        }

        com.example.ui.ds.ImmersiveButton(text = "Zurück zu Heute", onClick = onBack, primary = false, tag = "uben_back_home")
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
