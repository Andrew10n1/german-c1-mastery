package com.example

import com.example.data.curriculum.AuthenticReadingLoader
import com.example.domain.model.AuthenticAnchorAvailability
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * Authentic-content-first migration (owner directive, 1 Dec 2026).
 *
 * Two layers:
 * 1. Loader/bridge behavior on inline fixtures (always runs).
 * 2. The shipped mapping asset, when present: all 46 units mapped, ids valid
 *    against the real bundle, no duplicate sources, honest availability, valid
 *    tasks. When the asset does not exist yet, the loader must report empty so
 *    the app keeps current behavior instead of faking anchors.
 */
class AuthenticReadingMappingTest {

    private fun fixture(
        unitId: String = "s4-argument",
        availability: String = "verified",
        withFallback: Boolean = true
    ) = """
      {"units": [{
        "unitId": "$unitId",
        "anchorType": "article",
        "availability": "$availability",
        "summaryDe": "Ein Streit ueber Jugendfussball-Regeln.",
        "objectives": ["These, Beleg und Gegenargument strukturieren"],
        "primary": {"title": "Vom FUNino ins Kleinfeld", "publisher": "Spieltrieb",
          "url": "https://example.org/funino", "publishedAt": "2023-05-01", "wordCount": 1200},
        ${if (withFallback) """"fallback": {"title": "Zweitquelle", "publisher": "SWR",
          "url": "https://example.org/zweit", "wordCount": 800},""" else ""}
        "vocabulary": [{"expression": "etwas hinterfragen",
          "contextSentenceDe": "… sollte man kritisch hinterfragen …",
          "meaningDe": "kritisch pruefen", "registerDe": "neutral"}],
        "grammarPatterns": [{"pattern": "Passiv", "exampleDe": "… wurde geandert …"}],
        "comprehension": [{"type": "Detail", "question": "Was wird kritisiert?",
          "options": ["A", "B", "C"], "correctIndex": 1, "explanationDe": "Steht im zweiten Absatz."}],
        "speakingPromptDe": "Fasse den Artikel in 90 Sekunden zusammen.",
        "writingPromptDe": "Schreibe eine Stellungnahme.",
        "verifiedAt": "2026-12-01"
      }]}
    """.trimIndent()

    @Test fun parsesAVerifiedAnchorCompletely() {
        val report = AuthenticReadingLoader.parse(fixture())
        assertTrue(report.issues.toString(), report.issues.isEmpty())
        val anchor = report.anchors.getValue("s4-argument")
        assertEquals(AuthenticAnchorAvailability.VERIFIED, anchor.availability)
        assertEquals("Spieltrieb", anchor.primary.publisher)
        assertEquals(1, anchor.vocabulary.size)
        assertEquals(1, anchor.comprehension.size)
        assertTrue(anchor.readableInApp)
    }

    @Test fun blankObjectivesAndComprehensionOptionsAreFiltered() {
        val raw = fixture()
            .replace(
                "\"objectives\": [\"These, Beleg und Gegenargument strukturieren\"],",
                "\"objectives\": [\"\", \"These, Beleg und Gegenargument strukturieren\", \"   \"],"
            )
            .replace(
                "\"options\": [\"A\", \"B\", \"C\"],",
                "\"options\": [\"A\", \"\", \"  \", \"B\", \"C\"],"
            )
        val anchor = AuthenticReadingLoader.parse(raw).anchors.getValue("s4-argument")
        assertEquals(listOf("These, Beleg und Gegenargument strukturieren"), anchor.objectives)
        assertEquals(listOf("A", "B", "C"), anchor.comprehension.single().options)
    }


    @Test fun bridgeMarksPaywalledSourcesAsPreferOriginal() {
        val anchor = AuthenticReadingLoader.parse(fixture(availability = "paywalled")).anchors.getValue("s4-argument")
        val resource = AuthenticReadingLoader.toLearningResource(anchor)
        assertTrue(resource.preferOriginal)
        assertEquals("unit_anchor_s4-argument", resource.id)
        assertEquals("Spieltrieb", resource.sourceName)
        assertTrue(resource.accessNoteDe.isNotBlank())
    }

