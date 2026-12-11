package com.example.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.example.data.curriculum.HumanReviewSources
import com.example.domain.engine.HumanReviewQueue
import com.example.domain.engine.ReviewBank
import com.example.domain.engine.ReviewItem
import com.example.domain.engine.ReviewVerdict
import com.example.ui.ds.AppButton
import com.example.ui.ds.AppButtonStyle
import com.example.ui.ds.SonareColor
import com.example.ui.ds.SonareSpace
import com.example.ui.ds.SonareType
import com.example.ui.ds.GlassPanel
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** What the review screen shows: today's cards and the honest progress numbers. */
internal data class HumanReviewUi(
    val today: List<ReviewItem>,
    val doneToday: Int,
    val quota: Int,
    val grammar: HumanReviewQueue.Progress,
    val speaking: HumanReviewQueue.Progress,
    val lastDecidedId: String?,
    val needsFix: Int
)

/**
 * Route (10 Dec 2026, owner-approved 20/10 item 8): a few model-drafted items a day, one swipe each. Right = "Stimmt" (the item flips to
 * human-reviewed provenance), left = "Fehlerhaft" (kept flagged, listed for repair). Decisions live in [com.example.domain.engine.HumanReviewStore].
 */
@Composable
internal fun HumanReviewRoute(onBack: () -> Unit) {
    val context = LocalContext.current.applicationContext
    val store = remember(context) { HumanReviewSources.store(context) }
    val items by produceState<List<ReviewItem>?>(null, context) {
        value = withContext(Dispatchers.IO) { runCatching { HumanReviewSources.load(context) }.getOrDefault(emptyList()) }
    }
    var decisions by remember { mutableStateOf(store.decisions()) }
    var lastDecided by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()
    val ui = items?.let { all ->
        val now = System.currentTimeMillis()
        val dayStart = HumanReviewQueue.dayStartMs(now, java.util.TimeZone.getDefault().getOffset(now))
        HumanReviewUi(
            today = HumanReviewQueue.today(all, decisions, dayStart),
            doneToday = decisions.values.count { it.timeMs >= dayStart },
            quota = HumanReviewQueue.DEFAULT_DAILY_QUOTA,
            grammar = HumanReviewQueue.progress(all, decisions, ReviewBank.GRAMMAR),
            speaking = HumanReviewQueue.progress(all, decisions, ReviewBank.SPEAKING),
            lastDecidedId = lastDecided,
            needsFix = decisions.values.count { it.verdict == ReviewVerdict.NEEDS_FIX }
        )
    }
    HumanReviewScreen(
        ui = ui,
        onDecide = { item, verdict ->
            lastDecided = item.id
            scope.launch {
                decisions = withContext(Dispatchers.IO) { store.decide(item.id, item.bank, verdict); store.decisions() }
            }
        },
        onUndo = {
            val id = lastDecided ?: return@HumanReviewScreen
            lastDecided = null
            scope.launch { decisions = withContext(Dispatchers.IO) { store.undo(id); store.decisions() } }
        },
        onBack = onBack
    )
}

