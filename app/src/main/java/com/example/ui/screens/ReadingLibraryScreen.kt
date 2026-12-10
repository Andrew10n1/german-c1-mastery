package com.example.ui.screens

import com.example.ui.ds.screenHeading
import com.example.domain.model.userFacingGerman
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.foundation.Image
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import com.example.ui.ds.DaylightColors
import com.example.ui.ds.DaylightGrain
import com.example.ui.ds.DaylightLabel
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.curriculum.C1CurriculumRepository
import com.example.domain.model.C1ReadingPassage
import com.example.domain.model.ReadingComprehensionTask
import androidx.compose.runtime.CompositionLocalProvider
import com.example.data.settings.ReadingModeStore
import com.example.ui.components.LocalReadingModeColors
import com.example.ui.components.ReadingModeChooser
import com.example.ui.components.WordLookupUiState
import com.example.ui.components.ReadingContext
import com.example.ui.components.readingModeColors
import com.example.ui.components.readingModeVibePalette
import com.example.ui.components.WordMeaningSheet
import com.example.ui.ds.DsStateKind
import com.example.ui.ds.DsStateView
import com.example.ui.ds.DsGhostAction
import com.example.ui.ds.DsKickerStyle
import com.example.ui.ds.DsMood
import com.example.ui.ds.DsPill
import com.example.ui.ds.DsSpace
import com.example.ui.ds.accentFor
import com.example.ui.theme.AmbientVibeBackdrop
import com.example.ui.theme.DsArticleTitle
import com.example.ui.theme.DsReadingBody
import com.example.ui.theme.LocalVibePalette
import com.example.ui.theme.edgeVignette

/**
 * Lesebibliothek — the Annotated Reader composition. The reading passage IS
 * the lesson: serif long-form text with a margin-style annotation rail
 * (Quelle, Niveau, Verständnisfragen) beside it, word-tap glossing in the
 * reading flow, and quiet progress cues. All passages come from the real
 * curriculum repository — provenance is always shown as stored, never
 * embellished.
 */
private val DOMAIN_LABELS = mapOf(
    "ACADEMIC_RESEARCH" to "Wissenschaft",
    "POLITICS_SOCIETY" to "Politik",
    "CULTURE_ARTS" to "Kultur",
    "BUSINESS_CORPORATE" to "Wirtschaft",
    "LEGAL_ADMINISTRATIVE" to "Recht",
    "PSYCHOLOGY_SOCIETY" to "Psychologie",
    "ENVIRONMENT_URBAN" to "Umwelt",
    "SCIENCE_TECHNOLOGY" to "Technik"
)

private fun domainLabel(domain: String): String =
    DOMAIN_LABELS[domain] ?: domain.lowercase().replace('_', ' ').replaceFirstChar { it.uppercase() }

/** Kuratierte Quellfotos pro Domäne (`DomainHeroes.kt`), pro Lesesaal-Passage variiert. */
private fun variedDomainHero(domain: String, contextKey: String): com.example.ui.components.DomainHero? =
    com.example.ui.components.variedDomainHero(domain, contextKey)

private sealed interface LibraryUiState {
    data object Loading : LibraryUiState
    data object Empty : LibraryUiState
    data class Error(val message: String) : LibraryUiState
    data class Ready(
        val passages: List<C1ReadingPassage>,
        // Authentic-content-first (1 Dec 2026): verified unit anchors lead the
        // library; the AI practice texts stay listed below, explicitly labeled.
        val anchors: List<com.example.domain.model.AuthenticReadingAnchor> = emptyList()
    ) : LibraryUiState
}

