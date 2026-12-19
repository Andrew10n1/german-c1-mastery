package com.example.ui.screens

import com.example.MainActivity
import android.net.Uri
import androidx.activity.compose.LocalActivity
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.resource.LiveTextPool
import com.example.domain.engine.RealTextAttachment
import com.example.domain.engine.RealVideoAttachment
import com.example.domain.engine.StudyMediaKind
import com.example.domain.engine.SessionExercisePicker
import com.example.domain.engine.ArticleExerciseKind
import com.example.domain.engine.ExerciseTypeSelector
import com.example.domain.engine.mistakeCategory
import com.example.data.settings.ErrorJournalStore
import com.example.data.settings.errorJournalDataStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import com.example.domain.errorjournal.MistakeCategory
import com.example.domain.errorjournal.MistakeSkill
import com.example.ui.MainViewModel
import com.example.ui.ds.AppButton
import com.example.ui.ds.AppButtonStyle
import com.example.ui.ds.DsGhostAction
import com.example.ui.ds.DsSpace
import com.example.ui.ds.daylightSerif
import androidx.compose.ui.unit.sp
import com.example.ui.journalCorrectForm
import com.example.ui.journalMistake
import com.example.ui.theme.LocalVibePalette

/** How many exercises the daily text card offers. */
internal const val SESSION_TEXT_EXERCISES = 3

/**
 * "Text des Tages" in the daily session (8 Dec 2026): one real text (cached article or Originaltext), collapsed to title and source.
 * A tap opens up to [SESSION_TEXT_EXERCISES] exercises built through the [picker] seam from the text's own sentences, no model and
 * no invented German. Wrong answers go to the Fehler-Journal through the same path as the article exercises; every answer is
 * followed by one-tap difficulty feedback. Source controls stay separate from exercises. The attached player does not
 * mount or fetch provider content before the learner opens it.
 */
@Composable
internal fun RealTextAttachmentCard(
    text: RealTextAttachment,
    modifier: Modifier = Modifier,
    picker: SessionExercisePicker? = null
) {
    // Continuous practice (12 Dec 2026): after finishing, the learner can move on to the next-best ranked text, video or
    // podcast of the pool for as long as they like. The day's first item stays the one the plan chose.
    var current by remember(text.id) { mutableStateOf(text) }
    val seen = remember(text.id) { mutableSetOf(text.id) }
    val next = remember(current.id) { LiveTextPool.next(current.id, seen) }
    RealTextAttachmentBody(
        text = current,
        modifier = modifier,
        picker = picker,
        onNext = next?.let { n -> { seen += n.id; current = n } }
    )
}

