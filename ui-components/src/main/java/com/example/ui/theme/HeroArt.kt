package com.example.ui.theme

import androidx.annotation.DrawableRes
import com.example.uicomponents.R
import com.example.domain.model.R as ModelR

/** Topic art for a practice/learning category — real photography, deterministic. */
@DrawableRes
fun categoryArtFor(topic: String): Int = when {
    topic.contains("Auto", true) || topic.contains(" techn", true) || topic.contains("Technologie", true) ->
        R.drawable.img_visual_powertrain_lab
    topic.contains("Sport", true) || topic.contains("Fußball", true) || topic.contains("BVB", true) ->
        R.drawable.img_visual_funino_pitch
    topic.contains("Alltag", true) || topic.contains("Gesellschaft", true) ->
        ModelR.drawable.img_visual_kasse_alltag
    topic.contains("Geschichte", true) || topic.contains("Kultur", true) ->
        ModelR.drawable.img_visual_swabia_roundtable
    else -> ModelR.drawable.ctx_hero_studio
}