@Composable
fun ReadingLibraryScreen(
    wordLookupState: WordLookupUiState,
    onSaveTappedWord: () -> Unit,
    onDismissWordSheet: () -> Unit,
    onWordTapped: (word: String, sentence: String, sourceTitle: String, sourceUrl: String?) -> Unit,
    savedWordLemmas: List<String> = emptyList(),
    modifier: Modifier = Modifier,
    passagesOverride: List<C1ReadingPassage>? = null,
    // Opens a unit's authentic anchor in the native article reader overlay.
    onOpenAnchor: (resourceId: String) -> Unit = {}
) {
    val palette = LocalVibePalette.current
    // Reduced motion is read once here (directive §5.3): every animation
    // in this screen collapses to a jump when it is on.
    var selectedDomain by remember { mutableStateOf<String?>(null) }
    var openPassageId by remember { mutableStateOf<String?>(null) }
    var retryKey by remember { mutableStateOf(0) }

    // Repository loads synchronously from bundled assets; keep honest
    // loading/error frames around it instead of assuming success.
    // LocalContext is captured before produceState: composable calls
    // cannot happen inside the try block below.
    val libraryAppContext = LocalContext.current.applicationContext
    val libraryState: LibraryUiState by produceState<LibraryUiState>(
        initialValue = LibraryUiState.Loading, retryKey
    ) {
        try {
            val repo = C1CurriculumRepository.getInstance(libraryAppContext)
            val passages = passagesOverride ?: repo.getReadingPassages()
            val anchors = if (passagesOverride == null) repo.getAllAuthenticAnchors()
                .filter { it.availability != com.example.domain.model.AuthenticAnchorAvailability.UNRESOLVED }
            else emptyList()
            value = if (passages.isEmpty() && anchors.isEmpty()) LibraryUiState.Empty
            else LibraryUiState.Ready(passages, anchors)
        } catch (error: Exception) {
            value = LibraryUiState.Error(error.userFacingGerman("Das hat gerade nicht geklappt. Versuch es gleich nochmal."))
        }
    }

    val scrollState = rememberScrollState()
    // Opening a passage always starts the page at the top — the progress
    // hairline in the reader then measures the passage itself.
    LaunchedEffect(openPassageId) { scrollState.scrollTo(0) }
    // DsScreen scaffold, inlined (29 Nov 2026, visual pass): the same ambient
    // backdrop, edge vignette and 620dp capped measure Heute uses — the
    // library previously stretched full-width with a bare Material background
    // and no cap. Kept inline (instead of DsScreen) because the reader's
    // progress hairline needs this screen's own scroll state, which DsScreen
    // does not expose.
    DaylightNightScope {
    Box(
        modifier = modifier.fillMaxSize().background(
            androidx.compose.ui.graphics.Brush.verticalGradient(
                0f to DaylightColors.Night,
                0.4f to com.example.ui.ds.HubAccent.Wortschatz.deep,
                1f to DaylightColors.Night
            )
        )
    ) {
        // 6 Dec 2026 (worker 3, rc-2 critique): the Journal hub scene (dots gathering into rings)
        // is off-spec - no rings. The flat night-to-Wortschatz gradient above carries the frame.
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(scrollState)
                .padding(horizontal = DsSpace.screenX),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 620.dp)
                    .fillMaxWidth()
                    .padding(bottom = DsSpace.xxxl),
                verticalArrangement = Arrangement.spacedBy(DsSpace.sectionGap)
            ) {
            when (val state = libraryState) {
                LibraryUiState.Loading -> LibraryLoadingFrame()
                LibraryUiState.Empty -> LibraryEmptyFrame(
                    actionLabel = "Erneut laden",
                    onAction = { retryKey++ }
                )
                is LibraryUiState.Error -> LibraryErrorFrame(
                    message = state.message,
                    onRetry = { retryKey++ }
                )
                is LibraryUiState.Ready -> {
                    val domains = state.passages.map { it.domain }.distinct()
                    val filtered = state.passages.filter { selectedDomain == null || it.domain == selectedDomain }
                    val openPassage = state.passages.firstOrNull { it.id == openPassageId }

                    AnimatedContent(
                        targetState = openPassage,
                        transitionSpec = {
                            if (targetState != null) {
                                // Signature entry: the passage expands from the card into the full
                                // page — a state resolving (list → reader), so it is
                                // interaction-driven motion, and it collapses to a
                                // jump under reduced motion.
                                (fadeIn(tween(320, easing = FastOutSlowInEasing)) +
                                    scaleIn(initialScale = 0.94f, animationSpec = tween(320, easing = FastOutSlowInEasing))) togetherWith
                                    fadeOut(tween(160))
                            } else {
                                fadeIn(tween(280, easing = FastOutSlowInEasing)) togetherWith
                                    (fadeOut(tween(280)) +
                                        scaleOut(targetScale = 0.96f, animationSpec = tween(280, easing = FastOutSlowInEasing)))
                            }
                        },
                        label = "passage_entry"
                    ) { targetPassage ->
                        if (targetPassage == null) {
                        // AnimatedContent stacks its children in a Box, so the list needs its own Column.
                        Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(DsSpace.sectionGap)) {
                        DaylightProfileHeader(
                            kicker = "Lesen",
                            title = "Lesesaal",
                            subtitle = "Lies, was Menschen schreiben.",
                            bleed = DsSpace.screenX,
                            subtitleCaps = false,
                            height = 236.dp
                            // 6 Dec 2026 (worker 3, rc-3 critique): the drawn scene behind the title
                            // is removed; the header leads plain like every other screen.
                        )
                        // 30 Nov 2026: the domain chip rail is gone (flat navigation).
                        if (false && domains.size > 1) {
                            DomainRail(
                                domains = domains,
                                selected = selectedDomain,
                                onSelect = { domain -> selectedDomain = if (selectedDomain == domain) null else domain }
                            )
                        }
                        when {
                            filtered.isEmpty() && selectedDomain != null -> LibraryEmptyFrame(
                                hint = "Keine Passage in dieser Domäne. Wähle eine andere Spur.",
                                actionLabel = "Alle Domänen zeigen",
                                onAction = { selectedDomain = null }
                            )
                            else -> {
                                if (state.anchors.isNotEmpty() && selectedDomain == null) {
                                    Text(
                                        "AUTHENTISCHE QUELLEN",
                                        style = DaylightLabel,
                                        color = androidx.compose.ui.graphics.Color.White,
                                        modifier = Modifier.testTag("lesesaal_anchor_header")
                                    )
                                    state.anchors.forEach { anchor ->
                                        AnchorListCard(
                                            anchor = anchor,
                                            onOpen = {
                                                onOpenAnchor(
                                                    com.example.data.curriculum.AuthenticReadingLoader.resourceIdFor(anchor.unitId)
                                                )
                                            }
                                        )
                                    }
                                    Text(
                                        com.example.ui.components.AI_LERNTEXT_LABEL + " · ÜBUNGSMATERIAL",
                                        style = DaylightLabel,
                                        color = androidx.compose.ui.graphics.Color.White.copy(alpha = 0.85f),
                                        modifier = Modifier.testTag("lesesaal_ai_header")
                                    )
                                }
                                filtered.forEach { passage ->
                                    PassageCard(
                                        passage = passage,
                                        onOpen = { openPassageId = passage.id }
                                    )
                                }
                            }
                        }
                        }
                        // 6 Dec 2026 (worker 3, rc-3 critique): the closing drawn scene is removed.
                        // A short list simply ends; no filler rings.
                    } else {
                        PassageReader(
                            passage = targetPassage,
                            savedWordLemmas = savedWordLemmas,
                            scrollState = scrollState,
                            onWordTapped = onWordTapped,
                            onClose = { openPassageId = null }
                        )
                    }
                    }
                }
            }
            }
        }
        DaylightGrain(modifier = Modifier.matchParentSize())
    }
    }
    WordMeaningSheet(
        state = wordLookupState,
        onSave = onSaveTappedWord,
        onDismiss = onDismissWordSheet
    )
}
/** Quiet domain filter rail: one accent tick per active lane, annotation-style. */
@Composable
private fun DomainRail(
    domains: List<String>,
    selected: String?,
    onSelect: (String) -> Unit
) {
    val haptics = LocalHapticFeedback.current
    Column(
        Modifier.semantics {
            contentDescription = "Domänen-Spuren: Passagen nach Domäne filtern"
        }
    ) {
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(DsSpace.sm)
        ) {
            domains.forEach { domain ->
                val isSel = selected == domain
                val chipAlpha by animateFloatAsState(
                    targetValue = if (isSel) 1f else 0.6f,
                    animationSpec = tween(180), label = "chip_$domain"
                )
                Box(
                    modifier = Modifier
                        .graphicsLayer { alpha = chipAlpha }
                        .background(
                            if (isSel) LocalVibePalette.current.primaryAccent.copy(alpha = 0.16f)
                            else LocalVibePalette.current.textPrimary.copy(alpha = 0.05f)
                        )
                        .selectable(
                            selected = isSel,
                            role = Role.Tab,
                            onClick = {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onSelect(domain)
                            }
                        )
                        .padding(horizontal = DsSpace.sm, vertical = 6.dp)
                        .minimumInteractiveComponentSize()
                        .testTag("domain_chip_$domain")
                ) {
                    Text(
                        text = domainLabel(domain),
                        style = MaterialTheme.typography.labelMedium,
                        color = if (isSel) LocalVibePalette.current.primaryAccent
                        else LocalVibePalette.current.textSecondary,
                        fontWeight = if (isSel) FontWeight.SemiBold else FontWeight.Normal
                    )
                }
            }
        }
    }
}

