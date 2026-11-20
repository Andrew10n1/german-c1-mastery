package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.audio.rememberHybridC1AudioController
import com.example.domain.model.C1Pillar
import com.example.domain.model.ContextTrack
import com.example.domain.model.RepoCurriculumUnit
import com.example.domain.model.TranscriptTurn
import com.example.ui.SituationEvalUiState
import com.example.ui.components.ImprintMentalModelCanvas
import com.example.ui.components.InteractiveClauseSnapCard
import com.example.ui.components.SentenceSurgeryVisualCard
import com.example.ui.components.VisualComicDialogueStage
import com.example.ui.components.VisualStoryMapFlow
import com.example.ui.components.pillarAccentColor
import com.example.ui.components.visualIllustrationResFor
import com.example.ui.theme.AmbientVibeBackdrop
import com.example.ui.theme.LocalVibePalette
import com.example.ui.theme.LuxuryGlassSurface
import com.example.ui.theme.MonoTelemetryStyle
import com.example.ui.theme.PulsingStatusDot
import com.example.ui.theme.SegmentedPillMenu
import com.example.ui.theme.contentColorOnAccent
import com.example.ui.theme.tactilePressScale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun RepoUnitStudioScreen(
    unit: RepoCurriculumUnit,
    activeContextTrack: ContextTrack,
    situationEvalState: SituationEvalUiState,
    onSelectContextTrack: (ContextTrack) -> Unit,
    onStepCompleted: (String, String, Float) -> Unit,
    onEvaluateSituationReply: (String, String, String, String, C1Pillar) -> Unit,
    onResetSituationEval: () -> Unit,
    onLaunchPillarDrill: (C1Pillar) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler { onBack() }

    val palette = LocalVibePalette.current
    val accent = pillarAccentColor(unit.mappedPillar)

    // 4 Studio Sections: 0 = Visual Deck, 1 = Chirurgie & Quiz, 2 = Buch & Hören, 3 = Situation
    var studioTab by remember(unit.id) { mutableIntStateOf(0) }
    var activeStepIdx by remember(unit.id) { mutableIntStateOf(0) }
    var microCheckChoice by remember(unit.id) { mutableStateOf<Int?>(null) }
    var unitQuizChoice by remember(unit.id) { mutableStateOf<Int?>(null) }
    var roleplayTurn by remember(unit.id, activeContextTrack) { mutableIntStateOf(0) }
    var userReply by remember(unit.id, roleplayTurn, activeContextTrack) { mutableStateOf("") }

    val deck = unit.visualDeck
    val audioController = rememberHybridC1AudioController()

    fun speakLine(line: String) {
        audioController.speakPhrase(line, 1.0f)
    }

    LaunchedEffect(unit.id) {
        onStepCompleted(unit.id, "VISUAL", 6f)
    }

    AmbientVibeBackdrop(
        accentColor = accent,
        modifier = modifier
    ) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 600.dp)
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Top Header with Luxury Glass Backdrop
                LuxuryGlassSurface(
                    shape = RoundedCornerShape(20.dp),
                    elevation = 2.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(
                            onClick = onBack,
                            modifier = Modifier
                                .testTag("unit_back_button")
                                .tactilePressScale()
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = "Back",
                                tint = palette.textPrimary
                            )
                        }
                        Spacer(Modifier.width(4.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                PulsingStatusDot(color = accent, size = 7.dp)
                                Text(
                                    text = "STUFE ${unit.stage} · ${(unit.bookBridge?.shortBookBadge ?: unit.stageTitle).uppercase()}",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = accent
                                )
                            }
                            Text(
                                text = unit.title,
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = palette.textPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                // 4-Section Story Tab Switcher via State-of-the-Art SegmentedPillMenu
                val tabLabels = listOf("1. Visual", "2. Puzzle", "3. Buch", "4. Situation")
                SegmentedPillMenu(
                    options = tabLabels,
                    selectedIndex = studioTab,
                    onSelect = { idx ->
                        studioTab = idx
                        if (idx == 2) onStepCompleted(unit.id, "BOOK", 5f)
                    },
                    modifier = Modifier.fillMaxWidth(),
                    testTagPrefix = "unit_studio_tab"
                )

                // Scrollable Section Body
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    // Context Track Strip (Alltag / Schwäbisch / EV-Technik / Fußball U15)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        ContextTrack.entries.forEach { tr ->
                            val sel = tr == activeContextTrack
                            val pillBg = if (sel) palette.primaryAccent else palette.elevatedSurface
                            val pillText = if (sel) contentColorOnAccent(palette.primaryAccent) else palette.textSecondary
                            val pillBorder = if (sel) palette.primaryAccent else palette.borderStroke

                            Surface(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(99.dp))
                                    .clickable { onSelectContextTrack(tr) }
                                    .tactilePressScale(0.96f),
                                shape = RoundedCornerShape(99.dp),
                                color = pillBg,
                                border = BorderStroke(1.dp, pillBorder)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    if (sel) {
                                        PulsingStatusDot(color = pillText, size = 6.dp)
                                    }
                                    Text(
                                        text = tr.shortLabel,
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                        color = pillText
                                    )
                                }
                            }
                        }
                    }

                    AnimatedContent(
                        targetState = studioTab,
                        transitionSpec = {
                            fadeIn(tween(220)) togetherWith fadeOut(tween(180))
                        },
                        label = "studioTabContent"
                    ) { currentTab ->
                        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                            when (currentTab) {
                                0 -> {
                                    // === TAB 0: IMPRINT VISUAL MENTAL MODEL & 4-CONTEXT TRANSFORMS ===
                                    if (deck != null) {
                                        val currentStep = deck.steps.getOrElse(activeStepIdx) { deck.steps.first() }
                                        ImprintMentalModelCanvas(
                                            diagramType = deck.diagramType,
                                            modelTitle = deck.modelTitle,
                                            visualHook = deck.visualHook,
                                            nodes = currentStep.nodes,
                                            highlightIndex = currentStep.highlightIndex,
                                            accent = accent
                                        )

                                        // Interactive 3-Step Visual Cards
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            deck.steps.forEachIndexed { idx, st ->
                                                val sel = idx == activeStepIdx
                                                val stepBg = if (sel) accent.copy(alpha = 0.16f) else palette.cardSurface
                                                val stepBorder = if (sel) accent else palette.borderStroke

                                                Surface(
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .clip(RoundedCornerShape(16.dp))
                                                        .clickable { activeStepIdx = idx }
                                                        .tactilePressScale(0.96f),
                                                    shape = RoundedCornerShape(16.dp),
                                                    color = stepBg,
                                                    border = BorderStroke(if (sel) 1.6.dp else 1.dp, stepBorder)
                                                ) {
                                                    Column(
                                                        modifier = Modifier.padding(10.dp),
                                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                                    ) {
                                                        Text(st.tag, style = MaterialTheme.typography.labelSmall, color = accent)
                                                        Text(
                                                            st.title,
                                                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                                            color = palette.textPrimary,
                                                            maxLines = 2
                                                        )
                                                    }
                                                }
                                            }
                                        }

                                        // Visual Step Caption Pill + Illustrated Before -> After Split Diagram
                                        val ctxPair = deck.contextTransforms[activeContextTrack] ?: deck.contextTransforms.values.first()
                                        LuxuryGlassSurface(
                                            shape = RoundedCornerShape(22.dp),
                                            elevation = 4.dp
                                        ) {
                                            Column {
                                                Box(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .height(130.dp)
                                                ) {
                                                    Image(
                                                        painter = painterResource(id = visualIllustrationResFor(track = activeContextTrack)),
                                                        contentDescription = activeContextTrack.titleDe,
                                                        contentScale = ContentScale.Crop,
                                                        modifier = Modifier.fillMaxSize()
                                                    )
                                                    Box(
                                                        modifier = Modifier
                                                            .fillMaxSize()
                                                            .background(
                                                                Brush.verticalGradient(
                                                                    listOf(
                                                                        palette.dockSurface.copy(alpha = 0.25f),
                                                                        palette.dockSurface.copy(alpha = 0.94f)
                                                                    )
                                                                )
                                                            )
                                                    )
                                                    Column(
                                                        modifier = Modifier
                                                            .align(Alignment.BottomStart)
                                                            .padding(14.dp),
                                                        verticalArrangement = Arrangement.spacedBy(2.dp)
                                                    ) {
                                                        Text(
                                                            text = "${activeContextTrack.shortLabel.uppercase()} · ${ctxPair.sceneLabel.uppercase()}",
                                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                            color = palette.primaryAccent
                                                        )
                                                        Text(
                                                            text = currentStep.caption,
                                                            style = MaterialTheme.typography.bodySmall,
                                                            color = Color.White,
                                                            maxLines = 2,
                                                            overflow = TextOverflow.Ellipsis
                                                        )
                                                    }
                                                }
                                                Column(
                                                    modifier = Modifier.padding(14.dp),
                                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                                ) {
                                                    Row(
                                                        modifier = Modifier.fillMaxWidth(),
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                                    ) {
                                                        Surface(
                                                            modifier = Modifier.weight(1f),
                                                            shape = RoundedCornerShape(14.dp),
                                                            color = palette.errorColor.copy(alpha = 0.14f),
                                                            border = BorderStroke(1.dp, palette.errorColor.copy(alpha = 0.5f))
                                                        ) {
                                                            Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                                                Text("✕ ${ctxPair.avoidLabel}", style = MaterialTheme.typography.labelSmall, color = palette.errorColor)
                                                                Text(ctxPair.avoidPhrase, style = MaterialTheme.typography.bodySmall, color = palette.textPrimary)
                                                            }
                                                        }
                                                        Icon(
                                                            imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                                            contentDescription = null,
                                                            tint = palette.primaryAccent,
                                                            modifier = Modifier.size(16.dp)
                                                        )
                                                        Surface(
                                                            modifier = Modifier
                                                                .weight(1.2f)
                                                                .clip(RoundedCornerShape(14.dp))
                                                                .clickable { speakLine(ctxPair.c1Phrase) }
                                                                .tactilePressScale(0.97f),
                                                            shape = RoundedCornerShape(14.dp),
                                                            color = palette.tertiaryAccent.copy(alpha = 0.18f),
                                                            border = BorderStroke(1.2.dp, palette.tertiaryAccent)
                                                        ) {
                                                            Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                                                Text("🔊 ✓ SOUVERÄN C1", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = palette.tertiaryAccent)
                                                                Text(
                                                                    ctxPair.c1Phrase,
                                                                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                                                                    color = palette.textPrimary
                                                                )
                                                            }
                                                        }
                                                    }
                                                    Surface(
                                                        shape = RoundedCornerShape(99.dp),
                                                        color = palette.elevatedSurface,
                                                        border = BorderStroke(1.dp, palette.borderStroke)
                                                    ) {
                                                        Text(
                                                            text = "⚡ ${ctxPair.grammarHint}",
                                                            style = MaterialTheme.typography.labelSmall,
                                                            color = palette.primaryAccent,
                                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                                        )
                                                    }
                                                }
                                            }
                                        }

                                        // Embedded Visual MicroCheck
                                        val mc = deck.microCheck
                                        LuxuryGlassSurface(
                                            shape = RoundedCornerShape(20.dp),
                                            elevation = 2.dp
                                        ) {
                                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                                Text("VISUAL MICRO-CHECK", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = accent)
                                                Text(mc.prompt, style = MaterialTheme.typography.titleSmall, color = palette.textPrimary)
                                                mc.options.forEachIndexed { idx, opt ->
                                                    val isCorr = idx == mc.correctIndex
                                                    val chosen = microCheckChoice == idx
                                                    val optBg = when {
                                                        microCheckChoice == null -> palette.elevatedSurface
                                                        isCorr -> palette.tertiaryAccent.copy(alpha = 0.20f)
                                                        chosen -> palette.errorColor.copy(alpha = 0.18f)
                                                        else -> palette.cardSurface.copy(alpha = 0.5f)
                                                    }
                                                    val optBorder = when {
                                                        microCheckChoice == null -> palette.borderStroke
                                                        isCorr -> palette.tertiaryAccent
                                                        chosen -> palette.errorColor
                                                        else -> palette.borderStroke.copy(alpha = 0.4f)
                                                    }

                                                    Surface(
                                                        modifier = Modifier
                                                            .fillMaxWidth()
                                                            .clip(RoundedCornerShape(12.dp))
                                                            .clickable(enabled = microCheckChoice == null) {
                                                                microCheckChoice = idx
                                                            }
                                                            .tactilePressScale(0.98f),
                                                        shape = RoundedCornerShape(12.dp),
                                                        color = optBg,
                                                        border = BorderStroke(1.dp, optBorder)
                                                    ) {
                                                        Text(opt, style = MaterialTheme.typography.bodySmall, color = palette.textPrimary, modifier = Modifier.padding(12.dp))
                                                    }
                                                }
                                                if (microCheckChoice != null) {
                                                    Text(mc.explanation, style = MaterialTheme.typography.bodySmall, color = palette.tertiaryAccent)
                                                }
                                            }
                                        }
                                    }
                                }

                                1 -> {
                                    // === TAB 1: CLAUSE SNAP PUZZLE, SENTENCE SURGERY & UNIT QUIZ ===
                                    if (deck != null) {
                                        InteractiveClauseSnapCard(
                                            puzzle = deck.clausePuzzle,
                                            onSolved = { onStepCompleted(unit.id, "PUZZLE", 8f) }
                                        )
                                        SentenceSurgeryVisualCard(surgery = deck.surgery)
                                    }

                                    // Authentic Unit Comprehension & Pragmatics Check
                                    LuxuryGlassSurface(
                                        shape = RoundedCornerShape(22.dp),
                                        elevation = 3.dp
                                    ) {
                                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                            Text("LEKTIONS-CHECK", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = accent)
                                            Text(unit.content.question, style = MaterialTheme.typography.titleSmall, color = palette.textPrimary)
                                            unit.content.options.forEachIndexed { idx, opt ->
                                                val isCorr = idx == unit.content.correctOption
                                                val chosen = unitQuizChoice == idx
                                                val optBg = when {
                                                    unitQuizChoice == null -> palette.elevatedSurface
                                                    isCorr -> palette.tertiaryAccent.copy(alpha = 0.20f)
                                                    chosen -> palette.errorColor.copy(alpha = 0.18f)
                                                    else -> palette.cardSurface.copy(alpha = 0.5f)
                                                }
                                                val optBorder = when {
                                                    unitQuizChoice == null -> palette.borderStroke
                                                    isCorr -> palette.tertiaryAccent
                                                    chosen -> palette.errorColor
                                                    else -> palette.borderStroke.copy(alpha = 0.4f)
                                                }

                                                Surface(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .clip(RoundedCornerShape(12.dp))
                                                        .clickable(enabled = unitQuizChoice == null) {
                                                            unitQuizChoice = idx
                                                            if (isCorr) onStepCompleted(unit.id, "PUZZLE", 6f)
                                                        }
                                                        .tactilePressScale(0.98f),
                                                    shape = RoundedCornerShape(12.dp),
                                                    color = optBg,
                                                    border = BorderStroke(1.dp, optBorder)
                                                ) {
                                                    Text(opt, style = MaterialTheme.typography.bodySmall, color = palette.textPrimary, modifier = Modifier.padding(12.dp))
                                                }
                                            }
                                            if (unitQuizChoice != null) {
                                                Text(unit.content.explanation, style = MaterialTheme.typography.bodySmall, color = palette.tertiaryAccent)
                                            }
                                        }
                                    }
                                }

                                2 -> {
                                    // === TAB 2: ASPEKTE NEU / SICHER! BOOK BRIDGE, PODCAST & DIALOGUES ===
                                    unit.bookBridge?.let { bb ->
                                        LuxuryGlassSurface(
                                            shape = RoundedCornerShape(20.dp),
                                            backgroundColor = palette.primaryAccent.copy(alpha = 0.10f),
                                            borderColor = palette.primaryAccent.copy(alpha = 0.6f),
                                            elevation = 3.dp
                                        ) {
                                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                                    Icon(Icons.Rounded.MenuBook, contentDescription = null, tint = palette.primaryAccent)
                                                    Text(
                                                        text = "LEHRBUCH-BRÜCKE · ${bb.shortBookBadge.uppercase()}",
                                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                        color = palette.primaryAccent
                                                    )
                                                }
                                                Text(bb.bookReference, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = palette.textPrimary)
                                                Text(
                                                    text = "Audio-Hinweis: ${bb.audioFilenameHint}",
                                                    style = MonoTelemetryStyle.copy(fontSize = MaterialTheme.typography.labelSmall.fontSize),
                                                    color = palette.textSecondary
                                                )
                                                Text(
                                                    text = bb.originalPrompt,
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    color = palette.textPrimary
                                                )
                                            }
                                        }
                                    }

                                    unit.listeningEpisode?.let { ep ->
                                        LuxuryGlassSurface(
                                            shape = RoundedCornerShape(18.dp),
                                            backgroundColor = palette.secondaryAccent.copy(alpha = 0.10f),
                                            borderColor = palette.secondaryAccent.copy(alpha = 0.45f),
                                            elevation = 2.dp
                                        ) {
                                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                                    Icon(Icons.Rounded.Headphones, contentDescription = null, tint = palette.secondaryAccent)
                                                    Text("AUTHENTISCHES HÖR-LABOR", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = palette.secondaryAccent)
                                                }
                                                Text(ep.title, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = palette.textPrimary)
                                                Text(ep.task, style = MaterialTheme.typography.bodySmall, color = palette.textSecondary)
                                            }
                                        }
                                    }

                                    // Visual 3-Node Story Map + Comic Bubble Audio Stage + Redemittel Pills
                                    VisualStoryMapFlow(
                                        title = "Szenen-Grafik · ${unit.title}",
                                        rawText = unit.content.reading,
                                        accent = accent
                                    )

                                    val comicTurns = remember(unit.content.listening) {
                                        unit.content.listening
                                            .split(Regex("(?<=[.!?])\\s+"))
                                            .filter { it.isNotBlank() }
                                            .mapIndexed { idx, line ->
                                                TranscriptTurn(
                                                    speaker = if (idx % 2 == 0) "Sprecher A" else "Sprecher B",
                                                    line = line.trim('„', '“', '"'),
                                                    cue = if (idx == 0) "Impuls" else "Reaktion"
                                                )
                                            }
                                    }

                                    LuxuryGlassSurface(
                                        shape = RoundedCornerShape(20.dp),
                                        elevation = 3.dp
                                    ) {
                                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                            Text(
                                                text = "HÖRDIALOG-BUBBLES & C1-BAUSTEINE (ANTIPPEN ZUM HÖREN)",
                                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                color = palette.secondaryAccent
                                            )
                                            VisualComicDialogueStage(
                                                turns = comicTurns,
                                                onSpeakLine = { speakLine(it) }
                                            )
                                            FlowRow(
                                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                verticalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                unit.content.expressions.forEach { expr ->
                                                    Surface(
                                                        modifier = Modifier
                                                            .clip(RoundedCornerShape(99.dp))
                                                            .clickable { speakLine(expr) }
                                                            .tactilePressScale(0.96f),
                                                        shape = RoundedCornerShape(99.dp),
                                                        color = palette.tertiaryAccent.copy(alpha = 0.16f),
                                                        border = BorderStroke(1.dp, palette.tertiaryAccent.copy(alpha = 0.55f))
                                                    ) {
                                                        Row(
                                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                                            verticalAlignment = Alignment.CenterVertically,
                                                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                                                        ) {
                                                            Icon(Icons.AutoMirrored.Rounded.VolumeUp, contentDescription = null, tint = palette.tertiaryAccent, modifier = Modifier.size(14.dp))
                                                            Text(expr, style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = palette.textPrimary)
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }

                                3 -> {
                                    // === TAB 3: INTERACTIVE SITUATIONS-TRAINING (LESSON CONVERSATION STUDIO) ===
                                    val partnerRole = when (activeContextTrack) {
                                        ContextTrack.ENGINEERING -> "Dr. Kramer (Chefingenieur EV-Review)"
                                        ContextTrack.COACHING -> "Jugendleiter / Spielervater (U15)"
                                        ContextTrack.SOCIAL -> "Vorstand beim schwäbischen Vereinsabend"
                                        ContextTrack.GENERAL -> "Gesprächspartner / Behördenleitung"
                                    }
                                    val turns = listOf(
                                        Triple(
                                            partnerRole,
                                            "Wir sprechen über „${unit.contexts[activeContextTrack]}“. ${unit.content.speaking}",
                                            "Eröffnen Sie souverän im passenden Register und bringen Sie Ihren Kernpunkt präzise auf den Punkt."
                                        ),
                                        Triple(
                                            "$partnerRole (Gegenwind / Rückfrage)",
                                            unit.content.interaction,
                                            "Parieren Sie den Einwand höflich, sichern Sie das Verständnis und nennen Sie eine klare Bedingung."
                                        ),
                                        Triple(
                                            "$partnerRole (Transfer)",
                                            unit.content.transfer,
                                            "Schließen Sie mit einer verbindlichen Vereinbarung unter Nutzung von mindestens einem C1-Redemittel."
                                        )
                                    )
                                    val (speaker, partnerPrompt, turnGoal) = turns[roleplayTurn.coerceIn(0, 2)]

                                    LuxuryGlassSurface(
                                        shape = RoundedCornerShape(22.dp),
                                        backgroundColor = palette.elevatedSurface,
                                        elevation = 4.dp
                                    ) {
                                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                                Icon(Icons.Rounded.Forum, contentDescription = null, tint = palette.primaryAccent)
                                                Text(
                                                    text = "SITUATIONS-SIMULATOR · RUNDE ${roleplayTurn + 1}/3",
                                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                    color = palette.primaryAccent
                                                )
                                            }
                                            Text(speaker, style = MaterialTheme.typography.labelMedium, color = palette.textSecondary)
                                            Text("„$partnerPrompt“", style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium), color = palette.textPrimary)
                                            Text("Ziel: $turnGoal", style = MaterialTheme.typography.bodySmall, color = palette.primaryAccent)
                                        }
                                    }

                                    // Suggested Redemittel Chips to insert with 1 tap
                                    Row(
                                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        unit.content.expressions.take(4).forEach { expr ->
                                            Surface(
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(8.dp))
                                                    .clickable {
                                                        userReply = if (userReply.isBlank()) expr else "$userReply $expr"
                                                    }
                                                    .tactilePressScale(0.96f),
                                                shape = RoundedCornerShape(8.dp),
                                                color = accent.copy(alpha = 0.14f),
                                                border = BorderStroke(1.dp, accent.copy(alpha = 0.35f))
                                            ) {
                                                Text(
                                                    text = "+ $expr",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = accent,
                                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                                )
                                            }
                                        }
                                    }

                                    OutlinedTextField(
                                        value = userReply,
                                        onValueChange = { userReply = it },
                                        label = { Text("Ihre C1-Reaktion in der Situation") },
                                        placeholder = { Text(unit.content.controlledModel) },
                                        minLines = 3,
                                        colors = OutlinedTextFieldDefaults.colors(
                                            focusedBorderColor = palette.primaryAccent,
                                            unfocusedBorderColor = palette.borderStroke,
                                            focusedLabelColor = palette.primaryAccent,
                                            cursorColor = palette.primaryAccent
                                        ),
                                        modifier = Modifier.fillMaxWidth()
                                    )

                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Button(
                                            onClick = {
                                                onStepCompleted(unit.id, "SITUATION", 10f)
                                                onEvaluateSituationReply(
                                                    "${unit.title} (${activeContextTrack.shortLabel})",
                                                    partnerPrompt,
                                                    turnGoal,
                                                    userReply.ifBlank { unit.content.controlledModel },
                                                    unit.mappedPillar
                                                )
                                            },
                                            enabled = situationEvalState !is SituationEvalUiState.Loading,
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = palette.primaryAccent,
                                                contentColor = contentColorOnAccent(palette.primaryAccent)
                                            ),
                                            shape = RoundedCornerShape(14.dp),
                                            modifier = Modifier
                                                .weight(1.4f)
                                                .height(48.dp)
                                                .tactilePressScale()
                                        ) {
                                            if (situationEvalState is SituationEvalUiState.Loading) {
                                                CircularProgressIndicator(
                                                    color = contentColorOnAccent(palette.primaryAccent),
                                                    strokeWidth = 2.dp,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                                Spacer(Modifier.width(6.dp))
                                                Text("Prüft...")
                                            } else {
                                                Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = null, modifier = Modifier.size(16.dp))
                                                Spacer(Modifier.width(6.dp))
                                                Text("AI C1-Feedback")
                                            }
                                        }
                                        OutlinedButton(
                                            onClick = {
                                                onResetSituationEval()
                                                roleplayTurn = (roleplayTurn + 1) % 3
                                            },
                                            shape = RoundedCornerShape(14.dp),
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(48.dp)
                                                .tactilePressScale()
                                        ) {
                                            Text("Nächste Runde", color = palette.textPrimary)
                                        }
                                    }

                                    when (situationEvalState) {
                                        is SituationEvalUiState.Success -> {
                                            val fb = situationEvalState.feedback
                                            LuxuryGlassSurface(
                                                shape = RoundedCornerShape(20.dp),
                                                backgroundColor = palette.tertiaryAccent.copy(alpha = 0.12f),
                                                borderColor = palette.tertiaryAccent,
                                                elevation = 3.dp
                                            ) {
                                                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                                        Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = palette.tertiaryAccent, modifier = Modifier.size(18.dp))
                                                        Text(
                                                            "${fb.scorePercent}% · ${fb.registerVerdict}",
                                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                                            color = palette.tertiaryAccent
                                                        )
                                                    }
                                                    Text(fb.strengthsDe, style = MaterialTheme.typography.bodySmall, color = palette.textPrimary)
                                                    Text(
                                                        "Souveräne C1-Musterlösung:\n„${fb.upgradedResponseDe}“",
                                                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                                        color = palette.textPrimary
                                                    )
                                                    Text("80/20 Takeaway: ${fb.keyTakeawayDe}", style = MaterialTheme.typography.labelSmall, color = palette.primaryAccent)
                                                }
                                            }
                                        }
                                        is SituationEvalUiState.Error -> {
                                            Text(situationEvalState.message, style = MaterialTheme.typography.bodySmall, color = palette.errorColor)
                                        }
                                        else -> Unit
                                    }
                                }
                            }
                        }
                    }
                }

                // Bottom Navigation Bar inside Unit Studio
                Row(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = { if (studioTab > 0) studioTab-- else onBack() },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .tactilePressScale()
                    ) {
                        Text(if (studioTab > 0) "Zurück" else "Roadmap", color = palette.textPrimary)
                    }
                    Button(
                        onClick = {
                            if (studioTab < 3) {
                                studioTab++
                                if (studioTab == 2) onStepCompleted(unit.id, "BOOK", 5f)
                            } else {
                                onLaunchPillarDrill(unit.mappedPillar)
                            }
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = palette.primaryAccent,
                            contentColor = contentColorOnAccent(palette.primaryAccent)
                        ),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1.4f)
                            .height(48.dp)
                            .tactilePressScale()
                    ) {
                        Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(
                            if (studioTab < 3) "Weiter (${studioTab + 2}/4)" else "Adaptive Unit-Probe",
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}
