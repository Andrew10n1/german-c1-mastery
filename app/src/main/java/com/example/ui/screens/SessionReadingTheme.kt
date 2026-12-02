package com.example.ui.screens

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.sp

/**
 * Reading scale for the session step cards (2 Dec 2026, Instinct, lane A).
 * Body text 17 sp / 26 sp line height, secondary text 15 sp, small caps labels 12 sp with
 * tracking, so the step cards stop mixing 11 to 12 sp body copy with big headlines. Applied once
 * around the beat content; no composable inside changes its logic or test tags.
 */
@Composable
internal fun SessionReadingTheme(content: @Composable () -> Unit) {
    val t = MaterialTheme.typography
    MaterialTheme(
        colorScheme = MaterialTheme.colorScheme,
        shapes = MaterialTheme.shapes,
        typography = t.copy(
            bodyLarge = t.bodyLarge.copy(fontSize = 18.sp, lineHeight = 28.sp),
            bodyMedium = t.bodyMedium.copy(fontSize = 17.sp, lineHeight = 26.sp),
            bodySmall = t.bodySmall.copy(fontSize = 15.sp, lineHeight = 22.sp),
            titleSmall = t.titleSmall.copy(fontSize = 18.sp, lineHeight = 26.sp),
            titleMedium = t.titleMedium.copy(fontSize = 21.sp, lineHeight = 28.sp),
            labelMedium = t.labelMedium.copy(fontSize = 13.sp, letterSpacing = 0.8.sp),
            labelSmall = t.labelSmall.copy(fontSize = 12.sp, lineHeight = 16.sp, letterSpacing = 0.8.sp)
        ),
        content = content
    )
}
