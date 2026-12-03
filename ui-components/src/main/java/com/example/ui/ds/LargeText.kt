package com.example.ui.ds

import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.platform.LocalDensity

/** Large-text support (see app LargeText.kt): one-line clips become full wrapping once text is large. */
@Composable
@ReadOnlyComposable
fun adaptiveMaxLines(base: Int): Int =
    if (LocalDensity.current.fontScale > 1.15f) Int.MAX_VALUE else base
