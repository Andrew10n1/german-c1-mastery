package com.example

import androidx.test.core.app.ApplicationProvider
import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import com.example.SonareRobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Integrity checks for the four coaching tracks (university, workplace,
 * automotive/engineering, football/coaching): every unit ships non-empty
 * per-track contexts and transforms, every track scenario is well-formed,
 * speaking-step targets match an EXECUTIVE_C1 option, and arc beats
 * reference existing scenarios. Structural checks complement, but cannot
 * replace, editorial and linguistic review.
 */
@RunWith(SonareRobolectricTestRunner::class)
@Config(sdk = [35])
class CoachingTracksIntegrityTest {
    private val context: Context = ApplicationProvider.getApplicationContext()
    private fun asset(name: String): JSONObject =
        JSONObject(context.assets.open(name).bufferedReader().use { it.readText() })
    private fun objects(array: JSONArray): List<JSONObject> =
        (0 until array.length()).map { array.getJSONObject(it) }

    private val tracks = listOf("GENERAL", "SOCIAL", "ENGINEERING", "COACHING", "UNIVERSITY", "WORKPLACE")
    private val coachedTracks = listOf("UNIVERSITY", "WORKPLACE", "ENGINEERING", "COACHING")

    private fun stripQuotes(text: String): String =
        text.trim().trim('„', '“', '"', '”', '‚', '‘').trim()

    @Test
    fun everyUnitHasNonEmptyContextsForAllTracks() {
        val root = asset("c1_repo_bundle.json")
        objects(root.getJSONArray("curriculumUnits")).forEach { unit ->
            val contexts = unit.getJSONObject("contexts")
            tracks.forEach { track ->
                assertTrue(
                    "Unit ${unit.getString("id")} has blank context for $track",
                    contexts.optString(track).isNotBlank()
                )
            }
        }
    }

    @Test
    fun everyDeckHasContextTransformsForAllTracks() {
        val root = asset("c1_repo_bundle.json")
        val decks = root.getJSONObject("visualLessonDecks")
        decks.keys().forEach { unitId ->
            val transforms = decks.getJSONObject(unitId).getJSONObject("contextTransforms")
            tracks.forEach { track ->
                val transform = transforms.optJSONObject(track)
                assertNotNull("Deck $unitId missing transform for $track", transform)
                assertTrue("Deck $unitId/$track blank c1Phrase", transform!!.getString("c1Phrase").isNotBlank())
                assertTrue("Deck $unitId/$track blank avoidPhrase", transform.getString("avoidPhrase").isNotBlank())
            }
        }
    }

    @Test
    fun trackScenariosAreWellFormedWithBranchingTiers() {
        val root = asset("c1_repo_bundle.json")
        val scenarios = objects(root.getJSONArray("trackRoleplayScenarios"))
        assertTrue("Expected scenarios for all four tracks", scenarios.size >= 12)
        val ids = scenarios.map { it.getString("id") }
        assertEquals("Duplicate scenario IDs", ids.size, ids.toSet().size)
        coachedTracks.forEach { track ->
            val trackScenarios = scenarios.filter { it.getString("contextTrack") == track }
            assertEquals("Track $track should ship 3 arc scenarios", 3, trackScenarios.size)
        }
        scenarios.forEach { scenario ->
            val id = scenario.getString("id")
            val options = objects(scenario.getJSONArray("options"))
            val qualities = options.map { it.getString("quality") }.toSet()
            assertTrue(
                "Scenario $id must offer all three branch tiers",
                qualities.containsAll(listOf("INFORMAL_WEAK", "DEFENSIVE", "EXECUTIVE_C1"))
            )
            options.forEach { option ->
                assertTrue("$id/${option.getString("id")} blank text", option.getString("textDe").isNotBlank())
                assertTrue("$id/${option.getString("id")} blank reaction", option.getString("counterpartReactionDe").isNotBlank())
                assertTrue("$id/${option.getString("id")} blank rationale", option.getString("technicalRationaleDe").isNotBlank())
            }
        }
    }

    @Test
    fun scenePlayerFieldsArePresentAndSpeakingTargetMatchesExecutiveOption() {
        val root = asset("c1_repo_bundle.json")
        objects(root.getJSONArray("trackRoleplayScenarios")).forEach { scenario ->
            val id = scenario.getString("id")
            assertTrue("$id blank sceneTitleDe", scenario.getString("sceneTitleDe").isNotBlank())
            assertTrue("$id blank sceneSettingDe", scenario.getString("sceneSettingDe").isNotBlank())
            val lines = objects(scenario.getJSONArray("dialogueLines"))
            assertTrue("$id needs dialogue lines", lines.isNotEmpty())
            lines.forEachIndexed { index, line ->
                assertTrue("$id line $index blank speaker", line.getString("speakerName").isNotBlank())
                assertTrue("$id line $index blank text", line.getString("textDe").isNotBlank())
                objects(line.optJSONArray("tappableWords") ?: JSONArray()).forEach { tap ->
                    assertTrue("$id line $index blank tappable word", tap.getString("word").isNotBlank())
                    assertTrue("$id line $index blank meaning", tap.getString("meaningDe").isNotBlank())
                }
            }
            val speakingStep = scenario.optJSONObject("speakingStep")
            assertNotNull("$id missing speakingStep", speakingStep)
            val target = stripQuotes(speakingStep!!.getString("targetSentenceDe"))
            assertTrue("$id blank speaking target", target.isNotBlank())
            val executiveTexts = objects(scenario.getJSONArray("options"))
                .filter { it.getString("quality") == "EXECUTIVE_C1" }
                .map { stripQuotes(it.getString("textDe")) }
            assertTrue(
                "$id speaking target must be an EXECUTIVE_C1 option text",
                executiveTexts.any { it == target }
            )
        }
    }

