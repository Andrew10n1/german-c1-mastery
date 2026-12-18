package com.example.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.domain.engine.MasterControlState
import com.example.domain.model.PrioritizedRepoUnit
import com.example.domain.model.RoadmapStageGroup
import com.example.ui.components.ImageCredit
import com.example.ui.components.pillarAccentColor
import com.example.ui.components.pillarIcon
import com.example.ui.ds.AppButton
import com.example.ui.ds.DsBackAction
import com.example.ui.ds.Immersive
import com.example.ui.ds.SonareColor
import com.example.ui.ds.SonareHairlineRule
import com.example.ui.ds.daylightSerif
import com.example.ui.ds.screenHeading

/** A unit counts as done when all four practice steps are complete. */
private const val UNIT_STEPS_TOTAL = 4
private const val INTRO_INDEX = 0
private val RoadmapGold = Color(0xFFE4C891)
private fun roadmapCompletion(completed: Int, total: Int): String =
    "$completed von $total ${if (total == 1) "Lektion" else "Lektionen"} abgeschlossen"

private enum class RoadmapNodeState { DONE, CURRENT, OPEN, LOCKED }

@Composable
fun RoadmapPathScreen(
    controlState: MasterControlState,
    onStartCurrentUnit: () -> Unit,
    modifier: Modifier = Modifier,
    unitImageUrls: Map<String, String> = emptyMap(),
    stageImageUrls: Map<Int, String> = emptyMap(),
    onBack: () -> Unit = {}
) = RoadmapPathContent(controlState.stagesRoadmap, onStartCurrentUnit, modifier, unitImageUrls, stageImageUrls, onBack)

@Composable
internal fun RoadmapPathContent(
    roadmap: List<RoadmapStageGroup>,
    onStartCurrentUnit: () -> Unit,
    modifier: Modifier = Modifier,
    unitImageUrls: Map<String, String> = emptyMap(),
    stageImageUrls: Map<Int, String> = emptyMap(),
    onBack: () -> Unit
) {
    val stages = remember(roadmap) { roadmap.sortedBy { it.stageIndex } }
    val ordered = remember(stages) { stages.flatMap { it.units } }
    val current = ordered.firstOrNull { it.completedStepsCount < UNIT_STEPS_TOTAL }
    val completed = ordered.count { it.completedStepsCount >= UNIT_STEPS_TOTAL }
    val compact = LocalDensity.current.fontScale > 1.2f
    val scroll = rememberLazyListState()
    val introVisible by remember(scroll) { derivedStateOf { scroll.firstVisibleItemIndex == INTRO_INDEX } }
    val scene = rememberSonareCinematicChapter(if (current == null) .73f else .24f)
    Column(modifier.fillMaxSize().testTag("roadmap_tab_screen").background(Immersive.Base)
        .statusBarsPadding().padding(horizontal = 22.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Box(Modifier.widthIn(max = 720.dp).fillMaxWidth().padding(top = 12.dp, bottom = 6.dp)) {
            DsBackAction(text = "Zurück", onClick = onBack, testTag = "roadmap_back_btn")
        }
        LazyColumn(state = scroll, modifier = Modifier.widthIn(max = 720.dp).fillMaxWidth().weight(1f).testTag("roadmap_scroll"),
            contentPadding = PaddingValues(bottom = 40.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            item(key = "intro") {
                Box(Modifier.fillMaxWidth().heightIn(min = if (compact) 144.dp else 218.dp).testTag("roadmap_intro")) {
                    SonareCinematicBay(scene, if (compact) 170.dp else 234.dp, if (compact) .56f else .86f,
                        modifier = Modifier.graphicsLayer {
                            val offset = if (introVisible) scroll.firstVisibleItemScrollOffset else 0
                            translationY = (offset * .23f).coerceAtMost(46.dp.toPx())
                        }, photoRes = null, textLegibilityFade = .64f)
                    Column(Modifier.align(Alignment.BottomStart).padding(top = 50.dp, bottom = 15.dp, start = 5.dp)) {
                        SbeKicker("Roadmap")
                        Text("Dein Lernweg", style = daylightSerif(if (compact) 31.sp else 53.sp, lineHeightEm = .98f),
                            color = Color.White, modifier = Modifier.screenHeading())
                    }
                }
            }
            item(key = "status") {
                val next = current
                if (next != null) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        InsightLead("Als Nächstes", next.unit.title, support = roadmapCompletion(completed, ordered.size) + ".",
                            headlineTag = "roadmap_lead")
                        AppButton(text = "Weiterlernen", onClick = onStartCurrentUnit, tag = "roadmap_continue")
                    }
                } else if (ordered.isNotEmpty()) {
                    InsightLead("Dein Lernweg", "Alle Lektionen abgeschlossen", support = roadmapCompletion(completed, ordered.size) + ".",
                        headlineTag = "roadmap_lead")
                } else {
                    InsightEmpty("Dein Lernweg entsteht gerade.",
                        "Sobald die ersten Einheiten stehen, erscheinen sie hier.", tag = "roadmap_empty")
                }
            }
            if (ordered.isNotEmpty() && (unitImageUrls.isNotEmpty() || stageImageUrls.isNotEmpty())) item(key = "credits") {
                InsightNote("Lektions- und Kapitelbilder sind KI-generierte Illustrationen.")
            }
            stages.forEach { chapter ->
                item(key = "stage-${chapter.stageIndex}") { RoadmapChapter(chapter, stageImageUrls[chapter.stageIndex], compact) }
                chapter.units.forEachIndexed { i, unit ->
                    item(key = "unit-${chapter.stageIndex}-${unit.unit.id}") {
                        val state = when {
                            unit.completedStepsCount >= UNIT_STEPS_TOTAL -> RoadmapNodeState.DONE
                            unit.unit.id == current?.unit?.id -> RoadmapNodeState.CURRENT
                            current == null -> RoadmapNodeState.OPEN
                            else -> RoadmapNodeState.LOCKED
                        }
                        RoadmapLesson(unit, state, i, unitImageUrls[unit.unit.id], compact,
                            onStart = if (state == RoadmapNodeState.CURRENT) onStartCurrentUnit else null)
                    }
                }
            }
        }
    }
}

