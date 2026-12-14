package com.example.domain.engine

import com.example.data.resource.GermanLearningResource
import com.example.data.resource.GermanResourceFormat
import com.example.domain.model.AdaptiveProductionPrompt
import com.example.domain.model.AuthenticListeningMission
import com.example.domain.model.C1Pillar
import com.example.domain.model.C1SkillDomain

/**
 * Authentic Learning Session engine, article track (Phase A).
 *
 * Turns one authentic article source into the five-beat learning cycle from
 * the curriculum strategy: ENTDECKEN (orientation + prediction), VERSTEHEN
 * (read in the native reader, then summarize), HÖREN (an independent paired
 * listening contribution), PRODUZIEREN (spontaneous position + challenge),
 * VERFEINERN (collocation/register precision with the learner's own saved
 * words). Everything is deterministic per epoch day, so a day has one stable
 * lesson with no persistence and no network; the article itself is fetched
 * by the existing reader at render time and fails honestly when unavailable.
 *
 * Honesty bars, enforced by construction:
 * - Sources flagged preferOriginal are never used: their graphics, rights
 *   notes or interactions must be consumed at the publisher.
 * - The article is never summarized, quoted or paraphrased here; beats
 *   contain tasks about the article, not invented article content.
 * - The paired listening contribution is independent material. No beat
 *   claims it belongs to the article's topic or is a verified transcript.
 */
data class ArticleLessonPlan(
    val articleResourceId: String,
    val pairedMissionId: String?,
    val epochDay: Long,
    val title: String,
    val sourceName: String,
    val beats: List<DailySessionBeat>
)

object AuthenticArticleLessonEngine {

    /** Deterministic challenge follow-ups for the Produce beat, rotated by day. */
    private val challengeFollowUpsDe = listOf(
        "Beantworte danach ohne Vorbereitung diese Gegenfrage: Was würde ein skeptischer Kritiker deiner Position entgegnen?",
        "Beantworte danach ohne Vorbereitung diese Gegenfrage: Welche deiner Annahmen wäre am leichtesten zu widerlegen?",
        "Beantworte danach ohne Vorbereitung diese Gegenfrage: Was müsste passieren, damit du deine Meinung änderst?"
    )

    private fun eligibleArticles(resources: List<GermanLearningResource>): List<GermanLearningResource> =
        resources.filter {
            !it.preferOriginal &&
                it.format in setOf(GermanResourceFormat.ARTICLE, GermanResourceFormat.VISUAL_MAGAZINE)
        }

    fun selectArticle(
        resources: List<GermanLearningResource>,
        focusSkills: Set<C1SkillDomain>,
        epochDay: Long,
        declaredInterestTopics: Set<String> = emptySet()
    ): GermanLearningResource? {
        val eligible = eligibleArticles(resources)
        if (eligible.isEmpty()) return null
        val best = eligible.maxOf { scoreArticle(it, focusSkills) }
        val tier = eligible.filter { scoreArticle(it, focusSkills) == best }
        val week = Math.floorDiv(epochDay, 7L)
        val order = tier.sortedBy { tiebreak(it.id, week) }
        val index = Math.floorMod(epochDay, tier.size.toLong()).toInt()
        val baseline = order[index]
        val equivalents = (order.drop(index) + order.take(index)).filter {
            it.format == baseline.format && it.practiceTier == baseline.practiceTier &&
                it.relatedSkills == baseline.relatedSkills && it.wordCount == baseline.wordCount
        }
        return equivalents.maxByOrNull { article ->
            SourceLinkage.interestScore(article.title, article.sourceName, declaredInterestTopics) * 2 +
                com.example.data.resource.InterestTopics.matchCount(article, declaredInterestTopics) * 8
        }
    }

    private fun scoreArticle(article: GermanLearningResource, focusSkills: Set<C1SkillDomain>): Int =
        2 * article.relatedSkills.count { it in focusSkills }

