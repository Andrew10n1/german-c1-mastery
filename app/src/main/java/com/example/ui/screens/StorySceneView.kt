package com.example.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.semantics.semantics
import com.example.ui.ds.AppButton
import com.example.ui.ds.AppButtonStyle
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.OutlinedTextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import com.example.domain.engine.BranchReplyPolicy
import com.example.domain.model.TrackBranchQuality
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.ds.daylightReading
import coil.compose.AsyncImage
import com.example.ui.theme.LocalVibePalette
import com.example.ui.ds.DsGhostAction
import com.example.ui.ds.DsSpace
import com.example.ui.ds.LocalSonareReveal
import com.example.ui.theme.renderAnimationsStatic

/**
 * Scene-player groundwork (navigation model pending the owner's verdict):
 * content model + full-bleed scene rendering + tappable words + speak step.
 * The pager/shell that hosts these scenes is decided separately.
 */

/**
 * speakerId is the stable character key across scenes (content lane maps its
 * TrackDialogueLine speakers to it). It drives the stable voice and avatar
 * color, so one character always sounds and looks the same - the "series"
 * feeling. Scene art per character depends on the art-generation pass.
 */
data class StoryLine(
    val speakerName: String?,
    val text: String,
    val speakerId: String? = null
)

data class StoryWordVerdict(
    val word: String,
    val pronouncedOk: Boolean
)

private val STORY_VOICE_POOL = listOf("Charon", "Aoede", "Kore", "Fenrir", "Puck", "Leda", "Orus", "Zephyr")

/** Deterministic per-character Gemini TTS voice, stable across scenes. */
fun stableVoiceForCharacter(speakerId: String): String =
    STORY_VOICE_POOL[kotlin.math.abs(speakerId.hashCode()) % STORY_VOICE_POOL.size]

/**
 * Maps the content lane's curated voiceKey slots (TrackCharacter.voiceKey)
 * to concrete Gemini voices. A mapped voice wins over the hash fallback so
 * the track author's intent (formal-warm, coach-energetic, ...) survives.
 * voice_learner_user_pick returns null: the learner is not voiced by TTS.
 */
fun voiceForVoiceKey(voiceKey: String): String? = when (voiceKey) {
    "voice_female_formal_warm" -> "Aoede"
    "voice_female_calm_precise" -> "Kore"
    "voice_female_executive_clear" -> "Leda"
    "voice_male_technical_measured" -> "Charon"
    "voice_male_coach_energetic" -> "Fenrir"
    "voice_learner_user_pick" -> null
    else -> null
}

/**
 * Canonical character art from the batch-1 art pass (KI-generiert). A mapped
 * portrait replaces the colored-initial chip so one character always looks
 * the same across scenes. char_uni_dr_klein is intentionally absent: her
 * canonical sheet is being redone, so she keeps the initial chip until the
 * approved portrait lands.
 */
fun characterImageResFor(speakerId: String): Int? = when (speakerId) {
    "char_uni_frau_berger" -> com.example.R.drawable.char_frau_berger
    "char_uni_dr_klein" -> com.example.R.drawable.char_dr_klein
    "char_wp_frau_dr_sommer" -> com.example.R.drawable.char_frau_dr_sommer
    "char_eng_dr_weber" -> com.example.R.drawable.char_dr_weber
    "char_coach_mark_steiner" -> com.example.R.drawable.char_mark_steiner
    "char_learner" -> com.example.R.drawable.char_learner
    else -> null
}

private val CHARACTER_COLOR_POOL = listOf(0xFF9D8CFF, 0xFF6E7CFF, 0xFFB48CFF, 0xFF8FA0FF, 0xFFC9BFFF, 0xFF7A5CFF)

/** Deterministic avatar color per character; real art replaces this later. */
fun stableColorForCharacter(speakerId: String): Color =
    // N-A-11: abs(Int.MIN_VALUE) is still negative, which produced a negative
    // index here; floorMod keeps the mapping in range for every hash.
    Color(CHARACTER_COLOR_POOL[Math.floorMod(speakerId.hashCode(), CHARACTER_COLOR_POOL.size)])

