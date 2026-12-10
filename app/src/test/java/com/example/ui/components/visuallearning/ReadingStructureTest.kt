package com.example.ui.components.visuallearning

import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.example.ui.screens.headingText
import com.example.ui.screens.isSectionHeading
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
import org.robolectric.annotation.GraphicsMode

/**
 * Tests for ReadingStructure.kt.
 *
 * Pattern follows the repo's existing component tests
 * (ListeningTimelineRenderTest: Robolectric + NATIVE graphics + GermanC1Theme
 * + createAndroidComposeRule; GrammarTagLabelTest: plain JUnit for pure
 * logic). All fixture texts below are synthetic test data, not curriculum
 * content — they exercise the rendering, never certify German.
 */
class ReadingStructureLogicTest {

    @Test
    fun `split follows the reader rule blank lines trim drop empties`() {
        // Same rule as ArticleReader.kt @ af0ecd5a, line 587.
        assertEquals(
            listOf("Erster Absatz.", "Zweiter Absatz.", "Dritter Absatz."),
            splitReadingText("Erster Absatz.\n\nZweiter Absatz.\n\n\nDritter Absatz.")
        )
        assertEquals(
            listOf("Nur einer."),
            splitReadingText("  \n  Nur einer.  \n\n  ")
        )
        assertEquals(emptyList<String>(), splitReadingText(""))
        assertEquals(emptyList<String>(), splitReadingText("\n\n   \n"))
    }

    @Test
    fun `heading rule mirrors the reader tiers and strips the marker`() {
        assertTrue(isMarkedHeadingParagraph("## Methodik"))
        assertFalse(isMarkedHeadingParagraph("Methodik"))
        assertTrue(isSectionHeadingParagraph("## Methodik"))
        assertTrue(isSectionHeadingParagraph("Zentrale Ergebnisse im Überblick"))
        assertFalse(isSectionHeadingParagraph("Das ist ein langer Satz mit Punkt."))
        assertFalse(isSectionHeadingParagraph("Kurz."))
        assertFalse(isSectionHeadingParagraph("Ein sehr langer Zwischentitel mit viel zu vielen Wörtern für eine Überschriftzeile"))
        assertFalse(isSectionHeadingParagraph("Erste Zeile\nZweite Zeile"))
        assertEquals("Methodik", headingTextFor("## Methodik"))
        assertEquals("Methodik", headingTextFor("Methodik"))
    }

    @Test
    fun `paragraphs from text keep the lede and mark headings`() {
        val data = paragraphsFromText(
            "Einleitungstext hier.\n\n## Methodik\n\nErgebnisse folgen hier.\n\nSchlussfolgerung.",
            title = "Testtext"
        )
        assertEquals(4, data.paragraphs.size)
        assertEquals("Testtext", data.title)
        assertNull(data.paragraphs[0].heading)
        assertEquals("Einleitungstext hier.", data.paragraphs[0].text)
        assertEquals("Methodik", data.paragraphs[1].heading)
        assertEquals("", data.paragraphs[1].text)
        assertEquals("Ergebnisse folgen hier.", data.paragraphs[2].text)
        // The lede is never a heading, even when it looks like one.
        val ledeHeading = paragraphsFromText("Zentrale Ergebnisse im Überblick\n\nWeiterer Text.")
        assertNull(ledeHeading.paragraphs[0].heading)
        assertEquals("Zentrale Ergebnisse im Überblick", ledeHeading.paragraphs[0].text)
    }

    @Test
    fun `strip labels use heading text where present`() {
        val data = paragraphsFromText("Lede.\n\n## Methodik\n\nText.")
        assertEquals(listOf("Absatz 1", "Methodik", "Absatz 3"), structureStripLabels(data))
    }

