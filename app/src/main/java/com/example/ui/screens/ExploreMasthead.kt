package com.example.ui.screens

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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.components.ThemeIcon
import com.example.ui.ds.DaylightPlaces
import com.example.ui.ds.daylightSerif
import com.example.ui.icons.AppIcon

/**
 * Entdecken masthead (7 Dec 2026, editorial pass): a photograph that fades into the canvas, a
 * kicker, a serif headline and a 48dp search button. No hard-coded status-bar offset (the
 * Scaffold already insets) and no photo grading layers (plain image plus one scrim).
 * Filtering lives in ExploreScreen; this file only presents and reports taps.
 */
@Composable
internal fun ExploreHero(
    isLoading: Boolean,
    onRefresh: () -> Unit,
    modifier: Modifier = Modifier,
    searchOpen: Boolean = false,
    searchQuery: String = "",
    onToggleSearch: () -> Unit = {},
    onSearchQuery: (String) -> Unit = {}
) {
    Box(
        modifier = modifier
            .sbeBleed(18.dp)
            .height(176.dp)
            .background(SbeColors.Canvas)
    ) {
        Image(
            painter = painterResource(DaylightPlaces.berlin),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            alignment = BiasAlignment(0f, -0.1f),
            modifier = Modifier.matchParentSize()
        )
        // One scrim: lighter at the top so the photograph reads, solid canvas at the bottom so
        // the headline and the tab row below it sit on a quiet field.
        Box(
            modifier = Modifier.matchParentSize().background(
                Brush.verticalGradient(
                    0f to SbeColors.Canvas.copy(alpha = 0.50f),
                    0.55f to SbeColors.Canvas.copy(alpha = 0.72f),
                    1f to SbeColors.Canvas
                )
            )
        )
        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .fillMaxWidth()
                .padding(start = 18.dp, end = 18.dp, bottom = 8.dp)
        ) {
            SbeKicker("Entdecken")
            Spacer(Modifier.height(2.dp))
            SbeTitle(text = "Neu heute", size = 44.sp, maxLines = 1)
        }
        Box(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(end = 18.dp, top = 12.dp)
                .size(48.dp)
                .sbePress(
                    onClick = onToggleSearch,
                    onClickLabel = if (searchOpen) "Suche schließen" else "Suche öffnen"
                )
                .testTag("explore_search_toggle")
                .clip(CircleShape)
                .background(SbeColors.Canvas.copy(alpha = 0.72f))
                .semantics { contentDescription = if (searchOpen) "Suche schließen" else "Suche" },
            contentAlignment = Alignment.Center
        ) {
            ThemeIcon(icon = if (searchOpen) AppIcon.CHEVRON_UP else AppIcon.SEARCH, size = 22.dp, tint = SbeColors.TextPrimary)
        }
    }
}

/** Search field shown under the masthead while the search button is open. Filters the feed live. */
@Composable
internal fun ExploreSearchField(
    query: String,
    onQuery: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    androidx.compose.foundation.text.BasicTextField(
        value = query,
        onValueChange = onQuery,
        singleLine = true,
        textStyle = daylightSerif(20.sp).copy(color = SbeColors.TextPrimary),
        cursorBrush = androidx.compose.ui.graphics.SolidColor(SbeColors.AccentText),
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .background(SbeColors.Surface2, RoundedCornerShape(12.dp))
            .padding(horizontal = 18.dp, vertical = 15.dp)
            .testTag("explore_search_field"),
        decorationBox = { inner ->
            if (query.isEmpty()) {
                androidx.compose.material3.Text(
                    text = "Titel, Quelle oder Thema",
                    style = daylightSerif(20.sp),
                    color = SbeColors.TextTertiary
                )
            }
            inner()
        }
    )
}