/**
 * Karaoke approximation: the TTS stream carries no word timestamps, so the
 * active word is estimated from playback progress. Honest approximation,
 * not a measured alignment.
 */
fun karaokeActiveWordCount(positionMs: Int, durationMs: Int, wordCount: Int): Int {
    if (durationMs <= 0 || wordCount <= 0) return 0
    val ratio = (positionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f)
    return (ratio * wordCount).toInt().coerceIn(0, wordCount)
}

sealed interface StoryScene {
    val id: String
    val imageUrl: String?

    /** Narration or dialogue scene: auto-playing audio, tappable words. */
    data class Narration(
        override val id: String,
        override val imageUrl: String?,
        val lines: List<StoryLine>
    ) : StoryScene

    /** Speaking scene: repeat the target sentence, then a verdict sheet. */
    data class SpeakPrompt(
        override val id: String,
        override val imageUrl: String?,
        val targetSentence: String,
        val verdict: List<StoryWordVerdict>?,
        val verdictSummaryDe: String?
    ) : StoryScene

    /**
     * Branching reply point in a coaching-track roleplay: the pre-written
     * quick replies (each with the counterpart's reaction), plus the free
     * off-script answer checked by BranchReplyPolicy. Interaction scene: no
     * auto-advance audio.
     */
    data class BranchPrompt(
        override val id: String,
        override val imageUrl: String?,
        val promptDe: String,
        val interlocutorName: String,
        /** True when the relationship calls for the formal "Sie". */
        val formalRegister: Boolean,
        val options: List<StoryBranchOption>
    ) : StoryScene
}

/** One pre-written quick reply and what the counterpart answers to it. */
data class StoryBranchOption(
    val id: String,
    val textDe: String,
    val quality: TrackBranchQuality,
    val reactionDe: String,
    val rationaleDe: String
)

private val storyLexeme = Regex("[\\p{L}\\p{M}\\p{N}]+(?:[’'‐-][\\p{L}\\p{M}\\p{N}]+)*")

/** Exact token ranges, with punctuation outside the action and no two actions per tap. */
internal fun storyLexemes(text: String): List<MatchResult> = storyLexeme.findAll(text).toList()

@Composable
fun TappableStoryText(
    text: String,
    onWordTapped: (word: String, sentence: String) -> Unit,
    modifier: Modifier = Modifier,
    karaokeActiveWords: Int = 0
) {
    val palette = LocalVibePalette.current
    val onTap by rememberUpdatedState(onWordTapped)
    val words = remember(text) { storyLexemes(text) }
    val annotatedText = remember(text, words, karaokeActiveWords, palette.primaryAccent, palette.textPrimary) {
        buildAnnotatedString {
            append(text)
            val focus = SpanStyle(textDecoration = TextDecoration.Underline)
            words.forEachIndexed { index, match ->
                val color = if (index < karaokeActiveWords) palette.primaryAccent else palette.textPrimary
                addLink(LinkAnnotation.Clickable(tag = "story_word_$index", styles = TextLinkStyles(
                    style = SpanStyle(color = color), focusedStyle = focus, hoveredStyle = focus, pressedStyle = focus
                )) { onTap(match.value, text) }, match.range.first, match.range.last + 1)
            }
        }
    }
    Text(annotatedText, style = daylightReading(21.sp, 1.38f), color = palette.textPrimary, modifier = modifier)
}

