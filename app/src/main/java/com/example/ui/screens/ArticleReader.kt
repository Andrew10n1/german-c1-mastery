package com.example.ui.screens

import android.util.Log
import android.app.Activity
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.foundation.border
import androidx.compose.material3.Icon
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.core.view.WindowCompat
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import com.example.data.settings.ReaderPrefs
import com.example.data.settings.readerDataStore
import com.example.ui.ArticleReaderUiState
import com.example.ui.components.WordLookupUiState
import com.example.ui.components.CollocationListSection
import com.example.ui.components.ReadingContext
import com.example.ui.components.RegisterNoteSection
import com.example.ui.components.TappableGermanText
import com.example.ui.components.domainHero
import com.example.ui.components.WordMeaningSheet
import com.example.ui.components.rememberCollocationsFor
import com.example.ui.ds.DsMood
import com.example.ui.ds.DsPill
import com.example.ui.ds.DsShape
import com.example.ui.ds.DsSpace
import com.example.ui.ds.DsStateKind
import com.example.ui.ds.DsStateView
import com.example.ui.ds.accentFor
import com.example.ui.theme.DsArticleTitle
import com.example.ui.theme.DsReadingBody
import com.example.ui.theme.PlusJakartaSansFamily
import com.example.ui.theme.SpaceGroteskFamily
import com.example.ui.theme.SpectralReadingFamily
import com.example.ui.theme.LocalVibePalette
import com.example.ui.theme.paperVibePalette
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.coroutines.launch
import java.io.IOException
import com.example.ui.theme.VibePalette

/** Deterministic, honest app-graphic hero for sources without their own image. */
private fun editorialHeroFor(sourceName: String?, preferredHeroDomain: String? = null) = run {
    domainHero(preferredHeroDomain)?.let { return@run it }
    val name = sourceName.orEmpty().lowercase()
    when {
        "polit" in name || "zdf" in name || "tagesschau" in name -> domainHero("POLITICS_SOCIETY")
        "wirtschaft" in name || "business" in name -> domainHero("BUSINESS_CORPORATE")
        "wissen" in name || "science" in name || "technik" in name -> domainHero("SCIENCE_TECHNOLOGY")
        "kultur" in name || "literatur" in name -> domainHero("CULTURE_ARTS")
        else -> domainHero("ACADEMIC_RESEARCH")
    }
}

/** What the opening stage shows behind the headline. */
private sealed interface ArticleStageVisual {
    /** The source's own lead photo, credited to the publisher. */
    data class Publisher(val imageUrl: String, val creditDe: String) : ArticleStageVisual

    /** A credited app photograph, always labelled as not the publisher's. */
    data class AppPhoto(val hero: com.example.ui.components.DomainHero) : ArticleStageVisual
}

/**
 * Full-bleed opening stage — the reference's atmospheric magazine cover: one
 * photograph edge to edge, the serif headline set into the light, the credit
 * kept honest underneath. Height follows the screen so the photo carries the
 * first screen on a phone and reads as a panoramic band on a desktop.
 */
