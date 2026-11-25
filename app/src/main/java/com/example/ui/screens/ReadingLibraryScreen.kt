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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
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
import com.example.ui.ds.DsGhostAction
import com.example.ui.ds.DsGlowButton
import com.example.ui.ds.DsKickerStyle
import com.example.ui.ds.DsMood
import com.example.ui.ds.DsPill
import com.example.ui.ds.DsSpace
import com.example.ui.ds.accentFor
import com.example.ui.theme.DsArticleTitle
import com.example.ui.theme.DsReadingBody
import com.example.ui.theme.LocalReducedMotion
import com.example.ui.theme.LocalVibePalette
import com.example.ui.theme.auroraWash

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

/**
 * Kuratierte Quellfotos pro Domäne — echte, frei lizenzierte Aufnahmen
 * (Pixabay-Lizenz, kommerzielle Nutzung frei), als redaktionelles Hero-Bild
 * der Passage. Der Credit wird immer mit ausgespielt.
 */
private data class DomainHero(val resId: Int, val credit: String)

private val DOMAIN_HEROES = mapOf(
    "ACADEMIC_RESEARCH" to DomainHero(R.drawable.img_reader_hero_academic, "Foto: whodol · Pixabay"),
    "LEGAL_ADMINISTRATIVE" to DomainHero(R.drawable.img_reader_hero_legal, "Foto: Tama66 · Pixabay"),
    "BUSINESS_CORPORATE" to DomainHero(R.drawable.img_reader_hero_business, "Foto: mwitt1337 · Pixabay"),
    "POLITICS_SOCIETY" to DomainHero(R.drawable.img_reader_hero_politics, "Foto: Kookay · Pixabay"),
    "CULTURE_ARTS" to DomainHero(R.drawable.img_reader_hero_culture, "Foto: onkelglocke · Pixabay"),
    "SCIENCE_TECHNOLOGY" to DomainHero(R.drawable.img_reader_hero_science, "Foto: luvqs · Pixabay"),
    "PSYCHOLOGY_SOCIETY" to DomainHero(R.drawable.img_reader_hero_psychology, "Foto: JESHOOTS-com · Pixabay"),
    "ENVIRONMENT_URBAN" to DomainHero(R.drawable.img_reader_hero_environment, "Foto: Pexels · Pixabay")
)

private fun domainHero(domain: String): DomainHero? = DOMAIN_HEROES[domain]

/** Entrance animation: cards and sections rise in, staggered by index. */
@Composable
private fun EntranceStagger(index: Int, content: @Composable () -> Unit) {
    var appeared by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { appeared = true }
    val progress by animateFloatAsState(
        targetValue = if (appeared) 1f else 0f,
        animationSpec = tween(durationMillis = 320, delayMillis = (index * 55).coerceAtMost(440),
            easing = FastOutSlowInEasing),
        label = "entrance_$index"
    )
    Box(modifier = Modifier.graphicsLayer {
        alpha = progress
        translationY = (1f - progress) * 28.dp.toPx()
    }) { content() }
}

private sealed interface LibraryUiState {
    data object Loading : LibraryUiState
    data object Empty : LibraryUiState
    data class Error(val message: String) : LibraryUiState
    data class Ready(val passages: List<C1ReadingPassage>) : LibraryUiState
}