    fun selectPairedMission(
        missions: List<AuthenticListeningMission>,
        article: GermanLearningResource,
        focusSkills: Set<C1SkillDomain>,
        weakPillars: Set<C1Pillar>,
        epochDay: Long
    ): AuthenticListeningMission? {
        if (missions.isEmpty()) return null
        val best = missions.maxOf { scoreMission(it, article, focusSkills, weakPillars) }
        val tier = missions.filter { scoreMission(it, article, focusSkills, weakPillars) == best }
        if (tier.size == 1) return tier.first()
        val week = Math.floorDiv(epochDay, 7L)
        val order = tier.sortedBy { tiebreak(it.id, week) }
        val index = (Math.floorMod(epochDay, tier.size.toLong())).toInt()
        return order[index]
    }

    private fun scoreMission(
        mission: AuthenticListeningMission,
        article: GermanLearningResource,
        focusSkills: Set<C1SkillDomain>,
        weakPillars: Set<C1Pillar>
    ): Int {
        var s = 0
        if (mission.mappedPillar in weakPillars) s += 4
        if (C1SkillDomain.LISTENING in focusSkills) s += 3
        s += 2 * article.relatedSkills.count { it == C1SkillDomain.LISTENING }
        return s
    }

    private fun tiebreak(id: String, seed: Long): Long {
        // Same Fibonacci hashing as the mission engine: adjacent seeds reshuffle
        // the order instead of shifting every candidate by the same small delta.
        val mixed = (id.hashCode().toLong() * 0x9E3779B97F4A7C15uL.toLong()) xor
            (seed * 0x2545F4914F6CDD1DL)
        return if (mixed == Long.MIN_VALUE) 0L else kotlin.math.abs(mixed)
    }

