package com.example.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.LearningObservationEntity
import com.example.domain.engine.MasterControlState
import com.example.domain.engine.toProficiencyProfile
import com.example.ui.components.C1RadarChart
import com.example.ui.ds.DsGhostAction
import com.example.ui.ds.DsGlowButton
import com.example.ui.ds.DsKickerStyle
import com.example.ui.ds.DsScreen
import com.example.ui.ds.DsSkeletonLines
import com.example.ui.ds.DsStateKind
import com.example.ui.ds.DsStateView
import com.example.ui.ds.DsSectionHeader
import com.example.ui.ds.DsSpace
import com.example.ui.icons.AppIcon
import com.example.ui.theme.LocalVibePalette
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Experience direction §01 / move 1 (29 Nov 2026): a focus or evidence
 * line must never show a synthesised proficiency percentage. The engine
 * builds evidence summaries as " · "-separated clauses; with zero
 * evaluated attempts the accuracy clause is the mastery prior, labelled
 * "Schätzung X %" (DiagnosticStateModels.toProficiencyProfile, 26 Nov
 * 2026 change: "Schätzung X % · noch keine bewerteten Belege"). That
 * clause is dropped here at the presentation layer — the engine still
 * emits it, so this file strips it where it renders. What remains is the
 * real evidence: the open-error count and "noch keine bewerteten Belege".
 * Measured accuracy ("Genauigkeit X % · N gültige Belege", attempts > 0)
 * is NOT stripped: it is measured over real evaluated items and always
 * arrives with its count, so it is evidence, not synthesis. Pure and
 * unit-testable; see TodayFocusEvidenceTest (UNRUN — no JDK here).
 */
internal fun evidenceSummaryWithoutEstimate(summaryDe: String): String =
    summaryDe.split(" · ").filterNot { it.trimStart().startsWith("Schätzung") }.joinToString(" · ")

/**
 * Heute — a personal learning editorial, not a dashboard (29 Nov 2026, W1,
 * directive §3.1). One issue per day: dateline, headline, one-line focus,
 * lead item, three-item route. The composition is dynamic because its
 * inputs are: the focus line (the engine's evidence report when it has
 * one, otherwise the weakest pillar in words from the diagnostic
 * snapshots), the lead beat's pillar imagery, and the review backlog.
 *
 * Deleted against "does this change what the learner does next?" (§1.6):
 * the C1-Index/Readiness stat row (it restated the radar below it, with
 * less detail), the weekly-performances pill, the 2x2 action grid
 * (replaced by three quiet foot links — the dock already navigates), the
 * "Weiterlernen" module card, the "Entdecke etwas Neues" cards, the story
 * arcs, the decision-feed "Warum diese Empfehlung?" card (the evidence
 * report's own why answers the same question for today's focus), the goal
 * ring and the stat pills in the masthead, and the auroraWash on the
 * masthead (decorative gradient, §4.2). The radar chart is gated on real
 * evaluated data (29 Nov 2026, graph lane): a completed placement or at
 * least one pillar with session attempts — Day-1 priors alone no longer
 * render an empty chart. "Deine Säulen" sits exactly where the visual
 * pass put it.
 *
 * Signature stays stable for the paused screen-contract test. Parameters
 * that no longer render anything on this screen (learningObservations,
 * onOpenProfile, storyArcs, accentStyle) are kept for that contract:
 * Profile is reached from the quiet dock, and the story lives where the
 * reader meets it.
 *
 * Visual-first de-text (29 Nov 2026): the last three glass boxes are gone —
 * the adaptive-prep skeleton, the prep error and the radar chart all render
 * unboxed. The radar is now the screen's open visual under "Deine Säulen",
 * the way the NatGeo board lets one image lead. Nothing else cut: this
 * file already went through the W1 editorial redesign (masthead, one-line
 * focus, route, quiet foot links), so there was no explanatory prose left
 * to remove — every remaining line is a count, a status or a decision.
 * NOTE: despite the name, this file renders the Heute home screen
 * (MainActivity wires it to the Heute destination); the name is pre-existing.
 *
 * Experience direction §01 / move 1 (29 Nov 2026): no invented numbers.
 * The focus line no longer renders the engine's synthesised estimate —
 * evidenceSummaryWithoutEstimate drops the "Schätzung N %" clause, so a
 * zero-evidence pillar reads "Keine offenen Fehler · noch keine bewerteten
 * Belege" instead of "… · Schätzung 45 % · …". The "Warum heute dieser
 * Fokus?" block is evidence-only (stripped why + evidence lines, plus the
 * weakest pillar's actual open errors when the focus is that pillar).
 */