@Composable
private fun ArticleOpeningStage(
    title: String,
    kicker: String,
    titleStyle: androidx.compose.ui.text.TextStyle,
    visual: ArticleStageVisual,
    fallbackHero: com.example.ui.components.DomainHero?,
    modifier: Modifier = Modifier,
    /** True when [ArticleFixedBackdrop] already paints the photo behind the whole reader (dark mode). */
    backdropBehind: Boolean = false,
    dateLine: String? = null,
    lede: String? = null,
    onRead: (() -> Unit)? = null
) {
    val palette = LocalVibePalette.current
    val screenWidthDp = LocalConfiguration.current.screenWidthDp
    val screenHeightDp = LocalConfiguration.current.screenHeightDp
    // Editorial rebuild (12 Dec 2026): a cover-height stage in the Lesen colour world (ember red). Over the
    // fixed backdrop it is a full screen cover (owner reference: Dweller-style reading, 12 Dec).
    val stageHeight = if (backdropBehind) (screenHeightDp * 0.9f).coerceIn(480f, 900f).dp
        else (screenWidthDp * 1.25f).coerceIn(380f, 560f).dp
    val lesen = com.example.ui.ds.SonareRooms.Lesen
    var publisherImageFailed by remember(visual) { mutableStateOf(false) }
    val appHero = when (visual) {
        is ArticleStageVisual.AppPhoto -> visual.hero
        is ArticleStageVisual.Publisher -> if (publisherImageFailed) fallbackHero else null
    }
    val publisher = visual as? ArticleStageVisual.Publisher
    val label = if (appHero != null) "APP-GRAFIK · NICHT VOM ANBIETER" else "TITELBILD DER ORIGINALSEITE"
    val credit = appHero?.credit ?: publisher?.creditDe
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(stageHeight)
            .testTag(if (visual is ArticleStageVisual.AppPhoto) "article_atmospheric_hero" else "article_hero")
    ) {
        if (backdropBehind) {
            // The photo is the fixed backdrop behind the reader; the cover only lays the type on it.
        } else if (appHero != null) {
            Image(
                painter = painterResource(appHero.resId),
                contentDescription = label,
                contentScale = ContentScale.Crop,
                modifier = Modifier.matchParentSize()
            )
        } else if (publisher != null) {
            coil.compose.AsyncImage(
                model = publisher.imageUrl,
                contentDescription = label,
                contentScale = ContentScale.Crop,
                onError = { publisherImageFailed = true },
                modifier = Modifier.matchParentSize()
            )
        }
        // Scrim: a 0.55 floor rising to opaque at the bottom, so the title and
        // credit rows sit on strong scrim; the amber kicker rides an opaque pill
        // below instead of the photo. The scrim reads imprintStageBg (not
        // canvasBg) so the photo stage keeps its dark scrim when the reader
        // is in paper mode; in dark mode the two tokens are the same
        // near-black, so nothing changes there.
        if (!backdropBehind) Box(
            modifier = Modifier
                .matchParentSize()
                .background(
                    Brush.verticalGradient(
                        0f to palette.imprintStageBg.copy(alpha = 0.55f),
                        0.30f to palette.imprintStageBg.copy(alpha = 0.55f),
                        0.55f to palette.imprintStageBg.copy(alpha = 0.70f),
                        1f to palette.imprintStageBg
                    )
                )
        )
        // Lesen world: an ember duotone over the photo, strongest at the top, plus one lamp glow.
        if (!backdropBehind) Box(
            modifier = Modifier
                .matchParentSize()
                .background(
                    Brush.verticalGradient(
                        0f to lesen.glow.copy(alpha = 0.42f),
                        0.5f to lesen.deep.copy(alpha = 0.40f),
                        1f to androidx.compose.ui.graphics.Color.Transparent
                    )
                )
        )
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .widthIn(max = 680.dp)
                .fillMaxWidth()
                .padding(horizontal = DsSpace.xl, vertical = DsSpace.xl),
            verticalArrangement = Arrangement.spacedBy(DsSpace.sm)
        ) {
            // Kicker on an opaque pill: amber text on a photo needs scrim >= 0.78
            // where it sits, which would kill the photo; the pill (same pattern as
            // the DomainHeroBand badge) is photo-independent at 8.77:1.
            Text(
                text = kicker,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = androidx.compose.ui.graphics.Color.White,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .background(
                        color = lesen.glow,
                        shape = DsShape.pill
                    )
                    .padding(horizontal = 10.dp, vertical = 5.dp)
            )
            if (backdropBehind && !dateLine.isNullOrBlank()) {
                Text(
                    text = dateLine.uppercase(),
                    style = com.example.ui.ds.DaylightLabel,
                    color = androidx.compose.ui.graphics.Color.White.copy(alpha = 0.82f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Text(
                text = title,
                style = if (backdropBehind) titleStyle.copy(
                    fontSize = titleStyle.fontSize * 1.3f,
                    lineHeight = titleStyle.lineHeight * 1.22f
                ) else titleStyle,
                color = palette.imprintStageText,
                maxLines = if (backdropBehind) 5 else 3,
                overflow = TextOverflow.Ellipsis
            )
            if (backdropBehind && (lede != null || onRead != null)) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(top = DsSpace.sm),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(DsSpace.md)
                ) {
                    Text(
                        text = lede.orEmpty(),
                        style = com.example.ui.ds.daylightReading(14.sp).copy(lineHeight = 20.sp),
                        color = androidx.compose.ui.graphics.Color.White.copy(alpha = 0.78f),
                        maxLines = 4,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    if (onRead != null) {
                        Row(
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .clip(DsShape.pill)
                                .border(1.dp, androidx.compose.ui.graphics.Color.White.copy(alpha = 0.85f), DsShape.pill)
                                .clickable(role = androidx.compose.ui.semantics.Role.Button, onClick = onRead)
                                .padding(horizontal = 18.dp, vertical = 10.dp)
                                .testTag("article_read_cta"),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "ARTIKEL LESEN",
                                style = com.example.ui.ds.DaylightLabel,
                                color = androidx.compose.ui.graphics.Color.White
                            )
                            Icon(
                                imageVector = androidx.compose.material.icons.Icons.AutoMirrored.Rounded.ArrowForward,
                                contentDescription = null,
                                tint = androidx.compose.ui.graphics.Color.White,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }
            // Source chip (4 Dec 2026, worker 4, UNCOMPILED): label sits on a glass pill so it stays legible on any
            // photo; credit follows in a lighter tone. Same texts as before.
            Column(verticalArrangement = Arrangement.spacedBy(DsSpace.xs)) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = androidx.compose.ui.graphics.Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .background(androidx.compose.ui.graphics.Color.White.copy(alpha = 0.14f), DsShape.pill)
                        .padding(horizontal = 10.dp, vertical = 5.dp)
                )
                if (!credit.isNullOrBlank()) {
                    Text(
                        text = credit,
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.imprintStageText.copy(alpha = 0.85f),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .height(3.dp)
                .background(lesen.ink.copy(alpha = 0.9f))
        )
    }
}

/**
 * Fixed photo backdrop behind the whole reader (owner reference "Dweller" reading, 12 Dec 2026): the
 * article's photograph stays still while the text scrolls over it. [veil] (0 at the cover, 1 deep in the
 * text) darkens it into an ember-tinted grain wash, so body text always sits on >= 88 % ink.
 */
@Composable
private fun ArticleFixedBackdrop(
    visual: ArticleStageVisual,
    fallbackHero: com.example.ui.components.DomainHero?,
    veil: () -> Float,
    base: androidx.compose.ui.graphics.Color,
    modifier: Modifier = Modifier
) {
    var failed by remember(visual) { mutableStateOf(false) }
    val appHero = when (visual) {
        is ArticleStageVisual.AppPhoto -> visual.hero
        is ArticleStageVisual.Publisher -> if (failed) fallbackHero else null
    }
    val lesen = com.example.ui.ds.SonareRooms.Lesen
    Box(modifier = modifier.fillMaxSize().background(base).testTag("article_fixed_backdrop")) {
        if (appHero != null) {
            Image(
                painter = painterResource(appHero.resId),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else if (visual is ArticleStageVisual.Publisher) {
            coil.compose.AsyncImage(
                model = visual.imageUrl,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                onError = { failed = true },
                modifier = Modifier.fillMaxSize()
            )
        }
        // Duotone: ember at the top, ink at the foot, so a white headline reads on any photo.
        Box(
            Modifier.fillMaxSize().background(
                Brush.verticalGradient(
                    0f to lesen.glow.copy(alpha = 0.30f),
                    0.45f to lesen.deep.copy(alpha = 0.35f),
                    1f to base.copy(alpha = 0.92f)
                )
            )
        )
        // Scroll veil: the photo fades back as the reader moves into the text.
        Box(
            Modifier.fillMaxSize().graphicsLayer { alpha = (0.15f + 0.75f * veil()).coerceIn(0f, 0.9f) }.background(base)
        )
        com.example.ui.ds.DaylightGrain(modifier = Modifier.matchParentSize(), alpha = 0.10f)
    }
}

/** Resolves what the opening stage shows, or null when there is no photograph. */
private fun articleStageVisualFor(
    imageUrl: String?,
    imageCreditDe: String?,
    sourceName: String?,
    heroDomain: String?
): ArticleStageVisual? = when {
    // 3 Dec 2026 (Instinct): the original image comes first even when the feed carried no credit
    // string; the credit falls back to the source name, never to drawn art.
    !imageUrl.isNullOrBlank() ->
        ArticleStageVisual.Publisher(
            imageUrl,
            imageCreditDe?.takeIf { it.isNotBlank() } ?: sourceName?.takeIf { it.isNotBlank() } ?: "Originalquelle"
        )
    else -> editorialHeroFor(sourceName, heroDomain)?.let { ArticleStageVisual.AppPhoto(it) }
}


/**
 * Native article reader (magazine mode): a purpose-built editorial reading
 * surface — serif masthead, capped measure, drop-cap lede, real sourced
 * artwork and a quiet progress rail. Every word stays tappable for a
 * contextual gloss; notes, bookmark and immersion survive re-entry.
 * Extraction notice is always shown; the original stays one tap
 * away. No invented content — failure shows the honest reason and the
 * external fallback.
 */
@Composable
private fun ArticleReaderHeader(
    state: ArticleReaderUiState,
    readyState: ArticleReaderUiState.Ready?,
    palette: VibePalette,
    paragraphsRead: Int,
    totalParagraphs: Int,
    onClose: () -> Unit,
    onOpenContextDrawer: () -> Unit,
    onOpenOriginal: (String) -> Unit,
    onOpenSourceStory: ((String) -> Unit)?
) {
    // Chrome is always Daylight Night glass, also in paper mode; only the text surface changes.
    val nightPalette = daylightNightPalette(palette)
    DaylightNightScope {

                // 11 Dec 2026: a solid reading bar, not a floating glass panel. The text scrolls under a
                // plain edge, so the actions and the progress line read as one quiet top bar.
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(com.example.ui.ds.PaletteB.BgBase)
                        .padding(vertical = DsSpace.sm),
                    verticalArrangement = Arrangement.spacedBy(DsSpace.sm)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = DsSpace.screenX),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(DsSpace.sm)
                    ) {
                        DsGhostAction(
                            text = "Zurück",
                            onClick = onClose,
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp),
                            testTag = "article_close_btn"
                        )
                        // The only other control in the header: the contextual
                        // drawer. Text size, bookmark, notes and immersion
                        // live in the drawer now — no persistent toolbar
                        // competes with the text (§3.4).
                        DsGhostAction(
                            text = "Kontext",
                            onClick = onOpenContextDrawer,
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp),
                            testTag = "article_context_btn"
                        )
                        val openOriginal = when (state) {
                            is ArticleReaderUiState.Ready -> state.article.sourceUrl
                            is ArticleReaderUiState.Failed -> state.resource.url
                            else -> null
                        }
                        if (openOriginal != null) {
                            DsGhostAction(
                                text = "Original",
                                description = "Original öffnen",
                                onClick = { onOpenOriginal(openOriginal) },
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp),
                                testTag = "article_open_original_btn"
                            )
                        }
                    }
                    if (readyState != null && onOpenSourceStory != null) {
                        DsGhostAction(
                            text = "Story aus diesem Artikel erleben",
                            onClick = { onOpenSourceStory(readyState.resource.id) },
                            modifier = Modifier.fillMaxWidth().padding(horizontal = DsSpace.screenX).heightIn(min = 48.dp),
                            testTag = "article_source_story_btn"
                        )
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = DsSpace.screenX)
                            .height(1.dp)
                            .background(androidx.compose.ui.graphics.Color.White.copy(alpha = 0.18f))
                    )
                    // Honest reading progress (§03, move 9): paragraphs read
                    // / total paragraphs, from the real article. The doc
                    // shows this line after the body; it sits here instead
                    // because live progress must be visible while reading,
                    // not only at the end of the article. Same words, same
                    // count. "LESEFORTSCHRITT" / "Absätze" are the doc's own
                    // §03 words, prescribed by the brief — neither occurs
                    // in main source as a label.
                    if (readyState != null && totalParagraphs > 0) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = DsSpace.screenX),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(DsSpace.sm)
                        ) {
                            Text(
                                text = "IM TEXT",
                                style = com.example.ui.ds.DaylightLabel,
                                color = nightPalette.textSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = "$paragraphsRead / $totalParagraphs Absätze",
                                style = com.example.ui.ds.DaylightLabel,
                                color = nightPalette.textPrimary,
                                maxLines = 1,
                                modifier = Modifier.testTag("article_reading_progress")
                            )
                        }
                    }
                }
    }
}

