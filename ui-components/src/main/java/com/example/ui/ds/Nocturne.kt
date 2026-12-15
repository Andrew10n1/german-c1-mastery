package com.example.ui.ds

import androidx.compose.ui.graphics.Color

/**
 * Nocturne tokens (15 Dec 2026): values extracted from the owner's authoritative HTML mockup
 * "SONARE — 10/10 C1 German Spatial Immersion Studio" (sent via WhatsApp 15 Dec 2026, pinned by
 * Main as the visual target, superseding the 7 Dec one-accent rule for skill identity).
 * Obsidian base, iris primary, per-skill accent hues. Type pairing from the mockup: Instrument
 * Serif display (already bundled as InstrumentSerifFamily), sans UI (Inter today; Plus Jakarta
 * Sans is the mockup face — tracked as a follow-up), JetBrains Mono metadata (follow-up).
 */
object Nocturne {
    /** Obsidian app canvas, straight from the mockup. */
    val Obsidian = Color(0xFF06050B)

    /** Stepped surfaces (mockup card values). */
    val SurfaceCard = Color(0xFF141126)
    val SurfaceRaised = Color(0xFF1B1732)
    val SurfaceSheet = Color(0xFF241E42)

    /** Iris primary accent + its light text variant. */
    val Iris = Color(0xFFA794F9)
    val IrisLight = Color(0xFFD2C8FF)

    /** Per-skill accent hues, exactly as the mockup assigns them. */
    val HoerenTeal = Color(0xFF5EC2B7)
    val LesenChampagne = Color(0xFFE5C687)
    val SprechenCoral = Color(0xFFF08B75)
    val SchreibenOrchid = Color(0xFFD982B5)

    /** Deep ambient tints for per-skill header bands (hue family, mostly obsidian). */
    val HoerenDeep = Color(0xFF0A1B1A)
    val LesenDeep = Color(0xFF1D1709)
    val SprechenDeep = Color(0xFF1F100C)
    val SchreibenDeep = Color(0xFF1B0F1A)
}
