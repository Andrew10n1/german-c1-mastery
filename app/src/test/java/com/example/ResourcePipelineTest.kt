package com.example

import com.example.audio.PodcastEpisodeItem
import com.example.audio.PublishedTranscript
import com.example.audio.PublishedTranscriptCue
import com.example.data.resource.GermanLearningResource
import com.example.data.resource.GermanResourceFormat
import com.example.data.resource.InterestTopics
import com.example.data.resource.LiveTextPool
import com.example.data.resource.ResourceOrigin
import com.example.domain.engine.ArticleExerciseKind
import com.example.domain.engine.LearnerTextSignals
import com.example.domain.engine.RealTextAttachment
import com.example.domain.engine.ResourceHarvestPlanner
import com.example.domain.engine.ResourceRoiRanker
import com.example.domain.engine.ResourceVetter
import com.example.domain.engine.StudyHistory
import com.example.domain.engine.StudyMediaKind
import com.example.domain.engine.StudyMediaText
import com.example.domain.engine.TextLevelEstimator.Band
import com.example.domain.engine.TextRegister
import com.example.domain.errorjournal.MistakeCategory
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/** Resource pipeline (12 Dec 2026): vetter, ROI ranker, harvest planner and the ranked Text des Tages pool. */
class ResourcePipelineTest {

    /** Real-looking newspaper prose with several case-governed prepositions and no list connectors. */
    private val prepText = listOf(
        "Der Verein arbeitet seit dem Frühjahr mit einem neuen Konzept an der Entwicklung des gesamten Quartiers.",
        "Die Bewohner sprachen bei einem Treffen im Rathaus offen über ihre Sorgen und Wünsche für die Zukunft.",
        "Viele Familien kamen aus dem Umland, um sich über die geplanten Veränderungen in der Nachbarschaft zu informieren.",
        "Die Stadtverwaltung stellte das Projekt nach einer langen Diskussion in einer öffentlichen Sitzung des Rates vor.",
        "Der Bürgermeister kämpft gegen den Widerstand einiger Anwohner, die den Lärm der Baustellen fürchten und klagen wollen.",
        "Am Ende stimmten die meisten Mitglieder ohne einen einzigen Einwand für den neuen Plan der Verwaltung.",
        "Mit dem Geld des Landes sollen zunächst die Spielplätze und später auch die Radwege erneuert werden.",
        "Die Arbeiten beginnen voraussichtlich zu einem Zeitpunkt, an dem die meisten Schulen bereits Ferien haben."
    ).joinToString("\n")

    /** Prose rich in connectors (concession, reason, time) and with almost no case-governed prepositions. */
    private val connectorText = listOf(
        "Die Stadt investiert weiter in den Ausbau der Radwege, obwohl die Haushaltslage seit Jahren angespannt bleibt.",
        "Trotzdem entschied sich die Mehrheit der Bürger am Ende für den Bau der neuen Brücke über den Fluss.",
        "Viele Pendler fahren inzwischen lieber Fahrrad, weil die Busse in den Morgenstunden häufig überfüllt sind.",
        "Deshalb fordern die Verbände nun schnellere Entscheidungen und klare Zuständigkeiten in der Verwaltung.",
        "Die Planung dauerte lange, nachdem die ersten Gutachten erhebliche Mängel an den alten Brücken festgestellt hatten.",
        "Allerdings warnen Fachleute davor, die Kosten für die Pflege der neuen Wege zu unterschätzen.",
        "Die Politik will handeln, sobald die neuen Zahlen des Landesamtes vorliegen und geprüft worden sind.",
        "Außerdem sollen die Anwohner künftig früher erfahren, wann und wo gebaut wird."
    ).joinToString("\n")

    private fun att(id: String, text: String, band: Band? = Band.C1_1) =
        RealTextAttachment(id, "Titel $id", "Quelle $id", "https://example.org/$id", text, band)

    @Before fun setUp() = LiveTextPool.clear()
    @After fun tearDown() = LiveTextPool.clear()

    // ---- Vetter -------------------------------------------------------------------------------------------------