    @Test
    fun `heading rule agrees with ArticleReader on the shared corpus`() {
        // P2-22 (29 Nov 2026): the heading rule is deliberately duplicated
        // between ReadingStructure and ArticleReader; this test pins the two
        // implementations to the same verdicts so a threshold drift in either
        // file fails loudly instead of silently disagreeing about headings.
        // The lede (paragraph 0) is never a heading in either caller — both
        // functions are compared here, the drop(1) rule lives in the callers.
        val corpus = listOf(
            "## Methodik",
            "## Methodische Fortschritte",
            "Key Dimensions and Methodological Advances",
            "Das Wichtigste in Kürze",
            "Zentrale Ergebnisse im Überblick",
            "Erwachsene lernen Sprachen anders als Kinder.",
            "Das ist ein langer Satz mit Punkt.",
            "Eine Zwischenüberschrift, die deutlich über sechzig Zeichen lang ist und deshalb abgewiesen wird",
            "Fazit",
            "Was nun?",
            "Erste Zeile\nZweite Zeile",
            "Kurz."
        )
        for (paragraph in corpus) {
            assertEquals(
                "heading verdict differs for: $paragraph",
                isSectionHeading(paragraph),
                isSectionHeadingParagraph(paragraph)
            )
            assertEquals(
                "heading text differs for: $paragraph",
                headingText(paragraph),
                headingTextFor(paragraph)
            )
        }
    }

    @Test
    fun `argument links connect claim to evidence and drop dangling references`() {
        val nodes = listOf(
            ArgumentNode("c1", ArgumentRole.CLAIM, "Homeoffice erhöht die Produktivität."),
            ArgumentNode("e1", ArgumentRole.EVIDENCE, "Eine Studie fand höhere Leistung.", supportsId = "c1"),
            ArgumentNode("k1", ArgumentRole.COUNTERPOINT, "Die Zusammenarbeit leidet.", supportsId = "c1"),
            ArgumentNode("e2", ArgumentRole.EVIDENCE, "Verwaister Beleg.", supportsId = "fehlt")
        )
        val links = argumentLinks(nodes)
        assertEquals(2, links.size)
        assertEquals(ArgumentLink("e1", "c1", "stützt"), links[0])
        assertEquals(ArgumentLink("k1", "c1", "widerspricht"), links[1])
        assertTrue(argumentLinks(emptyList()).isEmpty())
    }

    @Test
    fun `argument layout keeps every node inside the canvas and claims left of evidence`() {
        val nodes = listOf(
            ArgumentNode("c1", ArgumentRole.CLAIM, "These."),
            ArgumentNode("e1", ArgumentRole.EVIDENCE, "Beleg.", supportsId = "c1"),
            ArgumentNode("s1", ArgumentRole.CONCLUSION, "Schluss.", supportsId = "c1")
        )
        val layout = argumentMapLayout(nodes, 400f, 300f)
        assertEquals(3, layout.placements.size)
        assertEquals(2, layout.links.size)
        for (placement in layout.placements) {
            assertTrue(placement.center.x in 0f..400f)
            assertTrue(placement.center.y in 0f..300f)
        }
        val byId = layout.placements.associateBy { it.node.id }
        assertTrue(byId.getValue("c1").center.x < byId.getValue("e1").center.x)
        assertTrue(byId.getValue("e1").center.x < byId.getValue("s1").center.x)
    }
}

