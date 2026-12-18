package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.engine.ModuleCheckEngine
import com.example.domain.model.C1Pillar
import com.example.domain.model.C1QuizItem
import com.example.domain.model.C1SkillDomain
import com.example.domain.model.VisualLessonModule
import com.example.domain.vocabulary.CollocationEntry
import com.example.domain.vocabulary.CollocationReviewBuilder
import com.example.ui.components.ModuleCheckCard
import com.example.ui.ds.DaylightLabel
import com.example.ui.ds.DaylightPlaces
import com.example.ui.ds.DsSectionHeader
import com.example.ui.ds.DsSpace
import com.example.ui.ds.HubAccent
import com.example.ui.ds.ImmersiveButton
import com.example.ui.ds.SonareIndexRow
import com.example.ui.ds.daylightSerif
import com.example.ui.theme.LocalVibePalette
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** The curriculum workshop, separate from Studio's four skill rooms. */
@Composable
fun UebenHubScreen(
    onGrammar: () -> Unit,
    onStartDrill: () -> Unit,
    onBack: () -> Unit,
    modules: List<VisualLessonModule> = emptyList(),
    quizPool: List<C1QuizItem> = emptyList(),
    onQuizAnswer: (C1QuizItem, Int) -> Unit,
    onCheckpointAnswer: (C1Pillar, Int, Boolean) -> Unit,
    modifier: Modifier = Modifier,
    onTaggedCheckpointAnswer: ((C1Pillar, Int, Boolean, C1SkillDomain) -> Unit)? = null
) {
    val palette = LocalVibePalette.current
    val compact = LocalDensity.current.fontScale > 1.2f
    var moduleId by rememberSaveable { mutableStateOf<String?>(null) }
    var showAllModules by rememberSaveable { mutableStateOf(false) }
    var reviewOpen by rememberSaveable { mutableStateOf(false) }
    val selectedModule = modules.firstOrNull { it.id == moduleId }
    val shelfScroll = rememberScrollState()
    val closeCheck = { moduleId = null }
    BackHandler(enabled = selectedModule != null, onBack = closeCheck)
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
    val chapter = rememberSonareCinematicChapter(if (selectedModule == null) .14f else .68f)
    Box(modifier.fillMaxSize()) {
        EditorialPinnedPracticeRoom("uben_back_header", if (selectedModule != null) closeCheck else onBack, artwork = {
            Box(Modifier.matchParentSize().statusBarsPadding()) {
                SonareCinematicBay(chapter, if (compact) 151.dp else 215.dp,
                    if (compact) .42f else .68f, modifier = Modifier.padding(top = 56.dp, start = 12.dp, end = 12.dp),
                    photoRes = DaylightPlaces.heidelberg, textLegibilityFade = .82f, surfaceTag = "uben_workshop_plane")
            }
        }) {
            if (selectedModule == null) {
                Column(Modifier.fillMaxSize().verticalScroll(shelfScroll).padding(horizontal = 20.dp).padding(top = 76.dp, bottom = 32.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    Text("TRAINIEREN", style = DaylightLabel, color = palette.primaryAccent)
                    Text("Wähle deinen Fokus", style = daylightSerif(34.sp).copy(lineHeight = 40.sp), color = palette.textPrimary,
                        modifier = Modifier.semantics { heading() })
                    ReviewShelf(review = collocationReview, reviewOpen = reviewOpen, onToggle = { reviewOpen = !reviewOpen }, onStartDrill = onStartDrill)
                    DsSectionHeader(title = "Lehrwerk")
                    SonareIndexRow(label = "Grammatik", purpose = "Strukturen gezielt üben", tag = "uben_grammar", onClick = onGrammar)
                    if (modules.isNotEmpty()) {
                        Column(Modifier.testTag("uben_module_check_list"), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            DsSectionHeader(title = "Modul-Check")
                            (if (showAllModules) modules else modules.take(4)).forEach { module ->
                                SonareIndexRow(label = module.title, purpose = module.germanSubtitle, tag = "uben_module_${module.id}", onClick = { moduleId = module.id })
                            }
                            if (modules.size > 4) ImmersiveButton(
                                text = if (showAllModules) "Weniger Module anzeigen" else "Alle ${modules.size} Module anzeigen",
                                onClick = { showAllModules = !showAllModules }, primary = false, tag = "uben_module_show_all"
                            )
                        }
                    } else {
                        Column(Modifier.testTag("uben_module_check_empty"), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            DsSectionHeader(title = "Noch keine Modul-Checks")
                            Text("Schließe Trainieren und öffne es erneut, um die Module neu zu laden. Grammatik kannst du trotzdem üben.",
                                style = MaterialTheme.typography.bodyMedium, color = palette.textSecondary)
                        }
                    }
                    ImmersiveButton(text = "Zurück", onClick = onBack, primary = false, tag = "uben_back_home")
                }
            } else key(selectedModule.id) {
                val check = remember(selectedModule, quizPool) { ModuleCheckEngine.build(selectedModule, quizPool) }
                val checkScroll = rememberScrollState()
                val scope = rememberCoroutineScope()
                Column(Modifier.fillMaxSize().verticalScroll(checkScroll).padding(horizontal = 20.dp).padding(top = 76.dp, bottom = 32.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    Text("MODUL-CHECK", style = DaylightLabel, color = palette.primaryAccent)
                    Text(selectedModule.title, style = daylightSerif(32.sp).copy(lineHeight = 38.sp), color = palette.textPrimary,
                        modifier = Modifier.semantics { heading() })
                    ModuleCheckCard(check, onQuizAnswer, onCheckpointAnswer, onFinished = { closeCheck() },
                        onTaggedCheckpointAnswer = onTaggedCheckpointAnswer, inWorkshop = true,
                        onStageChanged = { scope.launch { checkScroll.scrollTo(0) } }, onCancel = closeCheck)
                }
            }
        }
    }
}

@Composable
private fun ReviewShelf(
    review: Pair<List<CollocationEntry>, CollocationReviewBuilder.TransferTask?>?,
    reviewOpen: Boolean,
    onToggle: () -> Unit,
    onStartDrill: () -> Unit,
) {
    val palette = LocalVibePalette.current
    review?.takeIf { it.first.isNotEmpty() }?.let { (reviewSet, transfer) ->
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
                    style = daylightSerif(28.sp).copy(lineHeight = 34.sp),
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
            ImmersiveButton(
                text = "Übung starten · $drillMinutes Min",
                onClick = onStartDrill,
                tag = "uben_drill_start",
                accent = HubAccent.Ueben
            )
            ImmersiveButton(
                text = if (reviewOpen) "Weniger" else "Alle Wendungen",
                onClick = onToggle,
                primary = false,
                tag = "uben_collocation_toggle"
            )
        }
        // Quiet rule, not a box edge: closes the focal block before
        // the quiet list of areas below.
        Spacer(modifier = Modifier.height(DsSpace.md))
        HorizontalDivider(color = palette.borderStroke)
    }

}