    @Test fun vetterAcceptsRealProseAndRejectsShortForeignBoilerplateAndDuplicates() {
        val ok = ResourceVetter.vet(prepText)
        assertTrue(ok.reasonDe, ok.accepted)
        assertTrue(ok.usableSentences >= ResourceVetter.MIN_USABLE_SENTENCES)

        assertFalse(ResourceVetter.vet("Kurz.").accepted)
        val english = "The city keeps investing in new bike lanes although the budget has been tight for years now. ".repeat(10)
        assertFalse(ResourceVetter.vet(english).accepted)
        val wall = List(8) { "Wir verwenden Cookies und JavaScript, bitte stimmen Sie der Datenschutzerklärung zu, um weiterzulesen und mehr zu sehen." }
            .joinToString("\n")
        val wallVerdict = ResourceVetter.vet(wall)
        assertFalse(wallVerdict.accepted)
        assertTrue(wallVerdict.reasonDe.contains("Werbetext"))

        val dup = ResourceVetter.vet(prepText, setOf(ok.fingerprint))
        assertFalse(dup.accepted)
        assertEquals(ok.fingerprint, ResourceVetter.fingerprint(prepText))
    }

    @Test fun vetterRejectsTeaserWithTooFewUsableSentences() {
        val teaser = "Die Stadt plant neue Radwege für die Menschen im nächsten Jahr und darüber hinaus.\n" +
            "Lesen Sie hier, was das für Sie bedeutet und wie es weitergeht.\n" + "Mehr dazu im ganzen Beitrag ".repeat(20)
        val v = ResourceVetter.vet(teaser)
        assertFalse(v.accepted)
    }

    // ---- Ranker -------------------------------------------------------------------------------------------------

    @Test fun needFollowsTheJournalAndAccuracy() {
        val none = ResourceRoiRanker.need(LearnerTextSignals())
        assertEquals(1.0, none.getValue(ArticleExerciseKind.GAP), 1e-9)
        assertEquals(0.0, none.getValue(ArticleExerciseKind.PREPOSITION), 1e-9)

        val caseErrors = ResourceRoiRanker.need(LearnerTextSignals(errorCategoryCounts = mapOf(MistakeCategory.CASE_ENDING to 4)))
        assertEquals(4.0, caseErrors.getValue(ArticleExerciseKind.PREPOSITION), 1e-9)

        val mastered = ResourceRoiRanker.need(
            LearnerTextSignals(
                errorCategoryCounts = mapOf(MistakeCategory.CASE_ENDING to 4),
                kindAccuracy = mapOf(ArticleExerciseKind.PREPOSITION to 0.95)
            )
        )
        assertEquals(4.0 * ResourceRoiRanker.MASTERED_FACTOR, mastered.getValue(ArticleExerciseKind.PREPOSITION), 1e-9)

        val struggling = ResourceRoiRanker.need(
            LearnerTextSignals(
                errorCategoryCounts = mapOf(MistakeCategory.GRAMMAR to 2),
                kindAccuracy = mapOf(ArticleExerciseKind.CONNECTOR to 0.4)
            )
        )
        assertEquals(2.0 * ResourceRoiRanker.STRUGGLING_FACTOR, struggling.getValue(ArticleExerciseKind.CONNECTOR), 1e-9)
    }

    @Test fun learnerWithCaseErrorsGetsThePrepositionRichTextAndConnectorLearnerTheOther() {
        val texts = listOf(att("conn", connectorText), att("prep", prepText))
        val yieldsPrep = ResourceRoiRanker.yields(prepText, emptyMap())
        val yieldsConn = ResourceRoiRanker.yields(connectorText, emptyMap())
        assertTrue("prep text yields preposition items: $yieldsPrep",
            yieldsPrep.getValue(ArticleExerciseKind.PREPOSITION) > yieldsConn.getValue(ArticleExerciseKind.PREPOSITION))
        assertTrue("connector text yields connector items: $yieldsConn",
            yieldsConn.getValue(ArticleExerciseKind.CONNECTOR) > yieldsPrep.getValue(ArticleExerciseKind.CONNECTOR))

        val caseLearner = LearnerTextSignals(errorCategoryCounts = mapOf(MistakeCategory.CASE_ENDING to 6))
        val r1 = ResourceRoiRanker.rank(texts, emptyMap(), caseLearner)
        assertEquals("prep", r1.first().text.id)
        assertEquals(ArticleExerciseKind.PREPOSITION, r1.first().focusKind)
        assertTrue(r1.first().whyDe, r1.first().whyDe.contains("häufigste Fehlerart (Kasus nach Präposition)"))

        val connectorLearner = LearnerTextSignals(errorCategoryCounts = mapOf(MistakeCategory.GRAMMAR to 6))
        val r2 = ResourceRoiRanker.rank(texts, emptyMap(), connectorLearner)
        assertEquals("conn", r2.first().text.id)
        assertEquals(ArticleExerciseKind.CONNECTOR, r2.first().focusKind)
    }