@Composable
private fun ArticleReaderBody(
    state: ArticleReaderUiState,
    textScale: Float,
    articleParagraphs: List<String>,
    stageVisual: ArticleStageVisual?,
    articleKicker: String?,
    recordParagraphBounds: (Int, LayoutCoordinates) -> Unit,
    palette: VibePalette,
    titleStyle: androidx.compose.ui.text.TextStyle,
    bodyStyle: androidx.compose.ui.text.TextStyle,
    onWordTapped: (String, String, String, String?) -> Unit,
    onReaderWordTapped: (String, String) -> Unit,
    onOpenOriginal: (String) -> Unit,
    onRetry: (() -> Unit)?
) {
    val accent = palette.accentFor(DsMood.PRIMARY)
    when (state) {
                        is ArticleReaderUiState.Loading -> {
                            // 11 Dec 2026: a calm loading composition in the reader's own type, not a
                            // generic state card. Same copy, same tag.
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = DsSpace.xl)
                                    .testTag("article_loading_state"),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(DsSpace.md)
                            ) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(28.dp),
                                    color = accent,
                                    strokeWidth = 2.dp
                                )
                                Text(
                                    text = state.resource.title,
                                    style = titleStyle,
                                    color = palette.textPrimary,
                                    textAlign = androidx.compose.ui.text.style.TextAlign.Center
                                )
                                Text(
                                    text = "Artikel wird geladen …",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = palette.textSecondary
                                )
                            }
                        }
                        is ArticleReaderUiState.Failed -> {
                            // 11 Dec 2026: calm illustrated retry layout. A quiet format glyph in a soft
                            // disc, the honest preview, then one primary action: retry when it can run,
                            // otherwise the original page. Same copy and tags as before.
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("article_failed_state"),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(DsSpace.md)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .padding(top = DsSpace.lg)
                                        .size(76.dp)
                                        .clip(androidx.compose.foundation.shape.CircleShape)
                                        .background(com.example.ui.ds.PaletteB.AccentVioletLight.copy(alpha = 0.14f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    com.example.ui.components.ThemeIcon(
                                        icon = iconForFormat(state.resource.format),
                                        size = 30.dp,
                                        tint = com.example.ui.ds.PaletteB.AccentVioletLight
                                    )
                                }
                                Text(
                                    text = "Nicht als Volltext verfügbar",
                                    style = titleStyle,
                                    color = palette.textPrimary,
                                    textAlign = androidx.compose.ui.text.style.TextAlign.Center
                                )
                                if (state.resource.summaryDe.isNotBlank()) {
                                    Text(
                                        text = "NUR VORSCHAU",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = com.example.ui.ds.PaletteB.AccentVioletLight
                                    )
                                    Text(
                                        text = state.resource.summaryDe,
                                        style = bodyStyle,
                                        color = palette.textPrimary,
                                        textAlign = androidx.compose.ui.text.style.TextAlign.Center
                                    )
                                } else {
                                    Text(
                                        text = "Die Quelle erlaubt keinen Abruf in der App.",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = palette.textSecondary,
                                        textAlign = androidx.compose.ui.text.style.TextAlign.Center
                                    )
                                }
                                Spacer(Modifier.height(DsSpace.sm))
                                if (onRetry != null) {
                                    com.example.ui.ds.AppButton(
                                        text = "Erneut versuchen",
                                        onClick = onRetry,
                                        style = com.example.ui.ds.AppButtonStyle.Primary,
                                        tag = "article_retry_btn"
                                    )
                                    com.example.ui.ds.AppButton(
                                        text = "Original öffnen",
                                        onClick = { onOpenOriginal(state.resource.url) },
                                        style = com.example.ui.ds.AppButtonStyle.Secondary,
                                        tag = "article_failed_open_original_btn"
                                    )
                                } else {
                                    com.example.ui.ds.AppButton(
                                        text = "Original öffnen",
                                        onClick = { onOpenOriginal(state.resource.url) },
                                        style = com.example.ui.ds.AppButtonStyle.Primary,
                                        tag = "article_failed_open_original_btn"
                                    )
                                }
                                // 30 Nov 2026: blocked sources still open inside the app.
                                com.example.ui.components.InAppWebArticle(url = state.resource.url)
                            }
                        }
                        is ArticleReaderUiState.Ready -> {
                            val article = state.article
                            // Split once, hoisted to the overlay scope: the
                            // header progress line needs the paragraph list
                            // before this branch renders. First paragraph
                            // becomes the lede, the rest breathes as
                            // separate blocks with section markers.
                            val paragraphs = articleParagraphs
                            val readingMinutes = remember(article.text) { estimateReadingTimeMinutes(article.text) }
                            // Hoisted handler: records the word/sentence for
                            // the contextual drawer, then the host lookup.
                            // Tap detection itself is unchanged (b33b785d).
                            val tap: (String, String) -> Unit = onReaderWordTapped
                            // Masthead: kicker + serif headline + honest source line.
                            // ReadingContext owns the editorial title block; the body
                            // below it is composed here for the drop cap and measure.
                            ReadingContext(
                                title = article.title,
                                kicker = articleKicker.takeIf { stageVisual == null },
                                showTitle = stageVisual == null,
                                kickerColor = accent,
                                sourceLine = listOfNotNull(
                                    state.resource.sourceName.takeIf { it.isNotBlank() },
                                    state.resource.publishedAt,
                                    "~$readingMinutes Min Lesezeit"
                                ).joinToString(" · ").ifBlank { null },
                                onWordTapped = tap,
                                bodyParagraphs = emptyList(),
                                titleStyle = titleStyle.copy(
                                    fontSize = titleStyle.fontSize * textScale,
                                    lineHeight = titleStyle.lineHeight * textScale
                                ),
                                wrapInStageSurface = false,
                                modifier = Modifier.testTag("article_masthead"),
                                headerExtra = {
                                    // Only real status survives under the
                                    // masthead: the reading time already lives
                                    // in the source line, and the words are
                                    // tappable without a pill saying so.
                                    if (state.fromCache) {
                                        Row(
                                            horizontalArrangement = Arrangement.spacedBy(DsSpace.sm)
                                        ) {
                                            DsPill(
                                                text = "Offline gespeichert",
                                                mood = DsMood.SECONDARY,
                                                modifier = Modifier.weight(1f, fill = false)
                                            )
                                        }
                                    }
                                    Text(
                                        text = article.noticeDe,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = palette.textSecondary,
                                        modifier = Modifier.testTag("article_notice")
                                    )
                                    // The opening photograph (publisher artwork or the
                                    // app's own, with its credit) is the full-bleed
                                    // stage above; the body never repeats it.
                                    // The publisher's own lead image may differ from the
                                    // resource hero; when it is the same, the credited
                                    // stage above already renders it — never duplicate.
                                    article.imageUrl?.takeIf { it != state.resource.imageUrl }?.let { imageUrl ->
                                        // The publisher's own lead image, shown
                                        // bare: the full-bleed stage above
                                        // already carries the credit, and the
                                        // image needs no caption explaining it.
                                        coil.compose.AsyncImage(
                                            model = imageUrl,
                                            contentDescription = "Titelbild des Originalartikels: ${article.title}",
                                            modifier = Modifier.fillMaxWidth()
                                        )
                                    }
                                }
                            )
                            // Immersion detail: the lede opens with a serif drop cap
                            // in the amber signal — the editorial signature of the
                            // reading stage. The initial stays tappable as the first
                            // word so no lookup target is lost from the lede.
                            val lede = paragraphs.firstOrNull()?.removePrefix("## ")
                            val ledeBody = lede?.drop(1).orEmpty()
                            if (lede != null && ledeBody.isNotEmpty()) {
                                val firstWord = lede.takeWhile { !it.isWhitespace() }
                                val ledeStyle = bodyStyle.copy(
                                    fontSize = bodyStyle.fontSize * 1.18f * textScale,
                                    lineHeight = bodyStyle.lineHeight * 1.15f * textScale,
                                    fontWeight = FontWeight.Medium
                                )
                                // 5 Dec 2026 (worker 3, audit D17): the separate drop-cap letter sat off the
                                // baseline of the lines beside it, so the lede is one continuous tappable text.
                                TappableGermanText(
                                    text = lede,
                                    onWordTapped = tap,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .onGloballyPositioned { recordParagraphBounds(0, it) }
                                        .testTag("article_lede"),
                                    style = ledeStyle,
                                    color = palette.textPrimary
                                )
                            }
                            // Annotated-reader flow: continuous prose, no card chrome.
                            // Each paragraph carries a thin margin rail (the annotation
                            // track) so the eye reads one column, not a stack of boxes.
                            // A paragraph that is a real section heading — "## "-marked
                            // by extraction, or a short standalone line — renders as a
                            // subhead instead: Spectral SemiBold one step above body,
                            // amber rule above it, words still tappable so a
                            // misclassified line loses no lookup target.
                            paragraphs.drop(1).forEachIndexed { index, paragraph ->
                                if (isSectionHeading(paragraph)) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .onGloballyPositioned { recordParagraphBounds(index + 1, it) },
                                        verticalArrangement = Arrangement.spacedBy(DsSpace.sm)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth(0.28f)
                                                .height(2.dp)
                                                .background(accent)
                                        )
                                        TappableGermanText(
                                            text = headingText(paragraph),
                                            onWordTapped = tap,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .semantics { heading() }
                                                .testTag("article_section_heading_$index"),
                                            style = MaterialTheme.typography.headlineSmall.copy(
                                                fontSize = MaterialTheme.typography.headlineSmall.fontSize * textScale,
                                                lineHeight = MaterialTheme.typography.headlineSmall.lineHeight * textScale
                                            ),
                                            color = palette.textPrimary
                                        )
                                    }
                                } else {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .onGloballyPositioned { recordParagraphBounds(index + 1, it) },
                                        horizontalArrangement = Arrangement.spacedBy(DsSpace.md)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .padding(top = 8.dp)
                                                .size(width = 3.dp, height = 44.dp)
                                                .background(accent.copy(alpha = 0.5f), RoundedCornerShape(palette.visualStyle.trackRadiusDp.dp))
                                        )
                                        TappableGermanText(
                                            text = paragraph,
                                            onWordTapped = tap,
                                            modifier = Modifier
                                                .weight(1f)
                                                .testTag("article_body_paragraph_$index"),
                                            style = bodyStyle.copy(
                                                fontSize = bodyStyle.fontSize * 1.06f * textScale,
                                                lineHeight = bodyStyle.lineHeight * 1.1f * textScale
                                            ),
                                            color = palette.textPrimary
                                        )
                                    }
                                    if (index == 0) {
                                        // Section marker between lede and body: a quiet rule,
                                        // not a heading — the text is the lesson.
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth(0.28f)
                                                .height(1.dp)
                                                .background(palette.textSecondary.copy(alpha = 0.35f))
                                        )
                                    }
                                }
                            }
                        }
                        ArticleReaderUiState.Idle -> Unit
                    }
}

