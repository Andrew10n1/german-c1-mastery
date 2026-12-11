package com.example.ui.screens

import com.example.ui.ds.screenHeading
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.layout.ContentScale
import coil.compose.AsyncImage
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import com.example.ui.theme.renderAnimationsStatic
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.domain.engine.MasterControlState
import com.example.domain.model.PrioritizedRepoUnit
import com.example.domain.model.RoadmapStageGroup
import com.example.ui.components.pillarAccentColor
import com.example.ui.components.pillarIcon
import com.example.ui.ds.DsBackAction
import com.example.ui.ds.DsCard
import com.example.ui.ds.DsScreen
import com.example.ui.ds.DsScreenHeader
import com.example.ui.ds.AppButton
import com.example.ui.ds.DsSpace
import com.example.ui.ds.SonareColor
import com.example.ui.ds.SonareHairlineRule
import com.example.ui.ds.SonareType
import com.example.ui.theme.LocalVibePalette
import com.example.ui.theme.auroraWash

/** A unit counts as done when all four practice steps are complete. */
private const val UNIT_STEPS_TOTAL = 4

private enum class RoadmapNodeState { DONE, CURRENT, OPEN, LOCKED }

@Composable
fun RoadmapPathScreen(
    controlState: MasterControlState,
    onStartCurrentUnit: () -> Unit,
    modifier: Modifier = Modifier,
    unitImageUrls: Map<String, String> = emptyMap(),
    stageImageUrls: Map<Int, String> = emptyMap(),
    // Audit M2 (3 Dec 2026, Instinct, lane I): back affordance, same DsBackAction
    // row Coach/Sprechen/Üben already use.
    onBack: () -> Unit = {}
) {
    // Reduced-motion feature removed 2 Dec 2026 (Instinct): full motion always.
    // updates, and power-save — replacing the old one-shot animator-scale-only
    // check. Downstream motionEnabled params are unchanged.
    val motionEnabled = true
    // Draw-on reveal: the whole path draws itself in on first composition.
    var revealTarget by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(Unit) { revealTarget = 1f }
    val pathReveal by animateFloatAsState(
        targetValue = revealTarget,
        animationSpec = tween(durationMillis = 900),
        label = "roadmap_path_reveal"
    )
    val stages = controlState.stagesRoadmap.sortedBy { it.stageIndex }
    val orderedUnits = stages.flatMap { it.units }
    val currentUnitId = orderedUnits.firstOrNull { it.completedStepsCount < UNIT_STEPS_TOTAL }?.unit?.id
    val currentIndex = orderedUnits.indexOfFirst { it.unit.id == currentUnitId }

    com.example.ui.ds.ImmersiveHubFrame(accent = com.example.ui.ds.HubAccent.Ueben, modifier = modifier.testTag("roadmap_tab_screen")) {
        com.example.ui.ds.ImmersiveHubHeader(
            kicker = "Roadmap",
            title = "Dein Lernweg",
            scene = com.example.ui.ds.HubSceneKind.Roadmap,
            accent = com.example.ui.ds.HubAccent.Ueben,
            onBack = onBack,
            backTag = "roadmap_back_btn",
            height = 280,
            showScene = false
        )
        val currentUnit = orderedUnits.firstOrNull { it.unit.id == currentUnitId }
        if (currentUnit != null) {
            InsightLead(
                kicker = "Als Nächstes",
                headline = currentUnit.unit.title,
                support = "${orderedUnits.count { it.completedStepsCount >= UNIT_STEPS_TOTAL }} von ${orderedUnits.size} Lektionen abgeschlossen. Kapitel für Kapitel Richtung C1.",
                headlineTag = "roadmap_lead",
            )
            AppButton(text = "Weiterlernen", onClick = onStartCurrentUnit, tag = "roadmap_continue")
        } else if (stages.isNotEmpty()) {
            InsightLead(
                kicker = "Dein Lernweg",
                headline = "Alle Lektionen abgeschlossen",
                support = "${orderedUnits.size} von ${orderedUnits.size} Lektionen. Kapitel für Kapitel Richtung C1.",
                headlineTag = "roadmap_lead",
            )
        }
        if (unitImageUrls.isNotEmpty()) {
            InsightNote("Lektions- und Kapitelbilder sind KI-generierte Illustrationen.")
        }

        if (stages.isEmpty()) {
            InsightEmpty(
                title = "Dein Lernweg entsteht gerade.",
                body = "Dein Coach baut gerade deinen Lernweg. Sobald die ersten Einheiten stehen, erscheinen sie hier.",
                tag = "roadmap_empty",
            )
        }

        var runningIndex = -1
        stages.forEach { stage ->
            StageHeaderCard(stage, imageUrl = stageImageUrls[stage.stageIndex], motionEnabled = motionEnabled)
            stage.units.forEachIndexed { unitIndex, item ->
                runningIndex += 1
                val state = when {
                    item.completedStepsCount >= UNIT_STEPS_TOTAL -> RoadmapNodeState.DONE
                    item.unit.id == currentUnitId -> RoadmapNodeState.CURRENT
                    runningIndex < currentIndex || currentIndex < 0 -> RoadmapNodeState.OPEN
                    else -> RoadmapNodeState.LOCKED
                }
                RoadmapNodeRow(
                    item = item,
                    state = state,
                    nodeOnRight = unitIndex % 2 == 0,
                    imageUrl = unitImageUrls[item.unit.id],
                    motionEnabled = motionEnabled,
                    onStart = if (state == RoadmapNodeState.CURRENT) onStartCurrentUnit else null
                )
                if (unitIndex < stage.units.lastIndex) {
                    DottedConnector(tiltRight = unitIndex % 2 == 0, reveal = if (motionEnabled) pathReveal else 1f)
                }
            }
        }
    }
}

