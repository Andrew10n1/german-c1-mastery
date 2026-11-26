package com.example.domain.engine

import com.example.domain.model.MediationScenarioItem
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Depth upgrades on rows 14-21 of the 24-point list (26 Nov 2026): the engines
 * must not merely exist, they must offer real training material and score
 * free answers.
 */
class DepthUpgradeTest {

    // ----- Discussion engine: 10 C1 topics, each with 3 perspectives -----

    @Test
    fun discussionOffersTenUniqueC1Topics() {
        val topics = DiscussionEngine.topics
        assertTrue("expected >= 10 topics, got ${topics.size}", topics.size >= 10)
        assertEquals(topics.size, topics.map { it.id }.toSet().size)
        topics.forEach { topic ->
            assertEquals("topic ${topic.id} perspectives", 3, topic.perspectives.size)
            assertTrue(topic.perspectives.all { it.labelDe.isNotBlank() && it.claimDe.isNotBlank() })
        }
    }

    // ----- Simulation engine: 10 scenario tracks with categories -----

    @Test
    fun simulationOffersTenUniqueScenarioTracksWithCategories() {
        val scenarios = SimulationEngine.scenarios
        assertTrue("expected >= 10 scenarios, got ${scenarios.size}", scenarios.size >= 10)
        assertEquals(scenarios.size, scenarios.map { it.id }.toSet().size)
        scenarios.forEach { s ->
            assertTrue("scenario ${s.id} needs a category", s.categoryDe.isNotBlank())
            val turns = SimulationEngine.turns(s)
            assertEquals("scenario ${s.id} scripted turn count", 4, turns.size)
            assertTrue(turns.last().isFinal)
        }
    }

    @Test
    fun coworkerGermanScenariosExist() {
        val ids = SimulationEngine.scenarios.map { it.id }
        for (expected in listOf("it_stoerung", "kollege_nicht_verstanden", "kaffeekueche_smalltalk", "kollege_zeitdruck")) {
            assertTrue("missing coworker scenario $expected", expected in ids)
        }
    }

    // ----- Quick-reply drills: spontaneous short replies, scored -----

    @Test
    fun quickReplyDrillsAreCompleteAndScored() {
        val drills = SimulationEngine.quickReplyDrills
        assertTrue("expected >= 8 quick-reply drills, got ${drills.size}", drills.size >= 8)
        assertEquals(drills.size, drills.map { it.id }.toSet().size)
        drills.forEach { d ->
            assertTrue("drill ${d.id} needs >= 2 reply stems", d.acceptableRepliesDe.size >= 2)
            assertTrue(d.registerNoteDe.isNotBlank())
        }
        val exact = SimulationEngine.checkQuickReply(drills.first(), drills.first().acceptableRepliesDe.first())
        assertTrue("exact stem should score high, got $exact", exact >= 80)
        val garbage = SimulationEngine.checkQuickReply(drills.first(), "abcdefghijklmnopqrstuvwxyz")
        assertTrue("unrelated answer should score low, got $garbage", garbage < 50)
    }

    // ----- Pronunciation drill catalog: targeted sounds before any feedback -----

    @Test
    fun phonemeCatalogOffersTargetedDrills() {
        val catalog = PronunciationDrillEngine.phonemeCatalog
        assertTrue("expected >= 10 catalog entries, got ${catalog.size}", catalog.size >= 10)
        assertEquals(catalog.size, catalog.map { it.word }.toSet().size)
        catalog.forEach { d ->
            assertTrue("entry ${d.word} needs ipa", d.ipaSymbol.isNotBlank())
            assertTrue("entry ${d.word} needs tip", d.tipDe.isNotBlank())
        }
    }

    @Test
    fun catalogDrillsSeedFreshQueueWithoutAttempts() {
        val seeded = PronunciationDrillEngine.catalogDrills(nowMs = 1_000L)
        assertTrue(seeded.isNotEmpty())
        assertTrue(seeded.all { it.attempts == 0 })
    }

    @Test
    fun mergeCatalogKeepsEvidenceAndFillsGaps() {
        val practiced = PronunciationDrillItem(
            word = "über", ipaSymbol = "[yː]", targetPhonemeSpan = "ü",
            category = PronunciationDrillEngine.phonemeCatalog.first().category,
            tipDe = " practiced tip", weakestScorePercent = 45, attempts = 3, lastPracticedAtMs = 5L
        )
        val merged = PronunciationDrillEngine.mergeCatalog(listOf(practiced), nowMs = 10L)
        val mergedUeber = merged.first { it.word == "über" }
        assertEquals("practiced evidence must not be overwritten", 45, mergedUeber.weakestScorePercent)
        assertEquals(3, mergedUeber.attempts)
        assertTrue("other catalog entries must be added", merged.any { it.word == "ich" })
        assertTrue(merged.all { it.word != "rot" } || merged.size <= 12)
    }

    // ----- Mediation practice: free answer scored deterministically -----

