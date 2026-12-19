package com.example.ui.screens

import android.content.Context

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.curriculum.C1CurriculumRepository
import com.example.domain.engine.LeechAction
import com.example.domain.engine.LeechPolicy
import com.example.domain.engine.LeechStore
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
import java.io.File
import java.util.UUID
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

internal data class LeechCardUi(
    val id: String,
    val expression: String,
    val meaning: String,
    val example: String,
    val trap: String,
    val lapses: Int,
    val streak: Int,
    val available: Boolean = true,
    val exampleCredit: String? = null,
)

private fun LeechStore.Attempt.encode() = listOf(id, expected.cardId, expected.sinceMs, expected.lapses,
    expected.streak, expected.lastActionId.orEmpty(), action.name, timeMs).joinToString("\t")

private fun String?.decodeAttempt(): LeechStore.Attempt? = runCatching {
    val p = this?.split('\t')?.takeIf { it.size == 8 } ?: return null
    LeechStore.Attempt(p[0], LeechStore.Leech(p[1], p[2].toLong(), p[3].toInt(), p[4].toInt(), p[5].ifEmpty { null }),
        LeechAction.valueOf(p[6]), p[7].toLong())
}.getOrNull()

internal interface LeechRoomData {
    suspend fun read(): List<LeechStore.Leech>
    suspend fun cards(records: List<LeechStore.Leech>): List<LeechCardUi>
    suspend fun apply(attempt: LeechStore.Attempt): LeechStore.Receipt
    suspend fun reconcile(attempt: LeechStore.Attempt): LeechStore.Receipt?
}

internal class LocalLeechRoomData(context: Context) : LeechRoomData {
    private val store = LeechStore(File(context.filesDir, "fsrs"))
    private val vocab by lazy { C1CurriculumRepository(context).getAllVocabCards().associateBy { it.id } }
    override suspend fun read() = withContext(Dispatchers.IO) { store.suspended() }
    override suspend fun apply(attempt: LeechStore.Attempt) = withContext(Dispatchers.IO) { store.apply(attempt) }
    override suspend fun reconcile(attempt: LeechStore.Attempt) = withContext(Dispatchers.IO) { store.reconcile(attempt) }
    override suspend fun cards(records: List<LeechStore.Leech>): List<LeechCardUi> = withContext(Dispatchers.IO) {
        records.mapIndexed { index, l ->
            val card = vocab[l.cardId]?.takeIf { it.expression.isNotBlank() && it.meaningEn.isNotBlank() }
            if (card == null) LeechCardUi(l.cardId, "Karte ${index + 1} nicht verfügbar", "", "", "", l.lapses, l.streak, available = false)
            else LeechCardUi(l.cardId, card.expression, card.meaningEn, card.exampleDe, card.trapWarning,
                l.lapses, l.streak, exampleCredit = listOfNotNull(card.exampleSource, card.exampleAuthor, card.exampleLicence)
                    .filter { it.isNotBlank() }.joinToString(" · ").ifBlank { null })
        }
    }
}

@Composable
internal fun LeechRemediationRoute(onBack: () -> Unit, onPauseEnded: () -> Unit = {}) {
    val context = LocalContext.current.applicationContext
    val source = remember(context) { LocalLeechRoomData(context) }
    LeechPracticeRoom(source, onBack, onPauseEnded)
}