@Composable
fun ArticleReaderOverlay(
    state: ArticleReaderUiState,
    wordLookupState: WordLookupUiState,
    titleStyle: androidx.compose.ui.text.TextStyle = DsArticleTitle,
    bodyStyle: androidx.compose.ui.text.TextStyle = DsReadingBody,
    onWordTapped: (String, String, String, String?) -> Unit,
    onSaveTappedWord: () -> Unit,
    onDismissWordSheet: () -> Unit,
    sentenceTranslationState: com.example.ui.components.SentenceTranslationUiState? = null,
    onTranslateSentence: (() -> Unit)? = null,
    onSpeakWord: ((String) -> Unit)? = null,
    onClose: () -> Unit,
    onOpenOriginal: (String) -> Unit,
    /** Optional host-supplied article reload. Never rendered as a dead button. */
    onRetry: (() -> Unit)? = null,
    onOpenSourceStory: ((String) -> Unit)? = null,
    /** Result of a gap exercise under the article: exercise, picked word, correct. Lets the host journal mistakes. */
    onExerciseAnswered: ((com.example.domain.engine.ArticleExercise, String, Boolean) -> Unit)? = null
) {
    if (state == ArticleReaderUiState.Idle) return
    // Paper mode (29 Nov 2026): light reading for the article only — the
    // rest of the app stays dark. Persisted across articles, like immersion;
    // the switch itself is instant, no animation.
    var paperMode by remember { mutableStateOf(false) }
    var paperModeLoaded by remember { mutableStateOf(false) }
    // Paper mode: a cream page needs dark status-bar icons; the dark theme
    // sets light ones, so flip them while paper is on and restore on
    // dispose. Instant — no animation. No-op under Robolectric (no
    // Activity window). GermanC1Theme owns the default; this only overrides
    // it for the reader's lifetime.
    val view = LocalView.current
    DisposableEffect(paperMode) {
        val window = (view.context as? Activity)?.window
        val controller = window?.let { WindowCompat.getInsetsController(it, view) }
        val wasLightStatusBars = controller?.isAppearanceLightStatusBars
        val wasLightNavBars = controller?.isAppearanceLightNavigationBars
        if (paperMode) {
            controller?.isAppearanceLightStatusBars = true
            controller?.isAppearanceLightNavigationBars = true
        }
        onDispose {
            if (wasLightStatusBars != null) controller?.isAppearanceLightStatusBars = wasLightStatusBars
            if (wasLightNavBars != null) controller?.isAppearanceLightNavigationBars = wasLightNavBars
        }
    }
    // The palette the whole overlay renders with: paper when the mode is on,
    // the dark stage palette otherwise. The Surface below also provides it
    // as LocalVibePalette, so the drawer, masthead, word sheet and pills —
    // which read the local, not this variable — follow it too.
    val palette = if (paperMode) paperVibePalette() else daylightNightPalette(LocalVibePalette.current)
    val accent = palette.accentFor(DsMood.PRIMARY)
    val readyState = state as? ArticleReaderUiState.Ready
    val articleKicker = readyState?.let { ready ->
        listOfNotNull(
            "ORIGINALTEXT",
            ready.resource.sourceName.takeIf { it.isNotBlank() }?.uppercase()
        ).joinToString(" · ")
    }
    // The photograph that opens the article, chosen once for the stage and the
    // masthead: publisher artwork when it is credited, otherwise the app's own.
    val stageVisual = readyState?.let { ready ->
        articleStageVisualFor(
            imageUrl = ready.resource.imageUrl,
            imageCreditDe = ready.resource.imageCreditDe,
            sourceName = ready.resource.sourceName,
            heroDomain = ready.resource.heroDomain
        )
    }
    // Article-scoped identity and DataStore must be declared before any load/save
    // effects that reference them. Kotlin local declarations are not forward-visible.
    val context = LocalContext.current
    // §13.1: bookmark + notes, persisted per article (DataStore).
    val articleKey = when (state) {
        is ArticleReaderUiState.Ready -> state.article.sourceUrl
        is ArticleReaderUiState.Failed -> state.resource.url
        else -> ""
    }
    val readerDataStore = context.readerDataStore
    val scope = rememberCoroutineScope()
    // §13.1: adjustable reading text size, persisted across reader entries.
    // The load gate prevents the initial 100% default from overwriting a saved
    // preference before DataStore has returned it.
    var textScale by remember { mutableStateOf(1f) }
    var textScaleLoaded by remember(articleKey) { mutableStateOf(false) }
    // Reader typography + comfort (1 Dec 2026, owner refs 4-5): named
    // typeface, line-height measure and a dim level, all persisted across
    // reading sessions like textScale.
    var readerFontChoice by remember { mutableStateOf("spectral") }
    var readerLineHeight by remember { mutableStateOf(1f) }
    var readerDim by remember { mutableStateOf(0f) }
    LaunchedEffect(articleKey) {
        val prefs = try {
            readerDataStore.data.first()
        } catch (error: IOException) {
            emptyPreferences()
        }
        textScale = (prefs[ReaderPrefs.textScale] ?: 1f).coerceIn(0.8f, 1.6f)
        readerFontChoice = prefs[ReaderPrefs.fontFamily] ?: "spectral"
        readerLineHeight = (prefs[ReaderPrefs.lineHeightScale] ?: 1f).coerceIn(0.9f, 1.4f)
        readerDim = (prefs[ReaderPrefs.dimLevel] ?: 0f).coerceIn(0f, 0.6f)
        textScaleLoaded = true
    }
    LaunchedEffect(textScale, textScaleLoaded) {
        if (textScaleLoaded) {
            readerDataStore.editQuietly {
                it[ReaderPrefs.textScale] = textScale.coerceIn(0.8f, 1.6f)
            }
        }
    }
    LaunchedEffect(readerFontChoice, readerLineHeight, readerDim, textScaleLoaded) {
        if (textScaleLoaded) {
            readerDataStore.editQuietly {
                it[ReaderPrefs.fontFamily] = readerFontChoice
                it[ReaderPrefs.lineHeightScale] = readerLineHeight.coerceIn(0.9f, 1.4f)
                it[ReaderPrefs.dimLevel] = readerDim.coerceIn(0f, 0.6f)
            }
        }
    }
    // Effective reading styles: chosen family + line-height measure applied
    // on top of the theme defaults; textScale still applies downstream.
    val readerFamily = when (readerFontChoice) {
        "jakarta" -> PlusJakartaSansFamily
        "grotesk" -> SpaceGroteskFamily
        else -> SpectralReadingFamily
    }
    // Jakarta/Grotesk ship a Regular cut only (A6): never synthesise faux bold for them.
    val readerTitleStyle = titleStyle.copy(
        fontFamily = readerFamily,
        fontSynthesis = androidx.compose.ui.text.font.FontSynthesis.None,
        lineHeight = titleStyle.lineHeight * readerLineHeight
    )
    val readerBodyStyle = bodyStyle.copy(
        fontFamily = readerFamily,
        fontSynthesis = androidx.compose.ui.text.font.FontSynthesis.None,
        lineHeight = bodyStyle.lineHeight * readerLineHeight
    )
    // Contextual drawer (§3.4): analysis beside the text, pulled out when
    // wanted and dismissed when not. The drawer never moves the article —
    // scroll state is untouched — so the reader returns to the same line.
    // The last tapped word/sentence survive the word sheet being dismissed,
    // so the analysis stays available after the sheet is gone.
    var contextDrawerOpen by remember { mutableStateOf(false) }
    var lastTappedWord by remember { mutableStateOf<String?>(null) }
    var lastTappedSentence by remember { mutableStateOf<String?>(null) }
    // One tap handler for the article body and the drawer sentence: records
    // the word + sentence for the drawer, then hands the lookup to the host.
    // Defined here (not in the Ready branch) so the drawer can re-tap words
    // in its sentence view through the same path. Arguments are identical
    // to the previous in-branch handler.
    val onReaderWordTapped: (String, String) -> Unit = { word, sentence ->
        lastTappedWord = word
        lastTappedSentence = sentence
        onWordTapped(word, sentence, readyState?.article?.title.orEmpty(), readyState?.article?.sourceUrl)
    }
    val scrollState = rememberScrollState()
    // Honest reading progress (experience direction §03, further move 9):
    // paragraphs read / total paragraphs from the real article — never a
    // synthesised percentage. A paragraph counts once it has been read
    // through, i.e. its bottom edge has scrolled past the top of the
    // viewport; reaching the end of the article counts the last paragraph,
    // and an article that fits on one screen counts whole. Section
    // headings ("## "-marked or short standalone lines) are structure, not
    // paragraphs, so they are in neither count. Bounds come from layout
    // (onGloballyPositioned), not from the scroll fraction: the scroll
    // fraction is what the old rail showed, and mapping it onto a count
    // would still be a synthesis.
    var scrollColumnCoords by remember { mutableStateOf<LayoutCoordinates?>(null) }
    var measureColumnCoords by remember { mutableStateOf<LayoutCoordinates?>(null) }
    // Paragraph bounds in measure-column coordinates: index in
    // articleParagraphs -> (top within the column, height). positionInParent
    // is scroll-independent, so these are written once per layout.
    val paragraphBounds = remember { mutableStateMapOf<Int, Pair<Float, Float>>() }
    val recordParagraphBounds: (Int, LayoutCoordinates) -> Unit = { index, coords ->
        val top = coords.positionInParent().y
        val height = coords.size.height.toFloat()
        val previous = paragraphBounds[index]
        if (previous == null || previous.first != top || previous.second != height) {
            paragraphBounds[index] = top to height
        }
    }
    // Hoisted out of the Ready branch: the header progress line needs the
    // paragraph list before the branch renders. Same split as before.
    val articleParagraphs = remember(readyState?.article?.text) {
        readyState?.article?.text
            ?.split(Regex("\n\\s*\n"))
            ?.map { it.trim() }
            ?.filter { it.isNotEmpty() }
            ?: emptyList()
    }
    // Body paragraphs only: the lede (index 0) is always a paragraph, the
    // rest count unless they are section headings.
    val bodyParagraphIndices = remember(articleParagraphs) {
        articleParagraphs.indices.filter { index ->
            index == 0 || !isSectionHeading(articleParagraphs[index])
        }
    }
    val totalParagraphs = bodyParagraphIndices.size
    // Top of the measure column inside the scroll content, in pixels.
    // positionInRoot moves with scrolling, so the scroll offset is added
    // back: the result is constant across scroll positions.
    val measureTopPx: Float? = run {
        val scrollCoords = scrollColumnCoords
        val measureCoords = measureColumnCoords
        if (scrollCoords == null || measureCoords == null) null
        else measureCoords.positionInRoot().y - scrollCoords.positionInRoot().y + scrollState.value
    }
    // Paragraphs read, in plain steps (no smart-cast chain across when
    // branches: each guard returns early, so `top` below is non-null).
    val paragraphsRead: Int = run {
        if (totalParagraphs == 0) return@run 0
        if (scrollState.maxValue > 0 && scrollState.value >= scrollState.maxValue) {
            return@run totalParagraphs
        }
        val top = measureTopPx ?: return@run 0
        if (scrollState.maxValue == 0) return@run totalParagraphs
        bodyParagraphIndices.count { index ->
            val bounds = paragraphBounds[index] ?: return@count false
            val bottomPx = top + bounds.first + bounds.second
            bottomPx <= scrollState.value
        }
    }
    // Return-to-reading (30 Nov 2026, Instinct): the scroll offset is kept
    // per article in DataStore, so leaving the reader for a word lookup, a
    // break or the Bibliothek and coming back lands on the same line. The
    // restore waits for the article body to be measured (maxValue > 0) and
    // clamps to the current content height; the save polls cheaply while the
    // reader is open and once more on close, so a process kill loses at most
    // about a second of scrolling.
    var positionRestored by remember(articleKey) { mutableStateOf(false) }
    LaunchedEffect(articleKey) {
        if (articleKey.isBlank()) return@LaunchedEffect
        // Word-source anchor (30 Nov 2026, Instinct): „Im Text öffnen“ lands on
        // the sentence the word was collected from; that exact context outranks
        // the saved reading position for this entry.
        val anchorSentence = readyState?.highlightSentence?.trim().orEmpty()
        if (anchorSentence.isNotEmpty()) {
            val wanted = anchorSentence.replace(Regex("\\s+"), " ").lowercase().take(120)
            val anchorIndex = articleParagraphs.indexOfFirst {
                it.replace(Regex("\\s+"), " ").lowercase().contains(wanted)
            }
            if (anchorIndex >= 0) {
                // Bounded wait: a paragraph that never reports its bounds (e.g.
                // a heading edge case) falls back to the saved reading position.
                val anchored = withTimeoutOrNull(2500) {
                    snapshotFlow { paragraphBounds[anchorIndex] }.first { it != null }
                    val bounds = paragraphBounds[anchorIndex]
                    val scrollCoords = scrollColumnCoords
                    val measureCoords = measureColumnCoords
                    if (bounds != null && scrollCoords != null && measureCoords != null) {
                        val top = measureCoords.positionInRoot().y -
                            scrollCoords.positionInRoot().y + scrollState.value
                        val target = (top + bounds.first - 24f).toInt().coerceIn(0, scrollState.maxValue)
                        scrollState.scrollTo(target)
                    }
                    true
                } == true
                if (anchored) {
                    positionRestored = true
                    return@LaunchedEffect
                }
            }
        }
        val saved = try {
            readerDataStore.data.first()[ReaderPrefs.scrollPosition(articleKey)] ?: 0
        } catch (error: IOException) {
            0
        }
        if (saved > 0) {
            snapshotFlow { scrollState.maxValue }.first { it > 0 }
            scrollState.scrollTo(saved.coerceAtMost(scrollState.maxValue))
        } else if (scrollState.value != 0) {
            // A different article was open before: its offset is not this
            // article's position, so start at the top before saving resumes.
            scrollState.scrollTo(0)
        }
        positionRestored = true
    }
    LaunchedEffect(articleKey) {
        if (articleKey.isBlank()) return@LaunchedEffect
        // 3 Dec 2026 (Instinct): was `while (true) { delay(1200); ... }`, an endless
        // timer that never lets Compose go idle (intermittent AppNotIdle hang in
        // ArticleReaderInteractionTest on shard 3). Now event-driven: nothing is
        // scheduled until the offset changes, then the settled value is saved
        // after 1.2 s (collectLatest restarts the wait on every new offset).
        // Never write before the restore ran (-1 is not saved).
        snapshotFlow { if (positionRestored) scrollState.value else -1 }
            .distinctUntilChanged()
            .collectLatest { value ->
                if (value < 0) return@collectLatest
                delay(1200)
                try {
                    readerDataStore.edit { it[ReaderPrefs.scrollPosition(articleKey)] = value }
                } catch (error: IOException) {
                    // 2 Dec 2026 (Instinct, audit F4): a failed write never hurts the
                    // reader, but it is logged and retried once so it can be diagnosed.
                    Log.w("ArticleReader", "Scroll position save failed, retrying once: ${error.message}")
                    delay(300)
                    try {
                        readerDataStore.edit { it[ReaderPrefs.scrollPosition(articleKey)] = value }
                    } catch (retryError: IOException) {
                        Log.w("ArticleReader", "Scroll position retry failed: ${retryError.message}")
                    }
                }
            }
    }
    DisposableEffect(articleKey) {
        onDispose {
            if (articleKey.isNotBlank()) {
                scope.launch {
                    try {
                        readerDataStore.edit { it[ReaderPrefs.scrollPosition(articleKey)] = scrollState.value }
                    } catch (error: IOException) {
                        // Same degradation as above; logged (audit F4, 2 Dec 2026, Instinct).
                        Log.w("ArticleReader", "Scroll position save on dispose failed: ${error.message}")
                    }
                }
            }
        }
    }
    // N-C-01: every direct read below is guarded against an unreadable
    // preferences file, so a corrupt DataStore degrades to defaults instead of
    // crashing the reader on open.
    LaunchedEffect(articleKey) {
        val prefs = try {
            readerDataStore.data.first()
        } catch (error: IOException) {
            emptyPreferences()
        }
        paperMode = prefs[ReaderPrefs.paperMode] ?: false
        paperModeLoaded = true
    }
    LaunchedEffect(paperMode, paperModeLoaded) {
        if (paperModeLoaded) {
            val value = paperMode
            readerDataStore.editQuietly { it[ReaderPrefs.paperMode] = value }
        }
    }
    var bookmarked by remember(articleKey) { mutableStateOf(false) }
    var notes by remember(articleKey) { mutableStateOf("") }
    // (Bug scan S-06, 29 Nov 2026.) The notes write effect used to fire
    // immediately with the reset value "" and could land its edit before
    // this load effect's data.first() returned — destroying the saved note.
    // The write is now gated on notesLoaded (same pattern as immersiveLoaded
    // below) and debounced instead of writing on every keystroke.
    var notesLoaded by remember(articleKey) { mutableStateOf(false) }
    LaunchedEffect(articleKey) {
        if (articleKey.isNotBlank()) {
            val prefs = try {
                readerDataStore.data.first()
            } catch (error: IOException) {
                emptyPreferences()
            }
            bookmarked = prefs[ReaderPrefs.bookmark(articleKey)] ?: false
            notes = prefs[ReaderPrefs.notes(articleKey)] ?: ""
            notesLoaded = true
        }
    }
    var showNotes by remember { mutableStateOf(false) }
    // Immersive reading mode (§13.2): one tap hides every control — header,
    // text-size row, bookmark/notes — leaving only the article and the progress
    // rail. Tap anywhere on the canvas to come back. Persisted across articles.
    var immersive by remember { mutableStateOf(false) }
    var immersiveLoaded by remember { mutableStateOf(false) }
    LaunchedEffect(articleKey) {
        immersive = try {
            readerDataStore.data.first()[ReaderPrefs.immersive] ?: false
        } catch (error: IOException) {
            false
        }
        immersiveLoaded = true
    }
    LaunchedEffect(immersive, immersiveLoaded) {
        if (immersiveLoaded) {
            val value = immersive
            readerDataStore.editQuietly { it[ReaderPrefs.immersive] = value }
        }
    }
    LaunchedEffect(notes, articleKey) {
        if (articleKey.isNotBlank() && notesLoaded) {
            // Debounce: the effect restarts on every keystroke and the
            // previous delay is cancelled, so only the settled text is saved.
            delay(500)
            val value = notes
            readerDataStore.editQuietly { it[ReaderPrefs.notes(articleKey)] = value }
        }
    }
    // The rail is the same hairline, but its fill is now the honest
    // paragraph count, not the scroll fraction: the old
    // scrollState.value / maxValue was a synthesised percentage wearing a
    // rail's clothes. The fill steps per paragraph read; the tween only
    // smooths the step. Reduced motion snaps to the actual position
    // instead of tweening.
    val progressFraction = if (totalParagraphs > 0) {
        (paragraphsRead.toFloat() / totalParagraphs).coerceIn(0f, 1f)
    } else 0f
    val shownProgress by animateFloatAsState(
        targetValue = progressFraction,
        animationSpec = tween<Float>(120),
        label = "article_progress"
    )

    // Paper mode reaches the components that read the palette from the
    // CompositionLocal (drawer, masthead, word sheet, pills) through this
    // provider; the overlay body itself uses `palette` above. The switch is
    // instant: a provided value just recomposes, and there is no colour
    // animation on this path (GermanC1Theme's accent cross-fade lives above
    // the reader and never sees it). The body is not re-indented — the
    // provider only adds one nesting level.
    // (CI build enabler, 1 Dec 2026, Instinct.) The chrome tree lives in a
    // nested composable so the Kotlin FIR data-flow analysis of
    // ArticleReaderOverlay stays within the 7 GB runner heap; behavior,
    // captures and call site are unchanged.
    val readerScope = rememberCoroutineScope()
    // Card grows into the cover (12 Dec 2026): the reader opens by scaling up from card size and fading in,
    // one finite spring, so a tapped story feels like it expands into the full screen.
    val growStatic = com.example.ui.theme.renderAnimationsStatic || !com.example.ui.ds.LocalSonareReveal.current
    val grow = remember { androidx.compose.animation.core.Animatable(if (growStatic) 1f else 0f) }
    LaunchedEffect(Unit) {
        if (!growStatic) grow.animateTo(1f, androidx.compose.animation.core.spring(dampingRatio = 0.86f, stiffness = 260f))
    }
    @Composable
    fun articleChrome() {
    CompositionLocalProvider(LocalVibePalette provides palette) {
    Surface(
        modifier = Modifier.fillMaxSize().graphicsLayer {
            val g = grow.value
            scaleX = 0.94f + 0.06f * g
            scaleY = 0.94f + 0.06f * g
            alpha = (g * 1.4f).coerceIn(0f, 1f)
            shape = androidx.compose.foundation.shape.RoundedCornerShape(((1f - g) * 28f).dp)
            clip = g < 1f
        },
        color = palette.canvasBg
    ) {
        // Box so the contextual drawer can overlay the article without
        // touching its scroll state: opening or closing the drawer never
        // moves the reader's line.
        Box(modifier = Modifier.fillMaxSize()) {
        // Dark reading: the article photo is the fixed backdrop and the cover sits on it (12 Dec 2026).
        val darkReader = palette.canvasBg.luminance() < 0.2f
        val backdropBehind = darkReader && readyState != null && stageVisual != null
        val coverPx = with(LocalDensity.current) { (LocalConfiguration.current.screenHeightDp * 0.9f).dp.toPx() }
        if (backdropBehind && readyState != null && stageVisual != null) {
            ArticleFixedBackdrop(
                visual = stageVisual,
                fallbackHero = editorialHeroFor(readyState.resource.sourceName, readyState.resource.heroDomain),
                veil = { (scrollState.value / coverPx).coerceIn(0f, 1f) },
                base = palette.canvasBg
            )
        }
        Column(modifier = Modifier.fillMaxSize()) {
            // Hairline reading progress: the only control that survives immersion.
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(2.dp)
                    .background(palette.elevatedSurface)
                    .testTag("article_progress_track")
                    .semantics {
                        // Honest range: paragraphs read out of total
                        // paragraphs, not a 0..1 scroll fraction.
                        if (totalParagraphs > 0) {
                            progressBarRangeInfo = ProgressBarRangeInfo(
                                paragraphsRead.toFloat(),
                                0f..totalParagraphs.toFloat()
                            )
                        }
                    }
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(shownProgress)
                        .height(2.dp)
                        .background(accent)
                        .testTag("article_progress_fill")
                )
            }
            if (!immersive) {
                ArticleReaderHeader(
                    state = state,
                    readyState = readyState,
                    palette = palette,
                    paragraphsRead = paragraphsRead,
                    totalParagraphs = totalParagraphs,
                    onClose = onClose,
                    onOpenContextDrawer = { contextDrawerOpen = true },
                    onOpenOriginal = onOpenOriginal,
                    onOpenSourceStory = onOpenSourceStory
                )
            }
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(scrollState)
                    .testTag("article_scroll")
                    .onGloballyPositioned { scrollColumnCoords = it }
                    .let { base ->
                        if (immersive) base.pointerInput(Unit) {
                            detectTapGestures(onTap = { immersive = false })
                        } else base
                    }
            ) {
                // Full-bleed opening stage: the photograph runs edge to edge and
                // the headline sits on it, above the text measure.
                if (readyState != null && stageVisual != null) {
                    ArticleOpeningStage(
                        title = readyState.article.title,
                        kicker = articleKicker.orEmpty(),
                        titleStyle = readerTitleStyle.copy(
                            fontSize = readerTitleStyle.fontSize * textScale,
                            lineHeight = readerTitleStyle.lineHeight * textScale
                        ),
                        visual = stageVisual,
                        fallbackHero = editorialHeroFor(
                            readyState.resource.sourceName,
                            readyState.resource.heroDomain
                        ),
                        backdropBehind = backdropBehind,
                        dateLine = listOfNotNull(
                            readyState.resource.publishedAt?.takeIf { it.isNotBlank() },
                            readyState.resource.sourceName.takeIf { it.isNotBlank() }
                        ).joinToString(" · ").ifBlank { null },
                        lede = articleParagraphs.firstOrNull()?.removePrefix("## ")?.let(::firstSentenceOf),
                        onRead = if (backdropBehind) ({
                            readerScope.launch { scrollState.animateScrollTo((coverPx * 0.92f).toInt()) }
                        }) else null
                    )
                }
                // Editorial measure: a capped, centred column. At 840 dp the
                // surrounding space is intentional; at 320 dp nothing clips.
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 680.dp)
                        .align(Alignment.CenterHorizontally)
                        .padding(horizontal = DsSpace.screenX)
                        .padding(top = DsSpace.xl, bottom = 64.dp)
                        .onGloballyPositioned { measureColumnCoords = it },
                    verticalArrangement = Arrangement.spacedBy(DsSpace.xl)
                ) {
                    if (state is ArticleReaderUiState.Ready) {
                        TextLevelLabel(articleParagraphs.joinToString("\n"), color = palette.textSecondary)
                    }
                    ArticleReaderBody(
                        state = state,
                        textScale = textScale,
                        articleParagraphs = articleParagraphs,
                        stageVisual = stageVisual,
                        articleKicker = articleKicker,
                        recordParagraphBounds = recordParagraphBounds,
                        palette = palette,
                        titleStyle = readerTitleStyle,
                        bodyStyle = readerBodyStyle,
                        onWordTapped = onWordTapped,
                        onReaderWordTapped = onReaderWordTapped,
                        onOpenOriginal = onOpenOriginal,
                        onRetry = onRetry
                    )
                    if (state is ArticleReaderUiState.Ready) {
                        ArticleExercisesSection(
                            paragraphs = articleParagraphs,
                            seedKey = state.resource.id,
                            onAnswered = onExerciseAnswered
                        )
                        ArticleWordsSection(
                            paragraphs = articleParagraphs,
                            seedKey = state.resource.id,
                            onLookup = onReaderWordTapped
                        )
                    }
                }
            }
        }
            // Contextual drawer (§3.4): vocabulary, sentence and reading
            // tools beside the text. The word sheet above stays the tap
            // target; the drawer is where the analysis lives on after the
            // sheet is dismissed.
            // Dim comfort layer (1 Dec 2026, owner ref 5): a plain overlay
            // without pointer input — it darkens visually and lets every
            // touch fall through to the article. Sits under the drawer.
            if (readerDim > 0f) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(androidx.compose.ui.graphics.Color.Black.copy(alpha = readerDim))
                )
            }
            ArticleContextDrawer(
                open = contextDrawerOpen,
                wordLookupState = wordLookupState,
                lastWord = lastTappedWord,
                lastSentence = lastTappedSentence,
                textScale = textScale,
                onTextScaleChange = { textScale = it },
                fontChoice = readerFontChoice,
                onFontChoiceChange = { readerFontChoice = it },
                lineHeightScale = readerLineHeight,
                onLineHeightScaleChange = { readerLineHeight = it },
                dimLevel = readerDim,
                onDimLevelChange = { readerDim = it },
                bookmarked = bookmarked,
                onBookmarkToggle = {
                    bookmarked = !bookmarked
                    val value = bookmarked
                    scope.launch {
                        readerDataStore.editQuietly { it[ReaderPrefs.bookmark(articleKey)] = value }
                    }
                },
                showNotes = showNotes,
                onToggleNotes = { showNotes = !showNotes },
                notes = notes,
                onNotesChange = { notes = it },
                immersive = immersive,
                onToggleImmersive = { immersive = !immersive },
                paperMode = paperMode,
                onTogglePaperMode = { paperMode = !paperMode },
                sentenceTranslationState = sentenceTranslationState,
                onTranslateSentence = onTranslateSentence,
                onSpeakWord = onSpeakWord,
                onSaveTappedWord = onSaveTappedWord,
                onWordTapped = onReaderWordTapped,
                onClose = { contextDrawerOpen = false }
            )
        }
        WordMeaningSheet(
            state = wordLookupState,
            onSave = onSaveTappedWord,
            onDismiss = onDismissWordSheet,
            sentenceTranslationState = sentenceTranslationState,
            onTranslateSentence = onTranslateSentence,
            onSpeakWord = onSpeakWord,
            // (Bug scan P2-18, 29 Nov 2026.) The sheet offers "Erneut
            // versuchen" on a failed lookup when the call site supplies
            // onRetry (Lane B). Re-run the lookup for the failed word
            // in its sentence — the word comes from the Failed state
            // itself, the sentence from the last tap (the two are
            // always recorded together by onReaderWordTapped).
            onRetry = (wordLookupState as? WordLookupUiState.Failed)?.let { failed ->
                lastTappedSentence?.let { sentence ->
                    { onReaderWordTapped(failed.word, sentence) }
                }
            }
        )
    }
    }
    }
    articleChrome()
}

