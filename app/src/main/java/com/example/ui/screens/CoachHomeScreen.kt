package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.unit.dp
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import com.example.ui.ds.DaylightSkill
import com.example.domain.engine.DailyBeatType
import com.example.data.local.DailyActivityEntity
import com.example.data.local.LearningObservationEntity
import com.example.domain.engine.MasterControlState
import com.example.domain.engine.toProficiencyProfile
import com.example.ui.ds.DsKickerStyle
import com.example.ui.ds.DsScreen
import com.example.ui.ds.DsSkeletonLines
import com.example.ui.ds.DsStateKind
import com.example.ui.ds.DsStateView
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
 * onOpenProfile, storyArcs) are kept for that contract:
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
    onStartSession: (Int?) -> Unit,
    onOpenProfile: () -> Unit = {},
    personalisationMix: String = "",
    isAdaptiveTaskPreparing: Boolean = false,
    adaptiveTaskPreparationError: String? = null,
    resumeAvailable: Boolean = false,
    onResumeSession: () -> Unit = {},
    storyArcs: List<com.example.domain.engine.StoryArcState> = emptyList(),
    // 7 Dec 2026 (UX slice B2): the daily-activity table feeds the week strip. Optional; without it the strip
    // falls back to the valid learning observations.
    dailyActivity: List<DailyActivityEntity> = emptyList(),
    // 8 Dec 2026 (Heute as one daily path): beats already finished in today's exact queue, the chosen session length
    // ("5 Min" / "Standard" / "Lang"), its one-line note and the callback. All optional; defaults keep older callers.
    completedBeatIds: Set<String> = emptySet(),
    skippedBeatIds: Set<String> = emptySet(),
    sessionLength: com.example.domain.engine.SessionLength = com.example.domain.engine.SessionLength.STANDARD,
    sessionLengthNote: String? = null,
    onSelectSessionLength: (com.example.domain.engine.SessionLength) -> Unit = {},
    // 9 Dec 2026 (why-today): days since the Hörbuch route was last opened (null = never) for the Hörbuch-day rule.
    hoerbuchDaysSince: Int? = null,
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
    // Seeded from the stored goal (not the plan total) so starting never changes the goal unasked.
    var selectedMinutes by rememberSaveable {
        mutableStateOf(com.example.domain.engine.SessionLengthPlanner.seedDuration(durationOptions, controlState.dailyGoalMinutes, totalMinutes))
    }
    // 7 Dec 2026 (UX slice B2): the chooser moved out of the page into a bottom sheet opened from the cover.
    var durationSheetOpen by remember { mutableStateOf(false) }
    // (Bug scan A-11, 29 Nov 2026.) Dateline and greeting were frozen at
    // first composition — an app open across midnight or an hour boundary
    // kept showing yesterday's date and the wrong greeting. Both are cheap
    // to compute, so they are read fresh on every composition.
    val dateline = SimpleDateFormat("EEEE · d. MMMM", Locale.GERMAN).format(Date())
    // G14 (2 Dec 2026, Instinct): the greeting and goal-minutes path was dead (the cover renders neither) and is removed.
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
        weakest != null -> "Fokus heute: ${weakest.pillar.shortLabel}"
        directive.headline.isNotBlank() -> directive.headline
        else -> null
    }

    DsScreen(modifier = modifier) {
        // Exam Stage (30 Nov 2026): the lead beat is the day's subject, so it
        // is promoted out of the route list into the lit stage. The route
        // below keeps the remaining beats as an index.
        val path = heutePath(queue, completedBeatIds, skippedBeatIds)
        val stageLead = path?.nextBeat
        val stageSkill = stageLead?.let { beat ->
            when {
                beat.writingPrompt != null -> DaylightSkill.SCHREIBEN
                beat.beatType in setOf(DailyBeatType.BLIND_LISTENING_SCENE, DailyBeatType.NATIVE_MEDIA_IMMERSION, DailyBeatType.NATIVE_SPEED_ECHO) -> DaylightSkill.HOEREN
                beat.beatType == DailyBeatType.SPONTANEOUS_SPEAKING -> DaylightSkill.SPRECHEN
                beat.readingPassage != null -> DaylightSkill.LESEN
                else -> null
            }
        }
        val planDoneLabel = path?.takeIf { it.allDone }?.let {
            if (it.skippedCount == 0) "Heute geschafft" else "Plan beendet"
        }
        val stagePhrase = stageLead?.srsCards?.firstOrNull()?.card?.let { card ->
            ExamStagePhrase(
                german = card.expression,
                meaning = card.meaningEn.takeIf { it.isNotBlank() }
            )
        }
        // java.time-free (the app has no desugaring): local epoch-day maths, see HeuteEditorial.kt.
        val todayEpoch = currentLocalEpochDay()
        val skillsDoneToday = remember(learningObservations, todayEpoch) {
            heuteSkillsDoneToday(learningObservations, todayEpoch)
        }
        val activeDays = remember(dailyActivity, learningObservations) {
            heuteActiveEpochDays(dailyActivity, learningObservations)
        }
        val practisedToday = todayEpoch in activeDays || controlState.minutesToday > 0
        // 8 Dec 2026: the streak is derived from the days with recorded activity (StreakPolicy: one forgiven day per
        // week), so a streak the learner has already lost is no longer shown from a stored counter.
        val streakStatus = remember(activeDays, todayEpoch, practisedToday) {
            com.example.domain.engine.StreakPolicy.evaluate(
                if (practisedToday) activeDays + todayEpoch else activeDays,
                todayEpoch
            )
        }
        val weekDays = remember(todayEpoch, activeDays, controlState.streakDays, practisedToday) {
            heuteWeek(calendarWeekEpochDays(todayEpoch), todayEpoch, activeDays, controlState.streakDays, practisedToday)
        }
        HeuteCover(
            skillsDoneToday = skillsDoneToday,
            streakLine = heuteStreakLine(streakStatus.days),
            minutesLine = heuteMinutesLine(controlState.minutesToday, controlState.dailyGoalMinutes),
            minutesToday = controlState.minutesToday,
            goalMinutes = controlState.dailyGoalMinutes,
            weekDays = weekDays,
            // With "5 Min" or "Lang" the plan itself is the length: the minutes chip would contradict it.
            durationMinutes = if (queue.isNotEmpty() && sessionLength == com.example.domain.engine.SessionLength.STANDARD) selectedMinutes else null,
            onChooseDuration = { durationSheetOpen = true },
            resumeAvailable = stageLead != null && (resumeAvailable || (path?.doneCount ?: 0) > 0 || (path?.skippedCount ?: 0) > 0),
            nextSkill = stageSkill,
            lessonStepLabel = path?.nextStepNumber?.let { number ->
                val activity = when {
                    stageLead != null && SessionStepTitles.usesGrammarDeckLabel(stageLead) -> "Grammatik"
                    else -> stageSkill?.labelDe ?: stageLead?.beatType?.shortSectorLabel.orEmpty()
                }
                "Schritt $number von ${queue.size} · $activity"
            },
            onResume = onResumeSession,
            dateline = dateline,
            headline = stageLead?.let(SessionStepTitles::dailyCover)
                ?: planDoneLabel
                ?: directive.headline.takeIf { it.isNotBlank() }
                ?: "Deutsch. Mit Haltung.",
            standfirst = if (stageLead != null) {
                focusLine?.takeIf { it != stageLead.title } ?: routeWhyToday(stageLead)
            } else {
                path?.takeIf { it.allDone }?.progressLine
                    ?: "Entdecke eine Perspektive, die deinen Ausdruck präziser macht."
            },
            // Audit P3 (3 Dec 2026, Instinct, lane I): with the day's goal reached the
            // footer said "20 von 20 Min" while the hero still pushed "Jetzt
            // eintauchen · 15 Min". The CTA now matches the reached state.
            actionLabel = if (stageLead == null) {
                "Geschichte entdecken"
            } else if (controlState.dailyGoalMinutes > 0 &&
                controlState.minutesToday >= controlState.dailyGoalMinutes) {
                "Ziel erreicht · weiter üben?"
            } else {
                "Jetzt eintauchen · ${
                    if (sessionLength == com.example.domain.engine.SessionLength.STANDARD) selectedMinutes
                    else totalMinutes.coerceAtLeast(1)
                } Min"
            },
            onAction = {
                if (stageLead == null) openSubScreen("explore") else onStartSession(com.example.domain.engine.SessionLengthPlanner.durationToApply(sessionLength, selectedMinutes))
            },
            // The lead beat's key phrase belongs on the stage (30 Nov 2026,
            // Exam Stage): it was computed here but never passed, so the
            // stage printed the subject without its Schlüsselphrase.
            phrase = stagePhrase,
            // Lesson-entry cover (16 Dec 2026, lane D): the credited photograph of the
            // day's lead beat, rotated deterministically per beat id (variedPillarHero).
            hero = stageLead?.let { com.example.ui.components.variedPillarHero(it.targetPillar, it.id) },
            photoSlot = path?.nextStepNumber?.takeIf { stageLead != null }?.let { number ->
                if (number % 2 == 1) com.example.ui.photos.PrivateStagePhotoSlot.TODAY_FIRST
                else com.example.ui.photos.PrivateStagePhotoSlot.TODAY_SECOND
            },
            onOpenProfile = onOpenProfile,
            onOpenCoach = { openSubScreen(com.example.ROUTE_COACH) },
            onOpenFortschritt = { openSubScreen(com.example.ROUTE_FORTSCHRITT) },
            // The signature loop: a real line at native speed, say it back. Only with the Schnell-Hören flag on.
            quickLabel = if (com.example.FeatureFlags.isEnabled(com.example.Feature.SCHNELL_HOEREN)) "Echtes Tempo · 2 Min" else null,
            onQuick = { openSubScreen(com.example.ROUTE_SCHNELL_HOEREN) }
        )
        if (durationSheetOpen && queue.isNotEmpty()) {
            HeuteDurationSheet(
                options = durationOptions,
                selected = selectedMinutes,
                planMinutes = totalMinutes,
                minutesToday = controlState.minutesToday,
                goalMinutes = controlState.dailyGoalMinutes,
                onSelect = { selectedMinutes = it },
                onDismiss = { durationSheetOpen = false }
            )
        }
        // The one daily path (8 Dec 2026): what today is, how far along, the honest streak, the length choice.
        path?.let { path ->
            HeutePathCard(
                path = path,
                streakLine = com.example.domain.engine.StreakPolicy.lineDe(streakStatus),
                streakRules = com.example.domain.engine.StreakPolicy.rulesDe,
                length = sessionLength,
                lengthNote = sessionLengthNote,
                onSelectLength = onSelectSessionLength,
                // Week rhythm reads with the day's path and its streak line, not the masthead (12 Dec 2026).
                weekContent = {
                    com.example.ui.screens.HeuteWeekStrip(
                        days = weekDays,
                        modifier = Modifier.fillMaxWidth().testTag("heute_week_strip_path")
                    )
                }
            )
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

        // "Heute im Detail" (7 Dec 2026, UX slice B2): the secondary blocks live in one calm section
        // below the fold instead of five competing blocks under the cover.
        var detailsExpanded by rememberSaveable { mutableStateOf(false) }
        com.example.ui.ds.ImmersiveButton(
            text = if (detailsExpanded) "Heute im Detail ausblenden" else "Heute im Detail",
            onClick = { detailsExpanded = !detailsExpanded },
            tag = "heute_detail_section",
            primary = false
        )
        if (detailsExpanded) {
            PersonalisationStrip(mixLabel = personalisationMix)
            // 3 Dec 2026 (Instinct, lane I): opens Dein Deutsch (the field dial) again.
            MeinMixChip(label = "Mein Mix", onClick = { openSubScreen(com.example.ROUTE_PERSONALISATION) })

            // Next step (3 Dec 2026, Instinct, lane C): one real recommendation from the
            // learner's own numbers. Replaces the separate due-reviews line; nothing
            // renders when there is nothing real to say (no filler, no zero streak).
            HeuteNextStepBlock(
                step = heuteNextStep(
                    // The cover carries the resume row now, so the next-step line never repeats it.
                    resumeAvailable = false,
                    dueReviewCount = dueReviewCards.size,
                    openMistakeCount = 0,
                    leadMinutes = stageLead?.estimatedMinutes ?: 0
                ),
                streakLine = null,
                minutesLine = null
            )

            // Coach card (3 Dec 2026, Instinct, lane C): the coach's own focus, one tap to the Coach.
            heuteCoachNote(
                focusLine = evidenceReport?.todayFocusDe?.takeIf { it.isNotBlank() },
                whyLine = null
            )?.let { note ->
                HeuteCoachCard(note = note, onOpenCoach = { openSubScreen(com.example.ROUTE_COACH) })
            }

            // Critical weakness in words: open mistakes flow into the route.
            if (controlState.unresolvedMistakes.isNotEmpty()) {
                Text(
                    text = "${controlState.unresolvedMistakes.size} offene Stolpersteine — " +
                        "dein Coach priorisiert sie in der nächsten Sitzung.",
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.textSecondary
                )
            }

            // "Warum heute" from the planner's own evidence (9 Dec 2026): templated sentences, real numbers only.
            val selectedSrsCount = queue.asSequence().flatMap { it.srsCards.asSequence() }
                .map { it.card.id }.distinct().count()
            // 12 Dec 2026: on speaking days the Produce minutes shadowing leaves go to Alltagsdeutsch.
            val heuteContext = androidx.compose.ui.platform.LocalContext.current
            val alltagDue = remember(controlState.sessionPlan) { runCatching { alltagDueCount(heuteContext) }.getOrNull() }
            whyTodayModel(controlState.sessionPlan, hoerbuchDaysSince, selectedSrsCount, alltagAvailable = true, alltagDue = alltagDue)?.let { model ->
                HeuteWhyTodayLine(
                    model = model,
                    onOpenHoerbuch = { openSubScreen(com.example.ROUTE_HOERBUCH) },
                    onOpenShadowing = { openSubScreen(com.example.ROUTE_NACHSPRECHEN) },
                    onOpenAlltag = { openSubScreen(com.example.ROUTE_ALLTAGSDEUTSCH) }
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
                    com.example.ui.ds.ImmersiveButton(
                        text = if (whyExpanded) "Warum? ausblenden" else "Warum heute dieser Fokus?",
                        onClick = { whyExpanded = !whyExpanded },
                        tag = "heute_why_toggle",
                        primary = false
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

        }

        // Adaptive task preparation states
        if (isAdaptiveTaskPreparing) {
            DsSkeletonLines(lineCount = 3)
        }
        adaptiveTaskPreparationError?.let { error ->
            DsStateView(
                kind = DsStateKind.ERROR,
                title = "Gleich nochmal",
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
        // 30 Nov 2026: Sprechen/Prüfung/Lesesaal links removed; Studio and Bibliothek own them.

    }
}