@Composable
internal fun LeechPracticeRoom(source: LeechRoomData, onBack: () -> Unit, onPauseEnded: () -> Unit = {}) {
    val scope = rememberCoroutineScope()
    var records by remember { mutableStateOf<List<LeechStore.Leech>>(emptyList()) }
    var cards by remember { mutableStateOf<List<LeechCardUi>?>(null) }
    var loadFailed by remember { mutableStateOf(false) }
    var reload by remember { mutableIntStateOf(0) }
    var selected by rememberSaveable { mutableStateOf<String?>(null) }
    var pendingKey by rememberSaveable { mutableStateOf<String?>(null) }
    var message by rememberSaveable { mutableStateOf<String?>(null) }
    var saving by remember { mutableStateOf(false) }
    var recovered by remember { mutableStateOf(false) }
    val pending = pendingKey.decodeAttempt()
    val selectedCard = cards?.firstOrNull { it.id == selected } ?: cards?.firstOrNull()

    suspend fun display(receipt: LeechStore.Receipt) {
        val next = source.cards(receipt.cards)
        records = receipt.cards
        cards = next
        loadFailed = false
        pendingKey = null
        if (receipt.applied && receipt.returned) onPauseEnded()
        message = when {
            !receipt.applied -> "Der Stand hat sich geändert. Du siehst die gespeicherten Karten."
            receipt.returned -> "Vorige Pause beendet. Termin bleibt gleich."
            receipt.streakAfter == 0 -> "Gespeichert: Die Abrufserie beginnt von vorn."
            else -> "Gespeichert: ${receipt.streakAfter} von ${LeechPolicy.RELEASE_STREAK} erinnert."
        }
    }

    LaunchedEffect(source, reload) {
        loadFailed = false
        recovered = false
        try {
            val incoming = source.read()
            val available = source.cards(incoming)
            records = incoming
            cards = available
        } catch (e: CancellationException) { throw e }
        catch (_: Exception) { cards = null; loadFailed = true }
        try {
            pendingKey.decodeAttempt()?.let { source.reconcile(it)?.let { result -> display(result) } }
        } catch (e: CancellationException) { throw e }
        catch (_: Exception) { /* The original action stays available for an explicit retry. */ }
        recovered = true
    }

    fun submit(command: LeechStore.Attempt) {
        if (saving || !recovered) return
        saving = true
        pendingKey = command.encode()
        message = null
        scope.launch {
            try { display(source.apply(command)) }
            catch (e: CancellationException) { throw e }
            catch (_: Exception) { message = "Speichern nicht bestätigt." }
            finally { saving = false }
        }
    }

    fun answer(cardId: String, action: LeechAction) {
        if (pendingKey != null || saving || selectedCard?.id != cardId) return
        records.firstOrNull { it.cardId == cardId }?.let {
            submit(LeechStore.Attempt(UUID.randomUUID().toString(), it, action, System.currentTimeMillis()))
        }
    }

    BackHandler(saving) { }
    LeechRemediationScreen(cards, { id, ok -> answer(id, if (ok) LeechAction.REMEMBERED else LeechAction.MISSED) },
        { answer(it, LeechAction.RETURN) }, { if (!saving) onBack() }, selectedId = selected,
        onSelect = { if (!saving && pendingKey == null) { selected = it; message = null } },
        externalDecision = true, cardRevision = records.firstOrNull { it.cardId == selectedCard?.id }?.lastActionId,
        saving = saving, actionBlocked = saving || pending != null || !recovered, loadFailed = loadFailed,
        status = when {
            saving -> "Wird auf diesem Gerät gespeichert …"
            pending != null && recovered -> "Speichern nicht bestätigt."
            pending != null -> "Speicherstatus wird geprüft …"
            else -> message
        }, retryLoad = { reload++ }, retryAction = pending?.takeIf { !saving && recovered }?.let { exact -> { submit(exact) } })
}

