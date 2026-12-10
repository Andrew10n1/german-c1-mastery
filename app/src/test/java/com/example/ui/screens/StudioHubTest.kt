package com.example.ui.screens

import androidx.activity.ComponentActivity
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertHasClickAction
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import com.example.ui.theme.GermanC1Theme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import com.example.SonareRobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Studio editorial hub (7 Dec 2026): pure model tests (groups, tags, the strings rc_walk.py
 * and StudioAndBibliothekTest depend on) and Compose semantics tests (tile groups, tags,
 * click routing, due badge, 48dp targets, onClickLabel).
 */
class StudioModelTest {
    private val rcWalkTiles = listOf(
        "Fortschritt", "Aussprache", "Nachsprechen", "Hörbuch",
        "Originaltexte", "Schreibaufgaben", "Lehrwerk", "Vokabelkarten"
    )

    @Test fun groupsFollowIntentOrder() {
        val groups = studioGroups(dueReviews = 3, savedWords = 5, examEnabled = false)
        assertEquals(listOf("ueben", "hoeren_sprechen", "lesen", "schreiben"), groups.map { it.key })
        assertEquals(
            listOf("studio_tool_review", "studio_tool_curriculum", "studio_tool_fortschritt"),
            groups[0].tiles.map { it.tag }
        )
        assertEquals(
            listOf(
                "studio_start_listening", "studio_start_speaking", "studio_tool_hoerbuch", "studio_tool_podcasts",
                "studio_tool_nachsprechen", "studio_tool_aussprache"
            ),
            groups[1].tiles.map { it.tag }
        )
        assertEquals(listOf("studio_start_reading", "studio_tool_lesetexte", "studio_tool_meine_quellen"), groups[2].tiles.map { it.tag })
        assertEquals(listOf("studio_start_writing", "studio_tool_schreiben"), groups[3].tiles.map { it.tag })
    }

    @Test fun rcWalkLabelsAndDetailNeedlesSurvive() {
        val tiles = studioGroups(0, 0, false).flatMap { it.tiles }
        val labels = tiles.map { it.label }
        rcWalkTiles.forEach { assertTrue("rc_walk tile $it missing", it in labels) }
        // rc_walk matches these three tiles by their detail line.
        assertEquals("Echte Stimmen, echter Text", tiles.first { it.tag == "studio_tool_hoerbuch" }.detail)
        assertEquals("Echte Autoren, kein Lehrbuch", tiles.first { it.tag == "studio_tool_lesetexte" }.detail)
        assertEquals("Textsorten üben", tiles.first { it.tag == "studio_tool_schreiben" }.detail)
    }

    @Test fun rcWalkNeedlesAreUniquePerTile() {
        // rc_walk taps the FIRST text containing the needle: no other tile text, group kicker or
        // group title may contain another tile's needle (case-insensitive).
        val groups = studioGroups(7, 24, false)
        val needles = mapOf(
            "Fortschritt" to "studio_tool_fortschritt",
            "Aussprache" to "studio_tool_aussprache",
            "Nachsprechen" to "studio_tool_nachsprechen",
            "Lehrwerk" to "studio_tool_curriculum",
            "Vokabelkarten" to "studio_tool_review",
            "Echte Stimmen, echter Text" to "studio_tool_hoerbuch",
            "Echte Autoren, kein Lehrbuch" to "studio_tool_lesetexte",
            "Textsorten üben" to "studio_tool_schreiben"
        )
        val texts = groups.flatMap { g ->
            listOf(g.kicker to "", g.title to "") + g.tiles.flatMap { listOf(it.label to it.tag, it.detail to it.tag) }
        }
        needles.forEach { (needle, owner) ->
            val hits = texts.filter { it.first.contains(needle, ignoreCase = true) }
            assertTrue("needle '$needle' must only match tile $owner, got $hits", hits.all { it.second == owner })
            assertTrue("needle '$needle' not found", hits.isNotEmpty())
        }
    }

    @Test fun podcastsTileIsUniqueAndAvoidsEveryRcWalkNeedle() {
        // 8 Dec 2026: the Podcasts tile sits in Hören & Sprechen and must not steal rc_walk.py's substring taps.
        val tiles = studioGroups(0, 0, false).flatMap { it.tiles }
        val podcasts = tiles.single { it.tag == "studio_tool_podcasts" }
        assertEquals("Podcasts", podcasts.label)
        val others = tiles.filter { it.tag != "studio_tool_podcasts" }
        assertTrue(others.none { it.label.contains("Podcasts", ignoreCase = true) || it.detail.contains("Podcasts", ignoreCase = true) })
        (rcWalkTiles + listOf("Echte Stimmen, echter Text", "Echte Autoren, kein Lehrbuch", "Textsorten üben")).forEach {
            assertFalse(
                "Podcasts tile text contains rc_walk needle '$it'",
                podcasts.label.contains(it, ignoreCase = true) || podcasts.detail.contains(it, ignoreCase = true)
            )
        }
    }