@Composable
private fun StorySpeakerChip(name: String, speakerId: String?) {
    val palette = LocalVibePalette.current
    val chipColor = speakerId?.let { stableColorForCharacter(it) } ?: palette.primaryAccent
    // 28 Nov 2026 (completion run, worker A): the name was bare chip-coloured
    // text over the scene photo — 1.06–2.54:1 on a bright image, failing for
    // all six pool colours. It now sits on an opaque cardSurface chip in
    // textPrimary (14.68:1); the character colour survives only as the avatar
    // dot/initial, whose cardSurface letter passes 4.5:1 on every pool colour
    // (7.65–9.12:1, recomputed — see the worker-A manifest).
    Surface(
        shape = CircleShape,
        color = palette.cardSurface
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(DsSpace.xs),
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
        ) {
            val portrait = speakerId?.let { characterImageResFor(it) }
            if (portrait != null) {
                AsyncImage(
                    model = portrait,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.size(22.dp).clip(CircleShape)
                )
            } else {
                Surface(shape = CircleShape, color = chipColor, modifier = Modifier.size(22.dp)) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            name.take(1).uppercase(),
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = palette.cardSurface
                        )
                    }
                }
            }
            Text(
                name,
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                color = palette.textPrimary
            )
        }
    }
}

/**
 * One full-bleed scene: edge-to-edge image, dark scrim at the bottom,
 * dialogue stacked chat-style with tappable words, pause/play control.
 */
@Composable
fun FullBleedSceneView(
    scene: StoryScene.Narration,
    isAudioPlaying: Boolean,
    onToggleAudio: () -> Unit,
    onWordTapped: (word: String, sentence: String) -> Unit,
    modifier: Modifier = Modifier,
    playbackPositionMs: Int = 0,
    playbackDurationMs: Int = 0,
    activeLineIndex: Int = 0,
    onAdvanceLine: (() -> Unit)? = null,
    hostProvidesBackdrop: Boolean = false,
    backgroundTravel: (() -> Float)? = null,
    isAudioLoading: Boolean = false
) {
    StoryNarrationPane(scene, isAudioPlaying, onToggleAudio, onWordTapped, modifier, playbackPositionMs,
        playbackDurationMs, activeLineIndex, onAdvanceLine, hostProvidesBackdrop, backgroundTravel, isAudioLoading)
}

