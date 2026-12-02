package com.example.ui.components.visuallearning

import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performClick
import com.example.domain.vocabulary.CollocationEntry
import com.example.ui.theme.GermanC1Theme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Tests for VocabularyMaps.kt.
 *
 * Pattern follows the repo's existing component tests
 * (ListeningTimelineRenderTest: Robolectric + NATIVE graphics + GermanC1Theme
 * + createAndroidComposeRule; GrammarTagLabelTest: plain JUnit for pure
 * logic). All fixture words/sentences below are synthetic test data, not
 * curriculum content — they exercise the rendering, never certify German.
 */
class VocabularyMapsLogicTest {

    private val semanticNodes = listOf(
        SemanticMapNode("rasch", SemanticRelation.SYNONYM),
        SemanticMapNode("schnelllebig", SemanticRelation.SYNONYM),
        SemanticMapNode("langsam", SemanticRelation.ANTONYM),
        SemanticMapNode("Schnelligkeit", SemanticRelation.WORD_FAMILY),
        SemanticMapNode("fix", SemanticRelation.REGISTER, note = "umgangssprachlich")
    )

    @Test
    fun `semantic layout keeps every node inside the canvas`() {
        val layout = semanticMapLayout(semanticNodes, 400f, 300f)
        assertEquals(200f, layout.center.x, 0.01f)
        assertEquals(150f, layout.center.y, 0.01f)
        assertEquals(semanticNodes.size, layout.placements.size)
        for (placement in layout.placements) {
            assertTrue("x out of bounds: ${placement.center}", placement.center.x in 0f..400f)
            assertTrue("y out of bounds: ${placement.center}", placement.center.y in 0f..300f)
        }
        val positions = layout.placements.map { it.center }
        assertEquals("nodes must not stack on one point", positions.size, positions.toSet().size)
    }

    @Test
    fun `semantic grouping keeps relations apart and drops empty groups`() {
        val grouped = groupSemanticNodes(semanticNodes)
        assertEquals(listOf("rasch", "schnelllebig"), grouped[SemanticRelation.SYNONYM]?.map { it.word })
        assertEquals(listOf("langsam"), grouped[SemanticRelation.ANTONYM]?.map { it.word })
        assertEquals(4, grouped.size)
        assertTrue(groupSemanticNodes(emptyList()).isEmpty())
    }

    @Test
    fun `collocation pillar values map to patterns, unknown stays OTHER`() {
        assertEquals(CollocationPattern.VERB_NOUN, CollocationPattern.fromPillar("NOMEN_VERB"))
        assertEquals(CollocationPattern.ADJECTIVE_NOUN, CollocationPattern.fromPillar("ADJEKTIV_NOMEN"))
        assertEquals(CollocationPattern.VERB_ADVERB, CollocationPattern.fromPillar("VERB_ADVERB"))
        assertEquals(CollocationPattern.VERB_NOUN, CollocationPattern.fromPillar("nomen_verb"))
        assertEquals(CollocationPattern.OTHER, CollocationPattern.fromPillar("RHETORIK"))
        assertEquals(CollocationPattern.OTHER, CollocationPattern.fromPillar(""))
    }

    @Test
    fun `authored type labels normalise to patterns without rewriting them`() {
        assertEquals(
            CollocationPattern.VERB_NOUN,
            CollocationPattern.fromTypeDe("Nomen-Verb-Verbindung")
        )
        assertEquals(
            CollocationPattern.ADJECTIVE_NOUN,
            CollocationPattern.fromTypeDe("Adjektiv-Nomen")
        )
        assertEquals(CollocationPattern.OTHER, CollocationPattern.fromTypeDe(null))
        assertEquals(CollocationPattern.OTHER, CollocationPattern.fromTypeDe("Redewendung"))
    }

    @Test
    fun `registry entries adapt with authored label and example preserved`() {
        val typed = CollocationEntry(
            expression = "Kritik üben",
            typeDe = "Nomen-Verb-Verbindung",
            domainDe = "Beruf & Meetings",
            naturalExampleDe = "Die Opposition übte scharfe Kritik.",
            clunkyEquivalentDe = "Kritik machen",
            sourceId = "repo_bundle:card-1",
            typed = true
        ).toWebNode()
        assertEquals(CollocationPattern.VERB_NOUN, typed.pattern)
        assertEquals("Nomen-Verb-Verbindung", typed.patternLabel)
        assertEquals("Die Opposition übte scharfe Kritik.", typed.exampleDe)
        assertEquals("repo_bundle:card-1", typed.sourceLabel)

        val untyped = CollocationEntry(
            expression = "sich nicht gehört fühlen",
            typeDe = null, domainDe = null, naturalExampleDe = null,
            clunkyEquivalentDe = null, sourceId = "mission:m-1", typed = false
        ).toWebNode()
        assertEquals(CollocationPattern.OTHER, untyped.pattern)
        assertNull(untyped.patternLabel)
        assertNull(untyped.exampleDe)
    }