    @Test fun levelFitAndWhyLineUseOnlyRealNumbers() {
        assertEquals(1.0, ResourceRoiRanker.fit(Band.C1_1, Band.C1_1), 1e-9)
        assertEquals(0.85, ResourceRoiRanker.fit(Band.C1_2, Band.C1_1), 1e-9)
        assertEquals(0.5, ResourceRoiRanker.fit(Band.B2, Band.C1_1), 1e-9)
        assertEquals(0.15, ResourceRoiRanker.fit(Band.C2, Band.B2), 1e-9)
        assertEquals(0.3, ResourceRoiRanker.fit(null, Band.C1_1), 1e-9)
        assertEquals(0.5, ResourceRoiRanker.fit(Band.C2, null), 1e-9)

        val signals = LearnerTextSignals(errorCategoryCounts = mapOf(MistakeCategory.CASE_ENDING to 3), comfort = Band.C1_1)
        val r = ResourceRoiRanker.rankOne(att("prep", prepText, Band.C1_1), emptyMap(), signals)
        val n = r.yields.getValue(ArticleExerciseKind.PREPOSITION)
        assertTrue(r.whyDe, r.whyDe.contains("$n passende Stelle"))
        assertTrue(r.whyDe, r.whyDe.contains("dein Komfortbereich"))
    }

    @Test fun sameLevelBeatsFarLevelWhenPracticeIsEqual() {
        val signals = LearnerTextSignals(comfort = Band.C1_1)
        val near = ResourceRoiRanker.rankOne(att("near", prepText, Band.C1_1), emptyMap(), signals)
        val far = ResourceRoiRanker.rankOne(att("far", prepText, Band.C2), emptyMap(), signals)
        assertTrue(near.score > far.score)
    }

    // ---- Ranked pool --------------------------------------------------------------------------------------------

    @Test fun rankedPoolVetsRanksAndKeepsTheBestFewDayByDay() {
        val wall = List(8) { "Wir verwenden Cookies und JavaScript, bitte stimmen Sie der Datenschutzerklärung zu, um weiterzulesen und mehr zu sehen." }
            .joinToString("\n")
        val candidates = listOf(att("conn", connectorText), att("wall", wall), att("prep", prepText), att("prep-dup", prepText))
        val ranks = mapOf("dummy" to 1)
        LiveTextPool.updateRanked(candidates, ranks, LearnerTextSignals(errorCategoryCounts = mapOf(MistakeCategory.CASE_ENDING to 6)))
        val ids = LiveTextPool.snapshot().map { it.id }
        assertEquals(listOf("prep", "conn"), ids)
        assertFalse(LiveTextPool.lastVerdicts.getValue("wall").accepted)
        assertFalse(LiveTextPool.lastVerdicts.getValue("prep-dup").accepted)
        assertNotNull(LiveTextPool.snapshot().first().whyDe)
        val day = LiveTextPool.attachmentFor(20_100L)
        assertEquals(day, LiveTextPool.attachmentFor(20_100L))
        assertTrue((20_100L..20_110L).map { LiveTextPool.attachmentFor(it)!!.id }.toSet().size <= LiveTextPool.ROI_TOP)
    }

    @Test fun rankedPoolFallsBackToLevelOrderWithoutRanksOrWhenNothingPassesTheGate() {
        val shortButLong = "Das ist ein langer Satz. ".repeat(30)
        LiveTextPool.updateRanked(listOf(att("a", shortButLong)), emptyMap(), LearnerTextSignals())
        assertEquals(listOf("a"), LiveTextPool.snapshot().map { it.id })
        assertNull(LiveTextPool.snapshot().first().whyDe)
        LiveTextPool.clear()
        LiveTextPool.updateRanked(listOf(att("a", shortButLong)), mapOf("x" to 1), LearnerTextSignals())
        assertEquals("fallback keeps the card when the gate rejects everything", listOf("a"), LiveTextPool.snapshot().map { it.id })
    }