@Composable
internal fun StoryNarrationPane(
    scene: StoryScene.Narration,
    isAudioPlaying: Boolean,
    onToggleAudio: () -> Unit,
    onWordTapped: (word: String, sentence: String) -> Unit,
    modifier: Modifier = Modifier,
    playbackPositionMs: Int = 0,
    playbackDurationMs: Int = 0,
    activeLineIndex: Int = 0,
    onAdvanceLine: (() -> Unit)? = null,
    hostProvidesBackdrop: Boolean = false,
    backgroundTravel: (() -> Float)? = null,
    isAudioLoading: Boolean = false,
    showArtwork: Boolean = true,
    inlineTransport: Boolean = true
) {
    val palette = LocalVibePalette.current
    val largeText = LocalDensity.current.fontScale > 1.2f
    val lines = rememberLazyListState()
    val live = LocalSonareReveal.current && !renderAnimationsStatic
    LaunchedEffect(activeLineIndex, isAudioPlaying, isAudioLoading, live) {
        if ((isAudioPlaying || isAudioLoading) && activeLineIndex in scene.lines.indices &&
            lines.layoutInfo.visibleItemsInfo.none { it.index == activeLineIndex }) {
            if (live) lines.animateScrollToItem(activeLineIndex) else lines.scrollToItem(activeLineIndex)
        }
    }
    BoxWithConstraints(modifier.fillMaxSize().testTag("story_scene_${scene.id}")) {
        val panelHeight = maxHeight * if (largeText) .92f else .78f
        if (showArtwork && scene.imageUrl != null) {
            AsyncImage(model = scene.imageUrl, contentDescription = null, contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize().storyPhotoTravel(backgroundTravel.takeIf { live }))
        } else if (!hostProvidesBackdrop) {
            StoryAurora()
        }
        if (showArtwork) {
            Box(Modifier.fillMaxSize().background(Brush.verticalGradient(
                0f to Color.Transparent, .45f to Color.Transparent, 1f to palette.canvasBg.copy(alpha = .92f)
            )))
        }
        // The opaque reading plane protects typography from the moving photograph.
        Surface(color = palette.canvasBg,
            shape = RoundedCornerShape(topStart = palette.visualStyle.largeRadiusDp.dp, topEnd = palette.visualStyle.largeRadiusDp.dp),
            modifier = Modifier.align(Alignment.BottomCenter).fillMaxWidth().heightIn(max = panelHeight)) {
            Column(Modifier.fillMaxWidth().padding(DsSpace.md), verticalArrangement = Arrangement.spacedBy(DsSpace.sm)) {
                if (!inlineTransport) Text("Wörter antippen für Hilfe.",
                    style = MaterialTheme.typography.labelSmall, color = palette.textSecondary)
                LazyColumn(Modifier.weight(1f, fill = false).fillMaxWidth().testTag("story_lines"), state = lines,
                    verticalArrangement = Arrangement.spacedBy(DsSpace.sm)) {
                    itemsIndexed(scene.lines) { index, line ->
                        Column(Modifier.fillMaxWidth().testTag("story_line_$index"), verticalArrangement = Arrangement.spacedBy(DsSpace.xs)) {
                            line.speakerName?.let { StorySpeakerChip(it, line.speakerId) }
                            val karaoke = if (index == activeLineIndex && isAudioPlaying) {
                                karaokeActiveWordCount(playbackPositionMs, playbackDurationMs, storyLexemes(line.text).size)
                            } else 0
                            TappableStoryText(text = line.text, onWordTapped = onWordTapped, karaokeActiveWords = karaoke)
                        }
                    }
                }
                if (inlineTransport) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(DsSpace.sm),
                        modifier = Modifier.fillMaxWidth()) {
                        Surface(shape = CircleShape, color = palette.primaryAccent, onClick = onToggleAudio,
                            modifier = Modifier.size(48.dp).testTag("story_audio_toggle")) {
                            Box(contentAlignment = Alignment.Center) {
                                val active = isAudioPlaying || isAudioLoading
                                Icon(if (active) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                    contentDescription = if (isAudioLoading) "Vorbereitung abbrechen" else if (active) "Vorlesen stoppen" else "Vorlesen",
                                    tint = palette.cardSurface, modifier = Modifier.size(20.dp))
                            }
                        }
                        Text(if (isAudioLoading) "Stimme wird vorbereitet …" else "KI-Stimme. Wörter antippen für Hilfe.",
                            style = MaterialTheme.typography.labelSmall, color = palette.textSecondary,
                            modifier = Modifier.weight(1f).testTag("story_voice_label").semantics { liveRegion = LiveRegionMode.Polite })
                    }
                    if (scene.lines.size > 1) AppButton("Nächste Zeile", { onAdvanceLine?.invoke() },
                        enabled = onAdvanceLine != null, style = AppButtonStyle.Secondary, tag = "story_next_line")
                }
            }
        }
    }
}

/** Speaking scene: target sentence, listen-again, honest AI verdict sheet content. */
@Composable
fun SpeakSceneContent(
    scene: StoryScene.SpeakPrompt,
    isAudioPlaying: Boolean,
    onListenAgain: () -> Unit,
    onWordTapped: (word: String, sentence: String) -> Unit,
    modifier: Modifier = Modifier,
    isAudioLoading: Boolean = false
) {
    StorySpeakingPane(scene, isAudioPlaying, onListenAgain, onWordTapped, modifier, isAudioLoading)
}