@Composable
private fun RealTextAttachmentBody(
    text: RealTextAttachment,
    modifier: Modifier,
    picker: SessionExercisePicker?,
    onNext: (() -> Unit)?
) {
    val palette = LocalVibePalette.current
    val ranks = rememberFrequencyRanks()
    // Diagnostic-chosen kinds (Fehler-Journal + recent accuracy), read once and applied only while the card is still closed.
    var pickedKinds by remember(text.id) { mutableStateOf(setOf(ArticleExerciseKind.GAP)) }
    var open by rememberSaveable(text.id) { mutableStateOf(false) }
    var sourceOpen by rememberSaveable(text.id) { mutableStateOf(false) }
    var sourceError by remember(text.id) { mutableStateOf(false) }
    val uriHandler = LocalUriHandler.current
    val sourceUri = remember(text.sourceUrl) { Uri.parse(text.sourceUrl).takeIf { it.scheme.equals("https", ignoreCase = true) && !it.host.isNullOrBlank() } }
    val kindsContext = LocalContext.current.applicationContext
    LaunchedEffect(text.id, picker) {
        if (picker != null) return@LaunchedEffect
        val kinds = withContext(Dispatchers.IO) {
            runCatching {
                val records = ErrorJournalStore.load(kindsContext.errorJournalDataStore)
                ExerciseTypeSelector.pick(ExerciseTypeSelector.categoryCounts(records), ExerciseKindStatsStore.accuracies(kindsContext))
            }.getOrDefault(listOf(ArticleExerciseKind.GAP))
        }
        if (!open) pickedKinds = kinds.toCollection(LinkedHashSet())
    }
    val effectivePicker = picker ?: remember(ranks, pickedKinds) { SessionExercisePicker.default(ranks, pickedKinds) }
    val exercises = remember(text.id, effectivePicker) { LiveTextPool.exercisesFor(text.text, effectivePicker, SESSION_TEXT_EXERCISES) }
    val activity = LocalActivity.current as? MainActivity
    // The beat renderer has no view model parameter; the activity-scoped instance is the one MainActivity uses.
    val vm: MainViewModel? = if (open || sourceOpen) activity?.let { viewModel(viewModelStoreOwner = it) } else null
    val appContext = LocalContext.current.applicationContext
    val counted = remember(text.id) { mutableSetOf<Int>() }
    var index by rememberSaveable(text.id) { mutableIntStateOf(0) }
    var picked by rememberSaveable(text.id, index) { mutableIntStateOf(-1) }
    var correctCount by rememberSaveable(text.id) { mutableIntStateOf(0) }

    Column(
        modifier = modifier.fillMaxWidth().testTag("session_real_text"),
        verticalArrangement = Arrangement.spacedBy(DsSpace.sm)
    ) {
        Text(text.media.headerDe, style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = palette.textSecondary)
        Text(text.title, style = daylightSerif(26.sp), color = palette.textPrimary,
            modifier = Modifier.testTag("session_real_text_title").semantics { heading() })
        Text(
            "Quelle: ${text.sourceName}" + (text.band?.let { " · Niveau (Schätzung): ${it.labelDe}" } ?: ""),
            style = MaterialTheme.typography.labelSmall,
            color = palette.textSecondary,
            modifier = Modifier.testTag("session_real_text_source")
        )
        // Transcript provenance (publisher captions vs automatic captions) always travels with the source credit.
        text.noticeDe?.let { notice ->
            Text(notice, style = MaterialTheme.typography.labelSmall, color = palette.textSecondary, modifier = Modifier.testTag("session_real_text_notice"))
        }
        // In-app playback: a video transcript plays its video in the app's own player before the exercises.
        if (text.media == StudyMediaKind.VIDEO && !text.youTubeId.isNullOrBlank()) {
            RealVideoAttachmentCard(
                RealVideoAttachment(
                    id = text.id, title = text.title, sourceName = text.sourceName, pageUrl = text.sourceUrl,
                    videoUrl = com.example.youtube.YouTubeEmbed.embedUrl(text.youTubeId.orEmpty()), youTubeId = text.youTubeId
                )
            )
        } else if (text.media == StudyMediaKind.PODCAST && !text.mediaUrl.isNullOrBlank()) {
            AppButton(
                text = if (sourceOpen) "Originalaufnahme ausblenden" else "Originalaufnahme einblenden",
                onClick = { sourceOpen = !sourceOpen }, style = AppButtonStyle.Secondary, tag = "session_real_text_audio_toggle"
            )
            if (sourceOpen && !LocalDailyTempoPaused.current) SessionPodcastPlayer(text, onWordTapped = { word, sentence, title, url ->
                vm?.lookupTappedWord(word, sentence, title, url)
            })
        } else if (text.media == StudyMediaKind.VIDEO && !text.mediaUrl.isNullOrBlank()) {
            RealVideoAttachmentCard(
                RealVideoAttachment(id = text.id, title = text.title, sourceName = text.sourceName, pageUrl = text.sourceUrl, videoUrl = text.mediaUrl.orEmpty())
            )
        }
        if (sourceUri != null) {
            DsGhostAction(text = "Beim Anbieter öffnen", onClick = {
                sourceError = runCatching { uriHandler.openUri(sourceUri.toString()) }.isFailure
            }, testTag = "session_real_text_source_link")
            if (sourceError) Text("Der Link lässt sich gerade nicht öffnen.", style = MaterialTheme.typography.bodySmall,
                color = palette.textSecondary, modifier = Modifier.testTag("session_real_text_source_error"))
        }
        // Resource pipeline (12 Dec 2026): why the ranker picked this text, from real counts only.
        text.whyDe?.let { why ->
            Text(
                why,
                style = MaterialTheme.typography.labelSmall,
                color = palette.textSecondary,
                modifier = Modifier.testTag("session_real_text_why")
            )
        }
        if (open && exercises.isNotEmpty()) {
            Text(
                "Originalsätze aus diesem Text. Lücke und Antworten sind regelbasiert gebildet, ohne KI; manchmal passt mehr als ein Wort.",
                style = MaterialTheme.typography.labelSmall,
                color = palette.textSecondary
            )
            if (index >= exercises.size) {
                Text(
                    "Geschafft: $correctCount von ${exercises.size} richtig.",
                    style = MaterialTheme.typography.bodyMedium, color = palette.textPrimary,
                    modifier = Modifier.testTag("session_real_text_done")
                )
                if (onNext != null) {
                    AppButton(
                        text = "Nächste Quelle üben",
                        onClick = onNext,
                        style = AppButtonStyle.Secondary,
                        tag = "session_real_text_more"
                    )
                }
            } else {
                val e = exercises[index]
                Text("Übung ${index + 1} von ${exercises.size}", style = MaterialTheme.typography.labelSmall, color = palette.textSecondary)
                Text(e.gapSentence, style = MaterialTheme.typography.bodyMedium, color = palette.textPrimary, modifier = Modifier.testTag("session_real_text_sentence"))
                e.options.forEachIndexed { i, option ->
                    val answered = picked >= 0
                    val label = when {
                        !answered -> option
                        i == e.answerIndex -> "✓ $option"
                        i == picked -> "✗ $option"
                        else -> option
                    }
                    AppButton(
                        text = label,
                        onClick = {
                            if (!answered) {
                                picked = i
                                val ok = i == e.answerIndex
                                if (ok) correctCount++
                                if (e.kind == ArticleExerciseKind.GAP && text.band != null && counted.add(index)) LevelCalibrationStore.record(appContext, text.band!!, ok)
                                ExerciseKindStatsStore.record(appContext, e.kind, ok)
                                StudyHistoryStore.recordAnswer(appContext, text, ok)
                                if (ok) vm?.journalCorrectForm(e.answer)
                                else vm?.journalMistake(e.mistakeCategory, MistakeSkill.READING, option, e.answer, e.sentence)
                            }
                        },
                        style = AppButtonStyle.Secondary,
                        enabled = !answered,
                        tag = "session_real_text_option_$i"
                    )
                }
                if (picked >= 0) {
                    Text(e.sentence, style = MaterialTheme.typography.bodyMedium, color = palette.textPrimary, modifier = Modifier.testTag("session_real_text_solution"))
                    ExerciseFeedbackRow(itemId = e.id, band = text.band, contentColor = palette.textSecondary)
                    AppButton(
                        text = if (index + 1 < exercises.size) "Weiter" else "Fertig",
                        onClick = { index++ },
                        style = AppButtonStyle.Tertiary,
                        tag = "session_real_text_next"
                    )
                }
            }
        }
        if (exercises.isNotEmpty()) {
            DsGhostAction(
                text = if (open) "Übungen ausblenden" else if (exercises.size == 1) "Eine Übung zum Text" else "${exercises.size} Übungen zum Text",
                onClick = { open = !open },
                testTag = "session_real_text_toggle"
            )
        } else {
            Text("Für diese Quelle gibt es gerade keine Übungen.", style = MaterialTheme.typography.bodySmall,
                color = palette.textSecondary, modifier = Modifier.testTag("session_real_text_no_exercises"))
        }
    }
}

