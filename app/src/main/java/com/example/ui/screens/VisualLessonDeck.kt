package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import com.example.domain.model.VisualLessonModule
import com.example.domain.model.VisualSlide
import com.example.ui.components.VisualConceptInfographic
import com.example.ui.ds.DsGhostAction
import com.example.ui.ds.DsGlowButton
import com.example.ui.theme.DsArticleTitle
import com.example.ui.theme.LocalVibePalette

/**
 * Bite-sized visual lesson. One thing on screen at a time, revealed on tap or swipe:
 *
 *  SEHEN      the diagram, large, with a one-line headline (the picture carries the idea)
 *  VERDICHTEN the before sentence as word tiles; tap and the tiles collapse into the C1 form
 *  BEISPIEL   one real sentence with the key phrase lit up
 *  FALLE      the trap, shown only when asked for
 *  CHECK      one question, big tap targets, instant green/red
 *
 * Insight/gloss/trap prose is tucked behind a tap instead of stacked. Slides come from
 * [VisualLessonModule] data, so every module renders here without per-module UI code.
 * [onCheckpoint] reports the FIRST tap per slide only (later taps are not evidence).
 */
private enum class Stage(val label: String) {
    SEHEN("SEHEN"), VERDICHTEN("VERDICHTEN"), BEISPIEL("BEISPIEL"), FALLE("FALLE"), CHECK("CHECK")
}

private data class Step(val slide: Int, val stage: Stage)

private fun stepsFor(slides: List<VisualSlide>): List<Step> = slides.flatMapIndexed { i, s ->
    buildList {
        add(Step(i, Stage.SEHEN))
        if (s.formulaBefore.isNotBlank() && s.formulaAfter.isNotBlank()) add(Step(i, Stage.VERDICHTEN))
        add(Step(i, Stage.BEISPIEL))
        add(Step(i, Stage.FALLE))
        if (s.checkpoint != null) add(Step(i, Stage.CHECK))
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun VisualLessonDeck(
    module: VisualLessonModule,
    modifier: Modifier = Modifier,
    finishText: String = "Weiter",
    onCheckpoint: (slideId: String, correctOnFirstTap: Boolean) -> Unit = { _, _ -> },
    onFinished: () -> Unit
) {
    val palette = LocalVibePalette.current
    val slides = module.slides
    if (slides.isEmpty()) return
    val steps = remember(module.id) { stepsFor(slides) }
    var index by remember(module.id) { mutableIntStateOf(0) }
    var forward by remember(module.id) { mutableStateOf(true) }
    val firstTap = remember(module.id) { mutableStateMapOf<String, Boolean>() }
    // Per-step reveal state, reset whenever the step changes.
    var compressed by remember(module.id, index) { mutableStateOf(false) }
    var trapShown by remember(module.id, index) { mutableStateOf(false) }
    var chosen by remember(module.id, index) { mutableStateOf<Int?>(null) }
    val step = steps[index]
    val slide = slides[step.slide]
    val isLast = index == steps.lastIndex

    fun advance() {
        if (isLast) onFinished() else { forward = true; index++ }
    }
    fun back() { if (index > 0) { forward = false; index-- } }

    // The primary button reveals first, then moves on.
    val primaryText = when {
        step.stage == Stage.VERDICHTEN && !compressed -> "Verdichten"
        step.stage == Stage.FALLE && !trapShown -> "Falle zeigen"
        isLast -> finishText
        else -> "Weiter"
    }
    val primaryAction: () -> Unit = {
        when {
            step.stage == Stage.VERDICHTEN && !compressed -> compressed = true
            step.stage == Stage.FALLE && !trapShown -> trapShown = true
            else -> advance()
        }
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("visual_lesson_deck")
            .pointerInput(index, compressed, trapShown) {
                var total = 0f
                detectHorizontalDragGestures(
                    onDragStart = { total = 0f },
                    onDragEnd = { if (total < -120f) primaryAction() else if (total > 120f) back() },
                    onHorizontalDrag = { _, dx -> total += dx }
                )
            },
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Segmented progress, one segment per step.
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(3.dp)) {
            steps.indices.forEach { i ->
                Box(
                    Modifier.weight(1f).height(4.dp).clip(RoundedCornerShape(2.dp))
                        .background(if (i <= index) palette.primaryAccent else palette.borderStroke)
                )
            }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(
                "${module.title.uppercase()} · KARTE ${step.slide + 1}/${slides.size}",
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = palette.textSecondary,
                maxLines = 1
            )
            Text(
                step.stage.label + if (slide.isAiSynthesized) " · KI-generiert" else "",
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = palette.primaryAccent
            )
        }

        AnimatedContent(
            targetState = index,
            transitionSpec = {
                val dir = if (forward) 1 else -1
                (slideInHorizontally { it / 4 * dir } + fadeIn()) togetherWith
                    (slideOutHorizontally { -it / 4 * dir } + fadeOut())
            },
            modifier = Modifier.fillMaxWidth().heightIn(min = 420.dp),
            label = "deckStep"
        ) { target ->
            val st = steps[target]
            val sl = slides[st.slide]
            Column(
                Modifier.fillMaxWidth().testTag("visual_step_${st.stage.name}"),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                when (st.stage) {
                    Stage.SEHEN -> SeeStage(sl)
                    Stage.VERDICHTEN -> CompressStage(sl, compressed)
                    Stage.BEISPIEL -> ExampleStage(sl)
                    Stage.FALLE -> TrapStage(sl, trapShown)
                    Stage.CHECK -> CheckStage(sl, chosen) { picked ->
                        if (chosen == null) {
                            val ok = picked == sl.checkpoint!!.correctIndex
                            if (sl.id !in firstTap) { firstTap[sl.id] = ok; onCheckpoint(sl.id, ok) }
                        }
                        chosen = picked
                    }
                }
            }
        }

        DsGlowButton(
            text = primaryText,
            onClick = primaryAction,
            testTag = if (isLast && primaryText == finishText) "visual_deck_finish" else "visual_deck_next"
        )
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            if (index > 0) DsGhostAction(text = "Zurück", onClick = { back() })
            DsGhostAction(text = "Überspringen", onClick = onFinished)
        }
    }
}