    // ---- Harvest planner ----------------------------------------------------------------------------------------

    private fun res(id: String, source: String, format: GermanResourceFormat = GermanResourceFormat.ARTICLE, preferOriginal: Boolean = false) =
        GermanLearningResource(
            id = id, title = "Titel $id", sourceName = source, url = "https://example.org/$id", format = format,
            summaryDe = "", publishedAt = null, relatedSkills = emptySet(), accessNoteDe = "",
            origin = ResourceOrigin.LIVE_FEED, preferOriginal = preferOriginal
        )

    @Test fun harvestSkipsCachedOriginalsAndAudioAndSpreadsAcrossSources() {
        val live = listOf(
            res("a1", "A"), res("a2", "A"), res("a3", "A"), res("b1", "B"), res("c1", "C"),
            res("p1", "P", format = GermanResourceFormat.PODCAST), res("o1", "O", preferOriginal = true)
        )
        val picks = ResourceHarvestPlanner.select(live, cachedUrls = setOf("https://example.org/a1"), max = 4).map { it.id }
        assertEquals(listOf("a2", "b1", "c1", "a3"), picks)
        assertTrue(ResourceHarvestPlanner.select(live, emptySet(), max = 0).isEmpty())
        assertTrue(ResourceHarvestPlanner.select(emptyList(), emptySet()).isEmpty())
    }

    // ---- Media transcripts and continuous practice ------------------------------------------------------------

    @Test fun captionCuesBecomeStudyTextWithoutAddingWords() {
        // Captions split sentences across cues; noise cues are dropped; a trailing fragment without a sentence end is cut.
        val sentences = connectorText.split("\n")
        val cues = mutableListOf(PublishedTranscriptCue("[Musik]"))
        sentences.forEach { s -> val mid = s.length / 2; val cut = s.indexOf(' ', mid)
            cues += PublishedTranscriptCue(s.substring(0, cut)); cues += PublishedTranscriptCue(s.substring(cut + 1)) }
        cues += PublishedTranscriptCue("und dann noch ein halber Satz ohne Ende")
        val text = StudyMediaText.fromCues(cues)
        assertFalse(text.contains("[Musik]"))
        assertFalse(text.contains("halber Satz"))
        assertEquals(sentences.joinToString(" "), text.replace("\n", " "))
        val att = StudyMediaText.attachment("video:x", "T", "Kanal", "https://example.org/v", cues, StudyMediaKind.VIDEO, "Untertitel des Kanals", youTubeId = "abcdefghijk")
        assertNotNull(att)
        assertEquals(StudyMediaKind.VIDEO, att!!.media)
        assertTrue(ResourceVetter.vet(att.text).accepted)
        assertNull(StudyMediaText.attachment("v", "T", "K", "u", listOf(PublishedTranscriptCue("ohne punkt")), StudyMediaKind.VIDEO, "n"))
    }

    @Test fun autoCaptionsWithoutPunctuationAreRejectedNotRepaired() {
        val cues = List(80) { PublishedTranscriptCue("und dann haben wir das gemacht weil es wichtig ist für die Leute hier") }
        val text = StudyMediaText.fromCues(cues)
        assertFalse(ResourceVetter.vet(text).accepted)
    }

    @Test fun listeningDaysFavourTheTranscriptOverTheSameArticle() {
        val article = att("a", prepText)
        val video = att("v", prepText).copy(media = StudyMediaKind.VIDEO)
        val listen = LearnerTextSignals(preferListening = true)
        assertTrue(ResourceRoiRanker.rankOne(video, emptyMap(), listen).score > ResourceRoiRanker.rankOne(article, emptyMap(), listen).score)
        val plain = LearnerTextSignals()
        assertEquals(ResourceRoiRanker.rankOne(video, emptyMap(), plain).score, ResourceRoiRanker.rankOne(article, emptyMap(), plain).score, 1e-9)
        assertTrue(ResourceRoiRanker.rankOne(video, emptyMap(), listen).whyDe.contains("Hören"))
    }

