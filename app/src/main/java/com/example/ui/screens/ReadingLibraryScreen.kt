package com.example.ui.screens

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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.platform.LocalContext
import androidx.compose.runtime.setValue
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
import com.example.ui.WordLookupUiState
import com.example.ui.components.ReadingContext
import com.example.ui.components.WordMeaningSheet
import com.example.ui.ds.DsCard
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
import com.example.ui.theme.LocalReducedMotion
import com.example.ui.theme.LocalVibePalette
import com.example.ui.theme.reducedDuration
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
    val reducedMotion = LocalReducedMotion.current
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
            value = LibraryUiState.Error(error.localizedMessage ?: "Bibliothek konnte nicht geladen werden.")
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
    AmbientVibeBackdrop(modifier = modifier) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .edgeVignette(strength = 0.18f)
                .verticalScroll(scrollState)
                .padding(horizontal = DsSpace.screenX),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 620.dp)
                    .fillMaxWidth()
                    .padding(top = DsSpace.lg, bottom = DsSpace.xxxl),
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
                                (fadeIn(tween(reducedDuration(reducedMotion, 320), easing = FastOutSlowInEasing)) +
                                    scaleIn(initialScale = 0.94f, animationSpec = tween(reducedDuration(reducedMotion, 320), easing = FastOutSlowInEasing))) togetherWith
                                    fadeOut(tween(reducedDuration(reducedMotion, 160)))
                            } else {
                                fadeIn(tween(reducedDuration(reducedMotion, 280), easing = FastOutSlowInEasing)) togetherWith
                                    (fadeOut(tween(reducedDuration(reducedMotion, 280))) +
                                        scaleOut(targetScale = 0.96f, animationSpec = tween(reducedDuration(reducedMotion, 280), easing = FastOutSlowInEasing)))
                            }
                        },
                        label = "passage_entry"
                    ) { targetPassage ->
                        if (targetPassage == null) {
                        com.example.ui.ds.PhotoHeader(
                            photo = com.example.R.drawable.photo_read_dnb,
                            kicker = "LESEN",
                            title = "Lies, was Menschen schreiben."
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
                                        "AUTHENTISCHE QUELLEN · VERLAGSTEXTE DER EINHEITEN",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = palette.primaryAccent,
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
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = palette.textSecondary,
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
    }
    WordMeaningSheet(
        state = wordLookupState,
        onSave = onSaveTappedWord,
        onDismiss = onDismissWordSheet
    )
}

/** Masthead: eyebrow, serif headline, the composition's own argument — set
 *  as type in open space. The old full-bleed aurora plinth is gone
 *  (directive §4.2: a decorative gradient without a purpose); the masthead
 *  is a kicker, a headline, a standfirst, one accent rule and the quiet
 *  scope of the catalogue, all from real counts. */
@Composable
private fun LibraryMasthead(passageCount: Int, domainCount: Int) {
    val palette = LocalVibePalette.current
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(DsSpace.xs)
    ) {
        Text(
            text = "LESEBIBLIOTHEK",
            style = DsKickerStyle,
            color = palette.accentFor(DsMood.PRIMARY)
        )
        Text(
            text = "Der Text ist die Lektion",
            style = DsArticleTitle,
            color = palette.textPrimary
        )
        Text(
            text = "Kuratierte Passagen aus $domainCount fortgeschrittenen Domänen — " +
                "mit Annotations-Spur, Wortschatz-Markierungen und Verständnisfragen " +
                "direkt im Lesefluss. Kein Dashboard dazwischen.",
            style = MaterialTheme.typography.bodyMedium,
            color = palette.textSecondary
        )
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(DsSpace.sm)
        ) {
            Box(
                modifier = Modifier
                    .width(48.dp)
                    .height(2.dp)
                    .background(palette.primaryAccent)
            )
            Text(
                text = "$passageCount Passagen · $domainCount Domänen",
                style = MaterialTheme.typography.labelSmall,
                color = palette.textSecondary
            )
        }
    }
}
/** Quiet domain filter rail: one accent tick per active lane, annotation-style. */
@Composable
private fun DomainRail(
    domains: List<String>,
    selected: String?,
    onSelect: (String) -> Unit
) {
    val haptics = LocalHapticFeedback.current
    val reducedMotion = LocalReducedMotion.current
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
                    animationSpec = tween(reducedDuration(reducedMotion, 180)), label = "chip_$domain"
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
    val palette = LocalVibePalette.current
    val hero = variedDomainHero(passage.domain, passage.id)
    val licensedPhoto = com.example.ui.components.ScenePhotoResolver.photoFor(passage.id)
    DsCard(
        onClick = onOpen,
        modifier = Modifier.testTag("passage_card_${passage.id}")
    ) {
        if (licensedPhoto != null) {
            // Verified licensed photo for this passage (photo-licences
            // lane, 29 Nov 2026): it wins over the rotated domain hero,
            // so the photo that renders is one whose source + licence are
            // recorded in credits.md. This check has to come first: the
            // old code only consulted the licensed map when
            // variedDomainHero returned null, which never happens for a
            // non-blank passage id — the map was unreachable dead code.
            com.example.ui.components.ScenePhotoHero(
                contentId = passage.id,
                accent = palette.primaryAccent,
                ground = palette.cardSurface
            )
            Spacer(Modifier.height(DsSpace.md))
        } else if (hero != null) {
            Image(
                painter = painterResource(hero.resId),
                contentDescription = "Artikelbild zur Domäne ${domainLabel(passage.domain)}",
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 7f)
                    .clip(MaterialTheme.shapes.medium)
            )
            // Mandatory photo credit (29 Nov 2026, visual pass): the card
            // rendered the domain hero with no credit at all, while the
            // reader below shows it — the credit travels with the hero
            // (DomainHeroes.kt rule). Same line as PassageReader.
            Text(
                text = hero.credit,
                style = MaterialTheme.typography.labelSmall,
                color = palette.textSecondary
            )
            Spacer(Modifier.height(DsSpace.md))
        } else {
            // No photo for this domain and none licensed for this passage:
            // visual silence (a 1dp rule) — never a generated stand-in
            // scene (lane 7, 29 Nov 2026).
            com.example.ui.components.ScenePhotoHero(
                contentId = passage.id,
                accent = palette.primaryAccent,
                ground = palette.cardSurface
            )
            Spacer(Modifier.height(DsSpace.md))
        }
        Row(verticalAlignment = Alignment.Top) {
            // Margin annotation rail — the spine the composition is built on.
            // Static accent rail: the spine the composition is built on. The
            // old draw-in animation was decorative entrance motion
            // (directive §1.2) and is gone.
            Box(
                modifier = Modifier
                    .width(4.dp)
                    .height(72.dp)
                    .background(palette.primaryAccent, RoundedCornerShape(palette.visualStyle.trackRadiusDp.dp))
            )
            Spacer(Modifier.width(DsSpace.md))
            Column(verticalArrangement = Arrangement.spacedBy(DsSpace.xs)) {
                Text(
                    text = "LESEBIBLIOTHEK · DOMÄNE ${domainLabel(passage.domain).uppercase()}",
                    style = DsKickerStyle,
                    color = palette.accentFor(DsMood.PRIMARY),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = passage.title,
                    style = DsArticleTitle,
                    color = palette.textPrimary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "Marginale: ${passage.comprehensionTasks.size} Verständnisfragen · " +
                        "~${passage.wordCount / 200 + 1} Min · ${passage.cefrLevel}",
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.textSecondary
                )
                Text(
                    text = passage.text,
                    style = DsReadingBody,
                    color = palette.textSecondary,
                    maxLines = 2,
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
    val palette = LocalVibePalette.current
    val haptics = LocalHapticFeedback.current
    // Selected option index per question, keyed by task index.
    // (Bug scan A-14, 29 Nov 2026.) The answers were plain remember and
    // vanished on rotation/process death; the map is rememberSaveable now.
    var marginaleAnswers by rememberSaveable(passage.id) { mutableStateOf(mapOf<Int, Int>()) }
    Column(verticalArrangement = Arrangement.spacedBy(DsSpace.md)) {
        // Quiet progress cue: an amber hairline that fills as the page is read.
        val readFraction = if (scrollState.maxValue > 0) {
            scrollState.value.toFloat() / scrollState.maxValue.toFloat()
        } else 0f
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(3.dp)
                .background(palette.textPrimary.copy(alpha = 0.08f), RoundedCornerShape(palette.visualStyle.trackRadiusDp.dp))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(readFraction.coerceIn(0.02f, 1f))
                    .height(3.dp)
                    .background(palette.primaryAccent, RoundedCornerShape(palette.visualStyle.trackRadiusDp.dp))
                    .testTag("reading_progress")
            )
        }
        Text(
            text = "LESEBIBLIOTHEK · DOMÄNE ${domainLabel(passage.domain).uppercase()}",
            style = DsKickerStyle,
            color = palette.accentFor(DsMood.PRIMARY)
        )
        Text(
            text = passage.title,
            style = DsArticleTitle,
            color = palette.textPrimary
        )
        // Verified licensed photo first (photo-licences lane, 29 Nov 2026):
        // same precedence fix as PassageCard — the licensed map used to be
        // consulted only when variedDomainHero returned null, which never
        // happens for a non-blank passage id.
        val licensedPhoto = com.example.ui.components.ScenePhotoResolver.photoFor(passage.id)
        if (licensedPhoto != null) {
            com.example.ui.components.ScenePhotoHero(
                contentId = passage.id,
                accent = palette.primaryAccent,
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
                color = palette.textSecondary
            )
        } ?: run {
            // No photo for this domain and none licensed for this passage:
            // visual silence (a 1dp rule) — never a generated stand-in
            // scene (lane 7, 29 Nov 2026).
            com.example.ui.components.ScenePhotoHero(
                contentId = passage.id,
                accent = palette.primaryAccent,
                ground = palette.cardSurface
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(DsSpace.sm)) {
            DsPill(text = passage.textType, mood = DsMood.NEUTRAL)
            DsPill(text = "~${passage.wordCount / 200 + 1} Min", mood = DsMood.NEUTRAL)
        }
        // Annotation rail: provenance, level, and margin notes on the source.
        DsCard {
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
                    color = palette.accentFor(DsMood.PRIMARY)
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
        DsGhostAction(
            text = "Zurück zur Bibliothek",
            onClick = onClose,
            testTag = "passage_close_btn"
        )
    }
}

@Composable
private fun MarginQuestionCard(
    index: Int,
    task: ReadingComprehensionTask,
    selectedOption: Int?,
    onAnswered: (Int) -> Unit
) {
    val palette = LocalVibePalette.current
    val haptics = LocalHapticFeedback.current
    val reducedMotion = LocalReducedMotion.current
    val revealed = selectedOption != null
    val isCorrect = selectedOption == task.correctIndex
    DsCard {
        Column(verticalArrangement = Arrangement.spacedBy(DsSpace.xs)) {
            Text(
                text = "Frage $index",
                style = MaterialTheme.typography.labelMedium,
                color = palette.accentFor(DsMood.PRIMARY)
            )
            Text(
                text = task.question,
                style = DsReadingBody,
                color = palette.textPrimary
            )
            task.options.forEachIndexed { optionIndex, option ->
                val isAnswer = optionIndex == task.correctIndex
                val chosen = selectedOption == optionIndex
                val optionColor = when {
                    revealed && isAnswer -> palette.primaryAccent
                    revealed && chosen -> palette.errorColor
                    revealed -> palette.textSecondary
                    else -> palette.textPrimary
                }
                val washAlpha by animateFloatAsState(
                    targetValue = if (revealed && (isAnswer || chosen)) 0.14f else 0.05f,
                    animationSpec = tween(reducedDuration(reducedMotion, 240), easing = FastOutSlowInEasing),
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
                        color = if (revealed && !isAnswer && !chosen) palette.textSecondary
                        else palette.textPrimary
                    )
                }
            }
            AnimatedVisibility(
                visible = revealed,
                enter = fadeIn(animationSpec = tween(reducedDuration(reducedMotion, 240))),
                exit = fadeOut(animationSpec = tween(reducedDuration(reducedMotion, 160)))
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = if (isCorrect) "Richtig." else "Nicht ganz.",
                        style = MaterialTheme.typography.labelMedium,
                        color = if (isCorrect) palette.primaryAccent else palette.errorColor
                    )
                    Text(
                        text = task.explanation,
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.textSecondary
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
            color = palette.textSecondary,
            modifier = Modifier.width(72.dp)
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodySmall,
            color = palette.textPrimary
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
    DsCard(modifier = Modifier.testTag("library_empty")) {
        DsStateView(
            kind = DsStateKind.EMPTY,
            title = "Die Bibliothek ist leer",
            body = hint,
            actionLabel = actionLabel,
            onAction = onAction
        )
    }
}

@Composable
private fun LibraryErrorFrame(message: String, onRetry: () -> Unit) {
    DsCard(modifier = Modifier.testTag("library_error")) {
        DsStateView(
            kind = DsStateKind.ERROR,
            title = "Bibliothek nicht geladen",
            body = message,
            actionLabel = "Erneut versuchen",
            onAction = onRetry
        )
    }
}

/** Compact list row for a unit's verified authentic source (1 Dec 2026 directive). */
@Composable
private fun AnchorListCard(anchor: com.example.domain.model.AuthenticReadingAnchor, onOpen: () -> Unit) {
    val palette = LocalVibePalette.current
    DsCard(
        onClick = onOpen,
        modifier = Modifier.testTag("anchor_card_${anchor.unitId}")
    ) {
        Row(verticalAlignment = Alignment.Top) {
            Box(
                modifier = Modifier
                    .width(4.dp)
                    .height(72.dp)
                    .background(palette.primaryAccent, RoundedCornerShape(palette.visualStyle.trackRadiusDp.dp))
            )
            Spacer(Modifier.width(DsSpace.md))
            Column(verticalArrangement = Arrangement.spacedBy(DsSpace.xs)) {
                Text(
                    text = "AUTHENTISCH · ${anchor.primary.publisher.uppercase()}",
                    style = DsKickerStyle,
                    color = palette.accentFor(DsMood.PRIMARY),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = anchor.primary.title,
                    style = DsArticleTitle,
                    color = palette.textPrimary,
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
                    color = palette.textSecondary
                )
                if (anchor.summaryDe.isNotBlank()) {
                    Text(
                        text = anchor.summaryDe,
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.textSecondary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}