@Composable
private fun RoadmapChapter(stage: RoadmapStageGroup, image: String?, compact: Boolean) {
    val count = stage.units.count { it.completedStepsCount >= UNIT_STEPS_TOTAL }
    val chapterShape = RoundedCornerShape(24.dp)
    Column(Modifier.fillMaxWidth().padding(top = 14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        SonareHairlineRule()
        Box(Modifier.fillMaxWidth().heightIn(min = if (compact) 108.dp else 150.dp)
            .testTag("roadmap_chapter_${stage.stageIndex}")) {
            if (image != null) {
                Box(Modifier.align(Alignment.CenterEnd).fillMaxWidth(if (compact) .61f else .73f)
                    .height(if (compact) 108.dp else 150.dp).clip(chapterShape)) {
                    AsyncImage(model = image, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                    Box(Modifier.fillMaxSize().background(Brush.horizontalGradient(listOf(Immersive.Base, Immersive.Base.copy(alpha = .63f),
                        Immersive.Base.copy(alpha = .23f)))))
                }
            }
            Column(Modifier.align(Alignment.BottomStart).padding(vertical = 14.dp, horizontal = 5.dp),
                verticalArrangement = Arrangement.spacedBy(5.dp)) {
                SbeKicker("Kapitel ${stage.stageIndex + 1}")
                Text(stage.stageTitle, style = daylightSerif(if (compact) 27.sp else 40.sp, lineHeightEm = 1.03f), color = Color.White,
                    modifier = Modifier.screenHeading())
                Text(roadmapCompletion(count, stage.units.size), style = InsightCaptionStyle, color = SonareColor.TextPrimary)
            }
        }
        if (image != null) ImageCredit(credit = "Illustration: KI-generiert", onPhoto = false)
    }
}

@Composable
private fun RoadmapLesson(item: PrioritizedRepoUnit, state: RoadmapNodeState, index: Int, image: String?, compact: Boolean, onStart: (() -> Unit)?) {
    val current = state == RoadmapNodeState.CURRENT
    val done = state == RoadmapNodeState.DONE
    val status = when (state) {
        RoadmapNodeState.DONE -> "Abgeschlossen"
        RoadmapNodeState.CURRENT -> "Als Nächstes · ${item.completedStepsCount} von $UNIT_STEPS_TOTAL Schritten"
        RoadmapNodeState.OPEN -> "${item.completedStepsCount} von $UNIT_STEPS_TOTAL Schritten"
        RoadmapNodeState.LOCKED -> "Gesperrt"
    }
    val color = if (current || done) RoadmapGold else SonareColor.TextSecondary
    val shape = RoundedCornerShape(17.dp)
    Row(Modifier.fillMaxWidth().testTag("roadmap_node_${item.unit.id}").clip(shape)
        .background(if (current) Immersive.Surface2 else Immersive.Base)
        .then(if (onStart != null) Modifier.clickable(role = Role.Button, onClick = onStart) else Modifier)
        .padding(vertical = 9.dp, horizontal = 8.dp), verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(if (compact) 8.dp else 12.dp)) {
        Box(Modifier.size(if (compact) 25.dp else 34.dp), contentAlignment = Alignment.Center) {
            Canvas(Modifier.fillMaxSize()) {
                val middle = size.width * .5f
                drawLine(color.copy(alpha = .32f), Offset(middle, 0f), Offset(middle, size.height), strokeWidth = 1.dp.toPx())
                drawCircle(Immersive.Base, radius = size.width * .33f)
            }
            Text("${index + 1}", style = InsightCaptionStyle, color = color)
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(item.unit.title, style = daylightSerif(if (compact) 21.sp else 24.sp, lineHeightEm = 1.1f), color = Color.White)
            Text(status, style = InsightCaptionStyle, color = color)
        }
        if (image != null && !compact) {
            AsyncImage(model = image, contentDescription = null, contentScale = ContentScale.Crop,
                modifier = Modifier.size(53.dp).clip(RoundedCornerShape(11.dp)))
        } else if (!compact) {
            Icon(pillarIcon(item.unit.mappedPillar), contentDescription = null,
                tint = pillarAccentColor(item.unit.mappedPillar), modifier = Modifier.size(24.dp))
        }
    }
}
