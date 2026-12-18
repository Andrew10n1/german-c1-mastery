package com.example.ui.screens

internal object SessionActionDensity {
    fun stackOptionalAction(availableDp: Float, fontScale: Float): Boolean = availableDp < 416f * fontScale.coerceAtLeast(1f) || fontScale > 1.15f
}
