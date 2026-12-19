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
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.runtime.rememberCoroutineScope
import androidx.activity.compose.BackHandler
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.curriculum.C1CurriculumRepository
import com.example.domain.model.C1ReadingPassage
import com.example.domain.model.ReadingComprehensionTask
import com.example.ui.components.WordLookupUiState
import com.example.ui.components.ReadingContext
import com.example.ui.components.WordMeaningSheet
import com.example.ui.ds.DsKickerStyle
import com.example.ui.ds.DsSpace
import com.example.ui.theme.DsArticleTitle
import com.example.ui.theme.DsReadingBody
import com.example.ui.theme.LocalVibePalette
import com.example.ui.theme.renderAnimationsStatic
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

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
    onOpenAnchor: (resourceId: String) -> Unit = {},
    practiceOnly: Boolean = false,
    onBack: (() -> Unit)? = null,
) {
    var openPassageId by rememberSaveable { mutableStateOf<String?>(null) }
    val close: () -> Unit = { if (openPassageId != null) openPassageId = null else onBack?.invoke() }
    BackHandler(enabled = openPassageId != null && wordLookupState is WordLookupUiState.Idle, onBack = close)
    var retryKey by remember { mutableStateOf(0) }
    val context = LocalContext.current.applicationContext
    val libraryState: LibraryUiState by produceState<LibraryUiState>(LibraryUiState.Loading, context, retryKey, passagesOverride, practiceOnly) {
        if (passagesOverride != null) {
            value = if (passagesOverride.isEmpty()) LibraryUiState.Empty else LibraryUiState.Ready(passagesOverride)
            return@produceState
        }
        value = LibraryUiState.Loading
        value = try {
            withContext(Dispatchers.IO) {
                val repo = C1CurriculumRepository.getInstance(context)
                val passages = repo.getReadingPassages()
                val anchors = if (!practiceOnly) repo.getAllAuthenticAnchors()
                    .filter { it.availability != com.example.domain.model.AuthenticAnchorAvailability.UNRESOLVED }
                else emptyList()
                if (passages.isEmpty() && anchors.isEmpty()) LibraryUiState.Empty else LibraryUiState.Ready(passages, anchors)
            }
        } catch (c: CancellationException) {
            throw c
        } catch (error: Exception) {
            LibraryUiState.Error(error.userFacingGerman("Das hat gerade nicht geklappt. Versuch es gleich nochmal."))
        }
    }
    val compact = LocalDensity.current.fontScale > 1.2f
    val shelfScroll = rememberScrollState()
    // Scroll and exact answers belong to the passage, never to the list or the next passage.
    val passageStates = rememberSaveableStateHolder()
    val motion = com.example.ui.ds.LocalSonareReveal.current && !renderAnimationsStatic
    DaylightNightScope {
        EditorialPinnedPracticeRoom("reading_library_back", close, backVisible = onBack != null || openPassageId != null, artwork = {
            Box(Modifier.matchParentSize().background(androidx.compose.ui.graphics.Brush.verticalGradient(listOf(
                DaylightColors.Night, com.example.ui.ds.HubAccent.Wortschatz.deep, DaylightColors.Night,
            ))))
            DaylightGrain(modifier = Modifier.matchParentSize())
        }) {
            Box(modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
                val page = Modifier.widthIn(max = 620.dp).fillMaxWidth().padding(horizontal = DsSpace.screenX)
                when (val state = libraryState) {
                    LibraryUiState.Loading -> Column(page.verticalScroll(rememberScrollState())) { LibraryLoadingFrame() }
                    LibraryUiState.Empty -> Column(page.verticalScroll(rememberScrollState())) {
                        LibraryEmptyFrame(actionLabel = "Erneut laden", onAction = { retryKey++ })
                    }
                    is LibraryUiState.Error -> Column(page.verticalScroll(rememberScrollState())) {
                        LibraryErrorFrame(state.message, onRetry = { retryKey++ })
                    }
                    is LibraryUiState.Ready -> AnimatedContent(
                        targetState = state.passages.firstOrNull { it.id == openPassageId },
                        transitionSpec = {
                            val duration = if (motion) 290 else 0
                            (fadeIn(tween(duration, easing = FastOutSlowInEasing)) +
                                scaleIn(initialScale = if (motion) .96f else 1f, animationSpec = tween(duration))) togetherWith
                                fadeOut(tween(if (motion) 165 else 0))
                        },
                        contentKey = { it?.id ?: "shelf" },
                        label = "passage_entry",
                        modifier = page.fillMaxSize(),
                    ) { targetPassage ->
                        if (targetPassage == null) {
                            Column(Modifier.fillMaxSize().verticalScroll(shelfScroll).padding(bottom = 32.dp),
                                verticalArrangement = Arrangement.spacedBy(DsSpace.sectionGap)) {
                                Text("LESEN · ${if (practiceOnly) "STUDIO" else "BIBLIOTHEK"}", style = DaylightLabel,
                                    color = com.example.ui.ds.HubAccent.Wortschatz.glow, modifier = Modifier.padding(top = 18.dp))
                                Text(if (practiceOnly) "Lesetraining" else "Lesesaal",
                                    style = com.example.ui.ds.daylightSerif(if (compact) 30.sp else 44.sp, lineHeightEm = 1.08f),
                                    color = androidx.compose.ui.graphics.Color.White, modifier = Modifier.screenHeading())
                                Text(if (practiceOnly) "Wähle einen Übungstext und prüfe dein Verständnis." else "Lies, was Menschen schreiben.",
                                    style = MaterialTheme.typography.bodyMedium, color = androidx.compose.ui.graphics.Color.White.copy(alpha = .8f))
                                if (state.anchors.isNotEmpty()) {
                                    Text("AUTHENTISCHE QUELLEN", style = DaylightLabel, color = androidx.compose.ui.graphics.Color.White,
                                        modifier = Modifier.testTag("lesesaal_anchor_header"))
                                    state.anchors.forEach { anchor -> AnchorListCard(anchor) {
                                        onOpenAnchor(com.example.data.curriculum.AuthenticReadingLoader.resourceIdFor(anchor.unitId))
                                    } }
                                }
                                if (state.passages.isNotEmpty()) {
                                    Text("ÜBUNGSTEXTE", style = DaylightLabel, color = androidx.compose.ui.graphics.Color.White,
                                        modifier = Modifier.testTag("lesesaal_ai_header"))
                                    state.passages.forEach { passage ->
                                        PassageCard(passage) { if (openPassageId == null) openPassageId = passage.id }
                                    }
                                }
                            }
                        } else passageStates.SaveableStateProvider(targetPassage.id) {
                            val textScroll = rememberScrollState()
                            Column(Modifier.fillMaxSize()) {
                                ReadingLibraryProgress(textScroll)
                                Column(Modifier.weight(1f).fillMaxWidth().verticalScroll(textScroll).padding(top = 18.dp, bottom = 34.dp)) {
                                    PassageReader(targetPassage, savedWordLemmas, onWordTapped,
                                        onClose = { if (openPassageId == targetPassage.id) openPassageId = null })
                                }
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
                text = passage.visibleSourceKind(),
                style = DsKickerStyle,
                color = com.example.ui.ds.HubAccent.Wortschatz.glow,
            )
            Text(
                text = passage.title,
                style = DsArticleTitle,
                color = androidx.compose.ui.graphics.Color.White,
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
                )
            }
        }
    }
}

/** This measures the current passage's scroll, not learning or evidence. */
@Composable
private fun ReadingLibraryProgress(scrollState: ScrollState) {
    val fraction = if (scrollState.maxValue > 0) scrollState.value.toFloat() / scrollState.maxValue else 0f
    Box(Modifier.fillMaxWidth().height(3.dp).background(androidx.compose.ui.graphics.Color.White.copy(alpha = .14f)).testTag("reading_progress")) {
        Box(Modifier.fillMaxWidth(fraction.coerceIn(0f, 1f)).height(3.dp).background(com.example.ui.ds.HubAccent.Wortschatz.glow))
    }
}

private fun C1ReadingPassage.visibleSourceKind(): String =
    if (source.contains("KI-generiert", ignoreCase = true)) "KI-LERNTEXT · KEIN VERLAGSTEXT" else "ÜBUNGSTEXT"

/** The open page: full passage, word-tap glossing and its own comprehension check. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun PassageReader(
    passage: C1ReadingPassage,
    savedWordLemmas: List<String>,
    onWordTapped: (String, String, String, String?) -> Unit,
    onClose: () -> Unit
) {
    val palette = LocalVibePalette.current
    val haptics = LocalHapticFeedback.current
    // Selected option index per question, keyed by task index.
    // (Bug scan A-14, 29 Nov 2026.) The answers were plain remember and
    // vanished on rotation/process death; the map is rememberSaveable now.
    var marginaleAnswers by rememberSaveable(passage.id) { mutableStateOf(mapOf<Int, Int>()) }
    val questions = remember { BringIntoViewRequester() }
    val scope = rememberCoroutineScope()
    Column(verticalArrangement = Arrangement.spacedBy(DsSpace.md)) {
        Text(
            text = passage.visibleSourceKind(),
            style = DsKickerStyle,
            color = com.example.ui.ds.HubAccent.Wortschatz.glow
        )
        Text(
            text = passage.title,
            style = DsArticleTitle,
            color = androidx.compose.ui.graphics.Color.White,
            modifier = Modifier.screenHeading(),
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
                color = androidx.compose.ui.graphics.Color.White.copy(alpha = 0.82f)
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
        Column(verticalArrangement = Arrangement.spacedBy(DsSpace.xs)) {
            Text("${domainLabel(passage.domain)} · ca. ${passage.wordCount / 200 + 1} Min", style = MaterialTheme.typography.bodyMedium,
                color = androidx.compose.ui.graphics.Color.White.copy(alpha = .8f))
        }
        // Annotation rail: provenance, level, and margin notes on the source.
        com.example.ui.ds.GlassPanel {
            Column(verticalArrangement = Arrangement.spacedBy(DsSpace.xs)) {
                AnnotationLine("Quelle", passage.source)
                AnnotationLine("Niveau", passage.cefrLevel)
                AnnotationLine("Länge", "${passage.wordCount} Wörter")
            }
        }
        if (passage.comprehensionTasks.isNotEmpty()) com.example.ui.ds.AppButton("Zu den Fragen", {
            scope.launch { questions.bringIntoView() }
        }, style = com.example.ui.ds.AppButtonStyle.Secondary, tag = "reading_questions_jump")
        ReadingContext(
            title = passage.title,
            showTitle = false,
            bodyParagraphs = passage.text.split(Regex("\\n\\s*\\n")).filter { it.isNotBlank() },
            // Saved vocabulary is highlighted in accent — visible mastery footprint.
            highlightedWords = savedWordLemmas,
            onWordTapped = { word, sentence ->
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onWordTapped(word, sentence, passage.title, "lesesaal://passage/${passage.id}")
            },
            wrapInStageSurface = false,
            textTestTag = "reading_first_paragraph"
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
                    color = com.example.ui.ds.HubAccent.Wortschatz.glow,
                    modifier = Modifier.bringIntoViewRequester(questions).testTag("reading_check_status").semantics { liveRegion = LiveRegionMode.Polite },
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
                        modifier = Modifier.weight(1f),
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
    val tint = androidx.compose.ui.graphics.Color.White
    if (LocalDensity.current.fontScale > 1.2f) Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(label, style = MaterialTheme.typography.labelMedium, color = tint.copy(alpha = .82f))
        Text(value, style = MaterialTheme.typography.bodySmall, color = tint)
    } else Row {
        Text(label, style = MaterialTheme.typography.labelMedium, color = tint.copy(alpha = .82f), modifier = Modifier.width(72.dp))
        Text(value, style = MaterialTheme.typography.bodySmall, color = tint, modifier = Modifier.weight(1f))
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