@Composable
private fun StageHeaderCard(stage: RoadmapStageGroup, imageUrl: String? = null, motionEnabled: Boolean = true) {
    val palette = LocalVibePalette.current
    // Slow editorial drift keeps the strip alive without reading as game-y.
    val drift = if (motionEnabled && !renderAnimationsStatic) {
        val transition = rememberInfiniteTransition(label = "stage_strip_drift")
        transition.animateFloat(
            initialValue = -6f,
            targetValue = 6f,
            animationSpec = infiniteRepeatable(tween(9000), RepeatMode.Reverse),
            label = "stage_strip_drift_x"
        ).value
    } else 0f
    Column(Modifier.fillMaxWidth().padding(top = DsSpace.md), verticalArrangement = Arrangement.spacedBy(DsSpace.sm)) {
        SonareHairlineRule()
        if (imageUrl != null) {
            AsyncImage(
                model = imageUrl,
                contentDescription = stage.stageTitle,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(120.dp)
                    .clip(RoundedCornerShape(palette.visualStyle.largeRadiusDp.dp))
                    .offset(x = drift.dp)
            )
            com.example.ui.components.ImageCredit(
                credit = "Illustration: KI-generiert",
                onPhoto = false
            )
        }
        Text(
            text = "KAPITEL ${stage.stageIndex + 1}",
            style = SonareType.kicker,
            color = SonareColor.AccentText
        )
        Text(
            text = stage.stageTitle,
            style = SonareType.title2,
            color = SonareColor.TextPrimary,
            modifier = Modifier.screenHeading()
        )
        Row(
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            stage.units.forEach { unit ->
                val done = unit.completedStepsCount >= UNIT_STEPS_TOTAL
                Surface(
                    shape = RoundedCornerShape(palette.visualStyle.tinyRadiusDp.dp),
                    color = if (done) SonareColor.AccentText else SonareColor.Surface2,
                    modifier = Modifier.weight(1f).height(6.dp)
                ) {}
            }
        }
        val doneCount = stage.units.count { it.completedStepsCount >= UNIT_STEPS_TOTAL }
        Text(
            text = "$doneCount von ${stage.units.size} Lektionen abgeschlossen",
            style = InsightCaptionStyle,
            color = SonareColor.TextTertiary
        )
    }
}

@Composable
private fun RoadmapNodeRow(
    item: PrioritizedRepoUnit,
    state: RoadmapNodeState,
    nodeOnRight: Boolean,
    imageUrl: String? = null,
    motionEnabled: Boolean = true,
    onStart: (() -> Unit)?
) {
    val palette = LocalVibePalette.current
    val pillarColor = pillarAccentColor(item.unit.mappedPillar)

    val node: @Composable () -> Unit = {
        RoadmapNodeCircle(item = item, state = state, pillarColor = pillarColor, imageUrl = imageUrl, motionEnabled = motionEnabled, onStart = onStart)
    }
    val label: @Composable () -> Unit = {
        Column(
            horizontalAlignment = if (nodeOnRight) Alignment.End else Alignment.Start,
            modifier = Modifier.widthIn(max = 220.dp).padding(horizontal = DsSpace.sm)
        ) {
            Text(
                text = item.unit.title,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = when (state) {
                    RoadmapNodeState.LOCKED -> palette.textSecondary
                    else -> palette.textPrimary
                }
            )
            if (state == RoadmapNodeState.OPEN && item.completedStepsCount > 0) {
                Text(
                    text = "${item.completedStepsCount} von $UNIT_STEPS_TOTAL Schritten",
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.textSecondary
                )
            }
        }
    }

    Column(modifier = Modifier.fillMaxWidth()) {
        if (state == RoadmapNodeState.CURRENT) {
            Surface(
                shape = RoundedCornerShape(palette.visualStyle.mediumRadiusDp.dp),
                color = SonareColor.AccentWash,
                modifier = Modifier
                    .align(if (nodeOnRight) Alignment.End else Alignment.Start)
                    .padding(horizontal = DsSpace.md)
            ) {
                Text(
                    text = "Starte hier",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    color = SonareColor.AccentText,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                )
            }
        }
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = if (nodeOnRight) Arrangement.End else Arrangement.Start,
            modifier = Modifier.fillMaxWidth().padding(horizontal = DsSpace.md)
        ) {
            if (nodeOnRight) {
                label()
                node()
            } else {
                node()
                label()
            }
        }
    }
}

