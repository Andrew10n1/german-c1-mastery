package com.example.ui.components.visuallearning

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.example.domain.model.GrammarRole
import com.example.ui.components.grammarRoleColor
import com.example.ui.ds.DsShape
import com.example.ui.theme.DsArticleTitle
import com.example.ui.theme.DsReadingBody
import com.example.ui.theme.LocalReducedMotion
import com.example.ui.theme.LocalVibePalette
import com.example.ui.theme.Motion
import com.example.ui.theme.reducedDuration

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun VerbToEndDiagram(
    model: VerbToEndModel,
    modifier: Modifier = Modifier
) {
    val palette = LocalVibePalette.current
    val reducedMotion = LocalReducedMotion.current
    var revealed by rememberSaveable { mutableStateOf(0) }
    // The isolation index belongs to one clause only: keying it on the clause
    // switch clears it when the learner moves main -> subordinate (B-P1-11),
    // so it can never dim the wrong word in the other clause.
    val subordinateShown = revealed >= 1
    var isolatedIndex by rememberSaveable(subordinateShown) { mutableStateOf<Int?>(null) }
    // Real verb travel (29 Nov 2026): the finite verb is one chip that
    // travels from its V2 slot to the end slot when the subordinate clause
    // is revealed. The two slots are measured in the subordinate layout
    // (the V2 slot is the word sitting at index 1, where the verb stood
    // in the main clause); the chip's own rest position is the end slot.
    // Keyed on subordinateShown so the travel replays every time the
    // subordinate clause is revealed.
    val verbIndex = model.subordinateClause.indexOfFirst { it.isFiniteVerb }
    val startSlotIndex = if (model.subordinateClause.size >= 2 && verbIndex != 1) 1 else -1
    var verbEndCentre by remember(subordinateShown) { mutableStateOf<Offset?>(null) }
    var verbStartCentre by remember(subordinateShown) { mutableStateOf<Offset?>(null) }
    var travelTarget by remember(subordinateShown) { mutableStateOf(0f) }
    val travelProgress by animateFloatAsState(
        targetValue = travelTarget,
        animationSpec = tween(
            durationMillis = reducedDuration(reducedMotion, Motion.LAYOUT_MS),
            easing = Motion.easeEnter
        ),
        label = "verbTravel"
    )
    LaunchedEffect(verbStartCentre, verbEndCentre) {
        if (verbStartCentre != null && verbEndCentre != null) travelTarget = 1f
    }
    val steps = listOf(
        "Der Hauptsatz: Das Verb steht an zweiter Stelle.",
        "Die Konjunktion erscheint — das Verb wandert ans Ende.",
        "Die Regel: Im Nebensatz steht das finite Verb am Satzende."
    )
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("verb_to_end")
            .semantics { contentDescription = "Verbstellung: Das Verb wandert im Nebensatz ans Ende" },
        shape = RoundedCornerShape(palette.visualStyle.mediumRadiusDp.dp),
        color = palette.cardSurface,
        border = BorderStroke(1.dp, palette.borderStroke)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(text = "NEBENSATZ · VERBENDSTELLUNG", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = palette.primaryAccent)
            Text(text = "Das Verb wandert ans Ende", style = DsArticleTitle, color = palette.textPrimary)

            AnimatedContent(
                targetState = subordinateShown,
                transitionSpec = { grammarTransform(reducedMotion) },
                label = "verbToEnd"
            ) { subordinate ->
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (!subordinate) {
                        Text(
                            text = "HAUPTSATZ",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = palette.textSecondary
                        )
                        FlowRow(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("verb_to_end_main"),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            model.mainClause.forEachIndexed { index, word ->
                                DiagramWordChip(
                                    word = word,
                                    dimmed = isolatedIndex != null && isolatedIndex != index,
                                    emphasised = word.isFiniteVerb,
                                    onClick = { isolatedIndex = if (isolatedIndex == index) null else index },
                                    testTag = "verb_to_end_word_$index"
                                )
                            }
                        }
                        Text(
                            text = "Das finite Verb „${model.verbText}“ steht an zweiter Stelle (V2).",
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.textSecondary
                        )
                    } else {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "NEBENSATZ",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = palette.textSecondary
                            )
                            Surface(
                                shape = DsShape.pill,
                                color = palette.primaryAccent,
                                border = BorderStroke(1.dp, palette.primaryAccent)
                            ) {
                                Text(
                                    text = model.conjunction,
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = palette.onPrimaryAccent,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                            Text(
                                text = "Konnektor",
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.primaryAccent
                            )
                        }
                        FlowRow(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("verb_to_end_subordinate"),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            model.subordinateClause.forEachIndexed { index, word ->
                                val chip: @Composable () -> Unit = {
                                    DiagramWordChip(
                                        word = word,
                                        dimmed = isolatedIndex != null && isolatedIndex != index,
                                        emphasised = word.isFiniteVerb,
                                        onClick = { isolatedIndex = if (isolatedIndex == index) null else index },
                                        testTag = "verb_to_end_word_$index"
                                    )
                                }
                                when {
                                    index == verbIndex -> {
                                        // The outer Box stays at the verb's end slot: its
                                        // measured centre IS the travel destination. The
                                        // inner chip translates from the V2 slot to here;
                                        // the outer position never moves, so the delta
                                        // cannot feed back into the measurement.
                                        Box(
                                            modifier = Modifier
                                                .onGloballyPositioned { coordinates ->
                                                    verbEndCentre = coordinates.positionInRoot() +
                                                        Offset(
                                                            coordinates.size.width / 2f,
                                                            coordinates.size.height / 2f
                                                        )
                                                }
                                                .testTag("verb_to_end_travelling_verb")
                                        ) {
                                            Box(
                                                modifier = Modifier.graphicsLayer {
                                                    val start = verbStartCentre
                                                    val end = verbEndCentre
                                                    if (start != null && end != null) {
                                                        translationX = (1f - travelProgress) * (start.x - end.x)
                                                        translationY = (1f - travelProgress) * (start.y - end.y)
                                                        alpha = 1f
                                                    } else {
                                                        // Unmeasured: invisible but laid out in
                                                        // its end slot, so the clause never
                                                        // reflows and the first measured frame
                                                        // starts the travel from the V2 slot
                                                        // instead of flashing the end state.
                                                        alpha = 0f
                                                    }
                                                }
                                            ) { chip() }
                                        }
                                    }
                                    index == startSlotIndex -> {
                                        // Measurement only: the word sitting in the V2
                                        // slot marks where the verb travels from.
                                        Box(
                                            modifier = Modifier.onGloballyPositioned { coordinates ->
                                                verbStartCentre = coordinates.positionInRoot() +
                                                    Offset(
                                                        coordinates.size.width / 2f,
                                                        coordinates.size.height / 2f
                                                    )
                                            }
                                        ) { chip() }
                                    }
                                    else -> chip()
                                }
                            }
                        }
                        // The verb's path: drawn arrow from the V2 slot to the end slot.
                        VerbTravelArrow(
                            color = palette.primaryAccent,
                            modifier = Modifier.testTag("verb_to_end_arrow")
                        )
                        Text(
                            text = "Das finite Verb „${model.verbText}“ ist ans Satzende gewandert.",
                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                            color = palette.primaryAccent
                        )
                    }
                }
            }

            if (revealed >= 2) {
                Text(
                    text = model.ruleDe
                        ?: "Die unterordnende Konjunktion „${model.conjunction}“ schickt das finite Verb ans Satzende — das ist das Zeichen eines Nebensatzes.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = palette.textPrimary
                )
            }
            RevealStepper(steps = steps, current = revealed, onStep = { revealed = it })
        }
    }
}

@Composable
private fun VerbTravelArrow(color: Color, modifier: Modifier = Modifier) {
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(16.dp)
        ) {
            val y = size.height / 2f
            val stroke = 2.dp.toPx()
            val startX = size.width * 0.12f
            val endX = size.width * 0.95f
            drawLine(color, Offset(startX, y), Offset(endX, y), strokeWidth = stroke, cap = StrokeCap.Round)
            val head = 8.dp.toPx()
            drawLine(color, Offset(endX, y), Offset(endX - head, y - head * 0.5f), strokeWidth = stroke, cap = StrokeCap.Round)
            drawLine(color, Offset(endX, y), Offset(endX - head, y + head * 0.5f), strokeWidth = stroke, cap = StrokeCap.Round)
            drawCircle(color, radius = 4.dp.toPx(), center = Offset(startX, y))
        }
        Text(
            text = "Verb wandert ans Ende →",
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
            color = color
        )
    }
}
