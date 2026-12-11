package com.example.ui.screens

import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.example.ui.ds.HeroDecor
import com.example.ui.ds.HubAccent
import com.example.ui.ds.HubSceneKind
import com.example.ui.ds.ImmersiveHubFrame
import com.example.ui.ds.ImmersiveHubHeader
import com.example.ui.ds.SkillAccent

/**
 * Shared chrome for the Lane H feature screens (Diktat, Fehler-Journal, Register-Leiter,
 * Wiederhol-Prognose, Wochenbrief). 4 Dec 2026 redesign worker 2: full-bleed skill backdrop,
 * one signature vector scene per screen, glass back button, serif title. UNCOMPILED.
 * Test tag "laneh-back" is kept; the old "laneh-hero" art box is replaced by the scene.
 */
@Composable
internal fun LaneHDaylightScreen(
    kicker: String,
    title: String,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    hero: LaneHHero? = null,
    showScene: Boolean = true,
    content: @Composable ColumnScope.() -> Unit,
) {
    val (scene, accent) = laneHScene(hero)
    ImmersiveHubFrame(accent = accent, decor = if (hero == LaneHHero.LADDER) HeroDecor.Pages else HeroDecor.Dots, modifier = modifier) {
        ImmersiveHubHeader(
            kicker = kicker,
            title = title,
            subtitle = subtitle,
            scene = scene,
            accent = accent,
            onBack = onBack,
            backTag = "laneh-back",
            showScene = showScene,
        )
        content()
    }
}

private fun laneHScene(hero: LaneHHero?): Pair<HubSceneKind, SkillAccent> = when (hero) {
    LaneHHero.DIKTAT -> HubSceneKind.Diktat to com.example.ui.ds.SkillAccent.Hoeren
    LaneHHero.JOURNAL -> HubSceneKind.Journal to HubAccent.Journal
    LaneHHero.LADDER -> HubSceneKind.Ladder to HubAccent.Grammatik
    LaneHHero.FORECAST -> HubSceneKind.Forecast to HubAccent.Ueben
    LaneHHero.BRIEF -> HubSceneKind.Brief to HubAccent.Coach
    null -> HubSceneKind.Werkzeuge to HubAccent.Werkzeuge
}