/** One passage as a page: serif title, annotation rail on the leading edge. */
@Composable
private fun PassageCard(passage: C1ReadingPassage, onOpen: () -> Unit) {
    // One panel: photo flush to the top edge, text below it. No nested card, no ghost text.
    val hero = variedDomainHero(passage.domain, passage.id)
    val licensed = com.example.ui.components.ScenePhotoResolver.photoFor(passage.id)
    val photoRes: Int? = licensed?.resId ?: hero?.resId
    val credit: String? = licensed?.credit ?: hero?.credit
    com.example.ui.ds.GlassPanel(
        onClick = onOpen,
        modifier = Modifier.testTag("passage_card_${passage.id}"),
        contentPadding = 0.dp
    ) {
        Box(Modifier.fillMaxWidth().aspectRatio(16f / 9f)) {
            if (photoRes != null) {
                Image(
                    painter = painterResource(photoRes),
                    contentDescription = "Artikelbild zur Domäne ${domainLabel(passage.domain)}",
                    contentScale = ContentScale.Crop,
                    alignment = Alignment.TopCenter,
                    modifier = Modifier.matchParentSize()
                )
            } else {
                // 6 Dec 2026 (worker 3, rc-2 critique): no photo - a flat typographic field in the
                // library's violet, not the ring-drawing Journal scene (reference spec: no rings).
                Box(
                    Modifier.matchParentSize().background(
                        androidx.compose.ui.graphics.Brush.verticalGradient(
                            0f to com.example.ui.ds.PaletteB.ElevatedSurface,
                            1f to com.example.ui.ds.HubAccent.Wortschatz.deep.copy(alpha = 0.55f)
                        )
                    )
                )
            }
        }
        Column(
            Modifier.fillMaxWidth().padding(horizontal = 16.dp).padding(top = 16.dp, bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = "LESEBIBLIOTHEK · DOMÄNE ${domainLabel(passage.domain).uppercase()}",
                style = DsKickerStyle,
                color = com.example.ui.ds.HubAccent.Wortschatz.glow,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = passage.title,
                style = DsArticleTitle,
                color = androidx.compose.ui.graphics.Color.White,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = "~${passage.wordCount / 200 + 1} Min · ${passage.cefrLevel}",
                style = MaterialTheme.typography.labelMedium,
                color = androidx.compose.ui.graphics.Color.White.copy(alpha = 0.85f)
            )
            if (credit != null) {
                Text(
                    text = credit,
                    style = MaterialTheme.typography.labelSmall,
                    color = androidx.compose.ui.graphics.Color.White.copy(alpha = 0.7f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

/** The open page: full passage, word-tap glossing, annotation rail beside it. */
@Composable
private fun PassageReader(
    passage: C1ReadingPassage,
    savedWordLemmas: List<String>,
    scrollState: ScrollState,
    onWordTapped: (String, String, String, String?) -> Unit,
    onClose: () -> Unit
) {
    val basePalette = LocalVibePalette.current
    val haptics = LocalHapticFeedback.current
    // Sepia/AMOLED reading mode (item 10, 10 Dec 2026): standard mode leaves every color untouched.
    val rmContext = LocalContext.current
    var readingMode by rememberSaveable { androidx.compose.runtime.mutableIntStateOf(ReadingModeStore.mode(rmContext)) }
    val rmColors = readingModeColors(readingMode)
    val palette = readingModeVibePalette(readingMode, basePalette) ?: basePalette
    // Selected option index per question, keyed by task index.
    // (Bug scan A-14, 29 Nov 2026.) The answers were plain remember and
    // vanished on rotation/process death; the map is rememberSaveable now.
    var marginaleAnswers by rememberSaveable(passage.id) { mutableStateOf(mapOf<Int, Int>()) }
    CompositionLocalProvider(LocalReadingModeColors provides rmColors, LocalVibePalette provides palette) {
    Column(verticalArrangement = Arrangement.spacedBy(DsSpace.md), modifier = Modifier.then(if (rmColors != null) Modifier.background(rmColors.background) else Modifier)) {
        ReadingModeChooser(
            mode = readingMode,
            onMode = { readingMode = it; ReadingModeStore.setMode(rmContext, it) }
        )
        // Quiet progress cue: an amber hairline that fills as the page is read.
        val readFraction = if (scrollState.maxValue > 0) {
            scrollState.value.toFloat() / scrollState.maxValue.toFloat()
        } else 0f
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(3.dp)
                .background(androidx.compose.ui.graphics.Color.White.copy(alpha = 0.14f), RoundedCornerShape(palette.visualStyle.trackRadiusDp.dp))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(readFraction.coerceIn(0.02f, 1f))
                    .height(3.dp)
                    .background(com.example.ui.ds.HubAccent.Wortschatz.glow, RoundedCornerShape(palette.visualStyle.trackRadiusDp.dp))
                    .testTag("reading_progress")
            )
        }
        Text(
            text = "LESEBIBLIOTHEK · DOMÄNE ${domainLabel(passage.domain).uppercase()}",
            style = DsKickerStyle,
            color = com.example.ui.ds.HubAccent.Wortschatz.glow
        )
        Text(
            text = passage.title,
            style = DsArticleTitle,
            color = rmColors?.text ?: androidx.compose.ui.graphics.Color.White
        )
        // Verified licensed photo first (photo-licences lane, 29 Nov 2026):
        // same precedence fix as PassageCard — the licensed map used to be
        // consulted only when variedDomainHero returned null, which never
        // happens for a non-blank passage id.
        val licensedPhoto = com.example.ui.components.ScenePhotoResolver.photoFor(passage.id)
        if (licensedPhoto != null) {
            com.example.ui.components.ScenePhotoHero(
                contentId = passage.id,
                accent = com.example.ui.ds.HubAccent.Wortschatz.glow,
                ground = palette.cardSurface
            )
        } else variedDomainHero(passage.domain, passage.id)?.let { hero ->
            // Static hero: the old slow zoom settle was decorative entrance
            // motion (directive §1.2) and is gone; the photograph itself is
            // the editorial move.
            Image(
                painter = painterResource(hero.resId),
                contentDescription = "Artikelbild zur Domäne ${domainLabel(passage.domain)}",
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 9f)
                    .clip(MaterialTheme.shapes.medium)
            )
            Text(
                text = hero.credit,
                style = MaterialTheme.typography.labelSmall,
                color = rmColors?.textMuted ?: androidx.compose.ui.graphics.Color.White.copy(alpha = 0.82f)
            )
        } ?: run {
            // No photo for this domain and none licensed for this passage:
            // visual silence (a 1dp rule) — never a generated stand-in
            // scene (lane 7, 29 Nov 2026).
            com.example.ui.components.ScenePhotoHero(
                contentId = passage.id,
                accent = com.example.ui.ds.HubAccent.Wortschatz.glow,
                ground = palette.cardSurface
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(DsSpace.sm)) {
            DsPill(text = passage.textType, mood = DsMood.NEUTRAL)
            DsPill(text = "~${passage.wordCount / 200 + 1} Min", mood = DsMood.NEUTRAL)
        }
        // Annotation rail: provenance, level, and margin notes on the source.
        com.example.ui.ds.GlassPanel {
            Column(verticalArrangement = Arrangement.spacedBy(DsSpace.xs)) {
                AnnotationLine("Quelle", passage.source)
                AnnotationLine("Niveau", passage.cefrLevel)
                AnnotationLine("Länge", "${passage.wordCount} Wörter")
            }
        }
        ReadingContext(
            title = passage.title,
            bodyParagraphs = passage.text.split(Regex("\\n\\s*\\n")).filter { it.isNotBlank() },
            // Saved vocabulary is highlighted in accent — visible mastery footprint.
            highlightedWords = savedWordLemmas,
            onWordTapped = { word, sentence ->
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onWordTapped(word, sentence, passage.title, "lesesaal://passage/${passage.id}")
            },
            wrapInStageSurface = false,
            headerExtra = {}
        )
        if (passage.comprehensionTasks.isNotEmpty()) {
            Column(verticalArrangement = Arrangement.spacedBy(DsSpace.sm)) {
                Text(
                    text = if (marginaleAnswers.size == passage.comprehensionTasks.size) {
                        val correct = marginaleAnswers.entries.count {
                            it.value == passage.comprehensionTasks[it.key].correctIndex
                        }
                        "MARGINALE · $correct/${passage.comprehensionTasks.size} RICHTIG"
                    } else {
                        "MARGINALE · VERSTÄNDNIS"
                    },
                    style = DsKickerStyle,
                    color = com.example.ui.ds.HubAccent.Wortschatz.glow
                )
                passage.comprehensionTasks.forEachIndexed { index, task ->
                    MarginQuestionCard(
                        index = index + 1,
                        task = task,
                        selectedOption = marginaleAnswers[index],
                        onAnswered = { optionIndex -> marginaleAnswers = marginaleAnswers + (index to optionIndex) }
                    )
                }
            }
        }
        com.example.ui.ds.GlassListRow(title = "Zurück zur Bibliothek", onClick = onClose, tag = "passage_close_btn")
    }
    }
}

@Composable
private fun MarginQuestionCard(
    index: Int,
    task: ReadingComprehensionTask,
    selectedOption: Int?,
    onAnswered: (Int) -> Unit
) {
    val haptics = LocalHapticFeedback.current
    val revealed = selectedOption != null
    val isCorrect = selectedOption == task.correctIndex
    com.example.ui.ds.GlassPanel {
        Column(verticalArrangement = Arrangement.spacedBy(DsSpace.xs)) {
            Text(
                text = "Frage $index",
                style = MaterialTheme.typography.labelMedium,
                color = androidx.compose.ui.graphics.Color.White.copy(alpha = 0.78f)
            )
            Text(
                text = task.question,
                style = DsReadingBody,
                color = androidx.compose.ui.graphics.Color.White
            )
            task.options.forEachIndexed { optionIndex, option ->
                val isAnswer = optionIndex == task.correctIndex
                val chosen = selectedOption == optionIndex
                val optionColor = when {
                    revealed && isAnswer -> androidx.compose.ui.graphics.Color(0xFF7BE0A4)
                    revealed && chosen -> androidx.compose.ui.graphics.Color(0xFFFF9A9A)
                    revealed -> androidx.compose.ui.graphics.Color.White.copy(alpha = 0.7f)
                    else -> androidx.compose.ui.graphics.Color.White
                }
                val washAlpha by animateFloatAsState(
                    targetValue = if (revealed && (isAnswer || chosen)) 0.14f else 0.05f,
                    animationSpec = tween(240, easing = FastOutSlowInEasing),
                    label = "marginale_${index}_$optionIndex"
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(MaterialTheme.shapes.small)
                        .background(optionColor.copy(alpha = washAlpha), MaterialTheme.shapes.small)
                        .run {
                            if (revealed) this else clickable {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onAnswered(optionIndex)
                            }
                        }
                        .padding(horizontal = DsSpace.sm, vertical = 10.dp)
                        .minimumInteractiveComponentSize()
                        .testTag("marginale_${index}_opt_$optionIndex"),
                    horizontalArrangement = Arrangement.spacedBy(DsSpace.sm)
                ) {
                    Text(
                        text = "${'A' + optionIndex}",
                        style = MaterialTheme.typography.labelMedium,
                        color = optionColor,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = option,
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (revealed && !isAnswer && !chosen) androidx.compose.ui.graphics.Color.White.copy(alpha = 0.8f)
                        else androidx.compose.ui.graphics.Color.White
                    )
                }
            }
            AnimatedVisibility(
                visible = revealed,
                enter = fadeIn(animationSpec = tween(240)),
                exit = fadeOut(animationSpec = tween(160))
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = if (isCorrect) "Richtig." else "Nicht ganz.",
                        style = MaterialTheme.typography.labelMedium,
                        color = if (isCorrect) androidx.compose.ui.graphics.Color(0xFF7BE0A4) else androidx.compose.ui.graphics.Color(0xFFFF9A9A)
                    )
                    Text(
                        text = task.explanation,
                        style = MaterialTheme.typography.bodySmall,
                        color = androidx.compose.ui.graphics.Color.White.copy(alpha = 0.8f)
                    )
                }
            }
        }
    }
}

@Composable
private fun AnnotationLine(label: String, value: String) {
    val palette = LocalVibePalette.current
    Row {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = androidx.compose.ui.graphics.Color.White.copy(alpha = 0.82f),
            modifier = Modifier.width(72.dp)
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodySmall,
            color = androidx.compose.ui.graphics.Color.White
        )
    }
}

@Composable
private fun LibraryLoadingFrame() {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = DsSpace.xxxl),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(DsSpace.md)
    ) {
        com.example.ui.ds.DsSkeletonLines(
            modifier = Modifier
                .fillMaxWidth(0.7f)
                .testTag("library_loading"),
            lineCount = 3
        )
        Text(
            text = "Passagen werden geladen …",
            style = MaterialTheme.typography.bodyMedium,
            color = LocalVibePalette.current.textSecondary
        )
    }
}

