package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.data.curriculum.HumanReviewSources
import com.example.domain.engine.HumanReviewQueue
import com.example.domain.engine.HumanReviewStore
import com.example.domain.engine.ReviewBank
import com.example.domain.engine.ReviewDecision
import com.example.domain.engine.ReviewItem
import com.example.domain.engine.ReviewStoreReceipt
import com.example.domain.engine.ReviewVerdict
import com.example.ui.ds.AppButton
import com.example.ui.ds.AppButtonStyle
import com.example.ui.ds.DaylightLabel
import com.example.ui.ds.DaylightPlaces
import com.example.ui.ds.GlassPanel
import com.example.ui.ds.Immersive
import com.example.ui.ds.SonareColor
import com.example.ui.ds.SonareType
import com.example.ui.ds.daylightSerif
import com.example.ui.ds.screenHeading
import com.example.ui.theme.renderAnimationsStatic
import java.time.ZoneId
import kotlin.math.abs
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

internal data class HumanReviewUi(
    val today: List<ReviewItem>,
    val doneToday: Int,
    val quota: Int,
    val grammar: HumanReviewQueue.Progress,
    val speaking: HumanReviewQueue.Progress,
    val lastDecidedId: String?,
    val needsFix: Int,
)

internal sealed interface ReviewCommand {
    val decision: ReviewDecision
    data class Decide(override val decision: ReviewDecision) : ReviewCommand
    data class Undo(override val decision: ReviewDecision) : ReviewCommand

    fun apply(store: HumanReviewStore): ReviewStoreReceipt = when (this) {
        is Decide -> store.decideIfPending(decision)
        is Undo -> store.undoIfUnchanged(decision)
    }
}

private fun ReviewCommand.savedKey(): String = listOf(
    if (this is ReviewCommand.Decide) "decide" else "undo",
    decision.id, decision.bank.name, decision.verdict.name, decision.timeMs.toString()
).joinToString("\t")

private fun String?.savedReviewCommand(): ReviewCommand? {
    val fields = this?.split('\t') ?: return null
    if (fields.size != 5) return null
    val bank = ReviewBank.entries.firstOrNull { it.name == fields[2] } ?: return null
    val verdict = ReviewVerdict.entries.firstOrNull { it.name == fields[3] } ?: return null
    val decision = ReviewDecision(fields[1], bank, verdict, fields[4].toLongOrNull() ?: return null)
    return when (fields[0]) {
        "decide" -> ReviewCommand.Decide(decision)
        "undo" -> ReviewCommand.Undo(decision)
        else -> null
    }
}

private fun ReviewCommand.acknowledgedText(): String = when (this) {
    is ReviewCommand.Undo -> "Letzte Prüfung zurückgenommen."
    is ReviewCommand.Decide -> if (decision.verdict == ReviewVerdict.APPROVED)
        "Vorige Aufgabe bestätigt." else "Vorige Aufgabe als fehlerhaft markiert."
}

private data class ReviewRead(val items: List<ReviewItem>, val decisions: Map<String, ReviewDecision>)
private sealed interface ReviewNotice {
    data object Saving : ReviewNotice
    data object SaveFailed : ReviewNotice
    data object Changed : ReviewNotice
    data class Acknowledged(val text: String) : ReviewNotice
}