@Composable
fun CoachHomeScreen(
    openSubScreen: (String) -> Unit = {},
    controlState: MasterControlState,
    learningObservations: List<LearningObservationEntity>,
    onStartSession: (Int) -> Unit,
    onOpenProfile: () -> Unit = {},
    isAdaptiveTaskPreparing: Boolean = false,
    adaptiveTaskPreparationError: String? = null,
    accentStyle: com.example.ui.theme.AccentStyle = com.example.ui.theme.AccentStyle.DEFAULT,
    resumeAvailable: Boolean = false,
    onResumeSession: () -> Unit = {},
    storyArcs: List<com.example.domain.engine.StoryArcState> = emptyList(),
    modifier: Modifier = Modifier
) {
    val palette = LocalVibePalette.current
    val queue = controlState.dailySessionQueue
    val totalMinutes = queue.sumOf { it.estimatedMinutes }.takeIf { it > 0 }
        ?: controlState.directive.estimatedMinutes
    // §7.9: flexible per-session duration; defaults to the curated plan length,
    // snapped to the nearest selectable option (15/25/35/45/60).
    val durationOptions = listOf(15, 25, 35, 45, 60)
    // (Bug scan A-10, 29 Nov 2026.) The choice was keyed on totalMinutes, so
    // any queue refresh that changed the total silently reset the user's
    // explicit pick back to the nearest option. Seeded once from the plan
    // length; the user's pick is theirs until they change it.
    var selectedMinutes by remember {
        mutableStateOf(durationOptions.minByOrNull { kotlin.math.abs(it - totalMinutes) } ?: 35)
    }
    // (Bug scan A-11, 29 Nov 2026.) Dateline and greeting were frozen at
    // first composition — an app open across midnight or an hour boundary
    // kept showing yesterday's date and the wrong greeting. Both are cheap
    // to compute, so they are read fresh on every composition.
    val dateline = SimpleDateFormat("EEEE · d MMMM", Locale.GERMAN).format(Date())
    val greeting = when (java.util.Calendar.getInstance().get(java.util.Calendar.HOUR_OF_DAY)) {
        in 5..10 -> "Guten Morgen."
        in 11..17 -> "Guten Tag."
        else -> "Guten Abend."
    }
    val directive = controlState.directive

    // §6.2: genuinely due reviews (seen before, SRS state exists) — the
    // backlog is the story when it exists, not a badge on a card. New
    // expressions (never studied) are not a backlog and get no line.
    val dueReviewCards = remember(controlState.orderedSrsCards) {
        controlState.orderedSrsCards.filter { it.isDue && it.state != null }
    }

    // Weakness ranking from the engine's own diagnostic snapshots: the
    // profile projection sorts weakest-first (lowest mastery, then most
    // open mistakes) and labels zero-attempt pillars as estimates
    // ("Schätzung") — but the label still carries the synthesised prior
    // percentage, so the focus line strips that clause before rendering
    // (evidenceSummaryWithoutEstimate, experience direction §01 / move 1,
    // 29 Nov 2026). A prior is never presented as measured.
    val weaknessRanking = remember(controlState.pillarSnapshots, controlState.unresolvedMistakes) {
        controlState.toProficiencyProfile().remainingWeaknesses
    }
    val weakest = weaknessRanking.firstOrNull()

    // Today's focus, one line, specific — in this order: the engine's
    // evidence report in its own words; the weakest pillar with its
    // evidence summary; the directive's headline; nothing (masthead omits
    // the standfirst rather than inventing one).
    val evidenceReport = controlState.learnerEvidenceReport
    val focusLine: String? = when {
        evidenceReport != null && evidenceReport.todayFocusDe.isNotBlank() ->
            evidenceReport.todayFocusDe
        weakest != null -> "${weakest.pillar.shortLabel}: ${evidenceSummaryWithoutEstimate(weakest.evidenceSummaryDe)}"
        directive.headline.isNotBlank() -> directive.headline
        else -> null
    }

    DsScreen(modifier = modifier) {
        // Exam Stage (30 Nov 2026): the lead beat is the day's subject, so it
        // is promoted out of the route list into the lit stage. The route
        // below keeps the remaining beats as an index.
        val stageLead = queue.firstOrNull()
        val stagePhrase = stageLead?.srsCards?.firstOrNull()?.card?.let { card ->
            ExamStagePhrase(
                german = card.expression,
                meaning = card.meaningEn.takeIf { it.isNotBlank() }
            )
        }
        // Every-day utility (30 Nov 2026): coach and profile are one quiet
        // line above the stage — secondary destinations, never dock tabs. The
        // stage below keeps the one loud action.
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = androidx.compose.ui.Alignment.CenterVertically
        ) {
            Text(
                text = "Ä",
                style = MaterialTheme.typography.headlineMedium,
                color = palette.textPrimary
            )
            androidx.compose.foundation.layout.Spacer(Modifier.weight(1f))
            Text(
                text = "Coach",
                style = MaterialTheme.typography.labelLarge,
                color = palette.textSecondary,
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .clickable(role = androidx.compose.ui.semantics.Role.Button) {
                        openSubScreen(com.example.ROUTE_COACH)
                    }
                    .padding(horizontal = DsSpace.sm, vertical = DsSpace.md)
            )
            Text(
                text = "Profil",
                style = MaterialTheme.typography.labelLarge,
                color = palette.textSecondary,
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .clickable(role = androidx.compose.ui.semantics.Role.Button, onClick = onOpenProfile)
                    .padding(horizontal = DsSpace.sm, vertical = DsSpace.md)
            )
        }

        ExamStageHero(
            dateline = dateline,
            greeting = greeting,
            eyebrow = stageLead?.let { "C1 Prüfung · Modul ${it.sectorNumber}" }
                ?: "C1 Prüfung · Dein Tag",
            headline = stageLead?.title?.takeIf { it.isNotBlank() }
                ?: directive.headline.takeIf { it.isNotBlank() }
                ?: "Ein Text. Eine Frage. Ein Tag, der zählt.",
            standfirst = if (stageLead != null) {
                // The engine's own words about today, else the beat's reason.
                // Never the directive headline here: with an empty queue that
                // string is already the stage headline, and the stage would
                // print it twice.
                focusLine?.takeIf { it != stageLead.title } ?: routeWhyToday(stageLead)
            } else {
                "Wähle einen Text für heute: lesen, eine Prüfungsfrage beantworten, drei Schlüsselbegriffe mitnehmen."
            },
            phrase = stagePhrase,
            minutesToday = controlState.minutesToday,
            goalMinutes = controlState.dailyGoalMinutes,
            actionLabel = if (stageLead == null) {
                "Heutigen Text wählen"
            } else {
                "Session beginnen · $selectedMinutes Min"
            },
            // With no queue there is nothing to start, so the stage's single
            // action does what its label says and opens Entdecken instead of
            // launching an empty session.
            onAction = {
                if (stageLead == null) openSubScreen("explore") else onStartSession(selectedMinutes)
            }
        )

        // The backlog, as a line of the issue — never a badge.
        if (dueReviewCards.isNotEmpty()) {
            Text(
                text = "${dueReviewCards.size} Ausdrücke zur Wiederholung fällig.",
                style = MaterialTheme.typography.bodySmall,
                color = palette.textSecondary
            )
        }

        // Critical weakness in words: open mistakes flow into the route.
        if (controlState.unresolvedMistakes.isNotEmpty()) {
            Text(
                text = "${controlState.unresolvedMistakes.size} offene Stolpersteine — " +
                    "dein Coach priorisiert sie in der nächsten Session.",
                style = MaterialTheme.typography.bodySmall,
                color = palette.textSecondary
            )
        }

        // "Warum heute?": the evidence-based reason for today's focus (spec 25 Nov 2026 §4).
        // Shown only when the engine has enough scored evidence; never invented.
        // Recomposed (29 Nov 2026, W1): no card, no icon chips — one quiet
        // toggle under the focus line, expanding to the why + its evidence.
        // Experience direction §01 / move 1 (29 Nov 2026): the expanded block
        // is evidence-only. The engine's why + evidence lines render with
        // any synthesised estimate segment stripped
        // (evidenceSummaryWithoutEstimate — the engine's measured averages
        // arrive with their evaluated counts, so they stay). And when
        // today's focus IS the weakest pillar (no evidence report), the
        // block shows that pillar's actual open errors — wrong form →
        // right form — so the learner sees what is really wrong, not a
        // percentage. The error lines render only in that weakest-focus
        // case, so an error is never attributed to a different focus than
        // the one in the focus line above.
        val focusIsWeakestPillar = evidenceReport?.todayFocusDe.isNullOrBlank()
        val weakestOpenErrors = if (focusIsWeakestPillar) {
            weakest?.openMistakeExamples.orEmpty()
        } else {
            emptyList()
        }
        val showWhy = (evidenceReport != null && evidenceReport.todayFocusDe.isNotBlank() && evidenceReport.todayWhyDe.isNotBlank()) ||
            weakestOpenErrors.isNotEmpty()
        if (showWhy) {
            var whyExpanded by remember { mutableStateOf(false) }
            Column(verticalArrangement = Arrangement.spacedBy(DsSpace.xs)) {
                DsGhostAction(
                    text = if (whyExpanded) "Warum? ausblenden" else "Warum heute dieser Fokus?",
                    onClick = { whyExpanded = !whyExpanded }
                )
                if (whyExpanded) {
                    if (evidenceReport != null && evidenceReport.todayFocusDe.isNotBlank() && evidenceReport.todayWhyDe.isNotBlank()) {
                        Text(
                            text = evidenceSummaryWithoutEstimate(evidenceReport.todayWhyDe),
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.textSecondary,
                            maxLines = 3,
                            overflow = TextOverflow.Ellipsis
                        )
                        evidenceReport.todayWhyEvidence.take(2).forEach { line ->
                            Text(
                                text = evidenceSummaryWithoutEstimate(line),
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.textSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    weakestOpenErrors.take(2).forEach { example ->
                        Text(
                            text = "\"${example.wrongChoice}\" → \"${example.correctForm}\"",
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.textSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        // The route: the lead now lives on the stage above, so this list is
        // the index of what comes after it.
        TodayRoute(
            queue = queue,
            onStart = null,
            startLabel = null,
            emptyHeadline = directive.headline,
            emptyBadgeText = directive.badgeText,
            onExplore = { openSubScreen("explore") },
            leadInHero = true
        )

        // Session length is the route's decision: how long today's issue runs.
        if (queue.isNotEmpty()) {
            Column(verticalArrangement = Arrangement.spacedBy(DsSpace.xs)) {
                Text(
                    text = "WIE LANGE HEUTE?",
                    style = DsKickerStyle,
                    color = palette.textSecondary
                )
                DurationSegments(
                    options = durationOptions,
                    selected = selectedMinutes,
                    onSelect = { selectedMinutes = it }
                )
                if (selectedMinutes != totalMinutes) {
                    Text(
                        text = "Aktueller Pfad ≈ $totalMinutes Min. Gewählte Sessionlänge: $selectedMinutes Min.",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.textSecondary,
                        modifier = Modifier.testTag("duration_plan_note")
                    )
                }
            }
        }

        // §6.2 recommendation order: an interrupted session resumes first.
        if (resumeAvailable) {
            DsGlowButton(
                text = "Unterbrochene Session fortsetzen",
                onClick = onResumeSession,
                icon = AppIcon.PLAY,
                testTag = "resume_session_btn"
            )
        }

        // Adaptive task preparation states
        if (isAdaptiveTaskPreparing) {
            DsSkeletonLines(lineCount = 3)
        }
        adaptiveTaskPreparationError?.let { error ->
            DsStateView(
                kind = DsStateKind.ERROR,
                title = "Vorbereitung fehlgeschlagen",
                body = error
            )
        }

        // Skill map (28 Nov 2026, visual pass, worker B): the six-pillar radar
        // from VisualInfographics.kt, fed by the live diagnostic snapshots
        // already carried by controlState — no new data pipeline, no signature
        // change. UNTOUCHED by the 29 Nov 2026 Heute redesign (W1): same
        // position, same "Deine Säulen" header — it is a diagnostic
        // instrument, not a dashboard widget.
        //
        // Gating (29 Nov 2026, graph lane): the radar renders ONLY on real
        // evaluated data — a completed placement (controlState.calibrated)
        // or at least one pillar with session attempts. Day-1 seeding
        // writes all eight pillars with invented prior mastery (45–56%)
        // and zero attempts, so the old gate (snapshots.isNotEmpty()) always
        // passed and the home screen showed an empty octagon ringed with
        // "—" badges — a graph of nothing, labelling verb pillars
        // ("Verb+Adverb", "Funktionsverb") the learner never practised.
        // Experience direction §01: no invented numbers. With no evaluated
        // data the section is gone entirely, not an empty chart.
        val hasEvaluatedData = controlState.calibrated ||
            controlState.pillarSnapshots.any { it.attemptsCount > 0 }
        if (hasEvaluatedData) {
            DsSectionHeader(title = "Deine Säulen")
            C1RadarChart(
                snapshots = controlState.pillarSnapshots,
                hasMeasuredMastery = controlState.calibrated,
                modifier = Modifier.testTag("c1RadarChart")
            )
        }

        // Quiet foot links replace the 2x2 action grid (29 Nov 2026, W1):
        // the dock already navigates the five destinations; these three
        // sub-screens (Sprechen, Prüfung, Lesesaal) have no dock entry, so
        // they stay reachable as text links — never as cards.
        // DsGhostAction is fillMaxWidth, so each link gets a weighted third.
        Row(horizontalArrangement = Arrangement.spacedBy(DsSpace.sm)) {
            Box(modifier = Modifier.weight(1f)) {
                DsGhostAction(
                    text = "Sprechen",
                    onClick = { openSubScreen("speak") },
                    testTag = "quick_speak_btn"
                )
            }
            Box(modifier = Modifier.weight(1f)) {
                DsGhostAction(
                    text = "Prüfung",
                    onClick = { openSubScreen("exam") },
                    testTag = "exam_simulation_btn"
                )
            }
            Box(modifier = Modifier.weight(1f)) {
                DsGhostAction(
                    text = "Lesesaal",
                    onClick = { openSubScreen("lesesaal") },
                    testTag = "home_lesesaal_btn"
                )
            }
        }

    }
}