    private fun scenario() = MediationScenarioItem(
        id = "med1",
        title = "Info für die neue Kollegin",
        mediationType = "informell",
        sourceMaterial = "Die Betriebsversammlung findet am Freitag um zehn Uhr im Saal B statt. " +
            "Der Geschäftsführer berichtet über die Jahreszahlen und beantwortet Fragen. " +
            "Wegen einer Bauarbeiten wird der Eingang Ost gesperrt, Besucher bitten den Eingang Nord zu nutzen.",
        recipientContext = "Deine neue Kollegin kommt morgen erstmals ins Büro und kennt das Gebäude nicht.",
        criticalPitfallsToAvoid = listOf("Nicht alles wörtlich übersetzen", "Keine Details weglassen"),
        targetReformulationModel =
            "Morgen findet eine Betriebsversammlung statt, um zehn Uhr im Saal B. " +
                "Die neue Kollegin soll den Eingang Nord benutzen, weil der Osteingang wegen Bauarbeiten gesperrt ist.",
    )

    @Test
    fun emptyMediationAnswerIsScoredHonest() {
        val fb = MediationPracticeEngine.evaluate(scenario(), "")
        assertFalse(fb.passed)
        assertTrue(fb.coveragePercent == 0)
        assertTrue(fb.noteDe.isNotBlank())
    }

    @Test
    fun goodParaphrasePassesTheChecklist() {
        val answer = "Morgen um zehn Uhr ist Betriebsversammlung im Saal B. " +
            "Du kommst am besten durch den Eingang Nord, weil Ost wegen Bauarbeiten gesperrt ist. " +
            "Der Chef stellt sich danach für Fragen."
        val fb = MediationPracticeEngine.evaluate(scenario(), answer)
        assertTrue("coverage ${fb.coveragePercent} too low", fb.coveragePercent >= 55)
        assertTrue("must address recipient", fb.addressesRecipient)
        assertFalse("paraphrase must not look like a translation", fb.readsLikeTranslation)
        assertTrue("checklist should pass: ${fb.checklist}", fb.passed)
    }

    @Test
    fun verbatimSourceCopyIsFlaggedAsTranslation() {
        val fb = MediationPracticeEngine.evaluate(scenario(), scenario().sourceMaterial)
        assertTrue("copying the source must be flagged", fb.readsLikeTranslation)
    }

    @Test
    fun missingRecipientAddressIsFlagged() {
        val answer = "Am Freitag findet eine Betriebsversammlung im Saal B statt, Eingang Nord benutzen, " +
            "Ost ist wegen Bauarbeiten gesperrt, der Chef beantwortet danach Fragen."
        val fb = MediationPracticeEngine.evaluate(scenario(), answer)
        assertFalse(fb.addressesRecipient)
        assertFalse(fb.passed)
    }

    @Test
    fun registerMismatchIsFlaggedAndMatchPasses() {
        val good = "Morgen um zehn Uhr ist Betriebsversammlung im Saal B. " +
            "Du kommst am besten durch den Eingang Nord, weil Ost wegen Bauarbeiten gesperrt ist. " +
            "Der Chef stellt sich danach für Fragen."
        val fbGood = MediationPracticeEngine.evaluate(scenario(), good)
        assertTrue("informal register must pass", fbGood.registerOk)

        val formal = MediationPracticeEngine.evaluate(
            scenario().copy(targetRegister = "formell"),
            "Sehr geehrte Frau Weber, morgen um zehn Uhr findet die Betriebsversammlung im Saal B statt. " +
                "Der Eingang Ost ist wegen Bauarbeiten gesperrt, bitte nutzen Sie den Eingang Nord."
        )
        assertTrue("formal register must pass", formal.registerOk)

        val mismatch = MediationPracticeEngine.evaluate(
            scenario().copy(targetRegister = "formell"),
            good
        )
        assertFalse("du-Form must fail a formal task", mismatch.registerOk)
        assertFalse(mismatch.passed)
    }

    @Test
    fun nestedRunOnSentenceIsFlaggedUnclear() {
        val answer = "Morgen findet im Saal B die Betriebsversammlung statt, zu der der Geschäftsführer " +
            "über die Zahlen des vergangenen Jahres sprechen und anschließend Fragen beantworten wird, " +
            "wobei der Eingang Ost wegen Bauarbeiten gesperrt bleibt, sodass du bitte den Eingang Nord " +
            "nutzt, der ausgeschildert und für Besucher gut erreichbar ist, was dir den Weg erleichtert."
        val fb = MediationPracticeEngine.evaluate(scenario(), answer)
        assertFalse("single 60+ word sentence must fail clarity", fb.clarityOk)
        assertFalse(fb.passed)
    }

    @Test
    fun feedbackCarriesTheCefrDescriptorAndEstimateFlag() {
        val fb = MediationPracticeEngine.evaluate(
            scenario().copy(cefrDescriptor = "Testdeskriptor"),
            "Morgen um zehn Uhr ist Betriebsversammlung im Saal B."
        )
        assertEquals("Testdeskriptor", fb.descriptorDe)
        assertTrue("deterministic scoring is an estimate, never a CEFR grade", fb.isEstimate)
    }
}