/** Bundled draft content with local learner decisions. A card advances only after an exact on-disk receipt. */
@Composable
internal fun HumanReviewRoute(
    onBack: () -> Unit,
    readItems: (() -> List<ReviewItem>)? = null,
    storeOverride: HumanReviewStore? = null,
    persist: ((ReviewCommand) -> ReviewStoreReceipt)? = null,
    now: () -> Long = System::currentTimeMillis,
    zone: ZoneId = ZoneId.systemDefault(),
) {
    val context = LocalContext.current.applicationContext
    val store = remember(context, storeOverride) { storeOverride ?: HumanReviewSources.store(context) }
    var reload by remember { mutableIntStateOf(0) }
    val read by produceState<Result<ReviewRead>?>(null, store, reload) {
        value = null
        value = withContext(Dispatchers.IO) {
            runCatching { ReviewRead(readItems?.invoke() ?: HumanReviewSources.load(context), store.decisions()) }
        }
    }
    var updated by remember(read) { mutableStateOf<Map<String, ReviewDecision>?>(null) }
    var lastConfirmedKey by rememberSaveable { mutableStateOf<String?>(null) }
    var incompleteKey by rememberSaveable { mutableStateOf<String?>(null) }
    var inFlight by remember { mutableStateOf<ReviewCommand?>(null) }
    var notice by remember { mutableStateOf<ReviewNotice?>(null) }
    var asOf by remember { mutableLongStateOf(now()) }
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val readNow by rememberUpdatedState(now)
    DisposableEffect(lifecycle) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) asOf = readNow()
        }
        lifecycle.addObserver(observer)
        onDispose { lifecycle.removeObserver(observer) }
    }
    val data = read?.getOrNull()
    val decisions = updated ?: data?.decisions.orEmpty()
    val lastConfirmed = lastConfirmedKey.savedReviewCommand()?.decision?.takeIf { decisions[it.id] == it }
    val unfinished = incompleteKey.savedReviewCommand()
    val retry = unfinished.takeIf { inFlight == null }
    LaunchedEffect(data, unfinished) {
        if (data != null && unfinished != null && inFlight == null && notice == null) {
            // A recreation may have dropped the acknowledgement. Only a fresh disk read can settle it.
            val stored = data.decisions[unfinished.decision.id]
            val applied = if (unfinished is ReviewCommand.Decide) stored == unfinished.decision else stored == null
            val conflict = stored != null && stored != unfinished.decision
            if (applied) {
                lastConfirmedKey = unfinished.savedKey().takeIf { unfinished is ReviewCommand.Decide }
                incompleteKey = null
                notice = ReviewNotice.Acknowledged(unfinished.acknowledgedText())
            } else if (conflict) {
                incompleteKey = null
                notice = ReviewNotice.Changed
            } else {
                notice = ReviewNotice.SaveFailed
            }
        }
    }
    val dayStart = HumanReviewQueue.dayStartMs(asOf, zone)
    val scope = rememberCoroutineScope()

    fun submit(command: ReviewCommand) {
        if (inFlight != null) return
        inFlight = command
        incompleteKey = command.savedKey()
        notice = ReviewNotice.Saving
        scope.launch {
            val outcome = withContext(Dispatchers.IO) { runCatching { persist?.invoke(command) ?: command.apply(store) } }
            outcome.fold(
                onSuccess = { receipt ->
                    updated = receipt.decisions
                    incompleteKey = null
                    if (receipt.applied) {
                        lastConfirmedKey = command.savedKey().takeIf { command is ReviewCommand.Decide }
                        notice = ReviewNotice.Acknowledged(command.acknowledgedText())
                    } else {
                        if (lastConfirmed != null && receipt.decisions[lastConfirmed.id] != lastConfirmed) lastConfirmedKey = null
                        notice = ReviewNotice.Changed
                    }
                    asOf = now()
                },
                onFailure = {
                    notice = ReviewNotice.SaveFailed
                }
            )
            inFlight = null
        }
    }

    val ui = data?.let { loaded ->
        val all = loaded.items
        HumanReviewUi(
            today = HumanReviewQueue.today(all, decisions, dayStart),
            doneToday = decisions.values.count { it.timeMs >= dayStart },
            quota = HumanReviewQueue.DEFAULT_DAILY_QUOTA,
            grammar = HumanReviewQueue.progress(all, decisions, ReviewBank.GRAMMAR),
            speaking = HumanReviewQueue.progress(all, decisions, ReviewBank.SPEAKING),
            lastDecidedId = lastConfirmed?.id,
            needsFix = decisions.values.count { it.verdict == ReviewVerdict.NEEDS_FIX }
        )
    }
    BackHandler(enabled = inFlight != null) { }
    HumanReviewScreen(
        ui = ui,
        onDecide = decision@{ item, verdict ->
            val items = data?.items ?: return@decision
            if (retry != null || inFlight != null) return@decision
            val timestamp = now()
            val today = HumanReviewQueue.dayStartMs(timestamp, zone)
            val exact = HumanReviewQueue.today(items, updated ?: data.decisions, today).firstOrNull()
            if (exact?.id != item.id || exact.bank != item.bank) { asOf = timestamp; return@decision }
            submit(ReviewCommand.Decide(ReviewDecision(item.id, item.bank, verdict, timestamp)))
        },
        onUndo = { if (retry == null) lastConfirmed?.let { submit(ReviewCommand.Undo(it)) } },
        onBack = { if (inFlight == null) onBack() },
        loadFailed = read?.isFailure == true,
        saving = inFlight != null,
        actionBlocked = inFlight != null || retry != null,
        actionMessage = when (val current = notice) {
            ReviewNotice.Saving -> "Wird auf diesem Gerät gespeichert …"
            ReviewNotice.SaveFailed -> "Speichern nicht bestätigt."
            ReviewNotice.Changed -> "Die Entscheidung hat sich geändert. Du siehst den gespeicherten Stand."
            is ReviewNotice.Acknowledged -> current.text
            null -> if (retry != null) "Speicherstatus wird geprüft …" else null
        },
        onRetryLoad = { reload++ },
        onRetryAction = retry?.let { command -> { submit(command) } },
    )
}