@Composable
private fun LibraryEmptyFrame(
    hint: String = "Noch keine Passagen in der Bibliothek.",
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null
) {
    // An invitation, not a dead end (directive §3.4): the empty frame always
    // offers a next step — reload the library, or clear the domain filter.
    com.example.ui.ds.GlassPanel(modifier = Modifier.testTag("library_empty"), contentPadding = 0.dp) {
        // 6 Dec 2026 (worker 3): no drawn Journal ring-scene here either (patch J missed it);
        // the empty frame is words plus one next step.
        Column(Modifier.padding(horizontal = 20.dp).padding(top = 20.dp, bottom = 20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("Die Bibliothek ist leer", style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.SemiBold), color = androidx.compose.ui.graphics.Color.White, modifier = Modifier.screenHeading())
            Text(hint, style = MaterialTheme.typography.bodyLarge, color = androidx.compose.ui.graphics.Color.White.copy(alpha = 0.9f))
            if (actionLabel != null && onAction != null) {
                com.example.ui.ds.GlassListRow(title = actionLabel, onClick = onAction, tag = "library_empty_action")
            }
        }
    }
}

@Composable
private fun LibraryErrorFrame(message: String, onRetry: () -> Unit) {
    com.example.ui.ds.GlassPanel(modifier = Modifier.testTag("library_error"), contentPadding = 0.dp) {
        // 6 Dec 2026 (worker 3): no drawn Journal ring-scene here either (patch J missed it).
        Column(Modifier.padding(horizontal = 20.dp).padding(top = 20.dp, bottom = 20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("Bibliothek nicht geladen", style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.SemiBold), color = androidx.compose.ui.graphics.Color.White, modifier = Modifier.screenHeading())
            Text(message, style = MaterialTheme.typography.bodyLarge, color = androidx.compose.ui.graphics.Color.White.copy(alpha = 0.9f))
            com.example.ui.ds.GlassListRow(title = "Erneut versuchen", onClick = onRetry, tag = "library_error_retry")
        }
    }
}

