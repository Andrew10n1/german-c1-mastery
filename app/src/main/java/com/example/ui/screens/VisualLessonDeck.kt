package com.example.ui.screens

import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.draw.drawBehind
import androidx.compose.foundation.layout.Spacer
import androidx.compose.ui.unit.sp
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.domain.engine.VisualSupportKind
import com.example.domain.model.VisualLessonModule
import com.example.domain.model.VisualSlide
import com.example.ui.components.ConceptVisual
import com.example.ui.components.GrammarHighlight
import com.example.ui.components.InteractiveExercise
import com.example.ui.components.SuccessBurst
import com.example.ui.components.SuccessToken
import com.example.ui.ds.DsGhostAction
import com.example.ui.ds.DsGlowButton
import com.example.ui.ds.DsSpace
import com.example.ui.theme.DsArticleTitle
import com.example.ui.theme.LocalVibePalette
import com.example.ui.theme.Motion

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
 *
 * Grammar hosting (29 Nov 2026, worker W3, directive §3.3/§5.2): the deck
 * accepts the session beat's stamped [VisualSupportKind] plus the matching
 * visualisation as [grammarVisual]; SEHEN renders it in place of the
 * slide's own [ConceptVisual]. A beat with no declared support passes
 * null and renders no visual beyond the slide's diagram — never a generic
 * placeholder. The trap stage is a trap being sprung, not another quiz
 * card (fast snap-in reveal, the misconception large, the rule that
 * defuses it). Deck step transitions honour reduced motion, read once
 * per function.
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

