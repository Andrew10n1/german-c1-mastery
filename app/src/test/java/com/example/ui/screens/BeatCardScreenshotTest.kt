package com.example.ui.screens

import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.activity.ComponentActivity
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.click
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.printToString
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.text.TextLayoutResult
import androidx.test.core.app.ApplicationProvider
import com.example.audio.HybridC1AudioController
import com.example.data.curriculum.C1CurriculumRepository
import com.example.ui.components.TappableGermanText
import com.example.domain.engine.DailyBeatType
import com.example.domain.engine.DailySessionBeat
import com.example.domain.model.C1Pillar
import com.example.domain.model.C1ReadingPassage
import com.example.domain.model.ClauseSnapPuzzle
import com.example.domain.model.PrioritizedRepoUnit
import com.example.domain.model.asReadingPassage
import com.example.ui.components.InteractiveClauseSnapCard
import com.example.ui.theme.GermanC1Theme
import com.example.ui.theme.LocalVibePalette
import androidx.room.Room
import com.example.data.local.AppDatabase
import com.example.data.local.ControllerConfigEntity
import com.example.data.local.RepoUnitProgressEntity

import com.example.domain.engine.DiagnosticController
import com.example.ui.AdaptiveProductionEvalUiState
import com.example.ui.SituationEvalUiState
import com.example.ui.SpontaneousEvalUiState
import com.example.ai.GeminiC1Service
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.CoroutineScope
import org.junit.Before
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File
import java.io.FileOutputStream

/**
 * Shared scaffolding for native-graphics render-proof tests: hand-stepped clock
 * (infinite card animations), decor-view capture, watchdog, and deterministic
 * scroll-into-view taps that never rely on performScrollTo.
 */
abstract class BeatShotTestBase {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    protected val context: Context get() = ApplicationProvider.getApplicationContext()
    protected val repo by lazy { C1CurriculumRepository(context) }

    @Before
    fun freezeClock() {
        org.junit.Assume.assumeTrue("screenshot workflow only", System.getenv("BEAT_SCREENSHOTS") != null)
        // Cards carry infinite animations (glow, pulse); with auto-advance on the
        // test never reports idle and captureToImage times out. Step time by hand.
        compose.mainClock.autoAdvance = false
        // Determinism (2 Dec 2026, Instinct, owner directive): view-system
        // animations honor these scales; zero them like an emulator test
        // build so no ValueAnimator can run ahead of the hand-stepped clock.
        val cr = context.contentResolver
        android.provider.Settings.Global.putFloat(cr, android.provider.Settings.Global.ANIMATOR_DURATION_SCALE, 0f)
        android.provider.Settings.Global.putFloat(cr, android.provider.Settings.Global.WINDOW_ANIMATION_SCALE, 0f)
        android.provider.Settings.Global.putFloat(cr, android.provider.Settings.Global.TRANSITION_ANIMATION_SCALE, 0f)
        val main = Thread.currentThread()
        // Diagnostics only. Enforcement is the Gradle per-test timeout in
        // app/build.gradle.kts: a stuck test fails and the run continues, instead
        // of a JVM halt erasing every later test's evidence (run 45046532827).
        Thread {
            try { Thread.sleep(300_000) } catch (e: InterruptedException) { return@Thread }
            System.err.println("WATCHDUMP main stack (diagnostic only, no halt):")
            main.stackTrace.take(80).forEach { System.err.println("  at $it") }
            System.err.flush()
        }.apply { isDaemon = true; start() }
    }

    protected fun settle() {
        System.err.println("STEP settle " + System.currentTimeMillis()); System.err.flush()
        compose.mainClock.advanceTimeBy(700)
        compose.waitForIdle()
    }