@Composable
internal fun HumanReviewScreen(
    ui: HumanReviewUi?,
    onDecide: (ReviewItem, ReviewVerdict) -> Unit,
    onUndo: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    loadFailed: Boolean = false,
    saving: Boolean = false,
    actionBlocked: Boolean = false,
    actionMessage: String? = null,
    onRetryLoad: () -> Unit = {},
    onRetryAction: (() -> Unit)? = null,
) {
    val current = ui?.today?.firstOrNull()
    val compact = LocalDensity.current.fontScale > 1.25f
    val position = when {
        loadFailed || onRetryAction != null -> .30f
        ui == null -> .16f
        current == null -> .92f
        saving -> .77f
        else -> .38f + .24f * ui.doneToday.coerceIn(0, ui.quota) / ui.quota.coerceAtLeast(1)
    }
    val chapter = rememberSonareCinematicChapter(position)
    Box(modifier.fillMaxSize().testTag("review_screen")) {
        EditorialPinnedPracticeRoom("laneh-back", onBack, artwork = {
            Box(Modifier.matchParentSize().statusBarsPadding()) {
                SonareCinematicBay(chapter, if (compact) 142.dp else 222.dp, if (compact) .51f else .8f,
                    modifier = Modifier.padding(start = 14.dp, end = 14.dp, top = 42.dp),
                    photoRes = DaylightPlaces.rothenburgGasse, surfaceTag = "review-scene",
                    textLegibilityFade = if (compact) .94f else .82f)
            }
        }) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
                Column(Modifier.widthIn(max = 620.dp).fillMaxSize()) {
                    key(current?.id ?: "review-status") {
                        Column(Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState())
                            .padding(start = 21.dp, end = 21.dp, top = 10.dp, bottom = 16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Text(if (ui == null) "QUALITÄT" else "HEUTE ${ui.doneToday} VON ${ui.quota}", style = DaylightLabel,
                                color = SonareColor.AccentText, modifier = Modifier.testTag("review_today"))
                            Text("Inhalte prüfen", style = daylightSerif(39.sp, lineHeightEm = 1.08f),
                                color = SonareColor.TextPrimary, modifier = Modifier.screenHeading())
                            when {
                                loadFailed -> InsightError("Prüfliste nicht geladen", "Die Aufgaben oder der gespeicherte Stand konnten nicht gelesen werden.",
                                    onRetryLoad, tag = "review_load_error")
                                ui == null -> InsightLoading("Prüfliste wird geladen …", "review_loading")
                                current == null -> InsightEmpty(
                                    title = if (ui.doneToday >= ui.quota) "Für heute geschafft." else "Nichts mehr zu prüfen.",
                                    body = if (ui.doneToday >= ui.quota) "Die Tagesrunde ist voll." else "Alle verfügbaren Aufgaben haben eine Entscheidung.",
                                    tag = "review_done")
                                else -> ReviewSwipeCard(current, !actionBlocked,
                                    { onDecide(current, ReviewVerdict.APPROVED) }, { onDecide(current, ReviewVerdict.NEEDS_FIX) })
                            }
                            if (ui != null) {
                                InsightBar(ui.doneToday.toFloat() / ui.quota.coerceAtLeast(1))
                                Text("Grammatik: ${ui.grammar.approved} von ${ui.grammar.total} bestätigt · Sprechen: ${ui.speaking.approved} von ${ui.speaking.total} bestätigt" +
                                    if (ui.needsFix > 0) " · ${ui.needsFix} als fehlerhaft markiert" else "",
                                    style = InsightBodyStyle, color = SonareColor.TextSecondary, modifier = Modifier.testTag("review_progress"))
                                InsightNote("Entwürfe eines Sprachmodells. „${HumanReviewQueue.APPROVED_LABEL_DE}“ bedeutet: von dir als Lernendem geprüft, nicht fachlich freigegeben.",
                                    modifier = Modifier.testTag("review_note"))
                            }
                        }
                    }
                    if (ui != null) {
                        Column(Modifier.fillMaxWidth().background(Immersive.Base).padding(start = 21.dp, end = 21.dp, top = 7.dp, bottom = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(5.dp)) {
                            if (actionMessage != null) Text(actionMessage, style = InsightBodyStyle, color = SonareColor.TextSecondary,
                                modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite }.testTag("review_action_message"))
                            if (onRetryAction != null) AppButton("Erneut speichern", onRetryAction, tag = "review_action_retry")
                            else if (current != null) {
                                val reject: () -> Unit = { onDecide(current, ReviewVerdict.NEEDS_FIX) }
                                val approve: () -> Unit = { onDecide(current, ReviewVerdict.APPROVED) }
                                if (compact) {
                                    AppButton("Stimmt", approve, enabled = !actionBlocked, tag = "review_approve")
                                    AppButton("Fehlerhaft", reject, style = AppButtonStyle.Secondary, enabled = !actionBlocked, tag = "review_flag")
                                } else Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                                    AppButton("Fehlerhaft", reject, Modifier.weight(1f), style = AppButtonStyle.Secondary,
                                        enabled = !actionBlocked, tag = "review_flag")
                                    AppButton("Stimmt", approve, Modifier.weight(1f), enabled = !actionBlocked, tag = "review_approve")
                                }
                            }
                            if (ui.lastDecidedId != null && onRetryAction == null) AppButton("Rückgängig", onUndo,
                                style = AppButtonStyle.Tertiary, enabled = !actionBlocked, tag = "review_undo")
                        }
                    }
                }
            }
        }
    }
}

