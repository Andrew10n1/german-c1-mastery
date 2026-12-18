package com.example.ui.screens

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import com.example.ui.ds.DaylightPlaces

/** One real scene across loading, catalogue and listening mission. It does not imply playback. */
@Composable
internal fun EditorialListeningRoom(position: Float, onBack: () -> Unit, content: @Composable () -> Unit) {
    val chapter = rememberSonareCinematicChapter(.18f + .64f * position.coerceIn(0f, 1f))
    val compact = LocalDensity.current.fontScale > 1.2f
    EditorialPinnedPracticeRoom("listening_back_btn", onBack, artwork = {
        Box(Modifier.matchParentSize().statusBarsPadding().clipToBounds()) {
            SonareCinematicBay(chapter, if (compact) 164.dp else 226.dp, if (compact) .51f else .75f,
                modifier = Modifier.padding(top = 58.dp, start = 12.dp, end = 12.dp), photoRes = DaylightPlaces.hamburg,
                surfaceTag = "listening_harbour_plane", textLegibilityFade = if (compact) .88f else .71f)
        }
    }, content = content)
}
