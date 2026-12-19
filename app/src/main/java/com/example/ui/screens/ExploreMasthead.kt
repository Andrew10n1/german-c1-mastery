package com.example.ui.screens

import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.input.ImeAction

import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.updateTransition
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.offset
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.platform.LocalDensity
import com.example.ui.theme.renderAnimationsStatic
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.Alignment
import androidx.compose.ui.BiasAlignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.selected as roomSelected
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.components.ThemeIcon
import com.example.ui.ds.DaylightPlaces
import com.example.ui.ds.daylightSerif
import com.example.ui.icons.AppIcon

/** Cover index wording: verbs, like a magazine contents page (the tab row below keeps the nouns). */
internal fun exploreCoverWord(tab: ExploreTab): String = when (tab) {
    ExploreTab.MAGAZIN -> "Blättern"
    ExploreTab.ARTIKEL -> "Lesen"
    ExploreTab.VIDEOS -> "Sehen"
    ExploreTab.PODCASTS -> "Hören"
    ExploreTab.ABGESCHLOSSEN -> "Erledigt"
}

/**
 * Entdecken cover (editorial rebuild, 12 Dec 2026, owner reference "Mockups v2"): a full-bleed
 * photograph the height of a magazine cover, the issue number as a giant ghost numeral, and the
 * rooms as a stacked contents index in heavy display type with their counts. Tapping a room picks
 * its tab. The search button stays top right. No hard-coded status-bar offset.
 */