    @Test
    fun `collocation groups are present per pattern`() {
        val nodes = listOf(
            CollocationWebNode("eine Entscheidung treffen", CollocationPattern.VERB_NOUN, "Sie traf eine Entscheidung.", "to make a decision"),
            CollocationWebNode("scharfe Kritik", CollocationPattern.ADJECTIVE_NOUN, "Er übte scharfe Kritik.", "sharp criticism"),
            CollocationWebNode("deutlich verbessern", CollocationPattern.VERB_ADVERB, "Das Ergebnis verbesserte sich deutlich.", "to improve markedly")
        )
        val grouped = groupCollocationsByPattern(nodes)
        assertEquals(3, grouped.size)
        assertEquals(1, grouped[CollocationPattern.VERB_NOUN]?.size)
        assertTrue(groupCollocationsByPattern(emptyList()).isEmpty())
    }

    @Test
    fun `decomposition is complete only when morphemes reassemble the word`() {
        val complete = WordFormationData(
            "Lesbarkeit",
            listOf(
                Morpheme("Les", MorphemeKind.ROOT, "lesen"),
                Morpheme("bar", MorphemeKind.SUFFIX, "möglich"),
                Morpheme("keit", MorphemeKind.SUFFIX, "Eigenschaft")
            )
        )
        assertTrue(decompositionIsComplete(complete))
        val incomplete = WordFormationData(
            "Lesbarkeit",
            listOf(Morpheme("les", MorphemeKind.ROOT, "lesen"))
        )
        assertFalse(decompositionIsComplete(incomplete))
        assertFalse(decompositionIsComplete(WordFormationData("Lesbarkeit", emptyList())))
    }
}

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w390dp-h844dp-xxhdpi")
class VocabularyMapsRenderTest {

    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    @org.junit.Before
    fun freezeClock() {
        // 2 Dec 2026 (Instinct): ambient infinite animations never idle under an
        // auto-advancing clock; the unfrozen render suites hung shards 2 and 3
        // (CI runs 46855520343 / 46869260907). Freeze like the other UI suites.
        compose.mainClock.autoAdvance = false
    }

    // The web + expanded examples overflow the 844dp test window; scroll so
    // the revealed example can be checked instead of trimming the checks.
    private fun render(content: @Composable () -> Unit) {
        compose.setContent {
            GermanC1Theme {
                Column(Modifier.verticalScroll(rememberScrollState())) { content() }
            }
        }
        compose.waitForIdle()
    }

    private val semanticData = SemanticMapData(
        headword = "schnell",
        headwordMeaning = "mit hoher Geschwindigkeit",
        nodes = listOf(
            SemanticMapNode("rasch", SemanticRelation.SYNONYM),
            SemanticMapNode("langsam", SemanticRelation.ANTONYM),
            SemanticMapNode("Schnelligkeit", SemanticRelation.WORD_FAMILY),
            SemanticMapNode("fix", SemanticRelation.REGISTER, note = "umgangssprachlich")
        )
    )

    private val collocationNodes = listOf(
        CollocationWebNode(
            "eine Entscheidung treffen", CollocationPattern.VERB_NOUN,
            "Sie traf eine Entscheidung.", "to make a decision"
        ),
        CollocationWebNode(
            "scharfe Kritik", CollocationPattern.ADJECTIVE_NOUN,
            "Er übte scharfe Kritik.", "sharp criticism"
        ),
        CollocationWebNode(
            "in Kraft treten", CollocationPattern.VERB_NOUN,
            null, null
        )
    )

    private val wordFormation = WordFormationData(
        "Lesbarkeit",
        listOf(
            Morpheme("les", MorphemeKind.ROOT, "Stamm von „lesen“", listOf("lesbar", "Leser")),
            Morpheme(
                "bar", MorphemeKind.SUFFIX, "möglich, kann … werden",
                listOf("machbar", "sichtbar")
            ),
            Morpheme(
                "keit", MorphemeKind.SUFFIX, "Eigenschaft, Zustand",
                listOf("Möglichkeit", "Wichtigkeit")
            )
        )
    )