    fun assemble(
        article: GermanLearningResource,
        mission: AuthenticListeningMission?,
        weakPillars: Set<C1Pillar>,
        epochDay: Long,
        busyDay: Boolean = false
    ): ArticleLessonPlan {
        val lessonKey = "artlesson_${epochDay}_${AuthenticLessonStore.fingerprint(article.id).take(16)}"
        val pillar = mission?.mappedPillar ?: weakPillars.firstOrNull() ?: C1Pillar.RHETORIK

        fun stageBeat(
            ordinal: Int,
            phase: SessionPhase,
            beatType: DailyBeatType,
            title: String,
            reason: String,
            minutes: Int,
            evpm: Float,
            badge: String,
            constraintDe: String,
            prompt: AdaptiveProductionPrompt
        ): DailySessionBeat = DailySessionBeat(
            id = "beat_${lessonKey}_$ordinal",
            sectorNumber = 0,
            beatType = beatType,
            title = title,
            controllerReason = reason,
            estimatedMinutes = minutes,
            targetPillar = pillar,
            evPerMinute = evpm,
            adaptation = BeatAdaptationSpec(
                adaptationBadge = badge,
                modifiedConstraintDe = constraintDe,
                targetLatencySeconds = 9,
                recommendedAudioRate = 1.0f,
                scaffoldingLevel = 1
            ),
            adaptiveProductionPrompts = listOf(prompt),
            authenticLessonId = lessonKey,
            authenticLessonStageId = "${lessonKey}_stage_${phase.ordinal}",
            authenticLessonStageOrdinal = phase.ordinal,
            sessionPhase = phase,
            // Topic imagery propagates from the anchor resource only when it
            // carries one; the renderer falls back to the icon band and never
            // substitutes stock. Credit rides with the image, always.
            anchorImageUrl = article.imageUrl,
            anchorImageCreditDe = article.imageUrl?.let { article.imageCreditDe ?: article.sourceName }
        )

        // Normalize to a terminated sentence: roleDe values like "Argumentation"
        // would otherwise concatenate with the next sentence on screen.
        val sourceRole = (article.roleDe?.takeIf { it.isNotBlank() } ?: article.summaryDe)
            .trim()
            .let { if (it.endsWith('.') || it.endsWith('!') || it.endsWith('?')) it else "$it." }

        val discover = stageBeat(
            ordinal = 0,
            phase = SessionPhase.DISCOVER,
            beatType = DailyBeatType.SPONTANEOUS_SPEAKING,
            title = "Entdecken: ${article.title}",
            reason = "Lektion des Tages aus ${article.sourceName} · Orientierung vor der Lektüre",
            minutes = 5,
            evpm = 16f,
            badge = "AUTHENTIC LESSON · ENTDECKEN",
            constraintDe = "Sprich frei und ohne Notizen; Vermutungen sind ausdrücklich erlaubt.",
            prompt = AdaptiveProductionPrompt(
                promptId = "artdiscover_${article.id}_$epochDay",
                promptIndex = 0,
                skill = C1SkillDomain.SPEAKING,
                titleDe = "Entdecken: ${article.title}",
                contextDe = "Quelle: ${article.sourceName}. Rolle dieser Quelle: $sourceRole " +
                    "Den vollständigen Beitrag öffnest du im nächsten Schritt; Bilder und Grafiken verbleiben beim Anbieter.",
                instructionDe = "Bevor du liest: Formuliere laut drei Hypothesen, was dieser Beitrag behaupten könnte, " +
                    "und warum das Thema für deinen Alltag relevant sein könnte. Sprich frei, ohne vorher zu schreiben.",
                targetObjectiveDe = "Vorwissen aktivieren und Erwartungen bilden, bevor der Text gelesen wird.",
                sourceResourceTitle = article.title,
                sourceResourceUrl = article.url,
                sourceResourceId = article.id
            )
        )

        val understand = stageBeat(
            ordinal = 1,
            phase = SessionPhase.INPUT,
            beatType = DailyBeatType.ADAPTIVE_PROBE_BURST,
            title = "Verstehen: ${article.title}",
            reason = "Authentische Lektüre mit Wortschatz-Zugriff · ${article.sourceName}",
            minutes = 8,
            evpm = 19f,
            badge = "AUTHENTIC LESSON · VERSTEHEN",
            constraintDe = "Erst lesen, dann ohne Blick in den Text zusammenfassen.",
            prompt = AdaptiveProductionPrompt(
                promptId = "artunderstand_${article.id}_$epochDay",
                promptIndex = 0,
                skill = C1SkillDomain.READING,
                titleDe = "Verstehen: ${article.title}",
                contextDe = "Lies den Artikel über die Lesansicht der App (jedes Wort ist antippbar). " +
                    "Hinweis: Der Text stammt aus der öffentlich gelieferten Seite; Bilder, Tabellen oder " +
                    "interaktive Elemente können fehlen — das Original bleibt einen Tipp entfernt.",
                instructionDe = "Fasse nach dem Lesen die Kernaussage und zwei wichtige Details in eigenen Worten " +
                    "zusammen, ohne in den Text zu schauen. Nenne anschließend eine Stelle, an der die Autorin " +
                    "oder der Autor eine Haltung erkennen lässt.",
                targetObjectiveDe = "Zentrale Aussage, Details und Autorenhaltung eigenständig erschließen.",
                sourceResourceTitle = article.title,
                sourceResourceUrl = article.url,
                sourceResourceId = article.id
            )
        )

        // LANGUAGE stage (1 Dec 2026): the article track skipped SPRACHGEFÜHL.
        // The prompts reference the anchor's real expression list (rendered with
        // context sentence, meaning and register under the article and in the
        // reader) instead of inventing a word list here — the engine has no
        // vocabulary payload in scope, and a fabricated list would violate the
        // no-fake-content rule.
        val language = stageBeat(
            ordinal = SessionPhase.LANGUAGE.ordinal,
            phase = SessionPhase.LANGUAGE,
            beatType = DailyBeatType.ADAPTIVE_PRODUCTION,
            title = "Sprachgefühl: ${article.title}",
            reason = "Hochwertige Ausdrücke der Quelle vom Erkennen zum verdeckten Abruf",
            minutes = 6,
            evpm = 16f,
            badge = "AUTHENTIC LESSON · SPRACHGEFÜHL",
            constraintDe = "Erst mit Blick auf die Ausdrucksliste, dann verdeckt abrufen, zuletzt im eigenen Satz.",
            prompt = AdaptiveProductionPrompt(
                promptId = "artlanguage_${article.id}_$epochDay",
                promptIndex = 0,
                skill = C1SkillDomain.VOCABULARY,
                titleDe = "Sprachgefühl: ${article.title}",
                contextDe = "Die Ausdrucksliste zur Quelle (unter dem Artikel und in der Lesansicht) " +
                    "enthält die markierten Wendungen mit Kontextsatz, Bedeutung und Register.",
                instructionDe = "Wähle drei Ausdrücke aus der Ausdrucksliste zur Quelle. Lies Kontextsatz " +
                    "und Bedeutung aufmerksam, decke die Liste dann ab und rufe alle drei aus dem Gedächtnis " +
                    "ab. Bilde danach zu jedem Ausdruck einen eigenen Satz aus deinem Alltag.",
                targetObjectiveDe = "Verstehen, verdeckt abrufen, eigenständig produzieren — der volle Erwerbspfad pro Ausdruck.",
                sourceResourceTitle = article.title,
                sourceResourceUrl = article.url,
                sourceResourceAccessNote = article.accessNoteDe,
                sourceResourceId = article.id
            )
        )

        val listen = mission?.let { m ->
            DailySessionBeat(
                id = "beat_${lessonKey}_${SessionPhase.LISTEN.ordinal}",
                sectorNumber = 0,
                beatType = DailyBeatType.NATIVE_MEDIA_IMMERSION,
                title = "Hören: ${m.title}",
                controllerReason = "Hörvertiefung aus ${m.sourceName} · eigenständiger Beitrag, kein Begleitmaterial zum Artikel",
                estimatedMinutes = if (busyDay) 7 else 8,
                targetPillar = pillar,
                evPerMinute = 18f,
                adaptation = BeatAdaptationSpec(
                    adaptationBadge = "AUTHENTIC LESSON · HÖREN",
                    modifiedConstraintDe = "Erst ohne Transkript hören und Notizen machen, dann mit Transkript prüfen, zuletzt die Kernaussagen laut zusammenfassen.",
                    targetLatencySeconds = 9,
                    recommendedAudioRate = 1.0f,
                    scaffoldingLevel = 1
                ),
                authenticListeningMission = m,
                quizProbes = m.comprehensionProbes,
                adaptiveProductionPrompts = listOf(
                    AdaptiveProductionPrompt(
                        promptId = "artlisten_${article.id}_$epochDay",
                        promptIndex = 0,
                        skill = C1SkillDomain.LISTENING,
                        titleDe = "Hören: ${m.title}",
                        contextDe = "Quelle: ${m.sourceName}. Eigenständiger Beitrag zum Kompetenzbereich Hören — " +
                            "kein Begleitmaterial und keine Abschrift zum Artikel. ${m.spokenFeaturesNoteDe}",
                        instructionDe = "Notiere beim Hören die Hauptthese und zwei Belege. Vergleiche danach: " +
                            "Wo würde dieser Beitrag der Kernaussage des Artikels zustimmen, wo widersprechen?",
                        targetObjectiveDe = "Hauptaussagen authentischer Rede erfassen und Perspektiven vergleichen.",
                        sourceResourceTitle = m.sourceName,
                        sourceResourceUrl = m.externalUrl
                    )
                ),
                authenticLessonId = lessonKey,
                authenticLessonStageId = "${lessonKey}_stage_${SessionPhase.LISTEN.ordinal}",
                authenticLessonStageOrdinal = SessionPhase.LISTEN.ordinal,
                sessionPhase = SessionPhase.LISTEN
            )
        }

        val challenge = challengeFollowUpsDe[
            (Math.floorMod(epochDay, challengeFollowUpsDe.size.toLong())).toInt()
        ]
        val produce = stageBeat(
            ordinal = SessionPhase.PRODUCE.ordinal,
            phase = SessionPhase.PRODUCE,
            beatType = DailyBeatType.SPONTANEOUS_SPEAKING,
            title = "Produzieren: Position zu ${article.title}",
            reason = "Spontane Stellungnahme zum Gelesenen · ohne Vorbereitung",
            minutes = if (busyDay) 8 else 10,
            evpm = 17f,
            badge = "AUTHENTIC LESSON · PRODUZIEREN",
            constraintDe = "Antworte ohne Vorbereitung und beziehe klar Position.",
            prompt = AdaptiveProductionPrompt(
                promptId = "artproduce_${article.id}_$epochDay",
                promptIndex = 0,
                skill = C1SkillDomain.SPEAKING,
                titleDe = "Position beziehen: ${article.title}",
                contextDe = "Bezug: der gelesene Artikel aus ${article.sourceName}.",
                instructionDe = "Stimmst du der Kernaussage des Artikels zu? Verteidige deine Position mit zwei " +
                    "Argumenten aus eigenem Wissen oder eigener Erfahrung. $challenge",
                targetObjectiveDe = "Spontan und zusammenhängend argumentieren, ohne zu übersetzen.",
                sourceResourceTitle = article.title,
                sourceResourceUrl = article.url,
                sourceResourceAccessNote = article.accessNoteDe,
                sourceResourceId = article.id
            )
        )

        val collocations = mission?.keyCollocationsToCatch.orEmpty().take(3)
        val refineContext = buildString {
            if (collocations.isNotEmpty()) {
                append("Zielkollokationen aus dem Hörbeitrag: ")
                append(collocations.joinToString(", "))
                append(". ")
            }
            append("Falls du beim Lesen Wörter gespeichert hast, wähle zwei davon aus. Wenn du noch keine gespeichert hast, wähle zwei präzise Ausdrücke direkt aus dem Artikel.")
        }
        val refine = stageBeat(
            ordinal = SessionPhase.REFINE.ordinal,
            phase = SessionPhase.REFINE,
            beatType = DailyBeatType.ADAPTIVE_PRODUCTION,
            title = "Verfeinern: Präzision zu ${article.title}",
            reason = "Zielkollokationen und gespeicherte Wörter aktiv einsetzen statt nur verstehen",
            minutes = 5,
            evpm = 15f,
            badge = "AUTHENTIC LESSON · VERFEINERN",
            constraintDe = "Jede Zielkollokation in einem eigenen vollständigen Satz; ein Satz wird ins formelle Register gehoben.",
            prompt = AdaptiveProductionPrompt(
                promptId = "artrefine_${article.id}_$epochDay",
                promptIndex = 0,
                skill = C1SkillDomain.VOCABULARY,
                titleDe = "Präzision: ${article.title}",
                contextDe = refineContext,
                instructionDe = "Verwende " +
                    (if (collocations.isNotEmpty()) "zwei der Zielkollokationen und " else "") +
                    "zwei beim Lesen gespeicherte oder direkt aus dem Artikel ausgewählte Ausdrücke in eigenen Sätzen. " +
                    "Reformuliere dann einen dieser Sätze so, dass er in einer offiziellen E-Mail stehen könnte.",
                targetObjectiveDe = "Vom Erkennen zum aktiven, präzisen und registergerechten Gebrauch.",
                sourceResourceTitle = article.title,
                sourceResourceUrl = article.url,
                sourceResourceAccessNote = article.accessNoteDe,
                sourceResourceId = article.id
            )
        )

        // RETAIN stage (1 Dec 2026): the article track ended at REFINE and never
        // asked for delayed retrieval. The prompt re-uses the expressions the
        // learner worked with in the LANGUAGE stage; saved words independently
        // enter the real SRS queue via saveTappedWord, so the cross-unit
        // recurrence the prompt names actually happens in the Üben-Hub.
        val retain = stageBeat(
            ordinal = SessionPhase.RETAIN.ordinal,
            phase = SessionPhase.RETAIN,
            beatType = DailyBeatType.ADAPTIVE_PRODUCTION,
            title = "Behalten: ${article.title}",
            reason = "Verzögerter Abruf der heutigen Ausdrücke · Wiederholung über den SRS-Plan",
            minutes = 4,
            evpm = 14f,
            badge = "AUTHENTIC LESSON · BEHALTEN",
            constraintDe = "Ohne Blick in die Ausdrucksliste; Notizen aus dem Hören sind erlaubt.",
            prompt = AdaptiveProductionPrompt(
                promptId = "artretain_${article.id}_$epochDay",
                promptIndex = 0,
                skill = C1SkillDomain.VOCABULARY,
                titleDe = "Behalten: ${article.title}",
                contextDe = "Abschluss der heutigen Lektion aus ${article.sourceName}. " +
                    "Gespeicherte Ausdrücke kehren automatisch in deinen Wiederholungen im Üben-Hub wieder.",
                instructionDe = "Rufe die drei Ausdrücke aus dem Sprachgefühl-Schritt noch einmal verdeckt " +
                    "ab — schriftlich oder laut. Erkläre danach für jeden Ausdruck eine konkrete Situation " +
                    "aus deiner Woche, in der du ihn verwenden wirst.",
                targetObjectiveDe = "Verzögerter Abruf und persönliche Verankerung sichern die Aufnahme in den Langzeitspeicher.",
                sourceResourceTitle = article.title,
                sourceResourceUrl = article.url,
                sourceResourceAccessNote = article.accessNoteDe,
                sourceResourceId = article.id
            )
        )

        // Busy-day mode (doc: "the minimum should be 20 minutes, not zero;
        // preserve speaking, listening and vocabulary retrieval first"):
        // drop the visual-discovery and full-reading beats and compress the
        // remaining three to a 20-minute session. Honestly labeled Kurztag.
        val beats = if (busyDay) {
            listOfNotNull(listen, produce, refine).map {
                it.copy(controllerReason = "Kurztag-Version (20 Minuten) · ${it.controllerReason}")
            }
        } else {
            listOfNotNull(discover, understand, language, listen, produce, refine, retain)
        }

        return ArticleLessonPlan(
            articleResourceId = article.id,
            pairedMissionId = mission?.id,
            epochDay = epochDay,
            title = article.title,
            sourceName = article.sourceName,
            beats = beats
        )
    }