/**
 * In-article section headings: two tiers, both decided per paragraph, both
 * opt-in by passing every gate — nothing here re-styles a normal paragraph
 * except a short punctuation-less line (see looksLikeHeading).
 *
 * Tier A (exact): extraction marks real h2/h3 blocks with a "## " prefix
 * (NativeArticleRepository.parse, HTML path only). Tier B (heuristic): a
 * short standalone line with no terminal punctuation, for the ld+json
 * articleBody path and legacy cached bodies, which carry no heading markup.
 * The lede (paragraph 0) is never a heading: only the drop(1) loop calls
 * isSectionHeading.
 */
enum class ReaderGlyph { None, Minus, Plus }

/**
 * Reader action: a flat tonal 48 dp pill, single line, never truncated (5 Dec 2026, worker 4,
 * UNCOMPILED). Night chrome gets a soft white tint; onLight (paper/failed state) a soft dark
 * tint. Minus/Plus glyphs are drawn as bars so they never depend on font glyph coverage.
 * Same call shape and test tags as before; [description] only overrides the spoken label.
 */
@Composable
private fun DsGhostAction(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    testTag: String? = null,
    onLight: Boolean = false,
    description: String? = null,
    glyph: ReaderGlyph = ReaderGlyph.None
) {
    val fg = if (onLight) Color(0xFF1B2333) else Color.White.copy(alpha = 0.94f)
    val bg = if (onLight) Color(0xFF1B2333).copy(alpha = 0.08f) else Color.White.copy(alpha = 0.10f)
    Box(
        modifier = modifier
            .heightIn(min = 48.dp)
            .clip(DsShape.pill)
            .background(bg)
            .clickable(role = androidx.compose.ui.semantics.Role.Button, onClick = onClick)
            .then(if (testTag != null) Modifier.testTag(testTag) else Modifier)
            .then(
                if (description != null || glyph != ReaderGlyph.None)
                    Modifier.semantics {
                        contentDescription = description
                            ?: if (glyph == ReaderGlyph.Plus) "Mehr" else "Weniger"
                    }
                else Modifier
            )
            .padding(horizontal = 12.dp),
        contentAlignment = Alignment.Center
    ) {
        if (glyph == ReaderGlyph.None) {
            Text(
                text = text,
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                color = fg,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Clip
            )
        } else {
            Box(Modifier.width(14.dp).height(2.dp).background(fg))
            if (glyph == ReaderGlyph.Plus) Box(Modifier.width(2.dp).height(14.dp).background(fg))
        }
    }
}