    protected fun shot(name: String) {
        settle()
        val dir = File("build/screenshots").apply { mkdirs() }
        // captureToImage waits for a frame that never comes under Robolectric with
        // infinite animations; draw the decor view straight into a bitmap instead.
        val view = compose.activity.window.decorView
        lateinit var bmp: android.graphics.Bitmap
        compose.runOnIdle {
            bmp = android.graphics.Bitmap.createBitmap(
                view.width.coerceAtLeast(1), view.height.coerceAtLeast(1), android.graphics.Bitmap.Config.ARGB_8888
            )
            view.draw(android.graphics.Canvas(bmp))
        }
        FileOutputStream(File(dir, "$name.png")).use { bmp.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, it) }
    }

    /**
     * 3 Dec 2026 (Instinct, lane I): expand a toggle and wait for [content] to exist.
     * Two frozen-clock realities drove this helper: (1) on the Daylight pages an expand
     * click can land a few frames late (the Bibliothek suite already retries —
     * StudioAndBibliothekTest.expandUntilRowExists), and (2) performScrollTo's animated
     * scroll never settles under the hand-stepped clock — it hung
     * ScreenCoverageVoiceExploreTest.sprechenHatKeinTextfeld for 39 minutes until the
     * Gradle timeout killed the pilot-b shard (run 47021791629). Semantics OnClick needs
     * no scroll and no viewport, so this retries it with hand-stepped pumps, then dumps
     * the tree if the content still never appears.
     */
    protected fun expandToggleUntilExists(
        toggleTag: String,
        content: androidx.compose.ui.test.SemanticsMatcher,
        contentName: String
    ) {
        var attempts = 0
        while (compose.onAllNodes(content).fetchSemanticsNodes().isEmpty() && attempts++ < 3) {
            compose.onNodeWithTag(toggleTag).performSemanticsAction(SemanticsActions.OnClick)
            var guard = 0
            while (compose.onAllNodes(content).fetchSemanticsNodes().isEmpty() && guard++ < 40) {
                compose.mainClock.advanceTimeBy(250)
                compose.waitForIdle()
                Thread.sleep(50)
            }
        }
        if (compose.onAllNodes(content).fetchSemanticsNodes().isEmpty()) {
            throw AssertionError(
                "$contentName missing after expanding $toggleTag. Tree:\n" +
                    compose.onRoot().printToString(maxDepth = 40).take(6000)
            )
        }
    }

    protected fun beat(passage: C1ReadingPassage?, unitId: String?): DailySessionBeat {
        val unit = unitId?.let { repo.getRepoUnitById(it) }
        return DailySessionBeat(
            id = "shot_${passage?.id ?: unitId}",
            sectorNumber = 1,
            beatType = DailyBeatType.TEXTBOOK_VISUAL_BLUEPRINT,
            title = "Lesen",
            controllerReason = "Screenshot",
            estimatedMinutes = 8,
            targetPillar = C1Pillar.entries.first(),
            readingPassage = passage,
            repoUnit = unit?.let {
                PrioritizedRepoUnit(
                    unit = it, masteryPercent = 0, roiScore = 0f, isParetoVital20 = false,
                    targetDifficultyTier = 1, visualDone = false, puzzleDone = false,
                    bookDone = false, situationDone = false, completedStepsCount = 0,
                    statusBadge = ""
                )
            }
        )
    }


    protected class Result {
        var completed = 0
        var recorded: Triple<String, Map<Int, Boolean>, Int>? = null
    }


    // Off-screen nodes inside the scrollable host silently swallow injected touches, and
    // performScrollTo hung in a waitForIdle trampoline (run 45046532827: watchdog stack in
    // fetchSemanticsNode -> RobolectricIdlingStrategy). Reveal deterministically instead.
    // Key subtlety (runs 45049229975/45051210232 tree dumps): verticalScroll clips content,
    // and a fully clipped-out child reports a ZERO rect from BOTH boundsInRoot and
    // touchBoundsInRoot while placed with a real size. So geometry comes from whichever
    // rect is nonzero, and when both are zero the helper probe-scrolls down one viewport
    // at a time until the node clips into view; only a target that stays zero through the
    // whole scroll range is a genuine defect and fails fast with the tree dump.
    protected var hostScroll: androidx.compose.foundation.ScrollState? = null
    protected var hostScope: CoroutineScope? = null

    private fun semanticsTag(node: androidx.compose.ui.semantics.SemanticsNode): String =
        try { node.config[androidx.compose.ui.semantics.SemanticsProperties.TestTag] } catch (e: IllegalStateException) { "-" }

    private fun dumpSemanticsTree(focus: androidx.compose.ui.semantics.SemanticsNode) {
        var root = focus
        while (root.parent != null) root = root.parent!!
        val sb = StringBuilder()
        fun walk(node: androidx.compose.ui.semantics.SemanticsNode, depth: Int) {
            if (depth > 20) return
            repeat(depth) { sb.append("  ") }
            sb.append("tag=${semanticsTag(node)} bounds=${node.boundsInRoot} touch=${node.touchBoundsInRoot} placed=${node.layoutInfo.isPlaced} size=${node.layoutInfo.width}x${node.layoutInfo.height}")
            if (node == focus) sb.append("   <-- TARGET")
            sb.append('\n')
            node.children.forEach { walk(it, depth + 1) }
        }
        walk(root, 0)
        System.err.println("REVEAL-TREE:\n$sb")
        System.err.flush()
    }

    protected fun revealAndClick(interaction: androidx.compose.ui.test.SemanticsNodeInteraction) {
        val scrollerNode = compose.onNodeWithTag("scroller").fetchSemanticsNode()
        val scroll = hostScroll
        // Scroll until the target's CENTER lies inside the viewport, re-fetching
        // bounds every pass. Clicking a node whose center is outside the window
        // is swallowed by Robolectric, or worse lands on a neighbor control.
        var pass = 0
        var swept = false
        while (pass < 30) {
            pass++
            val view = scrollerNode.boundsInRoot
            val node = interaction.fetchSemanticsNode()
            val box = node.boundsInRoot
            val touch = node.touchBoundsInRoot
            val boxCenter = (box.top + box.bottom) / 2f
            System.err.println("REVEAL pass=$pass value=${scroll?.value} max=${scroll?.maxValue} box=$box touch=$touch center=$boxCenter placed=${node.layoutInfo.isPlaced} view=${view.top}..${view.bottom}")
            System.err.flush()
            if (box.width > 0f && box.height > 0f && boxCenter > view.top && boxCenter < view.bottom) {
                interaction.performClick()
                repeat(2) { settle() }
                return
            }
            if (scroll == null) break
            val viewCenter = (view.top + view.bottom) / 2f
            // Geometry for the delta: prefer the unclipped touch bounds; fall back to the
            // clipped box; when both are zero the node is fully clipped out of the viewport,
            // so probe downward one screen at a time (walks here are strictly top-to-bottom).
            val probe = touch.width <= 0f && box.width <= 0f
            val delta = when {
                touch.width > 0f -> (touch.top + touch.bottom) / 2f - viewCenter
                box.width > 0f -> boxCenter - viewCenter
                else -> (view.bottom - view.top) * 0.85f
            }
            val before = scroll.value
            // Synchronous, no coroutine, no animation: safe under the frozen test clock
            // where launched scrollTo and animated performScrollTo stall.
            compose.runOnIdle { scroll.dispatchRawDelta(delta) }
            val applied = scroll.value - before
            System.err.println("REVEAL pass=$pass ${if (probe) "probe " else ""}delta=$delta applied=$applied value=${scroll.value}")
            System.err.flush()
            if (applied == 0) {
                // 2 Dec 2026 (Instinct, shots 46839176911): the probe walks
                // strictly downward, so a target ABOVE the entry scroll
                // position looks "clipped through the whole range" (the
                // redesigned reading beat hosts anchor + vocab + passage +
                // comprehension + structure in one scroller; the passage
                // walk leaves the scroller near max with the retrieval
                // button halfway up). Sweep once from the top before
                // declaring the target unreachable.
                if (!swept && scroll.maxValue > 0) {
                    swept = true
                    pass = 0
                    compose.runOnIdle { scroll.dispatchRawDelta(-scroll.value.toFloat()) }
                    repeat(2) { settle() }
                    continue
                }
                // Scroller cannot move toward the target: at the limit with the node still
                // clipped out (never appeared through the full range) or genuinely unplaced.
                dumpSemanticsTree(node)
                throw AssertionError("revealAndClick: ${if (probe) "target stayed clipped out through the whole scroll range" else "target outside viewport yet scroller at limit"} (value=${scroll.value} max=${scroll.maxValue}); see REVEAL-TREE dump")
            }
            repeat(2) { settle() }
        }
        dumpSemanticsTree(interaction.fetchSemanticsNode())
        throw AssertionError("revealAndClick: target never became visible after $pass passes")
    }

    protected fun tapText(text: String) = revealAndClick(compose.onNodeWithText(text, substring = true))
    protected fun tapTag(tag: String) = revealAndClick(compose.onNodeWithTag(tag))

    // Walks the pilot stages (deck, vocab, listening, video) until the reading stage is shown.
    protected fun walkPilotStagesToReading(unit: com.example.domain.model.RepoCurriculumUnit) {
        val deck = unit.visualDeck
        if (deck != null) {
            compose.onNodeWithTag("unit_visual_deck").assertExists()
            repeat(deck.steps.size) { tapTag("visual_next_idea") }
            val context = deck.contextTransforms[unit.subjectTrack ?: com.example.domain.model.ContextTrack.GENERAL] ?: deck.contextTransforms.values.firstOrNull()
            if (context != null) {
                tapText(context.c1Phrase.take(30))
            }
            tapTag("visual_to_recall")
            tapTag("visual_recall_${deck.microCheck.correctIndex}")
            tapTag("visual_to_puzzle")
            tapText("Weiter zum Wortschatz")
        }
        compose.onNodeWithTag("pilot_vocab_step").assertExists()
        tapText("Weiter zum Hören")
        compose.onNodeWithTag("pilot_listening_step").assertExists()
        tapText("Weiter zum Video")
        compose.onNodeWithTag("pilot_video_step").assertExists()
        tapText("Weiter zum Text")
    }

}