    @Test fun tagsAreUniqueAndExamHiddenByDefault() {
        val tags = studioGroups(0, 0, false).flatMap { it.tiles }.map { it.tag }
        assertEquals(tags.size, tags.toSet().size)
        assertFalse("studio_tool_exam" in tags)
        val withExam = studioGroups(0, 0, true).flatMap { it.tiles }.map { it.tag }
        assertTrue("studio_tool_exam" in withExam)
        assertFalse(com.example.ExamFeature.enabled)
    }

    @Test fun reviewDetailKeepsTheShapeAndIsPluralCorrect() {
        assertEquals("7 Karten fällig · 24 gesammelt", studioReviewDetail(7, 24))
        assertEquals("1 Karte fällig · 24 gesammelt", studioReviewDetail(1, 24))
        assertEquals("Nichts fällig · 24 Wörter gesammelt", studioReviewDetail(0, 24))
        assertEquals("Nichts fällig · 1 Wort gesammelt", studioReviewDetail(0, 1))
    }

    @Test fun dueBadgeOnlyWhenSomethingIsDue() {
        assertNull(studioDueBadge(0))
        assertEquals("7 fällig", studioDueBadge(7))
        assertEquals("99+ fällig", studioDueBadge(250))
        val review = studioGroups(7, 24, false)[0].tiles.first()
        assertEquals("7 fällig", review.badge)
        assertNull(studioGroups(0, 24, false)[0].tiles.first().badge)
    }

    @Test fun everyTileHasASpokenAction() {
        studioGroups(1, 1, true).flatMap { it.tiles }.forEach {
            assertEquals("${it.label} öffnen", it.onClickLabel)
        }
    }
}

@RunWith(SonareRobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w390dp-h844dp-xxhdpi")
class StudioHubTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private val allTags = listOf(
        "studio_tool_review", "studio_tool_curriculum", "studio_tool_fortschritt",
        "studio_start_listening", "studio_start_speaking", "studio_tool_hoerbuch", "studio_tool_podcasts",
        "studio_tool_nachsprechen", "studio_tool_aussprache",
        "studio_start_reading", "studio_tool_lesetexte", "studio_tool_meine_quellen",
        "studio_start_writing", "studio_tool_schreiben"
    )

    private fun show(due: Int = 7, fontScale: Float = 1f, clicks: MutableList<String> = mutableListOf()) {
        compose.setContent {
            GermanC1Theme {
                val d = LocalDensity.current
                CompositionLocalProvider(LocalDensity provides Density(d.density, fontScale)) {
                    StudioScreen(
                        dueReviews = due,
                        savedWords = 24,
                        readingPassageTitle = null,
                        readingPassageWordCount = null,
                        onStartSpeaking = { clicks += "studio_start_speaking" },
                        onStartListening = { clicks += "studio_start_listening" },
                        onStartReading = { clicks += "studio_start_reading" },
                        onStartWriting = { clicks += "studio_start_writing" },
                        onReviewDue = { clicks += "studio_tool_review" },
                        onOpenExam = { clicks += "studio_tool_exam" },
                        onOpenCurriculum = { clicks += "studio_tool_curriculum" },
                        onOpenCoach = { clicks += "studio_tool_coach" },
                        onOpenProfile = { clicks += "studio_tool_profile" },
                        onOpenFortschritt = { clicks += "studio_tool_fortschritt" },
                        onOpenAussprache = { clicks += "studio_tool_aussprache" },
                        onOpenHoerbuch = { clicks += "studio_tool_hoerbuch" },
                        onOpenPodcasts = { clicks += "studio_tool_podcasts" },
                        onOpenNachsprechen = { clicks += "studio_tool_nachsprechen" },
                        onOpenLesetexte = { clicks += "studio_tool_lesetexte" },
                        onOpenMeineQuellen = { clicks += "studio_tool_meine_quellen" },
                        onOpenSchreiben = { clicks += "studio_tool_schreiben" }
                    )
                }
            }
        }
        compose.waitForIdle()
    }

    @Test fun everyTileLivesInItsIntentGroup() {
        show()
        val expected = mapOf(
            "ueben" to listOf("studio_tool_review", "studio_tool_curriculum", "studio_tool_fortschritt"),
            "hoeren_sprechen" to listOf(
                "studio_start_listening", "studio_start_speaking", "studio_tool_hoerbuch", "studio_tool_podcasts",
                "studio_tool_nachsprechen", "studio_tool_aussprache"
            ),
            "lesen" to listOf("studio_start_reading", "studio_tool_lesetexte", "studio_tool_meine_quellen"),
            "schreiben" to listOf("studio_start_writing", "studio_tool_schreiben")
        )
        expected.forEach { (group, tags) ->
            compose.onNodeWithTag("studio_group_$group").assertExists()
            tags.forEach { tag ->
                compose.onNode(hasTestTag(tag) and hasAnyAncestor(hasTestTag("studio_group_$group"))).assertExists()
            }
        }
        // Exams stay hidden.
        compose.onAllNodesWithTag("studio_tool_exam").assertCountEquals(0)
    }

    @Test fun tilesAreClickableTargetsOfAtLeast48dpWithASpokenAction() {
        show()
        allTags.forEach { tag ->
            val node = compose.onNodeWithTag(tag)
            node.assertHasClickAction()
            node.assertHeightIsAtLeast(48.dp)
            val label = node.fetchSemanticsNode().config[SemanticsActions.OnClick].label
            assertTrue("tile $tag has no onClickLabel", !label.isNullOrBlank() && label!!.endsWith(" öffnen"))
        }
        listOf("studio_tool_coach", "studio_tool_profile").forEach { tag ->
            compose.onNodeWithTag(tag).assertHasClickAction().assertHeightIsAtLeast(48.dp)
        }
    }

    @Test fun everyTileRoutesToItsCallback() {
        val clicks = mutableListOf<String>()
        show(clicks = clicks)
        (allTags + listOf("studio_tool_coach", "studio_tool_profile")).forEach { tag ->
            compose.onNodeWithTag(tag).performSemanticsAction(SemanticsActions.OnClick)
            compose.waitForIdle()
        }
        assertEquals(allTags + listOf("studio_tool_coach", "studio_tool_profile"), clicks)
    }

    @Test fun dueBadgeIsShownOnVokabelkartenAndNotGold() {
        show(due = 7)
        compose.onNodeWithText("7 Karten fällig · 24 gesammelt", substring = true).assertExists()
        compose.onNodeWithTag("studio_due_badge", useUnmergedTree = true).assertExists()
        compose.onNodeWithText("7 fällig", useUnmergedTree = true).assertExists()
        assertTrue(SbeColors.Accent != androidx.compose.ui.graphics.Color(0xFFD2A452))
    }

    @Test fun noBadgeWhenNothingIsDue() {
        show(due = 0)
        compose.onAllNodesWithTag("studio_due_badge", useUnmergedTree = true).assertCountEquals(0)
        compose.onNodeWithText("Nichts fällig · 24 Wörter gesammelt", substring = true).assertExists()
    }

    @Test fun headerHasAHeadingAndKicker() {
        show()
        compose.onNodeWithTag("studio_header").assertExists()
        compose.onNodeWithText("Was willst du heute üben?", useUnmergedTree = true).assertExists()
        compose.onNodeWithText("STUDIO", useUnmergedTree = true).assertExists()
    }

    /** Üben has three tiles with exams hidden: the odd one spans the full width, no blank half cell. */
    @Test fun oddLastTileSpansTheFullWidth() {
        show()
        fun w(tag: String) = compose.onNodeWithTag(tag).fetchSemanticsNode().boundsInRoot
        val review = w("studio_tool_review")
        val curriculum = w("studio_tool_curriculum")
        val fortschritt = w("studio_tool_fortschritt")
        assertTrue("first pair differs: $review vs $curriculum", Math.abs(review.width - curriculum.width) < 1f)
        assertTrue("odd tile is not full width: $fortschritt vs $review", fortschritt.width > review.width * 1.8f)
        assertTrue("odd tile left edge", Math.abs(fortschritt.left - review.left) < 1f)
        assertTrue("odd tile right edge", Math.abs(fortschritt.right - curriculum.right) < 1f)
    }
}