@Composable
private fun SeeStage(slide: VisualSlide) {
    val palette = LocalVibePalette.current
    Text(slide.headline, style = DsArticleTitle, color = palette.textPrimary)
    VisualConceptInfographic(
        diagramType = slide.diagramType,
        formulaBefore = slide.formulaBefore,
        formulaAfter = slide.formulaAfter,
        highlightRule = slide.highlightRule
    )
    Text(slide.subheadline, style = MaterialTheme.typography.bodyMedium, color = palette.textSecondary)
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CompressStage(slide: VisualSlide, compressed: Boolean) {
    val palette = LocalVibePalette.current
    Text(
        if (compressed) "So klingt es auf C1" else "So sagst du es auf B2",
        style = DsArticleTitle,
        color = palette.textPrimary
    )
    // Before: one tile per word. After tapping "Verdichten" the tiles fold away and the
    // compact C1 phrase takes their place, with the rule as the label between.
    AnimatedVisibility(
        visible = !compressed,
        enter = fadeIn() + expandHorizontally(),
        exit = fadeOut() + shrinkHorizontally()
    ) {
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            slide.formulaBefore.split(" ").filter { it.isNotBlank() }.forEach { w ->
                WordTile(w, palette.warningRed)
            }
        }
    }
    AnimatedVisibility(visible = compressed, enter = fadeIn() + expandHorizontally(), exit = fadeOut()) {
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            slide.formulaAfter.split(" ").filter { it.isNotBlank() }.forEach { w ->
                WordTile(w, palette.tertiaryAccent)
            }
        }
    }
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = palette.primaryAccent.copy(alpha = 0.14f),
        border = BorderStroke(1.dp, palette.primaryAccent.copy(alpha = 0.4f))
    ) {
        Text(
            slide.highlightRule,
            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
            color = palette.primaryAccent,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth().padding(12.dp)
        )
    }
    Text(slide.keyInsight, style = MaterialTheme.typography.bodyMedium, color = palette.textSecondary)
}