    fun todaysLesson(
        resources: List<GermanLearningResource>,
        missions: List<AuthenticListeningMission>,
        focusSkills: Set<C1SkillDomain>,
        weakPillars: Set<C1Pillar>,
        epochDay: Long,
        busyDay: Boolean = false,
        declaredInterestTopics: Set<String> = emptySet()
    ): ArticleLessonPlan? {
        // Sunday stays the review/adaptive day: no new authentic lesson.
        if (WeeklyRhythm.weekdayIndex(epochDay) == 6) return null
        val article = selectArticle(resources, focusSkills, epochDay, declaredInterestTopics) ?: return null
        val mission = selectPairedMission(missions, article, focusSkills, weakPillars, epochDay)
        return assemble(article, mission, weakPillars, epochDay, busyDay)
    }

    /**
     * Which authentic lesson track owns the day: the article track or the
     * listening-mission track. Listening-focus days (Dienstag, Samstag) stay
     * with the mission track; Berufsdeutsch-Donnerstag alternates by day
     * parity; every other weekday belongs to the article track. Sunday has
     * no new lesson in either track.
     */
    fun articleTrackOwnsDay(epochDay: Long): Boolean = when (WeeklyRhythm.weekdayIndex(epochDay)) {
        6 -> false
        1, 5 -> false
        3 -> Math.floorMod(epochDay, 2L) == 0L
        else -> true
    }
}