/** Compact list row for a unit's verified authentic source (1 Dec 2026 directive). */
@Composable
private fun AnchorListCard(anchor: com.example.domain.model.AuthenticReadingAnchor, onOpen: () -> Unit) {
    val palette = LocalVibePalette.current
    com.example.ui.ds.GlassPanel(
        onClick = onOpen,
        modifier = Modifier.testTag("anchor_card_${anchor.unitId}")
    ) {
        Row(verticalAlignment = Alignment.Top) {
            Box(
                modifier = Modifier
                    .width(4.dp)
                    .height(72.dp)
                    .background(com.example.ui.ds.HubAccent.Wortschatz.glow, RoundedCornerShape(palette.visualStyle.trackRadiusDp.dp))
            )
            Spacer(Modifier.width(DsSpace.md))
            Column(verticalArrangement = Arrangement.spacedBy(DsSpace.xs)) {
                Text(
                    text = "AUTHENTISCH · ${anchor.primary.publisher.uppercase()}",
                    style = DsKickerStyle,
                    color = com.example.ui.ds.HubAccent.Wortschatz.glow,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = anchor.primary.title,
                    style = DsArticleTitle,
                    color = androidx.compose.ui.graphics.Color.White,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = buildString {
                        anchor.primary.publishedAt?.let { append(it).append(" · ") }
                        if (anchor.primary.wordCount > 0) append("≈${anchor.primary.wordCount} Wörter · ")
                        append(
                            when (anchor.availability) {
                                com.example.domain.model.AuthenticAnchorAvailability.VERIFIED -> "In der App lesbar"
                                com.example.domain.model.AuthenticAnchorAvailability.PARTIAL -> "Auszug in der App"
                                com.example.domain.model.AuthenticAnchorAvailability.PAYWALLED -> "Beim Anbieter"
                                com.example.domain.model.AuthenticAnchorAvailability.UNRESOLVED -> "In Kuratierung"
                            }
                        )
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = androidx.compose.ui.graphics.Color.White.copy(alpha = 0.82f)
                )
                if (anchor.summaryDe.isNotBlank()) {
                    Text(
                        text = anchor.summaryDe,
                        style = MaterialTheme.typography.bodySmall,
                        color = androidx.compose.ui.graphics.Color.White.copy(alpha = 0.82f),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}