@Composable
internal fun ExploreHero(
    isLoading: Boolean,
    onRefresh: () -> Unit,
    modifier: Modifier = Modifier,
    searchOpen: Boolean = false,
    searchQuery: String = "",
    onToggleSearch: () -> Unit = {},
    onSearchQuery: (String) -> Unit = {},
    counts: Map<ExploreTab, Int> = emptyMap(),
    selected: ExploreTab? = null,
    onSelectRoom: (ExploreTab) -> Unit = {},
    editorialScrollOffsetPx: () -> Int = { 0 }
) {
    val world = LocalEditorialCityFrame.current
    val issue = remember { java.util.Calendar.getInstance().get(java.util.Calendar.DAY_OF_MONTH) }
    val density = LocalDensity.current
    val largeText = density.fontScale > 1.2f
    val coverHeight = if (counts.isEmpty()) 220.dp else if (largeText) 580.dp else 540.dp
    val heightPx = with(density) { coverHeight.toPx() }
    val perspectiveCameraPx = with(density) { 1800.dp.toPx() }
    val staticFrame = renderAnimationsStatic || !com.example.ui.ds.LocalSonareReveal.current
    // Read scrolling in each graphics layer; the room index and buttons never remeasure or move relative to the cover.
    fun depth() = ExploreEditorialDepth.at(editorialScrollOffsetPx().toFloat(), heightPx, staticFrame)
    val composition = updateTransition(selected, label = "entdecken_room_camera")
    val roomSpec = tween<Float>(if (staticFrame) 0 else 340, easing = com.example.ui.ds.SonareMotion.EaseEnter)
    val cameraX by composition.animateFloat(transitionSpec = { roomSpec }, label = "room_framing_x") { ExploreEditorialRoomFrame.at(it?.ordinal).xFraction }
    val cameraY by composition.animateFloat(transitionSpec = { roomSpec }, label = "room_framing_y") { ExploreEditorialRoomFrame.at(it?.ordinal).yFraction }
    val cameraZoom by composition.animateFloat(transitionSpec = { roomSpec }, label = "room_framing_zoom") { ExploreEditorialRoomFrame.at(it?.ordinal).zoom }
    val cameraAngle by composition.animateFloat(transitionSpec = { roomSpec }, label = "room_framing_angle") { ExploreEditorialRoomFrame.at(it?.ordinal).rotationY }
    val worldOpacity by composition.animateFloat(transitionSpec = { roomSpec }, label = "city_to_listening_plane") {
        if (it == ExploreTab.PODCASTS) 0f else 1f
    }
    Box(
        modifier = modifier
            .sbeBleed(18.dp)
            .height(coverHeight)
            .background(SbeColors.Canvas)
    ) {
        val shareCover = if (selected == ExploreTab.PODCASTS) Modifier.listeningCoverHandoff() else Modifier
        Box(Modifier.matchParentSize().then(shareCover).clipToBounds().testTag("city_explore_photo")) {
            if (world != null) {
                EditorialCityWindow(world, Modifier.matchParentSize().graphicsLayer { alpha = worldOpacity },
                    grade = .18f, exposeWitnessTag = false)
            }
            Image(
                painter = painterResource(DaylightPlaces.rothenburgGasse),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                alignment = BiasAlignment(0f, -0.2f),
                modifier = Modifier.matchParentSize().graphicsLayer {
                    val layer = depth()
                    alpha = if (world == null) 1f else 1f - worldOpacity
                    translationX = size.width * (cameraX + (world?.x?.value ?: 0f))
                    translationY = layer.photoTranslationY + heightPx * (cameraY + (world?.y?.value ?: 0f))
                    val cityDepth = world?.scale?.value?.minus(1.18f) ?: 0f
                    scaleX = layer.photoScale + cameraZoom + cityDepth
                    scaleY = layer.photoScale + cameraZoom + cityDepth
                    rotationX = layer.photoRotationX
                    rotationY = cameraAngle + (world?.angle?.value ?: 0f)
                    cameraDistance = perspectiveCameraPx
                }
            )
        }
        // The photograph reads at the top; the bottom third becomes ink for the index.
        Box(
            modifier = Modifier.matchParentSize().background(
                Brush.verticalGradient(
                    0f to SbeColors.Canvas.copy(alpha = 0.10f),
                    0.38f to SbeColors.Canvas.copy(alpha = 0.30f),
                    0.72f to SbeColors.Canvas.copy(alpha = 0.82f),
                    1f to SbeColors.Canvas
                )
            )
        )
        com.example.ui.ds.SonareAurora(modifier = Modifier.matchParentSize(), weightTop = 0.5f, intensity = 0.45f)
        // Giant ghost issue numeral, cut by the right edge.
        Box(Modifier.matchParentSize().clipToBounds()) {
            Text(
                text = issue.toString().padStart(2, '0'),
                style = daylightSerif(230.sp, italic = true, lineHeightEm = 0.9f),
                color = Color.White.copy(alpha = 0.10f),
                maxLines = 1,
                softWrap = false,
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .offset(x = 46.dp, y = (-40).dp)
                    .graphicsLayer {
                        val layer = depth()
                        translationY = layer.issueTranslationY
                        rotationY = layer.issueRotationY
                        cameraDistance = perspectiveCameraPx
                    }
                    .clearAndSetSemantics { }
            )
        }
        Row(
            modifier = Modifier
                .align(Alignment.TopStart)
                .fillMaxWidth()
                .padding(start = 18.dp, end = 18.dp, top = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "SONARE · AUSGABE ${issue.toString().padStart(2, '0')}",
                style = com.example.ui.ds.DaylightLabel,
                color = Color.White.copy(alpha = 0.86f),
                modifier = Modifier.weight(1f)
            )
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .then(if (selected == ExploreTab.PODCASTS) Modifier.editorialChromeAboveArt() else Modifier)
                    .sbePress(
                        onClick = onToggleSearch,
                        onClickLabel = if (searchOpen) "Suche schließen" else "Suche öffnen"
                    )
                    .testTag("explore_search_toggle")
                    .clip(CircleShape)
                    .background(SbeColors.Canvas.copy(alpha = 0.55f))
                    .semantics { contentDescription = if (searchOpen) "Suche schließen" else "Suche" },
                contentAlignment = Alignment.Center
            ) {
                ThemeIcon(icon = if (searchOpen) AppIcon.CHEVRON_UP else AppIcon.SEARCH, size = 22.dp, tint = SbeColors.TextPrimary)
            }
        }
        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .fillMaxWidth()
                .padding(start = 18.dp, end = 18.dp, bottom = 10.dp)
        ) {
            SbeKicker(selected?.takeUnless { it == ExploreTab.MAGAZIN }
                ?.let { "Entdecken · ${exploreCoverWord(it)}" } ?: "Entdecken")
            Spacer(Modifier.height(2.dp))
            SbeTitle(text = "Neu heute", size = 44.sp, maxLines = if (largeText) 2 else 1)
            if (counts.isNotEmpty()) {
                Spacer(Modifier.height(14.dp))
                ExploreTab.entries.forEach { tab ->
                    val on = tab == selected
                    val ink by androidx.compose.animation.animateColorAsState(
                        when {
                            on -> SbeColors.AccentText
                            tab == ExploreTab.ARTIKEL -> com.example.ui.ds.SonareRooms.Lesen.ink
                            tab == ExploreTab.PODCASTS -> com.example.ui.ds.SonareRooms.Hoeren.ink
                            else -> Color.White
                        },
                        label = "cover_room_ink"
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .sbePress(onClick = { onSelectRoom(tab) }, onClickLabel = "${tab.label} zeigen")
                            .semantics { roomSelected = on }
                            .testTag("explore_cover_${tab.name}"),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = exploreCoverWord(tab),
                            style = androidx.compose.ui.text.TextStyle(
                                fontSize = if (largeText) 32.sp else 38.sp,
                                lineHeight = if (largeText) 35.sp else 40.sp,
                                fontWeight = FontWeight.Black,
                                letterSpacing = (-1.2).sp
                            ),
                            color = ink,
                            maxLines = 1,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            text = (counts[tab] ?: 0).toString(),
                            style = com.example.ui.ds.DaylightLabel.copy(fontSize = 13.sp),
                            color = Color.White.copy(alpha = 0.72f)
                        )
                    }
                }
            }
        }
    }
}