@Composable
internal fun StorySpeakingPane(
    scene: StoryScene.SpeakPrompt,
    isAudioPlaying: Boolean,
    onListenAgain: () -> Unit,
    onWordTapped: (word: String, sentence: String) -> Unit,
    modifier: Modifier = Modifier,
    isAudioLoading: Boolean = false,
    inlineTransport: Boolean = true
) {
    val palette = LocalVibePalette.current
    // 28 Nov 2026 (completion run, worker A): same opaque-panel treatment as
    // FullBleedSceneView — the prompt, target sentence, verdict and hint were
    // bare over the SpeakPrompt gradient (transparent to 0.4, so the top of
    // the block sat on near-zero scrim). On the opaque canvasBg panel the
    // ratios are the FullBleedSceneView ones: textPrimary 16.40:1, accent
    // 8.77:1 / 6.47:1 (large text), textSecondary 7.24:1.
    Surface(
        color = palette.canvasBg,
        shape = RoundedCornerShape(
            topStart = palette.visualStyle.largeRadiusDp.dp,
            topEnd = palette.visualStyle.largeRadiusDp.dp
        ),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(DsSpace.sm),
            modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(DsSpace.md).testTag("story_speak_${scene.id}")
        ) {
            Text(
                "Sprich den Satz nach.",
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                color = palette.primaryAccent
            )
            TappableStoryText(text = scene.targetSentence, onWordTapped = onWordTapped)
            if (inlineTransport) AppButton(
                text = if (isAudioLoading) "Vorbereitung abbrechen" else if (isAudioPlaying) "Vorlesen stoppen" else "Satz anhören",
                onClick = onListenAgain, style = AppButtonStyle.Secondary, tag = "story_speak_audio"
            )
            Text(if (scene.verdict == null) "Synthetische Stimme. Hier wird nichts aufgenommen oder bewertet."
                else "Synthetische Stimme, keine Originalaufnahme.",
                style = MaterialTheme.typography.labelSmall, color = palette.textSecondary, modifier = Modifier.testTag("story_speak_notice"))
            scene.verdict?.let { words ->
                scene.verdictSummaryDe?.let {
                    Text(
                        it,
                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                        color = palette.textPrimary
                    )
                }
                Column(verticalArrangement = Arrangement.spacedBy(DsSpace.xs)) {
                    words.forEach { verdict ->
                        Surface(
                            shape = RoundedCornerShape(palette.visualStyle.chipRadiusDp.dp),
                            color = (if (verdict.pronouncedOk) palette.tertiaryAccent else palette.warningRed).copy(alpha = 0.12f),
                            modifier = Modifier.semantics { stateDescription = if (verdict.pronouncedOk) "Laut KI passend" else "Laut KI prüfen" },
                            border = androidx.compose.foundation.BorderStroke(
                                1.dp,
                                (if (verdict.pronouncedOk) palette.tertiaryAccent else palette.warningRed).copy(alpha = 0.5f)
                            )
                        ) {
                            Text(
                                verdict.word,
                                style = MaterialTheme.typography.labelMedium,
                                color = if (verdict.pronouncedOk) palette.tertiaryAccent else palette.warningRed,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                            )
                        }
                    }
                }
                Text(
                    "KI-Einschätzung, kein Muttersprachler-Urteil.",
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.textSecondary
                )
            }
        }
    }
}

/** Quality tier of a quick reply, shown only after it is chosen. */
private fun qualityLabelDe(quality: TrackBranchQuality): String = when (quality) {
    TrackBranchQuality.EXECUTIVE_C1 -> "Stark – C1-Niveau"
    TrackBranchQuality.DEFENSIVE -> "Verteidigend – okay, aber es entsteht wenig Gespräch"
    TrackBranchQuality.INFORMAL_WEAK -> "Zu locker für die Situation"
}

/**
 * Branching reply scene (quick replies + own off-script answer): tappable
 * pre-written replies, the counterpart's scripted reaction, and a free answer
 * checked deterministically by BranchReplyPolicy. Interaction scene: no
 * auto-advance audio, so the learner can think.
 */