@Composable
internal fun HumanReviewScreen(
    ui: HumanReviewUi?,
    onDecide: (ReviewItem, ReviewVerdict) -> Unit,
    onUndo: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    LaneHDaylightScreen(
        kicker = "Qualität",
        hero = LaneHHero.JOURNAL,
        showScene = false,
        title = "Inhalte prüfen",
        subtitle = "Ein paar Aufgaben am Tag. Wische nach rechts, wenn alles stimmt.",
        onBack = onBack,
        modifier = modifier.testTag("review_screen")
    ) {
        if (ui == null) {
            InsightLoading(label = "Lädt …", tag = "review_loading")
            return@LaneHDaylightScreen
        }
        Column(verticalArrangement = Arrangement.spacedBy(SonareSpace.sm)) {
            InsightLead(
                kicker = "Heute",
                headline = "Heute ${ui.doneToday} von ${ui.quota}",
                headlineTag = "review_today",
            )
            InsightBar(ui.doneToday.toFloat() / ui.quota.coerceAtLeast(1))
            Text(
                "Grammatik: ${ui.grammar.approved} von ${ui.grammar.total} geprüft · Sprechen: ${ui.speaking.approved} von ${ui.speaking.total} geprüft" +
                    if (ui.needsFix > 0) " · ${ui.needsFix} markiert" else "",
                style = InsightBodyStyle, color = SonareColor.TextSecondary,
                modifier = Modifier.testTag("review_progress")
            )
        }
        val current = ui.today.firstOrNull()
        if (current == null) {
            InsightEmpty(
                title = if (ui.doneToday >= ui.quota) "Für heute geschafft." else "Nichts mehr zu prüfen.",
                body = "Morgen kommen die nächsten Aufgaben.",
                tag = "review_done",
            )
        } else {
            // key() gives every card its own drag state, so the next card always starts centred.
            androidx.compose.runtime.key(current.id) {
                SwipeCard(current, onApprove = { onDecide(current, ReviewVerdict.APPROVED) }, onFlag = { onDecide(current, ReviewVerdict.NEEDS_FIX) })
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                AppButton(
                    text = "Fehlerhaft", onClick = { onDecide(current, ReviewVerdict.NEEDS_FIX) },
                    modifier = Modifier.weight(1f), style = AppButtonStyle.Secondary, tag = "review_flag"
                )
                AppButton(
                    text = "Stimmt", onClick = { onDecide(current, ReviewVerdict.APPROVED) },
                    modifier = Modifier.weight(1f), tag = "review_approve"
                )
            }
        }
        if (ui.lastDecidedId != null) {
            AppButton(text = "Rückgängig", onClick = onUndo, style = AppButtonStyle.Tertiary, tag = "review_undo")
        }
        InsightNote(
            "Diese Aufgaben hat ein Sprachmodell geschrieben. Du prüfst sie als Lernender, nicht als Lehrkraft: " +
                "Geprüfte Aufgaben tragen das Label „${HumanReviewQueue.APPROVED_LABEL_DE}“.",
            modifier = Modifier.testTag("review_note")
        )
    }
}

private val ApproveGreen = SonareColor.Success
private val FlagRed = SonareColor.Error

/** Horizontal swipe: past [SWIPE_COMMIT_DP] the card leaves and the matching verdict fires; short of it the card springs back. */
@Composable
private fun SwipeCard(item: ReviewItem, onApprove: () -> Unit, onFlag: () -> Unit) {
    val density = LocalDensity.current
    val commitPx = with(density) { SWIPE_COMMIT_DP.dp.toPx() }
    val offset = remember { Animatable(0f) }
    val scope = rememberCoroutineScope()
    val progress by remember { derivedStateOf { (offset.value / commitPx).coerceIn(-1f, 1f) } }
    val tint = when {
        progress > 0.05f -> ApproveGreen.copy(alpha = 0.10f + 0.30f * progress)
        progress < -0.05f -> FlagRed.copy(alpha = 0.10f + 0.30f * -progress)
        else -> Color.Transparent
    }
    Box(
        Modifier
            .fillMaxWidth()
            .offset { IntOffset(offset.value.roundToInt(), 0) }
            .graphicsLayer { rotationZ = progress * 4f }
            .clip(RoundedCornerShape(16.dp))
            .background(tint)
            .pointerInput(item.id) {
                detectHorizontalDragGestures(
                    onDragEnd = {
                        scope.launch {
                            val v = offset.value
                            if (abs(v) >= commitPx) {
                                offset.animateTo(if (v > 0) commitPx * 3 else -commitPx * 3)
                                if (v > 0) onApprove() else onFlag()
                            } else {
                                offset.animateTo(0f)
                            }
                        }
                    },
                    onDragCancel = { scope.launch { offset.animateTo(0f) } },
                    onHorizontalDrag = { change, dx ->
                        change.consume()
                        scope.launch { offset.snapTo(offset.value + dx) }
                    }
                )
            }
            .testTag("review_card")
    ) {
        GlassPanel {
            Text(
                if (item.bank == ReviewBank.GRAMMAR) "GRAMMATIK · ${item.titleDe}" else "SPRECHEN · ${item.titleDe}",
                style = SonareType.kicker, color = SonareColor.AccentText,
                modifier = Modifier.testTag("review_card_title")
            )
            item.lines.forEach { line ->
                Column(Modifier.padding(top = 6.dp)) {
                    Text(line.label, style = InsightCaptionStyle, color = SonareColor.TextTertiary)
                    Text(
                        line.text,
                        style = if (line.emphasis) SonareType.uiHeading else InsightBodyStyle,
                        color = SonareColor.TextPrimary
                    )
                }
            }
            Text(
                "← fehlerhaft      stimmt →",
                style = InsightCaptionStyle, color = SonareColor.TextTertiary,
                modifier = Modifier.padding(top = 10.dp)
            )
        }
    }
}

internal const val SWIPE_COMMIT_DP = 120