@Composable
fun ReadingLibraryScreen(
    wordLookupState: WordLookupUiState,
    onSaveTappedWord: () -> Unit,
    onDismissWordSheet: () -> Unit,
    onWordTapped: (word: String, sentence: String, sourceTitle: String, sourceUrl: String?) -> Unit,
    savedWordLemmas: List<String> = emptyList(),
    modifier: Modifier = Modifier,
    passagesOverride: List<C1ReadingPassage>? = null
) {
    val palette = LocalVibePalette.current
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
            val passages = passagesOverride
                ?: C1CurriculumRepository.getInstance(libraryAppContext).getReadingPassages()
            value = if (passages.isEmpty()) LibraryUiState.Empty else LibraryUiState.Ready(passages)
        } catch (error: Exception) {
            value = LibraryUiState.Error(error.localizedMessage ?: "Bibliothek konnte nicht geladen werden.")
        }
    }

    Surface(modifier = modifier.fillMaxWidth(), color = MaterialTheme.colorScheme.background) {
        val scrollState = rememberScrollState()
        // Opening a passage always starts the page at the top — the progress
        // hairline in the reader then measures the passage itself.
        LaunchedEffect(openPassageId) { scrollState.scrollTo(0) }
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(scrollState)
                .padding(horizontal = DsSpace.screenX, vertical = DsSpace.lg),
            verticalArrangement = Arrangement.spacedBy(DsSpace.sectionGap)
        ) {
            when (val state = libraryState) {
                LibraryUiState.Loading -> LibraryLoadingFrame()
                LibraryUiState.Empty -> LibraryEmptyFrame()
                is LibraryUiState.Error -> LibraryErrorFrame(
                    message = state.message,
                    onRetry = { retryKey++ }
                )
                is LibraryUiState.Ready -> {
                    val domains = state.passages.map { it.domain }.distinct()
                    val filtered = state.passages.filter { selectedDomain == null || it.domain == selectedDomain }
                    val openPassage = state.passages.firstOrNull { it.id == openPassageId }

                    val reducedMotionForContent = LocalReducedMotion.current
                    AnimatedContent(
                        targetState = openPassage,
                        transitionSpec = {
                            val reduced = reducedMotionForContent
                            if (reduced) {
                                fadeIn(tween(1)) togetherWith fadeOut(tween(1))
                            } else if (targetState != null) {
                                // Signature entry: the passage expands from the card into the full page.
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
                        LibraryMasthead()
                        if (domains.size > 1) {
                            DomainRail(
                                domains = domains,
                                selected = selectedDomain,
                                onSelect = { domain -> selectedDomain = if (selectedDomain == domain) null else domain }
                            )
                        }
                        when {
                            filtered.isEmpty() && selectedDomain != null -> LibraryEmptyFrame(
                                hint = "Keine Passage in dieser Domäne. Wähle eine andere Spur."
                            )
                            else -> filtered.forEachIndexed { index, passage ->
                                EntranceStagger(index = index) {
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
    WordMeaningSheet(
        state = wordLookupState,
        onSave = onSaveTappedWord,
        onDismiss = onDismissWordSheet
    )
}

/** Masthead: eyebrow, serif headline, the composition's own argument. */
@Composable
private fun LibraryMasthead() {
    val palette = LocalVibePalette.current
    // Full-bleed aurora plinth: the library opens as a place, not a list.
    Box(modifier = Modifier.fillMaxWidth()) {
        Box(
            modifier = Modifier
                .matchParentSize()
                .clip(MaterialTheme.shapes.large)
                .auroraWash(base = palette.canvasBg, accent = palette.primaryAccent)
        )
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = DsSpace.lg, vertical = DsSpace.lg),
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
                text = "Acht kuratierte Passagen, eine pro fortgeschrittener Domäne — " +
                    "mit Annotations-Spur, Wortschatz-Markierungen und Verständnisfragen " +
                    "direkt im Lesefluss. Kein Dashboard dazwischen.",
                style = MaterialTheme.typography.bodyMedium,
                color = palette.textSecondary
            )
        }
    }
}

/** Quiet domain filter rail: one lime tick per active lane, annotation-style. */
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
    val palette = LocalVibePalette.current
    DsCard(
        onClick = onOpen,
        modifier = Modifier.testTag("passage_card_${passage.id}")
    ) {
        if (domainHero(passage.domain) != null) {
            domainHero(passage.domain)!!.let { hero ->
            Image(
                painter = painterResource(hero.resId),
                contentDescription = "Artikelbild zur Domäne ${domainLabel(passage.domain)}",
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 7f)
                    .clip(MaterialTheme.shapes.medium)
            )
            Spacer(Modifier.height(DsSpace.md))
            }
        } else {
            // No photo for this domain: deterministic generated scene as the hero.
            com.example.ui.components.GeneratedSceneCanvas(
                contentId = passage.id,
                accent = palette.primaryAccent,
                ground = palette.cardSurface
            )
            Spacer(Modifier.height(DsSpace.md))
        }
        Row(verticalAlignment = Alignment.Top) {
            // Margin annotation rail — the spine the composition is built on.
            // Draws in from the top when the card appears.
            val railProgress by animateFloatAsState(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 520, easing = FastOutSlowInEasing),
                label = "rail_${passage.id}"
            )
            Box(
                modifier = Modifier
                    .width(4.dp)
                    .height(72.dp)
                    .graphicsLayer { alpha = railProgress }
                    .background(palette.primaryAccent.copy(alpha = railProgress), RoundedCornerShape(2.dp))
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
    val marginaleAnswers = remember(passage.id) { mutableStateMapOf<Int, Int>() }
    Column(verticalArrangement = Arrangement.spacedBy(DsSpace.md)) {
        // Quiet progress cue: a lime hairline that fills as the page is read.
        val readFraction = if (scrollState.maxValue > 0) {
            scrollState.value.toFloat() / scrollState.maxValue.toFloat()
        } else 0f
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(3.dp)
                .background(palette.textPrimary.copy(alpha = 0.08f), RoundedCornerShape(2.dp))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(readFraction.coerceIn(0.02f, 1f))
                    .height(3.dp)
                    .background(palette.primaryAccent, RoundedCornerShape(2.dp))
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
        domainHero(passage.domain)?.let { hero ->
            // Hero rises into place with a slow zoom settle — the editorial move.
            var heroIn by remember { mutableStateOf(false) }
            LaunchedEffect(Unit) { heroIn = true }
            val heroScale by animateFloatAsState(
                targetValue = if (heroIn) 1f else 1.06f,
                animationSpec = tween(durationMillis = 700, easing = FastOutSlowInEasing),
                label = "hero_${passage.id}"
            )
            val heroAlpha by animateFloatAsState(
                targetValue = if (heroIn) 1f else 0f,
                animationSpec = tween(durationMillis = 420),
                label = "heroAlpha_${passage.id}"
            )
            Image(
                painter = painterResource(hero.resId),
                contentDescription = "Artikelbild zur Domäne ${domainLabel(passage.domain)}",
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 9f)
                    .clip(MaterialTheme.shapes.medium)
                    .graphicsLayer {
                        scaleX = heroScale
                        scaleY = heroScale
                        alpha = heroAlpha
                    }
            )
            Text(
                text = hero.credit,
                style = MaterialTheme.typography.labelSmall,
                color = palette.textSecondary
            )
        } ?: run {
            // No photo for this domain: deterministic generated scene as the reader hero.
            com.example.ui.components.GeneratedSceneCanvas(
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
            // Saved vocabulary glows with a soft lime wash — visible mastery footprint.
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
                        onAnswered = { optionIndex -> marginaleAnswers[index] = optionIndex }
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
                        color = if (revealed && !isAnswer && !chosen) palette.textSecondary
                        else palette.textPrimary
                    )
                }
            }
            AnimatedVisibility(visible = revealed) {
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
        CircularProgressIndicator(
            modifier = Modifier
                .size(32.dp)
                .testTag("library_loading"),
            color = LocalVibePalette.current.primaryAccent
        )
        Text(
            text = "Passagen werden geladen …",
            style = MaterialTheme.typography.bodyMedium,
            color = LocalVibePalette.current.textSecondary
        )
    }
}

@Composable
private fun LibraryEmptyFrame(hint: String = "Noch keine Passagen in der Bibliothek.") {
    val palette = LocalVibePalette.current
    DsCard(modifier = Modifier.testTag("library_empty")) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = DsSpace.lg),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(DsSpace.xs)
        ) {
            Text(
                text = "Die Bibliothek ist leer",
                style = DsArticleTitle,
                color = palette.textPrimary
            )
            Text(
                text = hint,
                style = MaterialTheme.typography.bodyMedium,
                color = palette.textSecondary
            )
        }
    }
}

@Composable
private fun LibraryErrorFrame(message: String, onRetry: () -> Unit) {
    val palette = LocalVibePalette.current
    DsCard(modifier = Modifier.testTag("library_error")) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = DsSpace.lg),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(DsSpace.xs)
        ) {
            Text(
                text = "Bibliothek nicht geladen",
                style = DsArticleTitle,
                color = palette.textPrimary
            )
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
                color = palette.textSecondary
            )
            DsGlowButton(text = "Erneut versuchen", onClick = onRetry, testTag = "library_retry_btn")
        }
    }
}