/** Swipe reveals the matching verdict, but the document stays on screen until the save acknowledges it. */
@Composable
private fun ReviewSwipeCard(item: ReviewItem, enabled: Boolean, onApprove: () -> Unit, onFlag: () -> Unit) {
    val staticMotion = renderAnimationsStatic
    val threshold = with(LocalDensity.current) { SWIPE_COMMIT_DP.dp.toPx() }
    var drag by remember(item.id) { mutableFloatStateOf(0f) }
    val onRight by rememberUpdatedState(onApprove)
    val onLeft by rememberUpdatedState(onFlag)
    val canCommit by rememberUpdatedState(enabled)
    val offset by animateFloatAsState(if (staticMotion) 0f else drag * .22f, label = "review-swipe-depth")
    val progress = (drag / threshold).coerceIn(-1f, 1f)
    val tint = when {
        progress > .05f -> SonareColor.Success.copy(alpha = .16f * progress)
        progress < -.05f -> SonareColor.Error.copy(alpha = -.16f * progress)
        else -> androidx.compose.ui.graphics.Color.Transparent
    }
    GlassPanel(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(tint)
        .graphicsLayer { translationX = offset; rotationZ = if (staticMotion) 0f else progress * 2f }
        .pointerInput(item.id, enabled, threshold) {
            if (enabled) detectHorizontalDragGestures(
                onDragStart = { drag = 0f },
                onDragEnd = {
                    val chosen = drag
                    drag = 0f
                    if (canCommit && abs(chosen) >= threshold) {
                        if (chosen > 0) onRight() else onLeft()
                    }
                },
                onDragCancel = { drag = 0f },
                onHorizontalDrag = { change, amount ->
                    change.consume()
                    drag = (drag + amount).coerceIn(-threshold * 2f, threshold * 2f)
                },
            )
        }
        .testTag("review_card")) {
        Text("${item.bank.labelDe} · KI-Entwurf", style = InsightCaptionStyle, color = SonareColor.AccentText)
        Text(item.titleDe, style = daylightSerif(26.sp, lineHeightEm = 1.15f), color = SonareColor.TextPrimary,
            modifier = Modifier.screenHeading().testTag("review_card_title"))
        item.lines.forEach { line ->
            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(line.label, style = InsightCaptionStyle, color = SonareColor.TextSecondary)
                Text(line.text, style = if (line.emphasis) SonareType.readingSm else InsightBodyStyle, color = SonareColor.TextPrimary)
            }
        }
        InsightNote(when {
            progress > .25f -> "Stimmt →"
            progress < -.25f -> "← Fehlerhaft"
            else -> "← Fehlerhaft · Stimmt →"
        })
    }
}

internal const val SWIPE_COMMIT_DP = 120