internal fun isMarkedHeading(paragraph: String): Boolean = paragraph.startsWith("## ")

internal fun looksLikeHeading(paragraph: String): Boolean {
    val line = paragraph.trim()
    if (line.contains('\n')) return false
    if (line.length < 3 || line.length > 60) return false
    val words = line.split(Regex("\\s+"))
    if (words.size < 2 || words.size > 10) return false
    if (line.last() in ".!?:;,") return false
    if (". " in line) return false
    if (!line.any { it.isLetter() }) return false
    return true
}

internal fun isSectionHeading(paragraph: String): Boolean =
    isMarkedHeading(paragraph) || looksLikeHeading(paragraph)

/** Heading display text: the "## " marker never reaches the screen. */
internal fun headingText(paragraph: String): String = paragraph.removePrefix("## ").trim()

/** Kicker label for a drawer section: the word sheet's amber-rail motif. */
@Composable
private fun DrawerSectionLabel(text: String) {
    val palette = LocalVibePalette.current
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(DsSpace.sm)
    ) {
        Box(
            modifier = Modifier
                .width(3.dp)
                .height(14.dp)
                .clip(RoundedCornerShape(palette.visualStyle.trackRadiusDp.dp))
                .background(palette.accentFor(DsMood.PRIMARY))
        )
        Text(
            text = text.uppercase(),
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
            color = palette.textSecondary
        )
    }
}