    @Test
    fun semanticMapLabelsEveryRelationAndShowsItsNodes() {
        render { SemanticMap(semanticData) }
        compose.onNodeWithTag("semantic_map_canvas").assertExists()
        compose.onNodeWithTag("semantic_map_relation_SYNONYM").assertExists()
        compose.onNodeWithTag("semantic_map_relation_ANTONYM").assertExists()
        compose.onNodeWithTag("semantic_map_relation_WORD_FAMILY").assertExists()
        compose.onNodeWithTag("semantic_map_relation_REGISTER").assertExists()
        compose.onNodeWithTag("semantic_map_node_rasch").assertExists()
        compose.onNodeWithTag("semantic_map_node_langsam").assertExists()
        compose.onNodeWithText("umgangssprachlich", substring = true).assertExists()
    }

    @Test
    fun semanticMapShowsHonestEmptyState() {
        render { SemanticMap(SemanticMapData(headword = "schnell")) }
        compose.onNodeWithTag("semantic_map_empty").assertExists()
        compose.onNodeWithText("Keine verwandten Wörter hinterlegt.").assertExists()
    }

    @Test
    fun collocationWebShowsGroupsAndTapRevealsAuthoredExample() {
        render { CollocationWeb("Entscheidung", collocationNodes) }
        compose.onNodeWithTag("collocation_group_VERB_NOUN").assertExists()
        compose.onNodeWithTag("collocation_group_ADJECTIVE_NOUN").assertExists()
        compose.onNodeWithTag("collocation_node_eine Entscheidung treffen").assertExists()
        compose.onNodeWithTag("collocation_node_scharfe Kritik").performSemanticsAction(SemanticsActions.OnClick)
        compose.mainClock.advanceTimeBy(300)
        compose.waitForIdle()
        compose.onNodeWithTag("collocation_example_scharfe Kritik", useUnmergedTree = true).assertExists()
        compose.onNodeWithText("Er übte scharfe Kritik.", substring = true).assertExists()
    }

    @Test
    fun collocationNodeWithoutExampleSaysSoInsteadOfInventingOne() {
        render { CollocationWeb("Kraft", collocationNodes) }
        compose.onNodeWithTag("collocation_node_in Kraft treten").performSemanticsAction(SemanticsActions.OnClick)
        compose.mainClock.advanceTimeBy(300)
        compose.waitForIdle()
        compose.onNodeWithTag("collocation_example_in Kraft treten", useUnmergedTree = true).assertExists()
        compose.onNodeWithText("Kein Beispielsatz hinterlegt.").assertExists()
    }

    @Test
    fun collocationWebShowsHonestEmptyState() {
        render { CollocationWeb("Entscheidung", emptyList()) }
        compose.onNodeWithTag("collocation_web_empty").assertExists()
    }

    @Test
    fun wordFormationTapRevealsMeaningAndSharedWords() {
        render { WordFormation(wordFormation) }
        compose.onNodeWithTag("morpheme_chip_bar").assertExists()
        compose.onNodeWithTag("morpheme_chip_keit").assertExists()
        compose.onNodeWithTag("morpheme_chip_bar").performClick()
        compose.mainClock.advanceTimeBy(300)
        compose.waitForIdle()
        compose.onNodeWithTag("morpheme_detail").assertExists()
        compose.onNodeWithText("möglich, kann … werden", substring = true).assertExists()
        compose.onNodeWithTag("morpheme_shared_word_machbar").assertExists()
        compose.onNodeWithTag("morpheme_shared_word_sichtbar").assertExists()
    }

    @Test
    fun wordFormationShowsEmptyAndIncompleteStates() {
        // One setContent per test (the rule throws on a second); swap the data
        // through a state instead of re-rendering.
        val data = mutableStateOf(WordFormationData("Lesbarkeit", emptyList<Morpheme>()))
        render { WordFormation(data.value) }
        compose.onNodeWithTag("word_formation_empty").assertExists()
        compose.runOnIdle {
            data.value = WordFormationData(
                "Lesbarkeit",
                listOf(Morpheme("les", MorphemeKind.ROOT, "lesen"))
            )
        }
        compose.waitForIdle()
        compose.onNodeWithTag("word_formation_incomplete").assertExists()
    }
}