private val deckAccent = com.example.ui.ds.SkillAccent.Lesen

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun VisualLessonDeck(
    module: VisualLessonModule,
    modifier: Modifier = Modifier,
    finishText: String = "Weiter",
    onCheckpoint: (slideId: String, correctOnFirstTap: Boolean) -> Unit = { _, _ -> },
    /**
     * The session beat's stamped visual support (see [VisualSupportKind]):
     * the beat renderer passes `beat.visualSupport` plus the matching
     * library visualisation as [grammarVisual]. Null = no declared
     * support = no hosted visual, never a generic placeholder.
     */
    visualSupport: VisualSupportKind? = null,
    grammarVisual: @Composable (() -> Unit)? = null,
    onFinished: () -> Unit
) {
    val palette = LocalVibePalette.current
    // Reduced motion, read once per function (directive §5.3): the step
    // transitions below collapse to instant under reduced motion.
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
    var rewardTrigger by remember(module.id, index) { mutableStateOf<SuccessToken?>(null) }
    val step = steps[index]
    val slide = slides[step.slide]
    val isLast = index == steps.lastIndex
    val deckHeader = remember(module.id) { BringIntoViewRequester() }
    var lastShownIndex by remember(module.id) { mutableIntStateOf(index) }
    LaunchedEffect(index) {
        if (lastShownIndex != index) {
            lastShownIndex = index
            // The previous phase's footer may have been scrolled into view. Show the new phase first.
            deckHeader.bringIntoView()
        }
    }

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
            .clip(RoundedCornerShape(16.dp))
            .background(com.example.ui.ds.Immersive.Surface1)
            .drawBehind {
                // Spec 1 and 6: flat Surface 1, one 2dp skill rule on top. No wash, no glow.
                drawRect(deckAccent.bright.copy(alpha = 0.75f), androidx.compose.ui.geometry.Offset.Zero, androidx.compose.ui.geometry.Size(size.width, 2.dp.toPx()))
            }
            .padding(18.dp)
            .testTag("visual_lesson_deck")
            .pointerInput(index, compressed, trapShown) {
                var total = 0f
                detectHorizontalDragGestures(
                    onDragStart = { total = 0f },
                    onDragEnd = { if (total < -120f) primaryAction() else if (total > 120f) back() },
                    onHorizontalDrag = { _, dx -> total += dx }
                )
            },
        verticalArrangement = Arrangement.spacedBy(DsSpace.md)
    ) {
        // No segmented bar here: the session rail, "KARTE n/m" and the stage tabs already say where you are.
        Row(Modifier.fillMaxWidth().bringIntoViewRequester(deckHeader), horizontalArrangement = Arrangement.SpaceBetween) {
            // 3 Dec 2026, Instinct (lane A): without a weight the long module title
            // claimed the full row and squeezed the stage label into a one-letter-wide
            // column that wrapped vertically; the title now ellipsizes instead.
            Text(
                "${module.title.uppercase()} · KARTE ${step.slide + 1}/${slides.size}",
                style = com.example.ui.ds.DaylightLabel,
                color = com.example.ui.ds.SonareColor.TextSecondary,
                maxLines = 2,
                overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Text(
                step.stage.label + if (slide.isAiSynthesized) " · KI-generiert" else "",
                style = com.example.ui.ds.DaylightLabel,
                color = deckAccent.glow,
                maxLines = 1
            )
        }

        AnimatedContent(
            targetState = index,
            transitionSpec = {
                val dir = if (forward) 1 else -1
                val ms = Motion.ENTER_MS
                // Direction kept (slide), fade on the text dropped: the new
                // step's text is fully legible from the first frame instead
                // of fading in over 240 ms (recon-opening-motion §B2-12, §C2).
                (slideInHorizontally(animationSpec = tween(durationMillis = ms)) { it / 4 * dir } +
                    fadeIn(animationSpec = tween(durationMillis = 0))) togetherWith
                    (slideOutHorizontally(animationSpec = tween(durationMillis = ms)) { -it / 4 * dir } +
                        fadeOut(animationSpec = tween(durationMillis = 0)))
            },
            modifier = Modifier.fillMaxWidth().heightIn(min = 220.dp),
            label = "deckStep"
        ) { target ->
            val st = steps[target]
            val sl = slides[st.slide]
            Column(
                Modifier.fillMaxWidth().heightIn(min = 220.dp).testTag("visual_step_${st.stage.name}"),
                // Top-aligned: centring left a large empty gap above the headline.
                verticalArrangement = Arrangement.spacedBy(18.dp, Alignment.Top)
            ) {
                when (st.stage) {
                    Stage.SEHEN -> SeeStage(sl, visualSupport, grammarVisual)
                    Stage.VERDICHTEN -> CompressStage(sl, compressed)
                    Stage.BEISPIEL -> ExampleStage(sl)
                    Stage.FALLE -> TrapStage(sl, trapShown)
                    Stage.CHECK -> CheckStage(sl, chosen, rewardTrigger) { picked ->
                        val correctIndex = sl.checkpoint?.correctIndex
                        if (chosen == null && correctIndex != null) {
                            val ok = picked == correctIndex
                            if (ok) rewardTrigger = SuccessToken(System.nanoTime())
                            if (sl.id !in firstTap) { firstTap[sl.id] = ok; onCheckpoint(sl.id, ok) }
                        }
                        chosen = picked
                    }
                }
            }
        }

        BeatPrimary(
            text = primaryText,
            onClick = primaryAction,
            testTag = if (isLast && primaryText == finishText) "visual_deck_finish" else "visual_deck_next"
        )
        BoxWithConstraints(Modifier.fillMaxWidth()) {
            if (maxWidth < 280.dp || LocalDensity.current.fontScale >= 1.25f) {
                Column(verticalArrangement = Arrangement.spacedBy(DsSpace.xs)) {
                    if (index > 0) BeatGhost(text = "Zurück", onClick = { back() }, modifier = Modifier.fillMaxWidth())
                    BeatGhost(text = "Karten überspringen", onClick = onFinished,
                        modifier = Modifier.fillMaxWidth(), testTag = "visual_deck_skip")
                }
            } else {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (index > 0) BeatGhost(text = "Zurück", onClick = { back() }, modifier = Modifier.weight(1f))
                    BeatGhost(text = "Karten überspringen", onClick = onFinished,
                        modifier = Modifier.weight(1f), testTag = "visual_deck_skip")
                }
            }
        }
    }
}