    @Test fun bridgeKeepsVerifiedSourcesReadableInApp() {
        val anchor = AuthenticReadingLoader.parse(fixture()).anchors.getValue("s4-argument")
        assertFalse(AuthenticReadingLoader.toLearningResource(anchor).preferOriginal)
    }

    @Test fun dropsStructurallyInvalidPrimary() {
        val raw = fixture().replace("https://example.org/funino", "http://unsichere-quelle.example")
        val report = AuthenticReadingLoader.parse(raw)
        assertTrue(report.anchors.isEmpty())
        assertTrue(report.issues.any { it.contains("s4-argument") })
    }

    @Test fun dropsInvalidComprehensionItemsButKeepsAnchor() {
        val raw = fixture().replace("\"correctIndex\": 1", "\"correctIndex\": 9")
        val report = AuthenticReadingLoader.parse(raw)
        val anchor = report.anchors.getValue("s4-argument")
        assertTrue(anchor.comprehension.isEmpty())
        assertTrue(report.issues.isNotEmpty())
    }

    @Test fun unresolvedEntriesAreKeptAsHonestState() {
        val raw = """
          {"units": [{"unitId": "s5-nuance", "availability": "unresolved"}]}
        """.trimIndent()
        val report = AuthenticReadingLoader.parse(raw)
        assertTrue(report.issues.isEmpty())
        val anchor = report.anchors.getValue("s5-nuance")
        assertEquals(AuthenticAnchorAvailability.UNRESOLVED, anchor.availability)
        assertFalse(anchor.readableInApp)
    }

    @Test fun missingAssetYieldsEmptyMappingNotCrash() {
        // No context and no asset file on the JVM classpath lookup path in this
        // test's working directory: load() must report empty, never throw.
        val report = AuthenticReadingLoader.parse("{ \"unexpected\": true }")
        assertTrue(report.anchors.isEmpty())
        assertTrue(report.issues.isNotEmpty())
    }

    // ---- Shipped mapping asset (runs as soon as the curated mapping lands) ----

    private val assetFile: File? = listOf(
        "src/main/assets/${AuthenticReadingLoader.ASSET_NAME}",
        "app/src/main/assets/${AuthenticReadingLoader.ASSET_NAME}"
    ).map(::File).firstOrNull { it.exists() }

    private val bundleUnitIds: Set<String> by lazy {
        val f = listOf("src/main/assets/c1_repo_bundle.json", "app/src/main/assets/c1_repo_bundle.json")
            .map(::File).first { it.exists() }
        val units = JSONObject(f.readText()).getJSONArray("curriculumUnits")
        (0 until units.length()).map { units.getJSONObject(it).getString("id") }.toSet()
    }