@Composable
private fun WordTile(word: String, color: Color) {
    val palette = LocalVibePalette.current
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = color.copy(alpha = 0.16f),
        border = BorderStroke(1.2.dp, color.copy(alpha = 0.7f))
    ) {
        Text(
            word,
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
            color = palette.textPrimary,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
        )
    }
}

@Composable
private fun ExampleStage(slide: VisualSlide) {
    val palette = LocalVibePalette.current
    val key = slide.highlightRule.substringBefore("+").trim()
    val lit = buildAnnotatedString {
        val text = slide.microExampleDe
        val at = if (key.isBlank()) -1 else text.indexOf(key, ignoreCase = true)
        if (at < 0) append(text) else {
            append(text.substring(0, at))
            withStyle(SpanStyle(color = palette.primaryAccent, fontWeight = FontWeight.Bold)) {
                append(text.substring(at, at + key.length))
            }
            append(text.substring(at + key.length))
        }
    }
    Text("Im Satz", style = DsArticleTitle, color = palette.textPrimary)
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = palette.elevatedSurface,
        border = BorderStroke(1.dp, palette.borderStroke),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(lit, style = MaterialTheme.typography.titleLarge, color = palette.textPrimary)
            Text(slide.microExampleGloss, style = MaterialTheme.typography.bodyMedium, color = palette.textSecondary)
        }
    }
}

@Composable
private fun TrapStage(slide: VisualSlide, shown: Boolean) {
    val palette = LocalVibePalette.current
    Text("Achtung, Falle", style = DsArticleTitle, color = palette.textPrimary)
    if (!shown) {
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = palette.warningRed.copy(alpha = 0.1f),
            border = BorderStroke(1.dp, palette.warningRed.copy(alpha = 0.4f)),
            modifier = Modifier.fillMaxWidth().heightIn(min = 120.dp)
        ) {
            Box(Modifier.fillMaxSize().padding(18.dp), contentAlignment = Alignment.Center) {
                Text(
                    "Hier passieren die meisten Fehler. Tippe auf „Falle zeigen“.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = palette.textSecondary,
                    textAlign = TextAlign.Center
                )
            }
        }
    } else {
        Row(verticalAlignment = Alignment.Top, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Box(Modifier.padding(top = 6.dp).size(10.dp).clip(CircleShape).background(palette.warningRed))
            Text(slide.commonTrap, style = MaterialTheme.typography.bodyLarge, color = palette.textPrimary)
        }
    }
}

@Composable
private fun CheckStage(slide: VisualSlide, chosen: Int?, onPick: (Int) -> Unit) {
    val palette = LocalVibePalette.current
    val cp = slide.checkpoint ?: return
    Text(cp.prompt, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = palette.textPrimary)
    cp.options.forEachIndexed { index, option ->
        val picked = chosen == index
        val show = chosen != null
        val correct = index == cp.correctIndex
        val border = when {
            show && correct -> palette.tertiaryAccent
            picked -> palette.warningRed
            else -> palette.borderStroke
        }
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = if (show && correct) palette.tertiaryAccent.copy(alpha = 0.14f)
            else if (picked) palette.warningRed.copy(alpha = 0.14f) else palette.elevatedSurface,
            border = BorderStroke(if (show && (correct || picked)) 1.5.dp else 1.dp, border),
            modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp).clip(RoundedCornerShape(16.dp))
                .clickable { onPick(index) }
        ) {
            Box(Modifier.padding(horizontal = 16.dp, vertical = 14.dp), contentAlignment = Alignment.CenterStart) {
                Text(option, style = MaterialTheme.typography.bodyLarge, color = palette.textPrimary)
            }
        }
    }
    chosen?.let {
        val ok = it == cp.correctIndex
        Text(
            (if (ok) "Richtig · " else "Noch prüfen · ") + cp.feedback,
            style = MaterialTheme.typography.bodyMedium,
            color = if (ok) palette.tertiaryAccent else palette.warningRed
        )
    }
}