@RunWith(SonareRobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w390dp-h844dp-xxhdpi")
class ReadingStructureRenderTest {

    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    @org.junit.Before
    fun freezeClock() {
        // 2 Dec 2026 (Instinct): ambient infinite animations never idle under an
        // auto-advancing clock; the unfrozen render suites hung shards 2 and 3
        // (CI runs 46855520343 / 46869260907). Freeze like the other UI suites.
        compose.mainClock.autoAdvance = false
    }

    // The accessible layer under the canvas overflows the 844dp test
    // window; scroll so the lower rows can be revealed instead of trimming
    // the checks.
    private fun render(content: @Composable () -> Unit) {
        compose.setContent {
            GermanC1Theme {
                Column(Modifier.verticalScroll(rememberScrollState())) { content() }
            }
        }
        compose.waitForIdle()
    }

    private val argumentData = ArgumentMapData(
        title = "Homeoffice",
        nodes = listOf(
            ArgumentNode("c1", ArgumentRole.CLAIM, "Homeoffice erhöht die Produktivität."),
            ArgumentNode("e1", ArgumentRole.EVIDENCE, "Eine Studie fand höhere Leistung.", supportsId = "c1"),
            ArgumentNode("k1", ArgumentRole.COUNTERPOINT, "Die Zusammenarbeit leidet.", supportsId = "c1"),
            ArgumentNode("s1", ArgumentRole.CONCLUSION, "Hybride Modelle verbinden beides.", supportsId = "c1")
        )
    )

    private val structureData = TextStructureData(
        title = "Testtext",
        paragraphs = listOf(
            ReadingParagraph(0, "Einleitungstext hier."),
            ReadingParagraph(1, "", heading = "Methodik"),
            ReadingParagraph(
                2, "Die Daten zeigen einen klaren Zusammenhang, dennoch bleibt die Deutung offen.",
                markers = listOf("dennoch"),
                relation = DiscourseRelation.CAUSE,
                linkedParagraph = 3
            ),
            ReadingParagraph(3, "Daraus folgt eine vorsichtigere Bewertung.", relation = DiscourseRelation.EFFECT)
        )
    )

    @Test
    fun argumentMapLinksEvidenceToClaimAndShowsEveryNode() {
        render { ArgumentMap(argumentData) }
        compose.onNodeWithTag("argument_map_canvas").assertExists()
        compose.onNodeWithTag("argument_node_c1").assertExists()
        compose.onNodeWithTag("argument_node_e1").assertExists()
        compose.onNodeWithTag("argument_node_k1").assertExists()
        compose.onNodeWithTag("argument_link_e1_c1", useUnmergedTree = true).assertExists()
        compose.onNodeWithTag("argument_link_k1_c1", useUnmergedTree = true).assertExists()
        compose.onNodeWithText("stützt 1", substring = true).assertExists()
        compose.onNodeWithText("widerspricht 1", substring = true).assertExists()
        compose.onNodeWithText("Homeoffice erhöht die Produktivität.").assertExists()
    }

    @Test
    fun argumentMapShowsHonestEmptyState() {
        render { ArgumentMap(ArgumentMapData(title = "Leer")) }
        compose.onNodeWithTag("argument_map_empty").assertExists()
        compose.onNodeWithText("Keine Argumentstruktur hinterlegt.").assertExists()
    }

    @Test
    fun argumentClaimWithoutEvidenceSaysSo() {
        render {
            ArgumentMap(
                ArgumentMapData(
                    nodes = listOf(ArgumentNode("c1", ArgumentRole.CLAIM, "Eine These ohne Beleg."))
                )
            )
        }
        compose.onNodeWithText("Für diese These ist kein Beleg verknüpft.").assertExists()
    }

    @Test
    fun structureStripListsEveryParagraph() {
        render { TextStructure(structureData) }
        for (index in 0..3) {
            compose.onNodeWithTag("structure_strip_item_$index").assertExists()
            compose.onNodeWithTag("reading_paragraph_$index").assertExists()
        }
        // "Methodik" appears twice by design: once in the strip chip, once
        // as the heading itself.
        compose.onAllNodesWithText("Methodik").assertCountEquals(2)
        compose.onNodeWithText("Einleitungstext hier.").assertExists()
    }

    @Test
    fun structureStripTapJumpsToParagraph() {
        val jumped = mutableListOf<Int>()
        render { TextStructure(structureData, onJumpToParagraph = { jumped.add(it) }) }
        compose.onNodeWithTag("structure_strip_item_2").performClick()
        compose.mainClock.advanceTimeBy(300)
        compose.waitForIdle()
        assertEquals(listOf(2), jumped)
        compose.onNodeWithTag("structure_strip_item_3").performClick()
        compose.mainClock.advanceTimeBy(300)
        compose.waitForIdle()
        assertEquals(listOf(2, 3), jumped)
    }

    @Test
    fun structureShowsMarkersRelationAndParagraphLink() {
        render { TextStructure(structureData) }
        compose.onNodeWithTag("reading_paragraph_markers_2").assertExists()
        compose.onNodeWithText("Diskursmarker: dennoch", substring = true).assertExists()
        compose.onNodeWithText("Ursache").assertExists()
        compose.onNodeWithTag("reading_paragraph_link_2").assertExists()
        compose.onNodeWithText("Verknüpft mit Absatz 4.").assertExists()
    }

    @Test
    fun structureShowsHonestEmptyState() {
        render { TextStructure(TextStructureData(title = "Leer")) }
        compose.onNodeWithTag("text_structure_empty").assertExists()
        compose.onNodeWithText("Kein Text hinterlegt.").assertExists()
    }
}