@Composable
internal fun LeechRemediationScreen(
    cards: List<LeechCardUi>?,
    onAnswer: (cardId: String, success: Boolean) -> Unit,
    onRelease: (cardId: String) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    selectedId: String? = null,
    onSelect: (String) -> Unit = {},
    externalDecision: Boolean = false,
    cardRevision: String? = null,
    saving: Boolean = false,
    actionBlocked: Boolean = false,
    loadFailed: Boolean = false,
    status: String? = null,
    retryLoad: () -> Unit = {},
    retryAction: (() -> Unit)? = null,
) {
    val card = cards?.firstOrNull { it.id == selectedId } ?: cards?.firstOrNull()
    var revealed by rememberSaveable(card?.id, cardRevision) { mutableStateOf(false) }
    var confirm by rememberSaveable(card?.id) { mutableStateOf(false) }
    val wideControls = LocalDensity.current.fontScale <= 1.25f
    val phase = when {
        loadFailed || retryAction != null -> .25f
        cards == null -> .15f
        card == null -> .93f
        saving -> .75f
        revealed -> .66f
        else -> .35f + card.streak * .08f
    }
    val chapter = rememberSonareCinematicChapter(phase)
    Box(modifier.fillMaxSize().testTag("leech_screen")) {
        EditorialPinnedPracticeRoom("laneh-back", onBack, artwork = {
            Box(Modifier.matchParentSize().statusBarsPadding()) {
                SonareCinematicBay(chapter, if (wideControls) 214.dp else 146.dp, if (wideControls) .80f else .51f,
                    modifier = Modifier.padding(start = 14.dp, end = 14.dp, top = 41.dp),
                    photoRes = DaylightPlaces.heidelberg, surfaceTag = "leech_scene",
                    textLegibilityFade = if (wideControls) .81f else .93f)
            }
        }) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
                Column(Modifier.widthIn(max = 600.dp).fillMaxSize()) {
                    key(card?.id ?: "leech-status") {
                        Column(Modifier.fillMaxWidth().weight(1f).verticalScroll(rememberScrollState())
                            .padding(start = 21.dp, end = 21.dp, top = 10.dp, bottom = 16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Text(if (cards.isNullOrEmpty()) "WORTSCHATZ" else "${cards.size} PAUSIERT", style = DaylightLabel, color = SonareColor.AccentText)
                            Text("Problemwörter", style = daylightSerif(39.sp, lineHeightEm = 1.08f), color = SonareColor.TextPrimary,
                                modifier = Modifier.screenHeading())
                            when {
                                loadFailed -> InsightError("Problemwörter nicht geladen", "Der gespeicherte Stand konnte nicht gelesen werden.", retryLoad, tag = "leech_load_error")
                                cards == null -> InsightLoading("Problemwörter werden geladen …", "leech_loading")
                                card == null -> InsightEmpty("Keine pausierten Karten.", "Karten können nach wiederholtem Vergessen hier landen.", tag = "leech_empty")
                                else -> GlassPanel(Modifier.fillMaxWidth().testTag("leech_card_${card.id}")) {
                                    Text(if (!card.available) "WORTSCHATZQUELLE FEHLT" else if (revealed) "AUFLÖSUNG" else "ABRUF",
                                        style = InsightCaptionStyle, color = SonareColor.AccentText)
                                    Text(card.expression, style = daylightSerif(30.sp, lineHeightEm = 1.09f), color = SonareColor.TextPrimary,
                                        modifier = Modifier.screenHeading())
                                    InsightBar(card.streak.toFloat() / LeechPolicy.RELEASE_STREAK)
                                    Text("${card.streak} von ${LeechPolicy.RELEASE_STREAK} in Folge erinnert", style = InsightCaptionStyle,
                                        color = SonareColor.TextSecondary, modifier = Modifier.testTag("leech_streak_${card.id}"))
                                    when {
                                        !card.available -> Text("Die Bedeutung fehlt im Wortschatz.", style = InsightBodyStyle, color = SonareColor.TextSecondary)
                                        revealed -> {
                                            Text(card.meaning, style = InsightBodyStyle.copy(fontSize = 17.sp, lineHeight = 24.sp), color = SonareColor.TextPrimary)
                                            Text(VOCAB_MEANING_PROVENANCE, style = InsightCaptionStyle, color = SonareColor.TextSecondary,
                                                modifier = Modifier.testTag("leech_meaning_provenance_${card.id}"))
                                            if (card.example.isNotBlank()) Text("„${card.example}“", style = SonareType.readingSm, color = SonareColor.TextPrimary)
                                            card.exampleCredit?.let { Text(it, style = InsightCaptionStyle, color = SonareColor.TextSecondary) }
                                            if (card.trap.isNotBlank()) Text("Achtung: ${card.trap}", style = InsightBodyStyle, color = SonareColor.AccentText)
                                        }
                                        else -> Text("Sag die Bedeutung, bevor du sie aufdeckst.", style = InsightBodyStyle, color = SonareColor.TextSecondary)
                                    }
                                }
                            }
                            if (card != null) {
                                if (card.available) AppButton("Pause beenden", { confirm = true }, enabled = !actionBlocked,
                                    style = AppButtonStyle.Tertiary, tag = "leech_release_${card.id}")
                                if ((cards?.size ?: 0) > 1) {
                                    Text("Pausierte Karten", style = SonareType.title2, color = SonareColor.TextPrimary, modifier = Modifier.screenHeading())
                                    cards.orEmpty().filter { it.id != card.id }.forEach { other ->
                                        AppButton(other.expression, { confirm = false; onSelect(other.id) }, enabled = !actionBlocked,
                                            style = AppButtonStyle.Secondary, tag = "leech_select_${other.id}")
                                    }
                                }
                                InsightNote("Du bewertest deine Erinnerung selbst. Drei Abrufe in Folge beenden die Pause. Der bisherige Termin ändert sich nicht.")
                            }
                        }
                    }
                    if (status != null || card != null) {
                        Column(Modifier.fillMaxWidth().background(Immersive.Base).padding(start = 21.dp, end = 21.dp, top = 7.dp, bottom = 9.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            if (status != null && !confirm) Text(status, style = InsightBodyStyle, color = SonareColor.TextSecondary,
                                modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite }.testTag("leech_status"))
                            when {
                                retryAction != null -> AppButton("Erneut speichern", retryAction, tag = "leech_retry")
                                saving || card == null || actionBlocked -> Unit
                                confirm -> {
                                    Text("Karte ohne weiteren Abruf freigeben?", style = InsightBodyStyle, color = SonareColor.TextPrimary)
                                    AppButton("Pause beenden", { confirm = false; onRelease(card.id) }, tag = "leech_confirm_release_${card.id}")
                                    AppButton("Karte pausiert lassen", { confirm = false }, style = AppButtonStyle.Secondary, tag = "leech_cancel_release")
                                }
                                !card.available -> AppButton("Pause beenden", { confirm = true }, style = AppButtonStyle.Secondary, tag = "leech_release_${card.id}")
                                !revealed -> AppButton("Bedeutung zeigen", { revealed = true }, tag = "leech_reveal_${card.id}")
                                wideControls -> Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    AppButton("Noch nicht", { if (!externalDecision) revealed = false; onAnswer(card.id, false) }, Modifier.weight(1f),
                                        style = AppButtonStyle.Secondary, tag = "leech_miss_${card.id}")
                                    AppButton("Gewusst", { if (!externalDecision) revealed = false; onAnswer(card.id, true) }, Modifier.weight(1f), tag = "leech_hit_${card.id}")
                                }
                                else -> {
                                    AppButton("Gewusst", { if (!externalDecision) revealed = false; onAnswer(card.id, true) }, tag = "leech_hit_${card.id}")
                                    AppButton("Noch nicht", { if (!externalDecision) revealed = false; onAnswer(card.id, false) }, style = AppButtonStyle.Secondary, tag = "leech_miss_${card.id}")
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
