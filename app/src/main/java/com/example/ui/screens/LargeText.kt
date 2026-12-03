package com.example.ui.screens

import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.platform.LocalDensity

/**
 * Large-text support (Lane O, 3 Dec 2026, user-ordered responsiveness fix).
 * LocalDensity.fontScale already includes the in-app text size on top of the
 * system scale (see MainActivity). At the default scale nothing changes; once
 * text is meaningfully larger, one-line clips become full wrapping and
 * side-by-side rows stack.
 */
@Composable
@ReadOnlyComposable
fun isLargeText(): Boolean = LocalDensity.current.fontScale > 1.15f

/** [base] at normal text size, unlimited lines once text is large. */
@Composable
@ReadOnlyComposable
fun adaptiveMaxLines(base: Int): Int = if (isLargeText()) Int.MAX_VALUE else base

/** Extra size (dp) to add to a fixed-size drawn element so text inside still fits. */
@Composable
@ReadOnlyComposable
fun largeTextExtraDp(perStep: Float): Float =
    (LocalDensity.current.fontScale.coerceIn(1f, 2f) - 1f) * perStep