/**
 * Render proof for the long-reading card and the live-listening card: real
 * Compose output (Robolectric native graphics), real repository passages.
 * PNGs land in app/build/screenshots and are uploaded by CI as the
 * "beat-card-screenshots" artifact. Layout evidence only: no audio, no
 * device scroll physics.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w411dp-h891dp-xxhdpi")
class BeatCardScreenshotTest : BeatShotTestBase() {




    private fun runReadingFlow(tag: String, passage: C1ReadingPassage, beat: DailySessionBeat, stopAfterReopen: Boolean = false) {
        val result = Result()
        val scroll = androidx.compose.foundation.ScrollState(0)
        lateinit var scope: CoroutineScope
        hostScroll = scroll
        compose.setContent {
            GermanC1Theme {
                scope = rememberCoroutineScope()
                Box(Modifier.fillMaxSize().background(LocalVibePalette.current.canvasBg)) {
                    Column(Modifier.fillMaxSize().verticalScroll(scroll).testTag("scroller")) {
                        renderVisualLessonBeat(
                            beat = beat, module = null, pillarColor = LocalVibePalette.current.primaryAccent,
                            onRecordReadingResult = { id, _, first, n -> result.recorded = Triple(id, first, n) },
                            onComplete = { result.completed++ }
                        )
                    }
                }
            }
        }
        compose.runOnIdle { hostScope = scope }
        settle()
        beat.repoUnit?.let { walkPilotStagesToReading(it.unit) }
        compose.onNodeWithText("LESEN · ${passage.wordCount} WÖRTER", substring = true).assertExists()
        // Scroll through the passage, one viewport at a time.
        var step = 0
        shot("${tag}_00_top")
        val stride = (scroll.maxValue / 3).coerceAtLeast(1)
        while (scroll.value < scroll.maxValue && step < 3) {
            step++
            val target = minOf(scroll.maxValue, scroll.value + stride)
            compose.runOnIdle { scroll.dispatchRawDelta((target - scroll.value).toFloat()) }
            settle()
            shot("${tag}_scroll_%02d".format(step))
        }
        // Retrieval
        revealAndClick(compose.onNodeWithText("Abruffragen starten", substring = true))
        compose.runOnIdle { scroll.dispatchRawDelta(-scroll.value.toFloat()) }
        settle()
        shot("${tag}_10_retrieval_q1")
        // Reopen the text, then go back to retrieval.
        revealAndClick(compose.onNodeWithText("Text zum Nachprüfen öffnen"))
        shot("${tag}_11_reopened_text")
        if (stopAfterReopen) return
        compose.runOnIdle { scroll.dispatchRawDelta((scroll.maxValue - scroll.value).toFloat()) }
        settle()
        compose.onNodeWithText("Text wieder ausblenden").performClick()
        settle()
        // Answer every question (first option each time).
        passage.comprehensionTasks.forEachIndexed { index, task ->
            revealAndClick(compose.onAllNodesWithText(task.options.first())[0])
            shot("${tag}_2${index}_answered_q${index + 1}")
            val last = index == passage.comprehensionTasks.lastIndex
            revealAndClick(compose.onNodeWithText(if (last) "Lesemission abschließen" else "Nächste Abruffrage"))
        }
        assertEquals(1, result.completed)
        assertEquals(passage.id, result.recorded?.first)
        assertEquals(passage.comprehensionTasks.size, result.recorded?.third)
    }

    private fun longPassageTest(id: String, tag: String, minWords: Int) {
        val passage = repo.getReadingPassageById(id)!!
        assertTrue("${passage.id} has ${passage.wordCount} words", passage.wordCount >= minWords)
        runReadingFlow(tag, passage, beat(passage, null))
    }

    @Test fun visualLessonDeck() {
        val module = com.example.data.curriculum.C1VisualModulesData.modules.first()
        val passage = repo.getReadingPassageById("unit_reading_s0-profile")!! // for ids only
        val result = Result()
        val scroll = androidx.compose.foundation.ScrollState(0)
        lateinit var scope: CoroutineScope
        compose.setContent {
            GermanC1Theme {
                scope = rememberCoroutineScope()
                Box(Modifier.fillMaxSize().background(LocalVibePalette.current.canvasBg)) {
                    Column(Modifier.fillMaxSize().verticalScroll(scroll)) {
                        renderVisualLessonBeat(
                            beat = beat(null, null), module = module,
                            pillarColor = LocalVibePalette.current.primaryAccent,
                            onComplete = { result.completed++ }
                        )
                    }
                }
            }
        }
        settle()
        var n = 0
        fun frame(name: String) { shot("deck_%02d_%s".format(n++, name)) }
        fun next() { compose.onNodeWithTag("visual_deck_next").performClick(); repeat(2) { settle() } }
        compose.onNodeWithTag("visual_lesson_deck").assertExists()
        frame("sehen")
        next(); frame("verdichten_before")
        next(); frame("verdichten_after")
        next(); frame("beispiel")
        next(); frame("falle_hidden")
        next(); frame("falle_shown")
        next(); frame("check")
        compose.onNodeWithText(module.slides.first().checkpoint!!.options.first()).performClick()
        repeat(2) { settle() }
        frame("check_answered")
        next(); frame("card2_sehen")
        next(); frame("card2_verdichten_before")
        next(); frame("card2_verdichten_after")
        next(); frame("card2_beispiel")
        next(); frame("card2_falle_hidden")
        next(); frame("card2_falle_shown")
        compose.onNodeWithTag("visual_deck_finish").performClick()
        repeat(2) { settle() }
    }

    @Test fun pilotUnitSessionS4Argument() {
        val unit = repo.getRepoUnitById("s4-argument")!!
        val deck = unit.visualDeck!!
        val passage = unit.asReadingPassage()
        val result = Result()
        val scroll = androidx.compose.foundation.ScrollState(0)
        val audio = HybridC1AudioController(context, CoroutineScope(kotlinx.coroutines.Dispatchers.Main))
        lateinit var scope: CoroutineScope
        compose.setContent {
            GermanC1Theme {
                scope = rememberCoroutineScope()
                Box(Modifier.fillMaxSize().background(LocalVibePalette.current.canvasBg)) {
                    Column(Modifier.fillMaxSize().verticalScroll(scroll).testTag("scroller")) {
                        renderVisualLessonBeat(
                            beat = beat(null, "s4-argument"), module = null,
                            pillarColor = LocalVibePalette.current.primaryAccent,
                            audioController = audio,
                            onRecordReadingResult = { id, _, first, n -> result.recorded = Triple(id, first, n) },
                            onComplete = { result.completed++ }
                        )
                    }
                }
            }
        }
        hostScroll = scroll
        compose.runOnIdle { hostScope = scope }
        settle()
        // Stage 0: the unit's own visual deck.
        compose.onNodeWithTag("unit_visual_deck").assertExists()
        shot("pilot_00_deck_idea1")
        repeat(deck.steps.size) { tapTag("visual_next_idea") }
        shot("pilot_01_deck_context")
        val context = deck.contextTransforms[unit.subjectTrack ?: com.example.domain.model.ContextTrack.GENERAL] ?: deck.contextTransforms.values.first()
        tapText(context.c1Phrase.take(30))
        tapTag("visual_to_recall")
        tapTag("visual_recall_${deck.microCheck.correctIndex}")
        shot("pilot_02_deck_recall")
        tapTag("visual_to_puzzle")
        shot("pilot_03_puzzle")
        // #8: the transformation puzzle is genuinely manipulated, not only rendered:
        // a wrong tile order is rejected with the rule shown, the correct order solves.
        val puzzle = deck.clausePuzzle
        // Deterministic wrong order: the target's last tile first. This never
        // equals targetOrder (first element differs), independent of tile listing.
        val wrongTiles = listOf(puzzle.targetOrder.last()) + puzzle.targetOrder.dropLast(1)
        wrongTiles.forEach { target -> tapTag("puzzle_tile_${puzzle.tiles.indexOf(target)}") }
        tapText("Prüfen")
        compose.onNodeWithText("Ziel-Reihenfolge:", substring = true).assertExists()
        compose.onNodeWithTag("puzzle_feedback_icon_wrong", useUnmergedTree = true).assertExists()
        compose.onAllNodesWithTag("puzzle_feedback_icon_solved", useUnmergedTree = true).fetchSemanticsNodes().let {
            assertTrue("solved icon must not appear on wrong answer", it.isEmpty())
        }
        tapText("Reset")
        puzzle.targetOrder.forEach { target -> tapTag("puzzle_tile_${puzzle.tiles.indexOf(target)}") }
        tapText("Prüfen")
        compose.onNodeWithText("Perfekte C1-Satzklammer!", substring = true).assertExists()
        compose.onNodeWithTag("puzzle_feedback_icon_solved", useUnmergedTree = true).assertExists()
        shot("pilot_03_puzzle_solved")
        tapText("Weiter zum Wortschatz")
        // Stage 1: vocabulary from the lesson and the verified video.
        compose.onNodeWithTag("pilot_vocab_step").assertExists()
        shot("pilot_04_vocab")
        tapText("Weiter zum Hören")
        compose.onNodeWithTag("pilot_listening_step").assertExists()
        // The listening quiz lives behind the player's "Fragen" workflow tab.
        tapTag("podcast_workflow_tab_Fragen")
        unit.listeningEpisode?.quiz?.forEachIndexed { qi, q ->
            if (qi == 0) {
                // Wrong-path evidence: a wrong first choice locks the question and reveals the explanation.
                val wrongIndex = (q.correctIndex + 1) % q.options.size
                revealAndClick(compose.onAllNodesWithText(q.options[wrongIndex])[0])
                shot("pilot_05_quiz_wrong")
            } else {
                revealAndClick(compose.onAllNodesWithText(q.options[q.correctIndex])[0])
            }
            val visibleExplanations = compose
                .onAllNodesWithText(q.explanation.take(60), substring = true)
                .fetchSemanticsNodes().size
            assertTrue("explanation for question $qi must be visible", visibleExplanations >= qi + 1)
        }
        compose.runOnIdle { scroll.dispatchRawDelta(-scroll.value.toFloat()) }
        repeat(2) { settle() }
        shot("pilot_05_listening")
        tapText("Weiter zum Video")
        compose.onNodeWithTag("pilot_video_step").assertExists()
        unit.video?.quiz?.forEach { q ->
            revealAndClick(compose.onAllNodesWithText(q.options[q.correctIndex])[0])
        }
        compose.runOnIdle { scroll.dispatchRawDelta(-scroll.value.toFloat()) }
        repeat(2) { settle() }
        shot("pilot_06_video")
        tapText("Weiter zum Text")
        // Stage 4: reading with retrieval questions.
        compose.onNodeWithText("LESEN · ${passage.wordCount} WÖRTER", substring = true).assertExists()
        // Inline key-term highlighting surface renders (span math: ReadingHighlightsTest;
        // visual Antique Gold marking is inspected on the pilot_07_reading shot). (29 Nov 2026: was "lime" — the marking is the primaryAccent highlight, Antique Gold #D2A452. Comment only.)
        compose.onNodeWithTag("pilot_reading_text").assertExists()
        shot("pilot_07_reading")
        revealAndClick(compose.onNodeWithTag("pilot_gloss_0"))
        // The gloss chip is a clickable Surface that merges its descendants, so the
        // explanation text only exists in the unmerged semantics tree.
        compose.onNodeWithTag("pilot_gloss_explanation_0", useUnmergedTree = true).assertExists()
        shot("pilot_07_reading_gloss")
        revealAndClick(compose.onNodeWithText("Abruffragen starten", substring = true))
        passage.comprehensionTasks.forEachIndexed { index, task ->
            revealAndClick(compose.onAllNodesWithText(task.options[task.correctIndex])[0])
            val last = index == passage.comprehensionTasks.lastIndex
            revealAndClick(compose.onNodeWithText(if (last) "Lesemission abschließen" else "Nächste Abruffrage"))
        }
        // Stage 5: unaided recall — retrieval first, summary only after reveal.
        compose.onNodeWithTag("pilot_recall_step").assertExists()
        compose.onNodeWithTag("pilot_recall_summary").assertDoesNotExist()
        compose.onNodeWithText("Einheit abschließen").assertIsNotEnabled()
        compose.onNodeWithTag("pilot_recall_input").performTextInput("These mit Geltungsbedingung, drei Belege mit Quelle, staerkster Einwand, bedingtes Urteil mit sofern.")
        revealAndClick(compose.onNodeWithTag("pilot_recall_reveal"))
        compose.onNodeWithTag("pilot_recall_summary").assertExists()
        compose.onNodeWithTag("pilot_recall_visual_summary").assertExists()
        // 3 Dec 2026 Berlin, Instinct (Lane J): the bullet list under the diagram is gone, the numbered node carries the point.
        compose.onAllNodesWithText("Bedingtes Urteil", substring = true)[0].assertExists()
        compose.onNodeWithText("Einheit abschließen").assertIsEnabled()
        compose.runOnIdle { scroll.dispatchRawDelta(1600f) }
        repeat(2) { settle() }
        shot("pilot_08_recall")
        tapText("Einheit abschließen")
        assertEquals(1, result.completed)
        assertEquals(passage.id, result.recorded?.first)
    }

    @Test fun readingS6Retention() = longPassageTest("unit_reading_s6-retention", "read_s6_retention", 800)

    @Test fun readingC1xReviseCohesion() = longPassageTest("unit_reading_c1x-revise-cohesion", "read_c1x_cohesion", 800)

    @Test fun readingS0ProfileFourQuestions() {
        val passage = repo.getReadingPassageById("unit_reading_s0-profile")!! // for ids only
        assertEquals(4, passage.comprehensionTasks.size)
        runReadingFlow("read_s0_profile", passage, beat(passage, null))
    }

    @Test fun readingUnitFallbackWithoutPassage() {
        val unit = repo.getRepoUnitById("s6-retention")!!
        val expected = unit.asReadingPassage()
        assertEquals(repo.getReadingPassageById("unit_reading_s6-retention"), expected)
        runReadingFlow("read_fallback_s6", expected, beat(null, "s6-retention"), stopAfterReopen = true)
    }

    @Test fun listeningCardOnlineAndOffline() {
        val mission = repo.getAuthenticListeningMissions().first { it.podcastFeedId.isNotBlank() }
        val audio = HybridC1AudioController(context, CoroutineScope(kotlinx.coroutines.Dispatchers.Main))
        val beat = DailySessionBeat(
            id = "shot_listen", sectorNumber = 1, beatType = DailyBeatType.NATIVE_MEDIA_IMMERSION,
            title = "Hören", controllerReason = "Screenshot", estimatedMinutes = 8,
            targetPillar = C1Pillar.entries.first(), authenticListeningMission = mission
        )
        compose.setContent {
            GermanC1Theme {
                Box(Modifier.fillMaxSize().background(LocalVibePalette.current.canvasBg)) {
                    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
                        renderVisualMediaBeat(
                            beat = beat, pillarColor = LocalVibePalette.current.primaryAccent,
                            onRecordMission = { _, _ -> }, audioController = audio, onComplete = {}
                        )
                    }
                }
            }
        }
        settle()
        shot("listen_00_initial")
        // Feed fetch runs on IO against the real network of the CI runner; give it time.
        Thread.sleep(6000)
        settle()
        shot("listen_01_after_feed_attempt")
        compose.onAllNodesWithText("Transkript")[0].performClick()
        settle()
        Thread.sleep(3000)
        settle()
        shot("listen_02_transcript_tab")
    }

    @Test fun sentenceSurgeryRoleColors() {
        val unit = repo.getRepoUnitById("s4-argument")!!
        val surgery = unit.visualDeck!!.surgery
        val scroll = androidx.compose.foundation.ScrollState(0)
        hostScroll = scroll
        compose.setContent {
            GermanC1Theme {
                Box(Modifier.fillMaxSize().background(LocalVibePalette.current.canvasBg)) {
                    Column(Modifier.fillMaxSize().verticalScroll(scroll).testTag("scroller")) {
                        com.example.ui.components.SentenceSurgeryVisualCard(surgery = surgery)
                    }
                }
            }
        }
        settle()
        // The s4-argument surgery carries grammar-role spans; the legend only
        // composes when at least one span parsed, so this asserts data + parser + render.
        compose.onNodeWithTag("surgery_role_legend").assertExists()
        shot("surgery_00_role_colors")
        // Step isolation: tapping step 3 dims unrelated spans and shows the why.
        revealAndClick(compose.onNodeWithTag("surgery_step_2"))
        compose.onNodeWithTag("surgery_step_why").assertExists()
        shot("surgery_01_step_focus")
    }

    @Test fun interactiveClauseSnapNeverRendersSolvedOrderWhenInputMatchesTarget() {
        val target = listOf(
            "Obwohl Kleinfeldspiele",
            "ohne Struktur",
            "chaotisch wirken können,",
            "überwiegen die",
            "Lernvorteile deutlich."
        )
        // Input tiles deliberately equal targetOrder so the UI safeguard must produce a non-solved pool order.
        val unshuffledPuzzle = ClauseSnapPuzzle(
            instruction = "Baue einen konzessiven C1-Satz.",
            tiles = target,
            targetOrder = target,
            syntaxRule = "Nebensatz mit Verbendstellung"
        )
        compose.setContent {
            GermanC1Theme {
                Box(Modifier.fillMaxSize().background(LocalVibePalette.current.canvasBg)) {
                    InteractiveClauseSnapCard(puzzle = unshuffledPuzzle, onSolved = {})
                }
            }
        }
        settle()

        fun firstTileText(): List<String> =
            compose.onNodeWithTag("puzzle_tile_0").fetchSemanticsNode()
                .config[SemanticsProperties.Text].map { it.text }

        val firstBefore = firstTileText()
        compose.onNodeWithTag("puzzle_tile_0").performClick()
        settle()
        compose.onNodeWithText("Reset").performClick()
        settle()
        assertEquals("tile order must stay stable across recompositions", firstBefore, firstTileText())

        val renderedOrder = target.indices
            .map { idx ->
                val b = compose.onNodeWithTag("puzzle_tile_$idx").fetchSemanticsNode().boundsInRoot
                Triple(idx, b.top, b.left)
            }
            .sortedWith(compareBy({ (it.second / 8f).toInt() }, { it.third }))
            .map { it.first }
        assertTrue(
            "rendered tile pool must never match targetOrder when input is unshuffled",
            renderedOrder.map { unshuffledPuzzle.tiles[it] } != target
        )

        renderedOrder.forEach { idx ->
            compose.onNodeWithTag("puzzle_tile_$idx").performClick()
            settle()
        }
        compose.onNodeWithText("Prüfen").performClick()
        settle()
        // Clicking the rendered tiles straight across must NOT already be the solved target order.
        compose.onNodeWithText("Ziel-Reihenfolge:", substring = true).assertExists()
        compose.onNodeWithTag("puzzle_feedback_icon_wrong", useUnmergedTree = true).assertExists()
    }
}

/**
 * Isolated per-stage-group render proof for the pilot unit session. Each method
 * enters the staged flow directly (pilotInitialStage), so one slow or failing
 * stage group can never suppress the frames of another, and each method stays
 * far below the watchdog limit. Union of the three covers the same navigation
 * as the full walk: deck 0->1, vocab 1->2->3->4, reading 4->5->complete.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w411dp-h891dp-xxhdpi")
class BeatPilotStageShotTest : BeatShotTestBase() {

    private fun renderPilot(
        initialStage: Int?,
        result: Result,
        resumeStage: Int? = null,
        onStageAdvanced: (String, Int) -> Unit = { _, _ -> },
        onMediaQuizResult: (String, String, Map<Int, Boolean>, Int) -> Unit = { _, _, _, _ -> },
        onWordTapped: (String, String, String, String?) -> Unit = { _, _, _, _ -> }
    ): androidx.compose.foundation.ScrollState {
        val scroll = androidx.compose.foundation.ScrollState(0)
        val audio = HybridC1AudioController(context, CoroutineScope(kotlinx.coroutines.Dispatchers.Main))
        lateinit var scope: CoroutineScope
        hostScroll = scroll
        compose.setContent {
            GermanC1Theme {
                scope = rememberCoroutineScope()
                Box(Modifier.fillMaxSize().background(LocalVibePalette.current.canvasBg)) {
                    Column(Modifier.fillMaxSize().verticalScroll(scroll).testTag("scroller")) {
                        renderVisualLessonBeat(
                            beat = beat(null, "s4-argument"), module = null,
                            pillarColor = LocalVibePalette.current.primaryAccent,
                            audioController = audio,
                            onWordTapped = onWordTapped,
                            onRecordReadingResult = { id, _, first, n -> result.recorded = Triple(id, first, n) },
                            pilotInitialStage = initialStage,
                            pilotResumeStage = resumeStage,
                            onPilotStageAdvanced = onStageAdvanced,
                            onPilotMediaQuizResult = onMediaQuizResult,
                            onComplete = { result.completed++ }
                        )
                    }
                }
            }
        }
        compose.runOnIdle { hostScope = scope }
        settle()
        return scroll
    }

    @Test fun pilotResumeStartsAtReachedStage() {
        val result = Result()
        renderPilot(null, result, resumeStage = 3)
        compose.onNodeWithTag("pilot_video_step").assertExists()
        compose.onNodeWithTag("unit_visual_deck").assertDoesNotExist()
    }

    @Test fun pilotFinishedFlowReopensAtRecall() {
        val result = Result()
        renderPilot(null, result, resumeStage = 6)
        compose.onNodeWithTag("pilot_recall_step").assertExists()
    }

    @Test fun pilotStageAdvanceCheckpoints() {
        val advanced = mutableListOf<Pair<String, Int>>()
        val result = Result()
        renderPilot(1, result, onStageAdvanced = { unitId, stage -> advanced += unitId to stage })
        compose.onNodeWithTag("pilot_vocab_step").assertExists()
        tapText("Weiter zum Hören")
        compose.onNodeWithTag("pilot_listening_step").assertExists()
        assertEquals(listOf("s4-argument" to 2), advanced)
    }

    @Test fun pilotListeningStepShowsUnitDialogue() {
        val result = Result()
        renderPilot(2, result)
        compose.onNodeWithTag("pilot_listening_step").assertExists()
        compose.onNodeWithTag("unit_listening_dialogue").assertExists()
        compose.onNodeWithText("Sabine: Gut, dann zum Förderantrag. Marc, du wolltest begründen, warum wir vier mobile Kleinfeldtore brauchen.", substring = true).assertExists()
        compose.onNodeWithText("Marc: Ja, also, meine These ist: Ohne die Tore steht unsere U13 weiter in Warteschlangen.", substring = true).assertExists()
    }

    @Test fun pilotListeningStepShowsSpeakingInteractionTransferCards() {
        val unit = repo.getRepoUnitById("s4-argument")!!
        val result = Result()
        renderPilot(2, result)
        compose.onNodeWithTag("pilot_listening_step").assertExists()
        compose.onNodeWithTag("unit_speaking_task").assertExists()
        // Authentic-content-first (1 Dec 2026): a verified anchor's
        // source-grounded speaking prompt replaces the generic unit task
        // when curated - assert the same effective prompt production shows.
        val anchorPrompt = runCatching {
            C1CurriculumRepository.getInstance(context.applicationContext)
                .getAuthenticAnchor(unit.id)?.speakingPromptDe
        }.getOrNull()?.takeIf { it.isNotBlank() }
        compose.onNodeWithText(anchorPrompt ?: unit.content.speaking, substring = true).assertExists()
        compose.onNodeWithTag("unit_interaction_task").assertExists()
        compose.onNodeWithText(unit.content.interaction, substring = true).assertExists()
        compose.onNodeWithTag("unit_transfer_task").assertExists()
        compose.onNodeWithText(unit.content.transfer, substring = true).assertExists()
    }

    @Test fun pilotMediaQuizReportsFirstChoiceOnce() {
        val unit = repo.getRepoUnitById("s4-argument")!!
        val quiz = unit.listeningEpisode!!.quiz
        val results = mutableListOf<Pair<String, Map<Int, Boolean>>>()
        val result = Result()
        renderPilot(2, result, onMediaQuizResult = { unitId, kind, firstChoice, total ->
            results += kind to firstChoice
            assertEquals("s4-argument", unitId)
            assertEquals(quiz.size, total)
        })
        compose.onNodeWithTag("pilot_listening_step").assertExists()
        tapTag("podcast_workflow_tab_Fragen")
        // Answer every question; re-tap the first one to prove only the first choice counts.
        quiz.indices.forEach { q -> tapTag("pilot_media_quiz_${q}_0") }
        tapTag("pilot_media_quiz_0_1")
        assertEquals(1, results.size)
        assertEquals("LISTENING", results[0].first)
        assertEquals(quiz.size, results[0].second.size)
    }

    @Test fun deckAndVocabStages() {
        val unit = repo.getRepoUnitById("s4-argument")!!
        val deck = unit.visualDeck!!
        val result = Result()
        renderPilot(0, result)
        compose.onNodeWithTag("unit_visual_deck").assertExists()
        shot("pilot_00_deck_idea1")
        repeat(deck.steps.size) { tapTag("visual_next_idea") }
        shot("pilot_01_deck_context")
        val context = deck.contextTransforms[unit.subjectTrack ?: com.example.domain.model.ContextTrack.GENERAL]
            ?: deck.contextTransforms.values.first()
        tapText(context.c1Phrase.take(30))
        tapTag("visual_to_recall")
        tapTag("visual_recall_${deck.microCheck.correctIndex}")
        shot("pilot_02_deck_recall")
        tapTag("visual_to_puzzle")
        shot("pilot_03_puzzle")
        tapText("Weiter zum Wortschatz")
        compose.onNodeWithTag("pilot_vocab_step").assertExists()
        shot("pilot_04_vocab")
    }

    @Test fun mediaStagesIntoReading() {
        val unit = repo.getRepoUnitById("s4-argument")!!
        val result = Result()
        val scroll = renderPilot(1, result)
        compose.onNodeWithTag("pilot_vocab_step").assertExists()
        tapText("Weiter zum Hören")
        compose.onNodeWithTag("pilot_listening_step").assertExists()
        // The listening quiz lives behind the player's "Fragen" workflow tab.
        tapTag("podcast_workflow_tab_Fragen")
        unit.listeningEpisode?.quiz?.forEach { q ->
            revealAndClick(compose.onAllNodesWithText(q.options[q.correctIndex])[0])
        }
        compose.runOnIdle { scroll.dispatchRawDelta(-scroll.value.toFloat()) }
        repeat(2) { settle() }
        shot("pilot_05_listening")
        tapText("Weiter zum Video")
        compose.onNodeWithTag("pilot_video_step").assertExists()
        unit.video?.quiz?.forEach { q ->
            revealAndClick(compose.onAllNodesWithText(q.options[q.correctIndex])[0])
        }
        compose.runOnIdle { scroll.dispatchRawDelta(-scroll.value.toFloat()) }
        repeat(2) { settle() }
        shot("pilot_06_video")
        tapText("Weiter zum Text")
        val passage = unit.asReadingPassage()
        compose.onNodeWithText("LESEN · ${passage.wordCount} WÖRTER", substring = true).assertExists()
        compose.onNodeWithTag("pilot_reading_text").assertExists()
        shot("pilot_07_reading")
    }

    @Test fun readingRetrievalAndRecallCompletion() {
        val unit = repo.getRepoUnitById("s4-argument")!!
        val passage = unit.asReadingPassage()
        val result = Result()
        val scroll = renderPilot(4, result)
        revealAndClick(compose.onNodeWithText("Abruffragen starten", substring = true))
        // Reading surface state handling (#11): hidden during retrieval,
        // re-openable for checking, hideable again - the questions stay usable.
        compose.onNodeWithTag("pilot_reading_text").assertDoesNotExist()
        revealAndClick(compose.onNodeWithText("Text zum Nachprüfen öffnen", substring = true))
        compose.onNodeWithTag("pilot_reading_text").assertExists()
        revealAndClick(compose.onNodeWithText("Text wieder ausblenden", substring = true))
        compose.onNodeWithTag("pilot_reading_text").assertDoesNotExist()
        passage.comprehensionTasks.forEachIndexed { index, task ->
            revealAndClick(compose.onAllNodesWithText(task.options[task.correctIndex])[0])
            val last = index == passage.comprehensionTasks.lastIndex
            revealAndClick(compose.onNodeWithText(if (last) "Lesemission abschließen" else "Nächste Abruffrage"))
        }
        compose.runOnIdle { scroll.dispatchRawDelta(-scroll.value.toFloat()) }
        repeat(2) { settle() }
        compose.onNodeWithTag("pilot_recall_step").assertExists()
        compose.onNodeWithTag("pilot_recall_input").performTextInput("Vier Saeulen: These, Belege, Einwand, bedingtes Urteil.")
        revealAndClick(compose.onNodeWithTag("pilot_recall_reveal"))
        compose.onNodeWithTag("pilot_recall_summary").assertExists()
        compose.onNodeWithTag("pilot_recall_visual_summary").assertExists()
        shot("pilot_08_recall")
        tapText("Einheit abschließen")
        assertEquals(1, result.completed)
        assertEquals(passage.id, result.recorded?.first)
    }

    @Test fun pilotPuzzleNonSolvedOrderStableAndWrongIcon() {
        val unit = repo.getRepoUnitById("s4-argument")!!
        val deck = unit.visualDeck!!
        val puzzle = deck.clausePuzzle
        val result = Result()
        renderPilot(0, result)
        repeat(deck.steps.size) { tapTag("visual_next_idea") }
        val context = deck.contextTransforms[unit.subjectTrack ?: com.example.domain.model.ContextTrack.GENERAL]
            ?: deck.contextTransforms.values.first()
        tapText(context.c1Phrase.take(30))
        tapTag("visual_to_recall")
        tapTag("visual_recall_${deck.microCheck.correctIndex}")
        tapTag("visual_to_puzzle")

        fun poolTilesInVisualOrder(): List<String> =
            puzzle.tiles.indices
                .map { idx -> compose.onNodeWithTag("puzzle_tile_$idx").fetchSemanticsNode() }
                .sortedWith(compareBy({ kotlin.math.round(it.boundsInRoot.top / 4f) }, { it.boundsInRoot.left }))
                .map { node ->
                    node.config[SemanticsProperties.Text].joinToString("") { it.text }
                }

        val initialVisualOrder = poolTilesInVisualOrder()
        assertEquals(puzzle.tiles, initialVisualOrder)
        assertTrue("Initial pool order must not be the solved target order", initialVisualOrder != puzzle.targetOrder)

        // Tap a tile (triggers recomposition), then reset (triggers another recomposition),
        // and prove the tile pool order remained completely stable.
        tapTag("puzzle_tile_0")
        assertEquals(initialVisualOrder, poolTilesInVisualOrder())
        tapText("Reset")
        assertEquals(initialVisualOrder, poolTilesInVisualOrder())

        // Wrong submission shows wrong-answer icon (not check-circle).
        val wrongTiles = listOf(puzzle.targetOrder.last()) + puzzle.targetOrder.dropLast(1)
        wrongTiles.forEach { target -> tapTag("puzzle_tile_${puzzle.tiles.indexOf(target)}") }
        tapText("Prüfen")
        compose.onNodeWithText("Ziel-Reihenfolge:", substring = true).assertExists()
        compose.onNodeWithTag("puzzle_feedback_icon_wrong", useUnmergedTree = true).assertExists()
        compose.onNodeWithTag("puzzle_feedback_icon_solved", useUnmergedTree = true).assertDoesNotExist()
        shot("pilot_03_puzzle_wrong")

        // Correct submission switches to solved icon.
        tapText("Reset")
        puzzle.targetOrder.forEach { target -> tapTag("puzzle_tile_${puzzle.tiles.indexOf(target)}") }
        tapText("Prüfen")
        compose.onNodeWithText("Perfekte C1-Satzklammer!", substring = true).assertExists()
        compose.onNodeWithTag("puzzle_feedback_icon_solved", useUnmergedTree = true).assertExists()
        compose.onNodeWithTag("puzzle_feedback_icon_wrong", useUnmergedTree = true).assertDoesNotExist()
        shot("pilot_03_puzzle_solved")
    }


    @Test fun pilotHighlightedWordTapOpensCuratedGloss() {
        // #11 pilot interaction: in the REAL reading beat, tapping a highlighted
        // key term must open its exact curated annotation below AND forward the exact
        // word/sentence/sourceTitle to the lookup sheet; tapping an unmarked word
        // must still fire the lookup callback without opening any gloss.
        val result = Result()
        val lookupCalls = mutableListOf<Triple<String, String, String>>()
        val scroll = renderPilot(4, result, onWordTapped = { word, sentence, sourceTitle, _ ->
            lookupCalls += Triple(word, sentence, sourceTitle)
        })
        val unit = repo.getRepoUnitById("s4-argument")!!
        val glosses = unit.content.readingGlosses
        assertTrue(glosses.size >= 2)
        val passage = unit.asReadingPassage()

        fun glossOpen(i: Int) = compose.onAllNodesWithTag("pilot_gloss_explanation_$i", useUnmergedTree = true)
            .fetchSemanticsNodes().isNotEmpty()

        fun textLayout(): TextLayoutResult {
            val layouts = mutableListOf<TextLayoutResult>()
            compose.onNodeWithTag("pilot_reading_text")
                .performSemanticsAction(SemanticsActions.GetTextLayoutResult) { action -> action(layouts) }
            return layouts.single()
        }

        fun tapTextOffset(charOffset: Int) {
            val scroller = compose.onNodeWithTag("scroller").fetchSemanticsNode().boundsInRoot
            val textNode = compose.onNodeWithTag("pilot_reading_text").fetchSemanticsNode()
            val layout = textLayout()
            val localCenter = layout.getBoundingBox(charOffset.coerceIn(0, (passage.text.length - 1).coerceAtLeast(0))).center
            val rootY = textNode.positionInRoot.y + localCenter.y
            val viewCenter = (scroller.top + scroller.bottom) / 2f
            if (rootY < scroller.top + 20f || rootY > scroller.bottom - 20f) {
                compose.runOnIdle { scroll.dispatchRawDelta(rootY - viewCenter) }
                repeat(2) { settle() }
            }
            val refreshed = compose.onNodeWithTag("pilot_reading_text").fetchSemanticsNode()
            val view = compose.onNodeWithTag("scroller").fetchSemanticsNode().boundsInRoot
            val visibleTopInNode = (view.top - refreshed.positionInRoot.y).coerceAtLeast(0f)
            val tapX = localCenter.x.coerceIn(1f, refreshed.size.width.toFloat() - 1f)
            // performTouchInput click() expects coordinates relative to the SemanticsNode's
            // clipped viewport rect (boundsInRoot). Translate node-local Y into clipped-rect Y.
            val tapY = (localCenter.y - visibleTopInNode).coerceIn(1f, refreshed.boundsInRoot.height.coerceAtLeast(2f) - 1f)
            compose.onNodeWithTag("pilot_reading_text").performTouchInput {
                click(androidx.compose.ui.geometry.Offset(tapX, tapY))
            }
            repeat(2) { settle() }
        }

        // Negative control: first word of the passage ("Die") is not a marked term.
        tapTextOffset(0)
        assertEquals(1, lookupCalls.size)
        assertEquals("Die", lookupCalls.last().first)
        assertEquals(passage.title, lookupCalls.last().third)
        glosses.indices.forEach { i -> assertTrue("gloss $i opened from unmarked word", !glossOpen(i)) }

        // Positive control: tap the first two highlighted spans at their exact center glyph offsets.
        val spans = com.example.domain.vocabulary.ReadingHighlights.spans(passage.text, glosses.map { it.word })
        assertTrue(spans.size >= 2)
        spans.take(2).forEach { span ->
            val midOffset = (span.start + span.endExclusive) / 2
            val expectedWord = com.example.domain.vocabulary.GermanWordTapTargets.at(passage.text, midOffset)?.word
                ?: passage.text.substring(span.start, span.endExclusive)
            val expectedIndex = com.example.domain.vocabulary.ReadingHighlights.termIndex(
                expectedWord,
                glosses.map { it.word }
            )
            assertTrue("expected valid gloss index for $expectedWord", expectedIndex >= 0)
            val callsBefore = lookupCalls.size
            tapTextOffset(midOffset)
            assertEquals(callsBefore + 1, lookupCalls.size)
            assertEquals(expectedWord, lookupCalls.last().first)
            assertTrue(lookupCalls.last().second.isNotBlank())
            assertEquals(passage.title, lookupCalls.last().third)
            glosses.indices.forEach { i ->
                assertEquals("only gloss $expectedIndex should be open after tapping $expectedWord", i == expectedIndex, glossOpen(i))
            }
            compose.onNodeWithText(glosses[expectedIndex].explanationDe).assertExists()
        }
    }

    @Test fun returningUserSessionPlayerRendersBeatContent() = runTest {
        // Returning-user variant of the empty-session reproduction: config and
        // progress exist (the user has used the app before) -> the real player
        // must still render beat content on the Heute -> session route.
        val freshDb = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        freshDb.diagnosticDao().upsertControllerConfig(
            ControllerConfigEntity(
                strategyModeId = "PARETO_80_20",
                dailyGoalMinutes = 30,
                minutesToday = 12,
                streakDays = 3,
                totalXp = 450,
                lastActiveEpochDay = java.time.LocalDate.now().toEpochDay() - 1,
                diagnosticCalibrated = true
            )
        )
        freshDb.diagnosticDao().upsertRepoUnitProgress(
            RepoUnitProgressEntity(
                unitId = "s4-argument",
                masteryScore = 0.4f,
                visualDone = true,
                puzzleDone = false,
                bookDone = false,
                situationDone = false,
                lastPracticedAt = System.currentTimeMillis() - 86_400_000L
            )
        )
        val freshController = DiagnosticController(freshDb.diagnosticDao(), C1CurriculumRepository(context), geminiService = GeminiC1Service())
        val state = freshController.buildMasterControlState(
            pillars = freshDb.diagnosticDao().getAllPillarMasteryOnce(),
            errorPatterns = freshDb.diagnosticDao().getErrorPatternsOnce(),
            srsStates = freshDb.diagnosticDao().getAllSrsStatesOnce(),
            recentLogs = freshDb.diagnosticDao().getRecentLogsOnce(),
            configEntity = freshDb.diagnosticDao().getControllerConfigOnce(),
            mistakes = freshDb.diagnosticDao().getMistakeLedgerOnce(),
            unitProgress = freshDb.diagnosticDao().getRepoUnitProgressOnce(),
            learningObservations = freshDb.diagnosticDao().getRecentLearningObservations(100),
            savedWords = freshDb.savedVocabularyDao().getAllOnce()
        )
        assertTrue("returning-user queue must not be empty", state.dailySessionQueue.isNotEmpty())

        compose.setContent {
            GermanC1Theme {
                SessionPlayerScreen(
                    controlState = state,
                    spontaneousEvalState = SpontaneousEvalUiState.Idle,
                    situationEvalState = SituationEvalUiState.Idle,
                    adaptiveProductionEvalState = AdaptiveProductionEvalUiState.Idle,
                    onBeatCompleted = { _, _ -> },
                    onEvaluateSpontaneous = { _, _ -> },
                    onResetSpontaneousEval = {},
                    onRateSrsCard = { _, _ -> },
                    onRecordRepoStep = { _, _ -> },
                    onRecordMediaMission = { _, _ -> },
                    onSubmitQuizProbe = { _, _, _, _ -> },
                    onEvaluateSituationReply = { _, _, _, _, _ -> },
                    onEvaluateAdaptiveProduction = { _, _, _ -> },
                    onResetAdaptiveProductionEval = {},
                    onResetSituationEval = {},
                    onConcludeStint = { _, _, _ -> },
                    onAdvanceStintCycle = {},
                    onOpenEngineSettings = {},
                    onExitToHome = {}
                )
            }
        }
        repeat(3) { settle() }
        compose.onNodeWithText("keine Aufgaben", substring = true).assertDoesNotExist()
        compose.onNodeWithText("Die Sitzung wird vorbereitet", substring = true).assertDoesNotExist()
        shot("heute_returning_session_player")
        freshDb.close()
    }

    @Test fun everyFreshQueueBeatRendersContentOrHonestEmptyState() = runTest {
        // Per-beat negative coverage for the emulator-reproduced bug: a fresh-install
        // session opened the player on an SRS_VOCAB_BURST beat whose body rendered
        // NOTHING (chrome only, no content, no honest empty state). Every queued beat
        // must render real content or the honest empty card - never a silent blank.
        val freshDb = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        val freshController = DiagnosticController(freshDb.diagnosticDao(), C1CurriculumRepository(context), geminiService = GeminiC1Service())
        val state = freshController.buildMasterControlState(
            pillars = freshDb.diagnosticDao().getAllPillarMasteryOnce(),
            errorPatterns = freshDb.diagnosticDao().getErrorPatternsOnce(),
            srsStates = freshDb.diagnosticDao().getAllSrsStatesOnce(),
            recentLogs = freshDb.diagnosticDao().getRecentLogsOnce(),
            configEntity = freshDb.diagnosticDao().getControllerConfigOnce(),
            mistakes = freshDb.diagnosticDao().getMistakeLedgerOnce(),
            unitProgress = freshDb.diagnosticDao().getRepoUnitProgressOnce(),
            learningObservations = freshDb.diagnosticDao().getRecentLearningObservations(100),
            savedWords = freshDb.savedVocabularyDao().getAllOnce()
        )
        assertTrue("fresh install queue must not be empty", state.dailySessionQueue.isNotEmpty())

        val activeIndexState = androidx.compose.runtime.mutableIntStateOf(-1)
        compose.setContent {
            GermanC1Theme {
                if (activeIndexState.intValue >= 0) {
                    // key() forces a fresh composition scope per beat so every
                    // remember(queue)/remember(beat.id) re-initializes, exactly
                    // like a fresh navigation to that beat.
                    androidx.compose.runtime.key(activeIndexState.intValue) {
                    SessionPlayerScreen(
                        controlState = state,
                        initialBeatIndex = activeIndexState.intValue,
                        spontaneousEvalState = SpontaneousEvalUiState.Idle,
                        situationEvalState = SituationEvalUiState.Idle,
                        adaptiveProductionEvalState = AdaptiveProductionEvalUiState.Idle,
                        onBeatCompleted = { _, _ -> },
                        onEvaluateSpontaneous = { _, _ -> },
                        onResetSpontaneousEval = {},
                        onRateSrsCard = { _, _ -> },
                        onRecordRepoStep = { _, _ -> },
                        onRecordMediaMission = { _, _ -> },
                        onSubmitQuizProbe = { _, _, _, _ -> },
                        onEvaluateSituationReply = { _, _, _, _, _ -> },
                        onEvaluateAdaptiveProduction = { _, _, _ -> },
                        onResetAdaptiveProductionEval = {},
                        onResetSituationEval = {},
                        onConcludeStint = { _, _, _ -> },
                        onAdvanceStintCycle = {},
                        onOpenEngineSettings = {},
                        onExitToHome = {}
                    )
                    }
                }
            }
        }

        state.dailySessionQueue.forEachIndexed { index, beat ->
            compose.runOnIdle { activeIndexState.intValue = index }
            repeat(3) { settle() }
            // Session cover gate (29 Nov 2026 redesign): beat[0] of a fresh
            // session opens on the Beginnen interstitial, which replaces the
            // beat chrome (incl. the pinned continue action) until dismissed.
            // Tap through it before asserting, mirroring
            // HomeToSessionNavigationTest. Later beats never show the cover.
            if (compose.onAllNodesWithTag("session_cover_begin").fetchSemanticsNodes().isNotEmpty()) {
                compose.onNodeWithTag("session_cover_begin").performClick()
                repeat(3) { settle() }
            }
            val tree = compose.onRoot(useUnmergedTree = true).printToString()
            val label = "beat[$index] type=${beat.beatType} pillar=${beat.targetPillar.id} " +
                "srs=${beat.srsCards.size} authStage=${beat.authenticLessonStageId} repoUnit=${beat.repoUnit?.unit?.id}"
            println("QUEUE-DIAG $label")
            val honestEmpty = tree.contains("Dieser Schritt ist noch nicht bereit") ||
                tree.contains("keine Aufgaben") || tree.contains("wird vorbereitet")
            // Chrome texts that exist even with a blank body.
            val chrome = listOf(
                "Weiter zum nächsten Schritt", "Strategie:", "PRÄZISION:", "TEIL ", "LIVE",
                "SESSION", beat.targetPillar.shortLabel, beat.beatType.shortSectorLabel,
                "~${beat.estimatedMinutes} min", "Zurück", "min"
            )
            // Dump renders single texts as Text = 'x' and multi-entry nodes as
            // Text = '[x, y]'; capture the payload without the literal brackets.
            val texts = Regex("Text = '\\[?([^'\\]]+)\\]?'").findAll(tree).map { it.groupValues[1] }.toList()
            val bodyTexts = texts.filter { t -> t.isNotBlank() && chrome.none { c -> t.contains(c) } }
            println("QUEUE-DIAG $label bodyTexts=$bodyTexts")
            assertTrue(
                "$label renders chrome only (silent blank body)",
                honestEmpty || bodyTexts.isNotEmpty()
            )
            if (!honestEmpty && bodyTexts.isNotEmpty()) {
                // Layout-level regression guard: the unmerged semantics tree
                // contains zero-bounds nodes, so tree existence passed while the
                // emulator placed the beat body at 0x0 (unbounded scroll host
                // collapsing fillMaxSize/weight). Assert real placement.
                // Try the 3 longest body texts: some nodes split text (tappable
                // words), so one candidate missing must not false-fail. The
                // regression being guarded placed ALL body content at 0x0.
                val candidates = bodyTexts.filter { it.length > 12 }.sortedByDescending { it.length }.take(3)
                settle()
                var placed = false
                var probed = 0
                for (candidate in candidates) {
                    val matches = compose.onAllNodesWithText(
                        candidate, substring = true, useUnmergedTree = true
                    ).fetchSemanticsNodes()
                    probed = matches.size
                    println("QUEUE-DIAG $label boundsProbe '${candidate.take(40)}' matches=${matches.size} " +
                        matches.joinToString { m -> "b=${m.boundsInRoot} placed=${m.layoutInfo.isPlaced}" })
                    if (matches.any { it.boundsInRoot.height > 0f }) { placed = true; break }
                }
                assertTrue("$label body content composed but never placed (zero bounds, ${candidates.size} candidates, last matches=$probed)", placed)
                // Pinned control: Weiter must stay displayed under the bounded host.
                // 3 Dec 2026, Instinct (lane A): deck lesson beats own their continue button
                // (VisualLessonDeck); the generic pinned pill is intentionally absent there.
                val deckBeat = resolveVisualBeatType(beat) == VisualBeatType.VISUAL_LESSON &&
                    beat.offersCurriculumModule && beat.repoUnit?.unit == null
                if (beat.authenticLessonStageId == null && !deckBeat) {
                    val weiter = compose.onAllNodesWithText("Weiter zum nächsten Schritt", substring = true)
                    weiter.fetchSemanticsNodes().isNotEmpty().also { found ->
                        assertTrue("$label missing pinned continue action", found)
                    }
                    weiter.onFirst().assertIsDisplayed()
                }
            }
        }
        freshDb.close()
    }

    @Test fun freshInstallSessionPlayerRendersBeatContent() = runTest {
        // Reproduction of the owner's "sessions open empty" report via the real
        // Heute -> SessionPlayerScreen route: build a control state from a fresh
        // database and render the actual player, not an isolated beat harness.
        val freshDb = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        val freshController = DiagnosticController(freshDb.diagnosticDao(), C1CurriculumRepository(context), geminiService = GeminiC1Service())
        val state = freshController.buildMasterControlState(
            pillars = freshDb.diagnosticDao().getAllPillarMasteryOnce(),
            errorPatterns = freshDb.diagnosticDao().getErrorPatternsOnce(),
            srsStates = freshDb.diagnosticDao().getAllSrsStatesOnce(),
            recentLogs = freshDb.diagnosticDao().getRecentLogsOnce(),
            configEntity = freshDb.diagnosticDao().getControllerConfigOnce(),
            mistakes = freshDb.diagnosticDao().getMistakeLedgerOnce(),
            unitProgress = freshDb.diagnosticDao().getRepoUnitProgressOnce(),
            learningObservations = freshDb.diagnosticDao().getRecentLearningObservations(100),
            savedWords = freshDb.savedVocabularyDao().getAllOnce()
        )
        assertTrue("fresh install queue must not be empty", state.dailySessionQueue.isNotEmpty())

        compose.setContent {
            GermanC1Theme {
                SessionPlayerScreen(
                    controlState = state,
                    spontaneousEvalState = SpontaneousEvalUiState.Idle,
                    situationEvalState = SituationEvalUiState.Idle,
                    adaptiveProductionEvalState = AdaptiveProductionEvalUiState.Idle,
                    onBeatCompleted = { _, _ -> },
                    onEvaluateSpontaneous = { _, _ -> },
                    onResetSpontaneousEval = {},
                    onRateSrsCard = { _, _ -> },
                    onRecordRepoStep = { _, _ -> },
                    onRecordMediaMission = { _, _ -> },
                    onSubmitQuizProbe = { _, _, _, _ -> },
                    onEvaluateSituationReply = { _, _, _, _, _ -> },
                    onEvaluateAdaptiveProduction = { _, _, _ -> },
                    onResetAdaptiveProductionEval = {},
                    onResetSituationEval = {},
                    onConcludeStint = { _, _, _ -> },
                    onAdvanceStintCycle = {},
                    onOpenEngineSettings = {},
                    onExitToHome = {}
                )
            }
        }
        repeat(3) { settle() }
        compose.onNodeWithText("keine Aufgaben", substring = true).assertDoesNotExist()
        compose.onNodeWithText("Die Sitzung wird vorbereitet", substring = true).assertDoesNotExist()
        shot("heute_fresh_session_player")
        freshDb.close()
    }

    @Test fun highlightedWordTapKeepsWordLookupIntact() {
        // #11: a tap on a highlighted key term must still deliver the exact word
        // and its sentence to the existing lookup flow - highlight spans are
        // visual only and must not shift tap offsets.
        var tappedWord: String? = null
        var tappedSentence: String? = null
        compose.setContent {
            GermanC1Theme {
                Box(Modifier.fillMaxSize().background(LocalVibePalette.current.canvasBg)) {
                    TappableGermanText(
                        text = "Rückgrat trägt alles.",
                        onWordTapped = { word, sentence -> tappedWord = word; tappedSentence = sentence },
                        highlightedWords = listOf("Rückgrat"),
                        modifier = Modifier.testTag("highlight_surface")
                    )
                }
            }
        }
        settle()
        compose.onNodeWithTag("highlight_surface").performTouchInput {
            click(androidx.compose.ui.geometry.Offset(6f, 6f))
        }
        settle()
        assertEquals("Rückgrat", tappedWord)
        assertEquals("Rückgrat trägt alles.", tappedSentence)
    }
}