    @Test fun informalSpokenMaterialGainsForTheUmgangsspracheWeakSpotButNeverArticles() {
        val informal = att("i", prepText).copy(media = StudyMediaKind.PODCAST, register = TextRegister.INFORMAL)
        val mixed = att("m", prepText).copy(media = StudyMediaKind.PODCAST, register = TextRegister.MIXED)
        val standard = att("s", prepText).copy(media = StudyMediaKind.PODCAST, register = TextRegister.STANDARD)
        val article = att("a", prepText).copy(register = TextRegister.INFORMAL)
        val weak = LearnerTextSignals(preferInformal = true)
        val ranked = ResourceRoiRanker.rank(listOf(standard, article, mixed, informal), emptyMap(), weak).map { it.text.id }
        assertEquals(listOf("i", "m"), ranked.take(2))
        assertEquals(ResourceRoiRanker.rankOne(standard, emptyMap(), weak).score, ResourceRoiRanker.rankOne(article, emptyMap(), weak).score, 1e-9)
        assertTrue(ResourceRoiRanker.rankOne(informal, emptyMap(), weak).whyDe.contains("Alltagsdeutsch"))
        assertFalse(ResourceRoiRanker.rankOne(informal, emptyMap(), LearnerTextSignals()).whyDe.contains("Alltagsdeutsch"))
        // A clear skill gap still outranks the register bonus: priority stays with skills and mistakes.
        val gap = LearnerTextSignals(errorCategoryCounts = mapOf(MistakeCategory.GRAMMAR to 8), preferInformal = true)
        val conn = att("conn", connectorText)
        assertEquals("conn", ResourceRoiRanker.rank(listOf(informal, conn), emptyMap(), gap).first().text.id)
        assertEquals(TextRegister.INFORMAL, TextRegister.fromFeed("umgangssprachlich"))
        assertEquals(TextRegister.MIXED, TextRegister.fromFeed("gemischt"))
        assertNull(TextRegister.fromFeed("?"))
        assertTrue(ResourceRoiRanker.preferInformal(setOf("Freak Show"), emptyMap()))
        assertTrue(ResourceRoiRanker.preferInformal(setOf("Freak Show"), mapOf("Freak Show" to 0.7)))
        assertFalse(ResourceRoiRanker.preferInformal(setOf("Freak Show"), mapOf("Freak Show" to 0.95)))
    }

    @Test fun harvestRotatesWithinRegisterTiersBestTierFirst() {
        val items = listOf("s1" to 2, "i1" to 0, "i2" to 0, "m1" to 1, "i3" to 0)
        assertEquals(listOf("i1", "i2", "i3", "m1", "s1"), ResourceHarvestPlanner.rotateWithinTiers(items, 0) { it.second }.map { it.first })
        assertEquals(listOf("i2", "i3", "i1", "m1", "s1"), ResourceHarvestPlanner.rotateWithinTiers(items, 1) { it.second }.map { it.first })
        assertEquals(emptyList<Pair<String, Int>>(), ResourceHarvestPlanner.rotateWithinTiers(emptyList<Pair<String, Int>>(), 5) { it.second })
    }

    @Test fun nextWalksThePoolInRankOrderSkippingSeen() {
        LiveTextPool.updateRanked(listOf(att("conn", connectorText), att("prep", prepText)), mapOf("x" to 1),
            LearnerTextSignals(errorCategoryCounts = mapOf(MistakeCategory.CASE_ENDING to 6)))
        assertEquals("conn", LiveTextPool.next("prep")!!.id)
        assertEquals("prep", LiveTextPool.next("conn")!!.id)
        assertNull(LiveTextPool.next("prep", seenIds = setOf("conn")))
        LiveTextPool.addMediaTexts(listOf(att("m1", "x"), att("m2", "y")))
        LiveTextPool.addMediaTexts(listOf(att("m1", "z")))
        assertEquals(listOf("m2", "m1"), LiveTextPool.mediaSnapshot().map { it.id })
        assertEquals("z", LiveTextPool.mediaSnapshot().last().text)
    }

