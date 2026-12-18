package com.example.ui.screens

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import com.example.ui.ds.PaletteB

internal val LocalFirstRunArtworkDepth = staticCompositionLocalOf<State<Float>?> { null }

/** The existing room continues behind the personalisation chapters; controls always paint over it. */
@Composable
internal fun FirstRunArtworkWindow(height: Dp, grade: Float) {
    val depth = LocalFirstRunArtworkDepth.current ?: return
    val camera = LocalEditorialCityFrame.current ?: return
    EditorialCityWindow(camera, Modifier.fillMaxWidth().height(height), ink = PaletteB.BgBase,
        grade = grade, exposeWitnessTag = false, chapterDepth = depth)
}