@Composable
fun BranchSceneContent(
    scene: StoryScene.BranchPrompt,
    onWordTapped: (word: String, sentence: String) -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalVibePalette.current
    var choiceId by rememberSaveable(scene.id) { mutableStateOf<String?>(null) }
    val chosen = scene.options.firstOrNull { it.id == choiceId }
    var ownReply by rememberSaveable(scene.id) { mutableStateOf("") }
    var checkedReply by rememberSaveable(scene.id) { mutableStateOf<String?>(null) }
    val ownFeedback = remember(checkedReply, ownReply, scene) {
        checkedReply?.takeIf { it == ownReply }?.let {
            BranchReplyPolicy.evaluate(it, scene.interlocutorName, scene.formalRegister, scene.options.map { option -> option.textDe })
        }
    }

    Column(
        verticalArrangement = Arrangement.spacedBy(DsSpace.sm),
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(topStart = palette.visualStyle.largeRadiusDp.dp, topEnd = palette.visualStyle.largeRadiusDp.dp))
            .background(palette.canvasBg)
            .verticalScroll(rememberScrollState())
            .padding(DsSpace.md)
            .testTag("story_branch_${scene.id}")
    ) {
        StorySpeakerChip(scene.interlocutorName, null)
        TappableStoryText(text = scene.promptDe, onWordTapped = onWordTapped)

        // The choice is a FORK in the story (directive §3.6), not two buttons
        // in a card: each reply is a labelled path (Weg A / Weg B …) and the
        // counterpart's reaction continues the path the learner chose.
        Text(
            "Die Geschichte gabelt sich.",
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
            color = palette.primaryAccent
        )
        Text(
            "Wähle einen Weg — jede Antwort führt die Geschichte anders weiter.",
            style = MaterialTheme.typography.bodySmall,
            color = palette.textSecondary
        )
        scene.options.forEachIndexed { index, option ->
            val pathLetter = ('A' + index).toString()
            Surface(
                shape = RoundedCornerShape(palette.visualStyle.optionRadiusDp.dp),
                color = if (chosen?.id == option.id) palette.primaryAccent.copy(alpha = 0.18f) else palette.elevatedSurface,
                onClick = { choiceId = option.id; checkedReply = null },
                modifier = Modifier.fillMaxWidth().testTag("story_branch_option_${option.id}")
                    .semantics { selected = chosen?.id == option.id }
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(DsSpace.xs),
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                ) {
                    Text(
                        "WEG $pathLetter",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = palette.primaryAccent
                    )
                    Text(
                        option.textDe,
                        style = MaterialTheme.typography.bodyMedium,
                        color = palette.textPrimary
                    )
                }
            }
        }

        chosen?.let { option ->
            Column(verticalArrangement = Arrangement.spacedBy(DsSpace.xs)) {
                Text(
                    "Die Geschichte geht weiter:",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    color = palette.primaryAccent
                )
                Text(
                    "${scene.interlocutorName}: ${option.reactionDe}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = palette.textPrimary
                )
                Text(
                    "Skriptbeispiel · " + qualityLabelDe(option.quality) + " · " + option.rationaleDe,
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.textSecondary
                )
            }
        }

        Text(
            "Oder in eigenen Worten (ohne Skript):",
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
            color = palette.primaryAccent,
            modifier = Modifier.padding(top = DsSpace.xs)
        )
        OutlinedTextField(
            value = ownReply,
            onValueChange = { if (it != ownReply) { ownReply = it; checkedReply = null } },
            placeholder = { Text("Deine Antwort an ${scene.interlocutorName} …") },
            minLines = 2,
            modifier = Modifier.fillMaxWidth().testTag("story_branch_own_input")
        )
        DsGhostAction(
            text = "Antwort prüfen",
            testTag = "story_branch_own_check",
            onClick = { checkedReply = ownReply }
        )
        ownFeedback?.let { feedback ->
            Text(
                feedback.noteDe,
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                color = if (feedback.passed) palette.tertiaryAccent else palette.warningRed,
                modifier = Modifier.testTag("story_branch_own_feedback")
            )
            Text(
                "Deterministische Textprüfung, keine CEFR-Einschätzung.",
                style = MaterialTheme.typography.labelSmall,
                color = palette.textSecondary
            )
        }
    }
}

