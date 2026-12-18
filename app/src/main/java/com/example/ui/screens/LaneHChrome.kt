package com.example.ui.screens

import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.Text
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.ds.HubScene
import com.example.ui.ds.SonareColor
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.example.ui.ds.HubAccent
import com.example.ui.ds.HubSceneKind
import com.example.ui.ds.SkillAccent

/** Fixed Back, a moving reading plane and the tool's real heading and scrollable controls. */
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
    EditorialCoachStudio(modifier, workshopDepth(hero), "laneh-back", onBack, depthOnScroll = true) {
        if (showScene) HubScene(scene, accent, Modifier.fillMaxWidth().height(96.dp))
        SbeKicker(kicker)
        SbeTitle(title, size = 41.sp)
        if (subtitle != null) Text(subtitle, style = InsightBodyStyle, color = SonareColor.TextSecondary)
        content()
    }
}

/** Loading is a chapter of the same tool, not a blank pane or a fabricated empty result. */
@Composable
internal fun WorkshopLoadingScreen(kicker: String, title: String, label: String, tag: String, onBack: () -> Unit) {
    LaneHDaylightScreen(kicker, title, onBack, hero = LaneHHero.JOURNAL, showScene = false) {
        InsightLoading(label, tag = tag)
    }
}

private fun workshopDepth(hero: LaneHHero?): Float = when (hero) {
    LaneHHero.DIKTAT -> .22f
    LaneHHero.JOURNAL -> .37f
    LaneHHero.LADDER -> .53f
    LaneHHero.FORECAST -> .17f
    LaneHHero.BRIEF -> .44f
    null -> .29f
}

private fun laneHScene(hero: LaneHHero?): Pair<HubSceneKind, SkillAccent> = when (hero) {
    LaneHHero.DIKTAT -> HubSceneKind.Diktat to com.example.ui.ds.SkillAccent.Hoeren
    LaneHHero.JOURNAL -> HubSceneKind.Journal to HubAccent.Journal
    LaneHHero.LADDER -> HubSceneKind.Ladder to HubAccent.Grammatik
    LaneHHero.FORECAST -> HubSceneKind.Forecast to HubAccent.Ueben
    LaneHHero.BRIEF -> HubSceneKind.Brief to HubAccent.Coach
    null -> HubSceneKind.Werkzeuge to HubAccent.Werkzeuge
}