/**
 * Contextual drawer (§3.4): vocabulary, sentence and reading tools beside
 * the text — pulled out when wanted, dismissed when not. An end-anchored
 * panel over the article, never a navigation away from it: the article's
 * scroll state is untouched, so the reader returns to the same line.
 *
 * What it shows is only what the app actually knows — no invented analysis:
 * - Wortschatz: the current word lookup (same state as the word sheet).
 * - Satz: the sentence of the last tapped word, words still tappable, the
 *   tapped word highlighted, with the host-owned sentence translation.
 *   There is no grammar-analysis backend in the app, so no grammar verdict
 *   is shown; the register pill on the looked-up word is the grammatical
 *   information the lookup actually carries.
 * - Lesen: the reader tools that used to fill the persistent toolbar
 *   (text size, bookmark, notes, immersion) — same behaviour, same tags.
 */
@Composable
private fun DrawerWortschatzSection(
    wordLookupState: WordLookupUiState,
    onSpeakWord: ((String) -> Unit)?,
    onSaveTappedWord: () -> Unit,
    palette: VibePalette
) {
                    DrawerSectionLabel("Wortschatz")
                    when (val lookup = wordLookupState) {
                        is WordLookupUiState.Ready -> {
                            val meaning = lookup.meaning
                            Text(
                                text = meaning.lemma,
                                style = DsArticleTitle,
                                color = palette.textPrimary
                            )
                            Text(
                                text = meaning.translation,
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = palette.accentFor(DsMood.PRIMARY)
                            )
                            Text(
                                text = meaning.meaningDe,
                                style = MaterialTheme.typography.bodyMedium,
                                color = palette.textPrimary
                            )
                            // §03 level note, same as the word sheet: the
                            // register as its own line, not a pill.
                            RegisterNoteSection(meaning.registerDe)
                            if (meaning.exampleDe.isNotBlank()) {
                                Text(
                                    text = meaning.exampleDe,
                                    style = DsReadingBody.copy(fontSize = DsReadingBody.fontSize * 0.9f),
                                    color = palette.textPrimary
                                )
                            }
                            // §03 collocations from the bank, same lookup as
                            // the word sheet; nothing renders when the bank
                            // holds nothing for the word.
                            CollocationListSection(rememberCollocationsFor(meaning.lemma))
                            if (onSpeakWord != null) {
                                Box(Modifier.clickable { onSpeakWord(meaning.lemma) }) {
                                    DsPill(text = "🔊 Wort anhören", mood = DsMood.NEUTRAL)
                                }
                            }
                            if (lookup.saved) {
                                DsPill(text = "In deinem Wortschatz ✓", mood = DsMood.SUCCESS)
                            } else {
                                DsGhostAction(
                                    text = "Zu meinem Wortschatz",
                                    onClick = onSaveTappedWord,
                                    modifier = Modifier.heightIn(min = 48.dp),
                                    testTag = "article_context_save_word_btn"
                                )
                            }
                        }
                        is WordLookupUiState.Loading -> {
                            Text(
                                text = "„${lookup.word}“ wird erklärt …",
                                style = MaterialTheme.typography.bodyMedium,
                                color = palette.textSecondary
                            )
                        }
                        is WordLookupUiState.Failed -> {
                            Text(
                                text = lookup.word,
                                style = DsArticleTitle,
                                color = palette.textPrimary
                            )
                            Text(
                                text = lookup.message,
                                style = MaterialTheme.typography.bodyMedium,
                                color = palette.textSecondary
                            )
                        }
                        // Idle shows nothing: the drawer opens onto the
                        // lookup, not onto a paragraph about the drawer.
                        // The words in the article are the instruction.
                        WordLookupUiState.Idle -> Unit
                    }
                    // Satz — the tapped sentence, words still tappable, the
                    // tapped word highlighted; translation on demand, never
                    // auto-fetched (same host-owned state as the sheet).
}

@Composable
private fun DrawerSatzSection(
    lastWord: String?,
    lastSentence: String?,
    sentenceTranslationState: com.example.ui.components.SentenceTranslationUiState?,
    onTranslateSentence: (() -> Unit)?,
    onWordTapped: (String, String) -> Unit,
    palette: VibePalette
) {
                    DrawerSectionLabel("Satz")
                    if (lastSentence != null) {
                        TappableGermanText(
                            text = lastSentence,
                            onWordTapped = onWordTapped,
                            highlightedWords = listOfNotNull(lastWord),
                            modifier = Modifier.testTag("article_context_sentence"),
                            style = DsReadingBody.copy(fontSize = DsReadingBody.fontSize * 0.95f),
                            color = palette.textPrimary
                        )
                        if (sentenceTranslationState != null && onTranslateSentence != null) {
                            when (val ts = sentenceTranslationState) {
                                null -> Unit
                                is com.example.ui.components.SentenceTranslationUiState.Hidden -> {
                                    Box(Modifier.clickable { onTranslateSentence() }) {
                                        DsPill(text = "Satz übersetzen", mood = DsMood.NEUTRAL)
                                    }
                                }
                                is com.example.ui.components.SentenceTranslationUiState.Loading -> {
                                    Text(
                                        text = "Wird übersetzt …",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = palette.textSecondary
                                    )
                                }
                                is com.example.ui.components.SentenceTranslationUiState.Ready -> {
                                    Text(
                                        text = ts.translation,
                                        style = DsReadingBody.copy(fontSize = DsReadingBody.fontSize * 0.9f),
                                        color = palette.accentFor(DsMood.PRIMARY)
                                    )
                                }
                                is com.example.ui.components.SentenceTranslationUiState.Failed -> {
                                    Text(
                                        text = ts.messageDe,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = palette.textSecondary
                                    )
                                    Box(Modifier.clickable { onTranslateSentence() }) {
                                        DsPill(text = "Erneut versuchen", mood = DsMood.NEUTRAL)
                                    }
                                }
                            }
                        }
                    }
                    // Lesen — the reader tools, moved out of the persistent
                    // toolbar. Same behaviour and test tags as before.
}