/** Decorative only: the dialogue, source labels and practice carry the scene meaning. */
@Composable
internal fun StoryBackdropPhoto(url: String, modifier: Modifier = Modifier) {
    val palette = LocalVibePalette.current
    Box(modifier) {
        AsyncImage(model = url, contentDescription = null, contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize())
        Box(Modifier.fillMaxSize().background(Brush.verticalGradient(
            0f to palette.canvasBg.copy(alpha = .42f),
            .36f to Color.Transparent,
            1f to palette.canvasBg.copy(alpha = .94f)
        )))
    }
}

/** A quiet room when the route supplies neither a city camera nor publisher art. */
@Composable
internal fun StoryRoom(modifier: Modifier = Modifier, depth: androidx.compose.runtime.State<Float>? = null) {
    val palette = LocalVibePalette.current
    val violet = com.example.ui.ds.PaletteB.AccentVioletLight
    Canvas(modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        val parallax = (depth?.value ?: .5f) - .5f
        val vanishing = Offset(w * (.52f + parallax * .045f), h * .31f)
        fun shape(a: Offset, b: Offset, c: Offset, d: Offset): Path = Path().apply {
            moveTo(a.x, a.y)
            lineTo(b.x, b.y)
            lineTo(c.x, c.y)
            lineTo(d.x, d.y)
            close()
        }
        drawRect(brush = Brush.radialGradient(
            0f to violet.copy(alpha = .23f), .46f to palette.cardSurface, 1f to palette.canvasBg,
            center = vanishing, radius = maxOf(w, h) * .72f
        ))
        // Back window, converging walls and a closer ledge, all behind the text plane.
        val farHalf = w * .19f
        val sill = h * .42f
        val windowTop = h * .145f
        val left = vanishing.x - farHalf
        val right = vanishing.x + farHalf
        drawPath(shape(Offset(0f, 0f), Offset(left, windowTop), Offset(left, sill), Offset(0f, h * .62f)),
            Brush.horizontalGradient(listOf(palette.canvasBg, palette.elevatedSurface), endX = right))
        drawPath(shape(Offset(w, 0f), Offset(right, windowTop), Offset(right, sill), Offset(w, h * .62f)),
            Brush.horizontalGradient(listOf(palette.elevatedSurface, palette.canvasBg), startX = left, endX = w))
        drawRect(brush = Brush.verticalGradient(listOf(violet.copy(alpha = .13f), violet.copy(alpha = .32f)),
            startY = windowTop, endY = sill), topLeft = Offset(left, windowTop),
            size = androidx.compose.ui.geometry.Size(right - left, sill - windowTop))
        drawLine(palette.canvasBg.copy(alpha = .68f), Offset(vanishing.x, windowTop), Offset(vanishing.x, sill), 2.dp.toPx())
        val nearLeft = w * (.11f + parallax * .12f)
        val nearRight = w * (.89f + parallax * .12f)
        drawPath(shape(Offset(left, sill), Offset(right, sill), Offset(nearRight, h * .54f), Offset(nearLeft, h * .54f)),
            Brush.verticalGradient(listOf(palette.elevatedSurface, palette.cardSurface), startY = sill, endY = h * .54f))
    }
}

/** Calm violet stage for scenes without art: a soft glow high in the frame instead of a flat slab (11 Dec 2026). */
@Composable
internal fun StoryAurora(modifier: Modifier = Modifier) {
    val palette = LocalVibePalette.current
    Box(
        modifier.fillMaxSize().background(
            Brush.radialGradient(
                0f to com.example.ui.ds.PaletteB.AccentVioletLight.copy(alpha = 0.30f),
                0.55f to palette.cardSurface,
                1f to palette.canvasBg,
                center = androidx.compose.ui.geometry.Offset(540f, 520f),
                radius = 1400f
            )
        )
    )
}