/** Narrow phone (320dp) at 1.3x font: one column, nothing clipped horizontally, targets intact. */
@RunWith(SonareRobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w320dp-h640dp-xxhdpi")
class StudioHubNarrowLargeFontTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    @Test fun oneColumnWithoutHorizontalClipping() {
        compose.setContent {
            GermanC1Theme {
                val d = LocalDensity.current
                CompositionLocalProvider(LocalDensity provides Density(d.density, 1.3f)) {
                    StudioScreen(
                        dueReviews = 7, savedWords = 24,
                        readingPassageTitle = null, readingPassageWordCount = null,
                        onStartSpeaking = {}, onStartListening = {}, onStartReading = {}, onStartWriting = {},
                        onReviewDue = {}, onOpenExam = {}, onOpenCurriculum = {}
                    )
                }
            }
        }
        compose.waitForIdle()
        val rootWidth = compose.onRoot().fetchSemanticsNode().boundsInRoot.width
        val tags = listOf(
            "studio_tool_review", "studio_tool_fortschritt", "studio_start_speaking",
            "studio_tool_aussprache", "studio_tool_schreiben"
        )
        val lefts = tags.map { tag ->
            val node = compose.onNodeWithTag(tag)
            node.assertHeightIsAtLeast(48.dp)
            val b = node.fetchSemanticsNode().boundsInRoot
            assertTrue("$tag sticks out: $b in $rootWidth", b.left >= 0f && b.right <= rootWidth + 0.5f)
            b.left
        }
        // One column: every tile starts at the same left edge and spans the group width.
        assertEquals(1, lefts.map { Math.round(it) }.toSet().size)
        val widths = tags.map { compose.onNodeWithTag(it).fetchSemanticsNode().boundsInRoot.width }
        assertTrue("tiles differ in width: $widths", widths.max() - widths.min() < 1f)
    }
}