/** Search field shown under the masthead while the search button is open. Filters the feed live. */
@Composable
internal fun ExploreSearchField(
    query: String,
    onQuery: (String) -> Unit,
    modifier: Modifier = Modifier,
    onClose: (() -> Unit)? = null,
    autoFocus: Boolean = false,
    onFocused: () -> Unit = {}
) {
    val requester = remember { FocusRequester() }
    val focusManager = LocalFocusManager.current
    val afterFocus by rememberUpdatedState(onFocused)
    LaunchedEffect(autoFocus) { if (autoFocus) { requester.requestFocus(); afterFocus() } }
    Row(modifier.fillMaxWidth().background(SbeColors.Surface2, RoundedCornerShape(16.dp))
        .padding(start = 14.dp, end = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        androidx.compose.foundation.text.BasicTextField(
            value = query,
            onValueChange = onQuery,
            singleLine = true,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            keyboardActions = KeyboardActions(onSearch = { focusManager.clearFocus() }),
            textStyle = daylightSerif(20.sp).copy(color = SbeColors.TextPrimary),
            cursorBrush = androidx.compose.ui.graphics.SolidColor(SbeColors.AccentText),
            modifier = Modifier.weight(1f).heightIn(min = 56.dp).padding(vertical = 10.dp)
                .focusRequester(requester).testTag("explore_search_field").semantics { contentDescription = "Beiträge suchen" },
            decorationBox = { inner ->
                Box(contentAlignment = Alignment.CenterStart) {
                    if (query.isEmpty()) androidx.compose.material3.Text("Titel, Quelle oder Thema", style = daylightSerif(20.sp),
                        color = SbeColors.TextTertiary)
                    inner()
                }
            }
        )
        if (onClose != null) IconButton(onClick = { focusManager.clearFocus(); onClose() },
            modifier = Modifier.size(48.dp).testTag("explore_search_close")) {
            Icon(Icons.Rounded.Close, contentDescription = "Suche schließen", tint = SbeColors.TextPrimary)
        }
    }
}