/**
 * In-app playback of a PODCAST study text (12 Dec 2026, resource pipeline): the app's own podcast player with the same
 * publisher transcript the exercises came from (cue-synced, tappable words). Audio streams from the publisher.
 */
@Composable
private fun SessionPodcastPlayer(text: RealTextAttachment, onWordTapped: (String, String, String, String?) -> Unit) {
    val audio: com.example.audio.HybridC1AudioController = com.example.audio.rememberHybridC1AudioController()
    androidx.compose.runtime.DisposableEffect(text.mediaUrl) { onDispose { audio.stop() } }
    val episode = remember(text.id) {
        com.example.audio.PodcastEpisodeItem(
            feedId = "", sourceName = text.sourceName, title = text.title, audioUrl = text.mediaUrl.orEmpty(),
            pubDate = "", durationLabel = "", summaryDe = "", sourceUrl = text.sourceUrl, transcriptUrl = text.transcriptUrl
        )
    }
    val mission = remember(text.id) {
        com.example.domain.model.MediaImmersionMission(
            id = "studytext_" + text.id, title = text.title, sourceName = text.sourceName,
            sourceType = "PODCAST", podcastFeedId = "", externalUrl = text.sourceUrl,
            contextTrack = com.example.domain.model.ContextTrack.GENERAL, mappedPillar = com.example.domain.model.C1Pillar.KONJUNKTIV,
            difficulty = "", goetheExamPartTag = "", listeningMissionDe = "",
            keyCollocationsToCatch = emptyList(), spokenFeaturesNoteDe = "",
            checkQuestionDe = "", checkOptions = emptyList(), correctOptionIndex = -1,
            checkExplanationDe = "", activeReactionPromptDe = "", sampleSovereignReactionDe = ""
        )
    }
    com.example.ui.components.PodcastPlayerCard(
        mission = mission,
        audioController = audio,
        onWordTapped = onWordTapped,
        modifier = Modifier.fillMaxWidth().testTag("session_real_text_podcast"),
        showTranscript = text.transcriptUrl != null,
        episodeOverride = episode,
        showWorkflowControls = false,
        scrollableContent = false
    )
}