@Composable
private fun DrawerLesenSection(
    textScale: Float,
    onTextScaleChange: (Float) -> Unit,
    fontChoice: String = "spectral",
    onFontChoiceChange: (String) -> Unit = {},
    lineHeightScale: Float = 1f,
    onLineHeightScaleChange: (Float) -> Unit = {},
    dimLevel: Float = 0f,
    onDimLevelChange: (Float) -> Unit = {},
    bookmarked: Boolean,
    onBookmarkToggle: () -> Unit,
    showNotes: Boolean,
    onToggleNotes: () -> Unit,
    immersive: Boolean,
    onToggleImmersive: () -> Unit,
    paperMode: Boolean,
    onTogglePaperMode: () -> Unit,
    onClose: () -> Unit,
    palette: VibePalette
) {
                    DrawerSectionLabel("Lesen")
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(DsSpace.sm)
                    ) {
                        Text(
                            text = "Schriftgröße",
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.textSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        DsGhostAction(
                            text = "A−",
                            onClick = { onTextScaleChange((textScale - 0.1f).coerceAtLeast(0.8f)) },
                            modifier = Modifier
                                .width(48.dp)
                                .heightIn(min = 48.dp),
                            testTag = "article_font_decrease_btn"
                        )
                        Text(
                            text = "${(textScale * 100).toInt()}%",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = palette.textPrimary,
                            modifier = Modifier.testTag("article_font_scale_label")
                        )
                        DsGhostAction(
                            text = "A+",
                            onClick = { onTextScaleChange((textScale + 0.1f).coerceAtMost(1.6f)) },
                            modifier = Modifier
                                .width(48.dp)
                                .heightIn(min = 48.dp),
                            testTag = "article_font_increase_btn"
                        )
                    }
                    // Typeface + measure + dim (1 Dec 2026, owner refs 4-5:
                    // the reading settings panel carries a named font picker,
                    // spacing and a dim control, like the reference readers).
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(DsSpace.xs)
                    ) {
                        Text(
                            text = "Schriftart",
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.textSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        listOf("spectral" to "Serif", "jakarta" to "Jakarta", "grotesk" to "Grotesk").forEach { (key, label) ->
                            com.example.ui.ds.DsChip(
                                text = label,
                                selected = fontChoice == key,
                                onClick = { onFontChoiceChange(key) },
                                modifier = Modifier.heightIn(min = 48.dp),
                                tag = "article_font_family_" + key + "_btn"
                            )
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(DsSpace.xs)
                    ) {
                        Text(
                            text = "Zeilenabstand",
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.textSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        listOf(0.9f to "Eng", 1f to "Normal", 1.25f to "Weit").forEach { (value, label) ->
                            com.example.ui.ds.DsChip(
                                text = label,
                                selected = kotlin.math.abs(lineHeightScale - value) < 0.01f,
                                onClick = { onLineHeightScaleChange(value) },
                                modifier = Modifier.heightIn(min = 48.dp),
                                tag = "article_line_height_" + label.lowercase() + "_btn"
                            )
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(DsSpace.sm)
                    ) {
                        Text(
                            text = "Dimmen",
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.textSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        DsGhostAction(
                            text = "",
                            glyph = ReaderGlyph.Minus,
                            onClick = { onDimLevelChange((dimLevel - 0.1f).coerceAtLeast(0f)) },
                            modifier = Modifier
                                .width(48.dp)
                                .heightIn(min = 48.dp),
                            testTag = "article_dim_decrease_btn"
                        )
                        Text(
                            text = (dimLevel * 100).toInt().toString() + "%",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = palette.textPrimary,
                            modifier = Modifier.testTag("article_dim_label")
                        )
                        DsGhostAction(
                            text = "",
                            glyph = ReaderGlyph.Plus,
                            onClick = { onDimLevelChange((dimLevel + 0.1f).coerceAtMost(0.6f)) },
                            modifier = Modifier
                                .width(48.dp)
                                .heightIn(min = 48.dp),
                            testTag = "article_dim_increase_btn"
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(DsSpace.sm)
                    ) {
                        com.example.ui.ds.DsChip(
                            text = if (bookmarked) "★ Gespeichert" else "☆ Merken",
                            selected = bookmarked,
                            onClick = onBookmarkToggle,
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                            tag = "article_bookmark_btn"
                        )
                        com.example.ui.ds.DsChip(
                            text = if (showNotes) "Notizen aus" else "Notizen",
                            selected = showNotes,
                            onClick = onToggleNotes,
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                            tag = "article_notes_btn"
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(DsSpace.sm)
                    ) {
                        com.example.ui.ds.DsChip(
                            text = if (immersive) "Immersiv aus" else "Immersiv",
                            selected = immersive,
                            onClick = {
                                // Immersion hides the header, so the drawer closes
                                // with it: one tap, one mode, no stranded panel.
                                onClose()
                                onToggleImmersive()
                            },
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                            tag = "article_immersive_btn"
                        )
                        // Paper mode: light reading for the article only. It hides
                        // nothing, so the drawer stays open.
                        com.example.ui.ds.DsChip(
                            text = if (paperMode) "Papier aus" else "Papier",
                            selected = paperMode,
                            onClick = onTogglePaperMode,
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                            tag = "article_paper_mode_btn"
                        )
                    }
}

@Composable
internal fun ArticleContextDrawer(
    open: Boolean,
    wordLookupState: WordLookupUiState,
    lastWord: String?,
    lastSentence: String?,
    textScale: Float,
    onTextScaleChange: (Float) -> Unit,
    fontChoice: String = "spectral",
    onFontChoiceChange: (String) -> Unit = {},
    lineHeightScale: Float = 1f,
    onLineHeightScaleChange: (Float) -> Unit = {},
    dimLevel: Float = 0f,
    onDimLevelChange: (Float) -> Unit = {},
    bookmarked: Boolean,
    onBookmarkToggle: () -> Unit,
    showNotes: Boolean,
    onToggleNotes: () -> Unit,
    notes: String,
    onNotesChange: (String) -> Unit,
    immersive: Boolean,
    onToggleImmersive: () -> Unit,
    paperMode: Boolean,
    onTogglePaperMode: () -> Unit,
    sentenceTranslationState: com.example.ui.components.SentenceTranslationUiState?,
    onTranslateSentence: (() -> Unit)?,
    onSpeakWord: ((String) -> Unit)?,
    onSaveTappedWord: () -> Unit,
    onWordTapped: (String, String) -> Unit,
    onClose: () -> Unit
) {
    val palette = daylightNightPalette(LocalVibePalette.current)
    // Read once per function (§5.3): the slide collapses to a jump under
    // reduced motion; the scrim fades only when motion is allowed.
    val slideSpec = tween<IntOffset>(220)
    val fadeSpec = tween<Float>(180)
    AnimatedVisibility(
        visible = open,
        enter = fadeIn(animationSpec = fadeSpec) +
            slideInHorizontally(initialOffsetX = { it }, animationSpec = slideSpec),
        exit = fadeOut(animationSpec = fadeSpec) +
            slideOutHorizontally(targetOffsetX = { it }, animationSpec = slideSpec)
    ) {
        DaylightNightScope {
        Box(modifier = Modifier.fillMaxSize()) {
            // Dismiss scrim: a plain dim, not a decorative wash.
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.45f))
                    .clickable { onClose() }
            )
            Box(
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .fillMaxHeight()
                    .fillMaxWidth(0.88f)
                    .widthIn(max = 360.dp)
                    .background(com.example.ui.ds.DaylightColors.Night.copy(alpha = 0.94f))
                    .testTag("article_context_drawer")
            ) {
                // Settings sit on the plain night panel; the decorative masthead photo is gone
                // (5 Dec 2026, worker 4, UNCOMPILED).
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = DsSpace.screenX, vertical = DsSpace.xl),
                    verticalArrangement = Arrangement.spacedBy(DsSpace.md)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(DsSpace.sm)
                    ) {
                        Text(
                            text = "KONTEXT",
                            style = com.example.ui.ds.DaylightLabel,
                            color = palette.textSecondary,
                            modifier = Modifier.weight(1f)
                        )
                        DsGhostAction(
                            text = "Schließen",
                            onClick = onClose,
                            modifier = Modifier.widthIn(min = 112.dp).heightIn(min = 48.dp),
                            testTag = "article_context_close_btn"
                        )
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(1.dp)
                            .background(palette.textSecondary.copy(alpha = 0.18f))
                    )
                    // Wortschatz — the current lookup, same state as the sheet.
                    DrawerWortschatzSection(
                        wordLookupState = wordLookupState,
                        onSpeakWord = onSpeakWord,
                        onSaveTappedWord = onSaveTappedWord,
                        palette = palette
                    )
                    DrawerSatzSection(
                        lastWord = lastWord,
                        lastSentence = lastSentence,
                        sentenceTranslationState = sentenceTranslationState,
                        onTranslateSentence = onTranslateSentence,
                        onWordTapped = onWordTapped,
                        palette = palette
                    )
                    DrawerLesenSection(
                        textScale = textScale,
                        onTextScaleChange = onTextScaleChange,
                        fontChoice = fontChoice,
                        onFontChoiceChange = onFontChoiceChange,
                        lineHeightScale = lineHeightScale,
                        onLineHeightScaleChange = onLineHeightScaleChange,
                        dimLevel = dimLevel,
                        onDimLevelChange = onDimLevelChange,
                        bookmarked = bookmarked,
                        onBookmarkToggle = onBookmarkToggle,
                        showNotes = showNotes,
                        onToggleNotes = onToggleNotes,
                        immersive = immersive,
                        onToggleImmersive = onToggleImmersive,
                        paperMode = paperMode,
                        onTogglePaperMode = onTogglePaperMode,
                        onClose = onClose,
                        palette = palette
                    )
                    if (showNotes) {
                        OutlinedTextField(
                            value = notes,
                            onValueChange = onNotesChange,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("article_notes_field"),
                            label = { Text("Deine Notizen zu diesem Artikel") },
                            minLines = 2,
                            // Palette-driven field colours: in dark mode these
                            // are exactly the Material defaults (via
                            // GermanC1Theme's colorScheme), so nothing changes
                            // there; on paper they keep typed notes legible
                            // instead of rendering light scheme text on cream.
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedTextColor = palette.textPrimary,
                                unfocusedTextColor = palette.textPrimary,
                                focusedLabelColor = palette.primaryAccent,
                                unfocusedLabelColor = palette.textSecondary,
                                cursorColor = palette.primaryAccent,
                                focusedBorderColor = palette.primaryAccent,
                                unfocusedBorderColor = palette.borderStroke
                            )
                        )
                    }
                }
            }
        }
    }
        }
}

/**
 * Bug sweep 8 Dec 2026: reader preference writes (text size, paper mode, immersive, notes,
 * bookmark) were unguarded, so an IOException from a full disk or corrupt store crashed the
 * reader. A failed write now only logs; the in-memory state stays as the learner set it.
 */
private suspend fun androidx.datastore.core.DataStore<androidx.datastore.preferences.core.Preferences>.editQuietly(
    block: (androidx.datastore.preferences.core.MutablePreferences) -> Unit
) {
    try {
        edit { block(it) }
    } catch (error: IOException) {
        Log.w("ArticleReader", "Preference write failed: ${error.message}")
        com.example.diagnostics.ErrorLog.record("ArticleReader", "Preference write failed", error)
    }
}


/** First sentence of a paragraph for the cover lede (at most ~160 chars, cut on a word). */
internal fun firstSentenceOf(paragraph: String): String {
    val end = Regex("[.!?](\\s|$)").find(paragraph)?.range?.first?.plus(1) ?: paragraph.length
    val sentence = paragraph.substring(0, end).trim()
    return if (sentence.length <= 160) sentence else sentence.take(157).substringBeforeLast(' ') + " …"
}