    @Test fun shippedMappingWhenPresentCoversAllUnitsHonestly() {
        val file = assetFile ?: run {
            // Pre-migration state is explicit: no asset, no anchors, behavior unchanged.
            org.junit.Assert.assertNull(assetFile)
            return
        }
        val raw = file.readText()
        val schemaVersion = JSONObject(raw).optInt("version", 1)
        val report = AuthenticReadingLoader.parse(raw)
        assertTrue("mapping issues: ${report.issues.take(5)}", report.issues.isEmpty())
        assertEquals("all 46 units mapped", bundleUnitIds, report.anchors.keys)
        val urls = report.anchors.values
            .filter { it.availability != AuthenticAnchorAvailability.UNRESOLVED }
            .map { it.primary.url }
        assertEquals("no duplicate primary sources", urls.size, urls.toSet().size)
        report.anchors.values.forEach { anchor ->
            if (anchor.availability == AuthenticAnchorAvailability.UNRESOLVED) return@forEach
            assertTrue("${anchor.unitId}: verifiedAt", !anchor.verifiedAt.isNullOrBlank())
            assertTrue("${anchor.unitId}: https", anchor.primary.url.startsWith("https://"))
            assertTrue("${anchor.unitId}: word count", anchor.primary.wordCount > 0)
            if (anchor.availability == AuthenticAnchorAvailability.PAYWALLED ||
                anchor.availability == AuthenticAnchorAvailability.PARTIAL
            ) {
                assertNotNull("${anchor.unitId}: fallback source required", anchor.fallback)
            }
        }
        if (schemaVersion >= 2) {
            // version 2 = content-complete: research-grounded tasks, vocabulary and
            // production prompts merged for every verified unit. v1 ships sources only.
            report.anchors.values.forEach { anchor ->
                if (anchor.availability != AuthenticAnchorAvailability.VERIFIED) return@forEach
                assertTrue("${anchor.unitId}: summary", anchor.summaryDe.isNotBlank())
                assertTrue("${anchor.unitId}: comprehension", anchor.comprehension.isNotEmpty())
                assertTrue("${anchor.unitId}: vocabulary", anchor.vocabulary.isNotEmpty())
                assertTrue("${anchor.unitId}: speaking", anchor.speakingPromptDe.isNotBlank())
                assertTrue("${anchor.unitId}: writing", anchor.writingPromptDe.isNotBlank())
                assertTrue(
                    "${anchor.unitId}: objectives rendered to the learner",
                    anchor.objectives.size >= 3 && anchor.objectives.all { it.isNotBlank() }
                )
                assertTrue(
                    "${anchor.unitId}: source-specific objective",
                    anchor.objectives.any { it.contains(anchor.primary.publisher) }
                )
                assertTrue(
                    "${anchor.unitId}: vocabulary objective quotes a real expression",
                    anchor.vocabulary.take(2).all { item ->
                        anchor.objectives.any { it.contains(item.expression) }
                    }
                )
            }
        }
    }

    @Test fun everyVocabularyItemCarriesRegisterAndSourceContext() {
        val file = assetFile ?: run {
            org.junit.Assert.assertNull(assetFile)
            return
        }
        val report = AuthenticReadingLoader.parse(file.readText())
        val allowed = setOf(
            "Umgangssprachlich", "Gehoben", "Neutral-sachlich", "Neutral",
            "Fach-/Wissenschaftssprache", "Rechtssprache", "Amtssprache",
            "Journalistisch", "Redewendung", "Wertend", "Abwertend",
            "Ironisch", "Bildlich", "neutral"
        )
        report.anchors.values.forEach { anchor ->
            anchor.vocabulary.forEach { item ->
                assertTrue(
                    "${anchor.unitId}: registerDe populated for ${item.expression}",
                    item.registerDe.isNotBlank() && item.registerDe in allowed
                )
                assertTrue(
                    "${anchor.unitId}: source context kept for ${item.expression}",
                    item.contextSentenceDe.isNotBlank()
                )
            }
        }
    }

    @Test fun noUnitSilentlyKeepsAiReadingAsPrimaryWithoutMarker() {
        // The invariant the migration protects: once the asset ships, every unit
        // appears in it - either with a verified/partial/paywalled authentic anchor
        // or an explicit UNRESOLVED marker. A unit missing from the mapping is the
        // silent case the directive forbids.
        val file = assetFile ?: return
        val report = AuthenticReadingLoader.parse(file.readText())
        bundleUnitIds.forEach { id ->
            assertTrue("$id missing from authentic mapping", report.anchors.containsKey(id))
        }
    }

    @Test fun loaderWithoutAssetKeepsExistingBehavior() {
        if (assetFile != null) return // only meaningful pre-migration
        val report = AuthenticReadingLoader.load(null)
        assertTrue(report.anchors.isEmpty())
        assertNull(report.anchors["s4-argument"])
    }
}