    @Test fun podcastTranscriptOnlyFromTheEpisodesOwnFeedAndNeverLocalKi() {
        val ep = PodcastEpisodeItem("f", "Sender", "Folge 1", "https://example.org/a.mp3", "", "", "", "https://example.org/ep", "https://example.org/t.vtt")
        val cues = connectorText.split("\n").map { PublishedTranscriptCue(it) }
        val ok = StudyMediaText.podcastAttachment(ep, PublishedTranscript("https://example.org/t.vtt", cues))
        assertNotNull(ok)
        assertEquals(StudyMediaKind.PODCAST, ok!!.media)
        assertEquals("https://example.org/a.mp3", ok.mediaUrl)
        assertNotNull(ok.noticeDe)
        assertNull(StudyMediaText.podcastAttachment(ep, PublishedTranscript("https://other.org/t.vtt", cues)))
        assertNull(StudyMediaText.podcastAttachment(ep, PublishedTranscript("https://example.org/t.vtt", cues, provenance = "AI_GENERATED")))
        assertNull(StudyMediaText.podcastAttachment(ep.copy(transcriptUrl = null), PublishedTranscript("https://example.org/t.vtt", cues)))
    }

    // ---- Cross-day study history --------------------------------------------------------------------------------

    @Test fun historyRoundTripsCountsAndBlocksRepeatsForTheWindowOnly() {
        var h = StudyHistory.recordAnswer(emptyList(), "fp1", "Quelle | A", StudyMediaKind.VIDEO, 100L, true)
        h = StudyHistory.recordAnswer(h, "fp1", "Quelle | A", StudyMediaKind.VIDEO, 101L, false)
        h = StudyHistory.recordAnswer(h, "fp2", "B", StudyMediaKind.ARTICLE, 90L, true)
        val decoded = StudyHistory.decode(StudyHistory.encode(h) + "\nkaputt|x")
        assertEquals(2, decoded.size)
        val r1 = decoded.single { it.fingerprint == "fp1" }
        assertEquals(2, r1.answered); assertEquals(1, r1.correct); assertEquals(101L, r1.lastShownDay)
        assertEquals(StudyMediaKind.VIDEO, r1.media)
        assertEquals(setOf("fp1", "fp2"), StudyHistory.blocked(decoded, 102L))
        assertEquals(setOf("fp1"), StudyHistory.blocked(decoded, 90L + StudyHistory.REPEAT_BLOCK_DAYS))
        assertTrue(StudyHistory.blocked(decoded, 101L + StudyHistory.REPEAT_BLOCK_DAYS).isEmpty())
        assertTrue(StudyHistory.decode(null).isEmpty())
    }

    @Test fun sourceAccuracyNeedsEnoughAnswersAndSteersTowardProductiveDifficulty() {
        var h = emptyList<com.example.domain.engine.StudyRecord>()
        repeat(StudyHistory.MIN_SOURCE_ANSWERS) { i -> h = StudyHistory.recordAnswer(h, "e$i", "Leicht", StudyMediaKind.ARTICLE, 1L, true) }
        repeat(StudyHistory.MIN_SOURCE_ANSWERS) { i -> h = StudyHistory.recordAnswer(h, "p$i", "Passend", StudyMediaKind.ARTICLE, 1L, i % 3 != 0) }
        repeat(3) { i -> h = StudyHistory.recordAnswer(h, "n$i", "Neu", StudyMediaKind.ARTICLE, 1L, true) }
        val acc = StudyHistory.sourceAccuracy(h)
        assertEquals(1.0, acc.getValue("Leicht"), 1e-9)
        assertFalse("too few answers", acc.containsKey("Neu"))
        val signals = LearnerTextSignals(sourceAccuracy = acc)
        val easy = ResourceRoiRanker.rankOne(att("x", prepText).copy(sourceName = "Leicht"), emptyMap(), signals)
        val good = ResourceRoiRanker.rankOne(att("x", prepText).copy(sourceName = "Passend"), emptyMap(), signals)
        val fresh = ResourceRoiRanker.rankOne(att("x", prepText).copy(sourceName = "Neu"), emptyMap(), signals)
        assertTrue(good.score > fresh.score && fresh.score > easy.score)
        assertTrue(good.whyDe, good.whyDe.contains("60 % richtig"))
    }

    @Test fun practisedTextsAreNotOfferedAgainUnlessNothingElseIsLeft() {
        val ranks = mapOf("x" to 1)
        val blocked = setOf(ResourceVetter.fingerprint(prepText))
        LiveTextPool.updateRanked(listOf(att("conn", connectorText), att("prep", prepText)), ranks,
            LearnerTextSignals(errorCategoryCounts = mapOf(MistakeCategory.CASE_ENDING to 6), blockedFingerprints = blocked))
        assertEquals(listOf("conn"), LiveTextPool.snapshot().map { it.id })
        LiveTextPool.clear()
        LiveTextPool.updateRanked(listOf(att("prep", prepText)), ranks, LearnerTextSignals(blockedFingerprints = blocked))
        assertEquals(listOf("prep"), LiveTextPool.snapshot().map { it.id })
    }