@Composable
private fun SeeStage(
    slide: VisualSlide,
    visualSupport: VisualSupportKind?,
    grammarVisual: @Composable (() -> Unit)?
) {
    val palette = LocalVibePalette.current
    Text(slide.headline, style = BeatHeadlineStyle, color = Color.White)
    // Hosted visual: only when the beat declared support AND the host
    // supplied the matching visualisation. Anything else renders the
    // slide's own diagram — a beat with no declared support never gets a
    // generic placeholder visual.
    if (visualSupport != null && grammarVisual != null) {
        Text(
            visualSupport.labelDe.uppercase(),
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
            color = deckAccent.glow,
            modifier = Modifier.testTag("visual_see_supported")
        )
        grammarVisual()
    } else {
        // Lane J (3 Dec 2026 Berlin, Instinct): the drawing IS the step. Big drawn diagram, one caption line.
        val archetype = when (slide.diagramType) {
            com.example.domain.model.VisualDiagramType.NOMINAL_TRANSFORM_FLOW,
            com.example.domain.model.VisualDiagramType.TEKAMOLO_PIPELINE -> com.example.domain.model.MentalDiagramArchetype.PIPELINE
            com.example.domain.model.VisualDiagramType.KONJUNKTIV_SPECTRUM -> com.example.domain.model.MentalDiagramArchetype.SPECTRUM
            com.example.domain.model.VisualDiagramType.SENTENCE_BRACKET_ARCH -> com.example.domain.model.MentalDiagramArchetype.BRACKET
            com.example.domain.model.VisualDiagramType.MODAL_PARTICLE_MATRIX -> com.example.domain.model.MentalDiagramArchetype.MATRIX_2X2
            com.example.domain.model.VisualDiagramType.COLLOCATION_NETWORK -> com.example.domain.model.MentalDiagramArchetype.BRIDGE
            com.example.domain.model.VisualDiagramType.PARTICIPLE_UNPACK_TREE,
            com.example.domain.model.VisualDiagramType.ARGUMENT_PYRAMID -> com.example.domain.model.MentalDiagramArchetype.FUNNEL
            com.example.domain.model.VisualDiagramType.CONCESSION_CONTRAST -> com.example.domain.model.MentalDiagramArchetype.SCALE
        }
        // 12 Dec 2026: the drawing is labelled with the rule's own parts ("Zwar [Punkt A]" →
        // "allerdings [Kernpunkt B]"), the last part in focus. Without at least two real parts there is
        // no drawing: an unlabelled "01 02 03" read as a stepper stuck on step 2.
        val ruleParts = remember(slide.highlightRule) {
            slide.highlightRule.split(Regex("\\s*(?:,|\\+|→|->)\\s*")).map { it.trim() }.filter { it.isNotBlank() }.take(4)
        }
        if (ruleParts.size >= 2) {
            com.example.ui.components.ConceptDrawing(
                diagramType = archetype,
                nodeCount = ruleParts.size,
                highlightIndex = ruleParts.lastIndex,
                accent = deckAccent.glow,
                ink = com.example.ui.ds.DaylightColors.Ivory,
                height = 220.dp,
                labels = ruleParts
            )
        }
        Text(
            slide.highlightRule,
            // A pattern, not prose: never hyphenate it ("allerd-ings").
            style = com.example.ui.ds.daylightSerif(24.sp, lineHeightEm = 1.2f).copy(hyphens = androidx.compose.ui.text.style.Hyphens.None),
            color = Color.White.copy(alpha = 0.9f),
            maxLines = 3,
            modifier = Modifier.fillMaxWidth(),
            textAlign = androidx.compose.ui.text.style.TextAlign.Center
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CompressStage(slide: VisualSlide, compressed: Boolean) {
    val palette = LocalVibePalette.current
    // Reduced motion, read once per function (29 Nov 2026, motion rework,
    // recon-opening-motion §B2-13 — the only reduced-motion gap in the
    // audited flow): the bare default AnimatedVisibility specs ran at full
    // duration under reduced motion, so the C1 sentence itself expanded
    // into view. Every spec below routes through reducedDuration, so under
    // reduced motion the sentence renders instantly in its end state.
    // The transformation itself stays — it is the best motion in the app.
    val ms = Motion.ENTER_MS
    Text(
        if (compressed) "So klingt es präziser" else "So sagst du es im Alltag",
        style = BeatHeadlineStyle,
        color = Color.White
    )
    // Before: one tile per word. After tapping "Verdichten" the tiles fold away and the
    // compact C1 phrase takes their place, with the rule as the label between.
    AnimatedVisibility(
        visible = !compressed,
        enter = fadeIn(animationSpec = tween(durationMillis = ms)) +
            expandHorizontally(animationSpec = tween(durationMillis = ms)),
        exit = fadeOut(animationSpec = tween(durationMillis = ms)) +
            shrinkHorizontally(animationSpec = tween(durationMillis = ms))
    ) {
        FlowRow(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            slide.formulaBefore.split(" ").filter { it.isNotBlank() }.forEach { w ->
                WordTile(w, palette.warningRed)
            }
        }
    }
    AnimatedVisibility(
        visible = compressed,
        enter = fadeIn(animationSpec = tween(durationMillis = ms)) +
            expandHorizontally(animationSpec = tween(durationMillis = ms)),
        exit = fadeOut(animationSpec = tween(durationMillis = ms))
    ) {
        FlowRow(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            slide.formulaAfter.split(" ").filter { it.isNotBlank() }.forEach { w ->
                WordTile(w, palette.tertiaryAccent)
            }
        }
    }
    Surface(
        shape = RoundedCornerShape(palette.visualStyle.mediumRadiusDp.dp),
        color = Color.White.copy(alpha = 0.12f),
        border = null
    ) {
        Text(
            slide.highlightRule,
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
            color = deckAccent.glow,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth().padding(DsSpace.lg)
        )
    }
    Text(slide.keyInsight, style = MaterialTheme.typography.bodyLarge, color = Color.White.copy(alpha = 0.88f))
}

@Composable
private fun WordTile(word: String, color: Color) {
    val palette = LocalVibePalette.current
    Surface(
        shape = RoundedCornerShape(palette.visualStyle.mediumRadiusDp.dp),
        color = color.copy(alpha = 0.16f),
        border = null
    ) {
        Text(
            word,
            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
            color = Color.White,
            modifier = Modifier.padding(horizontal = DsSpace.lg, vertical = 14.dp)
        )
    }
}

@Composable
private fun ExampleStage(slide: VisualSlide) {
    val palette = LocalVibePalette.current
    val key = slide.highlightRule.substringBefore("+").trim()
    Text("Im Satz", style = BeatHeadlineStyle, color = Color.White)
    Surface(
        shape = RoundedCornerShape(palette.visualStyle.optionRadiusDp.dp),
        color = com.example.ui.ds.Immersive.Glass,
        border = null,
        modifier = Modifier.fillMaxWidth().heightIn(min = 220.dp)
    ) {
        Column(
            Modifier.fillMaxWidth().heightIn(min = 220.dp).padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically)
        ) {
            GrammarHighlight(
                text = slide.microExampleDe,
                highlightPhrase = key,
                accent = palette.primaryAccent,
                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                color = Color.White
            )
            Text(slide.microExampleGloss, style = MaterialTheme.typography.bodyLarge, color = Color.White.copy(alpha = 0.82f))
        }
    }
}

@Composable
private fun TrapStage(slide: VisualSlide, shown: Boolean) {
    val palette = LocalVibePalette.current
    // Reduced motion, read once per function: the snap-in below collapses
    // to an instant reveal under reduced motion.
    Text("Achtung, Falle", style = BeatHeadlineStyle, color = Color.White)
    if (!shown) {
        // The bait: a closed trap. Warning-red frame, the dare — the
        // learner knows something is wrong here before they see what.
        Surface(
            shape = RoundedCornerShape(palette.visualStyle.optionRadiusDp.dp),
            color = palette.warningRed.copy(alpha = 0.1f),
            border = null,
            modifier = Modifier.fillMaxWidth().heightIn(min = 220.dp)
        ) {
            Box(Modifier.fillMaxSize().padding(18.dp), contentAlignment = Alignment.Center) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        "DIE FALLE",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                        color = palette.warningRed,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        "Hier passieren die meisten Fehler. Tippe auf „Falle zeigen“ — und sie schnappt zu.",
                        style = MaterialTheme.typography.titleMedium,
                        color = Color.White.copy(alpha = 0.82f),
                        textAlign = TextAlign.Center
                    )
                }
            }
        }
    } else {
        // The trap springs: a fast scale+fade snap (not another quiz
        // card), the misconception large, then the rule that defuses it.
        AnimatedVisibility(
            visible = true,
            enter = fadeIn(animationSpec = tween(durationMillis = Motion.FAST_MS)) +
                scaleIn(
                    initialScale = 0.94f,
                    animationSpec = tween(durationMillis = Motion.FAST_MS)
                ),
            modifier = Modifier.testTag("visual_trap_sprung")
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Box(Modifier.size(10.dp).clip(CircleShape).background(palette.warningRed))
                    Text(
                        "FALLE GESCHNAPPT",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = palette.warningRed
                    )
                }
                Text(slide.commonTrap, style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold), color = Color.White)
                Surface(
                    shape = RoundedCornerShape(palette.visualStyle.mediumRadiusDp.dp),
                    color = Color.White.copy(alpha = 0.12f),
                    border = null
                ) {
                    Text(
                        "Merke: ${slide.highlightRule}",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        color = deckAccent.glow,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth().padding(DsSpace.md)
                    )
                }
            }
        }
    }
}

@Composable
private fun CheckStage(slide: VisualSlide, chosen: Int?, rewardTrigger: SuccessToken?, onPick: (Int) -> Unit) {
    val cp = slide.checkpoint ?: return
    val palette = LocalVibePalette.current
    // Motion rework (29 Nov 2026, recon-opening-motion §B2-15/16, §C2): no
    // particle burst over the exercise any more. The celebration is the rule
    // that was applied, rendered as a quiet static chip BELOW the exercise
    // once the correct option is picked (rewardTrigger is only set on a
    // correct pick) — never an overlay, never animated.
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        InteractiveExercise(
            prompt = cp.prompt,
            options = cp.options,
            correctIndex = cp.correctIndex,
            selectedIndex = chosen,
            explanation = cp.feedback,
            lockAfterSelection = false,
            revealExplanationOnAnswer = true,
            onSelect = onPick
        )
        if (cp.assessedSkill == com.example.domain.model.C1SkillDomain.GRAMMAR) {
            SuccessBurst(
                trigger = rewardTrigger,
                accent = palette.primaryAccent,
                modifier = Modifier.fillMaxWidth(),
                verdict = "Merke: ${slide.highlightRule}"
            )
        }
    }
}
