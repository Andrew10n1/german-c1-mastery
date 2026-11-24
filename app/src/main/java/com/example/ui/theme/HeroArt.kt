package com.example.ui.theme

import androidx.annotation.DrawableRes
import com.example.R

/**
 * Theme-aware editorial hero art (§47.2): real bundled photography, never
 * generated decoration. Each accent style keeps one recognizable visual signal
 * while the app structure stays identical.
 */
@DrawableRes
fun heroArtFor(style: AccentStyle): Int = when (style) {
    AccentStyle.DEFAULT -> R.drawable.ctx_hero_studio
    AccentStyle.PORSCHE_911 -> R.drawable.img_amg_911_cockpit
    AccentStyle.AMG_EQ -> R.drawable.img_vibe_eq_cyan
    AccentStyle.BVB09 -> R.drawable.img_bvb_yellow_pitch
}

/** Topic art for a practice/learning category — real photography, deterministic. */
@DrawableRes
fun categoryArtFor(topic: String): Int = when {
    topic.contains("Auto", true) || topic.contains(" techn", true) || topic.contains("Technologie", true) ->
        R.drawable.img_visual_powertrain_lab
    topic.contains("Sport", true) || topic.contains("Fußball", true) || topic.contains("BVB", true) ->
        R.drawable.img_visual_funino_pitch
    topic.contains("Alltag", true) || topic.contains("Gesellschaft", true) ->
        R.drawable.img_visual_kasse_alltag
    topic.contains("Geschichte", true) || topic.contains("Kultur", true) ->
        R.drawable.img_visual_swabia_roundtable
    else -> R.drawable.ctx_hero_studio
}