    // ---- Interests only choose the topic ------------------------------------------------------------------------

    @Test fun interestsNeverOverrideWeaknessFitButBreakNearTies() {
        val caseLearner = LearnerTextSignals(errorCategoryCounts = mapOf(MistakeCategory.CASE_ENDING to 6), interests = setOf("Sport"))
        val sportConn = att("conn", connectorText).copy(title = "Fußball: Bundesliga")
        val prep = att("prep", prepText)
        assertEquals("weakness fit wins over interest", "prep", ResourceRoiRanker.rank(listOf(sportConn, prep), emptyMap(), caseLearner).first().text.id)

        val plain = att("a", prepText)
        val sport = att("b", prepText).copy(title = "Fußball: Bundesliga")
        val noInterest = LearnerTextSignals(errorCategoryCounts = mapOf(MistakeCategory.CASE_ENDING to 6))
        assertEquals("a", ResourceRoiRanker.rank(listOf(plain, sport), emptyMap(), noInterest).first().text.id)
        val ranked = ResourceRoiRanker.rank(listOf(plain, sport), emptyMap(), caseLearner)
        assertEquals("equal fit: interest picks the topic", "b", ranked.first().text.id)
        assertTrue(ranked.first().whyDe.contains("Interessen"))
    }

    @Test fun nearTieDoesNotChangeDailyStudyMediumOrDifficulty() {
        val a = att("plain", prepText, Band.C1_1)
        val b = att("video", prepText, Band.C1_1).copy(
            title = "Fußball: Bundesliga", media = com.example.domain.engine.StudyMediaKind.VIDEO,
        )
        val signals = LearnerTextSignals(interests = setOf("Sport"))
        assertEquals(a.id, ResourceRoiRanker.rank(listOf(a, b), emptyMap(), signals).first().text.id)
    }

    // ---- Home region (Stuttgart / Baden-Württemberg) ------------------------------------------------------------

    @Test fun homeRegionIsAlwaysAPreferenceAndRecognisesStuttgartTexts() {
        assertTrue(ResourceHarvestPlanner.HOME_REGION_TOPIC in InterestTopics.ALL)
        assertTrue(ResourceHarvestPlanner.HOME_REGION_TOPIC in ResourceHarvestPlanner.withHomeRegion(emptySet()))
        assertTrue(ResourceHarvestPlanner.HOME_REGION_TOPIC in InterestTopics.topicsOfText("S21: Neuer Zeitplan für den Stuttgarter Tiefbahnhof"))
        assertFalse(ResourceHarvestPlanner.HOME_REGION_TOPIC in InterestTopics.topicsOfText("Neue Ausstellung in München-Schwabing"))
        // Equal fit: the Stuttgart text wins the tie; a better fit elsewhere still wins.
        val signals = LearnerTextSignals(errorCategoryCounts = mapOf(MistakeCategory.CASE_ENDING to 6),
            interests = ResourceHarvestPlanner.withHomeRegion(emptySet()))
        val plain = att("a", prepText)
        val stuttgart = att("b", prepText).copy(title = "Stuttgart: Bürger diskutieren über das Quartier")
        assertEquals("b", ResourceRoiRanker.rank(listOf(plain, stuttgart), emptyMap(), signals).first().text.id)
        val stuttgartConn = att("c", connectorText).copy(title = "Stuttgart: Radwege")
        assertEquals("a", ResourceRoiRanker.rank(listOf(stuttgartConn, plain), emptyMap(), signals).first().text.id)
    }

    @Test fun harvestFetchesHomeRegionSourcesFirst() {
        val live = listOf(res("x1", "X"), res("bw1", "SWR Aktuell Baden-Württemberg").copy(title = "Stuttgart: Neuer Busplan"))
        val picks = ResourceHarvestPlanner.select(live, emptySet(), ResourceHarvestPlanner.withHomeRegion(emptySet()), max = 1)
        assertEquals(listOf("bw1"), picks.map { it.id })
    }
}