    @Test
    fun storyArcsReferenceExistingScenariosInOrder() {
        val root = asset("c1_repo_bundle.json")
        val scenarios = objects(root.getJSONArray("trackRoleplayScenarios"))
        val byId = scenarios.associateBy { it.getString("id") }
        val arcs = objects(root.getJSONArray("trackStoryArcs"))
        coachedTracks.forEach { track ->
            val arc = arcs.firstOrNull { it.getString("contextTrack") == track }
            assertNotNull("Missing story arc for $track", arc)
            assertTrue("$track arc blank recurring character", arc!!.getString("recurringCharacterDe").isNotBlank())
            assertTrue("$track arc blank summary", arc.getString("arcSummaryDe").isNotBlank())
            val beats = objects(arc.getJSONArray("beats"))
            assertTrue("$track arc needs beats", beats.size >= 3)
            val beatIds = beats.map { it.getString("scenarioId") }
            beatIds.forEach { beatId ->
                val scenario = byId[beatId]
                assertNotNull("$track arc beat references unknown scenario $beatId", scenario)
                assertEquals("$beatId belongs to another track", track, scenario!!.getString("contextTrack"))
            }
            val arcOrder = beatIds.map { byId.getValue(it).getInt("arcBeat") }
            assertEquals("$track arc beats out of arcBeat order", arcOrder.sorted(), arcOrder)
        }
    }

    @Test
    fun characterIdentitiesAreStableAndBoundToDialogue() {
        val root = asset("c1_repo_bundle.json")
        val characters = objects(root.getJSONArray("trackCharacters"))
        val characterIds = characters.map { it.getString("characterId") }
        assertEquals("Duplicate character IDs", characterIds.size, characterIds.toSet().size)
        characters.forEach { character ->
            val id = character.getString("characterId")
            assertTrue("$id blank name", character.getString("nameDe").isNotBlank())
            assertTrue("$id blank visual description", character.getString("visualDescriptionEn").isNotBlank())
            assertTrue("$id blank voice slot", character.getString("voiceKey").isNotBlank())
            assertTrue("$id needs display names", character.getJSONArray("displayNames").length() > 0)
        }
        val byId = characters.associateBy { it.getString("characterId") }
        // every track arc has a recurring character from its own track
        objects(root.getJSONArray("trackStoryArcs")).forEach { arc ->
            val track = arc.getString("contextTrack")
            val recurring = characters.filter {
                it.getString("contextTrack") == track && it.getBoolean("isRecurring")
            }
            assertTrue("Arc $track has no recurring character", recurring.isNotEmpty())
        }
        // every scenario interlocutor is a known character of that track
        objects(root.getJSONArray("trackRoleplayScenarios")).forEach { scenario ->
            val id = scenario.getString("id")
            val track = scenario.getString("contextTrack")
            val interlocutor = scenario.getString("interlocutorName")
            val match = characters.any {
                it.getString("contextTrack") == track &&
                    (0 until it.getJSONArray("displayNames").length()).any { n ->
                        it.getJSONArray("displayNames").getString(n) == interlocutor
                    }
            }
            assertTrue("$id interlocutor $interlocutor is not a known $track character", match)
            // every dialogue line is bound to a character and uses an allowed display name
            objects(scenario.getJSONArray("dialogueLines")).forEachIndexed { index, line ->
                val speakerCharacterId = line.getString("speakerCharacterId")
                val character = byId[speakerCharacterId]
                assertNotNull("$id line $index bound to unknown character", character)
                val displayNames = (0 until character!!.getJSONArray("displayNames").length())
                    .map { character.getJSONArray("displayNames").getString(it) }
                assertTrue(
                    "$id line $index speaker ${line.getString("speakerName")} not in $speakerCharacterId display names",
                    line.getString("speakerName") in displayNames
                )
            }
        }
    }

    @Test
    fun externalListeningSourcesCoverTrackPodcasts() {
        val root = asset("c1_repo_bundle.json")
        val sources = objects(root.getJSONArray("externalListeningSources"))
        val ids = sources.map { it.getString("id") }
        assertEquals("Duplicate listening source IDs", ids.size, ids.toSet().size)
        listOf("ams-moove", "rasenfunk-schlusskonferenz").forEach { required ->
            val source = sources.firstOrNull { it.getString("id") == required }
            assertNotNull("Missing listening source $required", source)
            assertTrue("$required blank url", source!!.getString("url").isNotBlank())
            assertTrue("$required blank transcriptNote", source.getString("transcriptNote").isNotBlank())
        }
    }

    @Test
    fun speakingPromptsCoverAllFourCoachingTracks() {
        val promptsAsset = asset("c1_speaking_prompts.json")
        val prompts = objects(
            if (promptsAsset.has("prompts")) promptsAsset.getJSONArray("prompts")
            else promptsAsset.getJSONArray("speakingPrompts")
        )
        listOf("uni-speak-", "wp-speak-", "eng-speak-", "fb-speak-").forEach { prefix ->
            val matching = prompts.filter { it.getString("id").startsWith(prefix) }
            assertEquals("Expected 3 speaking prompts with prefix $prefix", 3, matching.size)
            matching.forEach { prompt ->
                assertTrue("${prompt.getString("id")} blank target", prompt.getString("targetSentence").isNotBlank())
                assertTrue(
                    "${prompt.getString("id")} needs phonetic focus words",
                    prompt.getJSONArray("phoneticFocusWords").length() >= 2
                )
            }
        }
    }
}