@Composable
private fun RoadmapNodeCircle(
    item: PrioritizedRepoUnit,
    state: RoadmapNodeState,
    pillarColor: androidx.compose.ui.graphics.Color,
    imageUrl: String? = null,
    motionEnabled: Boolean = true,
    onStart: (() -> Unit)?
) {
    // Subtle pulse on the current node's Antique Gold ring. (29 Nov 2026: was "lime" — the ring is SonareColor.AccentText, Antique Gold #D2A452. Comment only.)
    val pulse = if (motionEnabled && state == RoadmapNodeState.CURRENT && !renderAnimationsStatic) {
        val transition = rememberInfiniteTransition(label = "node_pulse")
        transition.animateFloat(
            initialValue = 1f,
            targetValue = 1.08f,
            animationSpec = infiniteRepeatable(tween(1400), RepeatMode.Reverse),
            label = "node_pulse_scale"
        ).value
    } else 1f
    val palette = LocalVibePalette.current
    val bg = when (state) {
        RoadmapNodeState.DONE -> pillarColor
        RoadmapNodeState.CURRENT, RoadmapNodeState.OPEN -> SonareColor.Surface2
        RoadmapNodeState.LOCKED -> androidx.compose.ui.graphics.Color.White.copy(alpha = 0.14f)
    }
    val borderColor = when (state) {
        RoadmapNodeState.CURRENT -> SonareColor.AccentText
        RoadmapNodeState.OPEN -> pillarColor.copy(alpha = 0.6f)
        else -> null
    }
    Box(contentAlignment = Alignment.Center) {
        Surface(
            shape = androidx.compose.foundation.shape.RoundedCornerShape(16.dp),
            color = bg,
            border = borderColor?.let { androidx.compose.foundation.BorderStroke(1.5.dp, it) },
            modifier = Modifier
                .size((64 * pulse).dp)
                .testTag("roadmap_node_${item.unit.id}")
                .semantics { contentDescription = item.unit.title }
                .then(if (onStart != null) Modifier.clickable(role = Role.Button, onClick = onStart) else Modifier)
        ) {
            Box(contentAlignment = Alignment.Center) {
                if (imageUrl != null) {
                    AsyncImage(
                        model = imageUrl,
                        // Decorative unit cover: the node itself already
                        // announces the unit title via semantics on the
                        // parent Surface, so the image adds no information a
                        // description could carry. (28 Nov 2026, completion
                        // run, worker A — kept null deliberately, not a gap.)
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxWidth().clip(androidx.compose.foundation.shape.RoundedCornerShape(16.dp))
                    )
                    if (state == RoadmapNodeState.LOCKED) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(androidx.compose.foundation.shape.RoundedCornerShape(16.dp))
                                .background(palette.canvasBg.copy(alpha = 0.55f))
                        )
                    }
                } else {
                    Icon(
                        imageVector = pillarIcon(item.unit.mappedPillar),
                        contentDescription = null,
                        tint = when (state) {
                            RoadmapNodeState.DONE -> palette.cardSurface
                            RoadmapNodeState.CURRENT, RoadmapNodeState.OPEN -> pillarColor
                            RoadmapNodeState.LOCKED -> palette.textSecondary.copy(alpha = 0.5f)
                        },
                        modifier = Modifier.size(26.dp)
                    )
                }
            }
        }
        when (state) {
            RoadmapNodeState.DONE -> Surface(
                shape = androidx.compose.foundation.shape.RoundedCornerShape(8.dp),
                color = SonareColor.AccentText,
                modifier = Modifier.align(Alignment.BottomEnd).offset(x = 2.dp, y = 2.dp).size(22.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        Icons.Rounded.Check,
                        contentDescription = "Abgeschlossen",
                        tint = palette.cardSurface,
                        modifier = Modifier.size(14.dp)
                    )
                }
            }
            RoadmapNodeState.LOCKED -> Surface(
                shape = androidx.compose.foundation.shape.RoundedCornerShape(8.dp),
                color = androidx.compose.ui.graphics.Color.White.copy(alpha = 0.14f),
                modifier = Modifier.align(Alignment.BottomEnd).offset(x = 2.dp, y = 2.dp).size(22.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        Icons.Rounded.Lock,
                        contentDescription = "Gesperrt",
                        tint = palette.textSecondary,
                        modifier = Modifier.size(12.dp)
                    )
                }
            }
            else -> Unit
        }
    }
}

@Composable
private fun DottedConnector(tiltRight: Boolean, reveal: Float = 1f) {
    val palette = LocalVibePalette.current
    Canvas(
        modifier = Modifier
            .fillMaxWidth()
            .height(36.dp)
            .padding(horizontal = 32.dp)
    ) {
        val startX = if (tiltRight) size.width * 0.85f else size.width * 0.15f
        val endX = if (tiltRight) size.width * 0.15f else size.width * 0.85f
        drawLine(
            color = palette.textSecondary.copy(alpha = 0.35f),
            start = Offset(startX, 0f),
            end = Offset(startX + (endX - startX) * reveal, size.height * reveal),
            strokeWidth = 3.dp.toPx(),
            cap = StrokeCap.Round,
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(2f, 14f), 0f)
        )
    }
}
