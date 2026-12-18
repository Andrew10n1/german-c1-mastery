package com.example.domain.engine

import com.example.domain.model.AdaptiveProductionPrompt
import com.example.domain.model.AuthenticListeningMission
import com.example.domain.model.C1Pillar
import com.example.domain.model.C1SkillDomain

/**
 * One-source German C1 lesson composer. The journey is composed before selection:
 * all seven activities use one trust-gated listening mission. Each activity carries
 * a content-derived duration; the requested target changes the depth of the work,
 * never the reported play time.
 */
data class AuthenticLessonPlan(
    val missionId: String,
    val epochDay: Long,
    val title: String,
    val sourceName: String,
    val requestedMinutes: Int,
    val beats: List<DailySessionBeat>
) {
    val playableSeconds: Int get() = beats.sumOf { SessionActivityDurationEstimator.estimateSeconds(it) }
    val playableMinutes: Int get() = SessionActivityDurationEstimator.ceilMinutes(playableSeconds)
}

object AuthenticLessonEngine {

    internal fun isListenOnlyPractice(mission: AuthenticListeningMission, ordinal: Int): Boolean =
        mission.transcriptOrigin == "NONE" && SessionPhase.LOOP.getOrNull(ordinal) in
            setOf(SessionPhase.DISCOVER, SessionPhase.INPUT, SessionPhase.LANGUAGE, SessionPhase.LISTEN, SessionPhase.RETAIN)

    internal fun hasPublisherTranscript(mission: AuthenticListeningMission): Boolean =
        mission.transcriptOrigin == "PUBLISHER" && eligibleMissions(listOf(mission)).isNotEmpty()

    private data class CollocationHit(val term: String, val start: Int, val endExclusive: Int)

    private fun collocationHits(mission: AuthenticListeningMission): List<CollocationHit> {
        val words = mission.transcriptDe.trim().split(Regex("\\s+")).filter { it.isNotBlank() }
        val normalized = words.map { it.lowercase().replace(Regex("[^\\p{L}\\p{N}]"), "") }
        // Honest listen-only path (Task 1): when no transcript exists, the
        // curated collocations are explicit LEARNING TARGETS, not quotes found
        // in a fabricated transcript. Synthetic positional hits let the same
        // composer select them without claiming a source-text occurrence.
        if (mission.transcriptOrigin == "NONE") {
            return mission.keyCollocationsToCatch.filter { it.isNotBlank() }.distinct()
                .mapIndexed { index, term -> CollocationHit(term, index, index + 1) }
        }
        return mission.keyCollocationsToCatch.filter { it.isNotBlank() }.distinct().flatMap { term ->
            val phrase = term.lowercase()
                .split(Regex("[^\\p{L}\\p{N}]+"))
                .filter { it.isNotBlank() }
            if (phrase.isEmpty() || phrase.size > normalized.size) emptyList()
            else normalized.windowed(phrase.size).mapIndexedNotNull { index, window ->
                if (window == phrase) CollocationHit(term, index, index + phrase.size) else null
            }
        }
    }

    private fun transcriptExcerpt(
        mission: AuthenticListeningMission,
        maximumWords: Int
    ): Pair<String, List<String>>? {
        // Honest listen-only path (Task 1): with no transcript, the "input"
        // context is verified source metadata + explicit learning targets —
        // never a fabricated transcript presented as the episode's words.
        if (mission.transcriptOrigin == "NONE") {
            val terms = mission.keyCollocationsToCatch.filter { it.isNotBlank() }.distinct()
            if (terms.size < 2) return null
            val context = "Quelle: ${mission.sourceName} · ${mission.title}. ${mission.listeningMissionDe} " +
                "Achte beim Hören auf: ${terms.joinToString(" · ")}."
            return context to terms
        }
        val words = mission.transcriptDe.trim().split(Regex("\\s+")).filter { it.isNotBlank() }
        val hits = collocationHits(mission)
        val pair = hits.asSequence().flatMap { first ->
            hits.asSequence().filter { second ->
                second.term != first.term && second.start >= first.start
            }.map { second ->
                first to second
            }
        }.minByOrNull { (first, second) -> second.endExclusive - first.start } ?: return null

        val first = pair.first
        val second = pair.second
        val requiredStart = minOf(first.start, second.start)
        val requiredEnd = maxOf(first.endExclusive, second.endExclusive)
        val requiredSpan = requiredEnd - requiredStart
        val extra = (maximumWords - requiredSpan).coerceAtLeast(0)
        var start = (requiredStart - extra / 2).coerceAtLeast(0)
        var end = (requiredEnd + (extra - extra / 2)).coerceAtMost(words.size)
        val missing = (maximumWords - (end - start)).coerceAtLeast(0)
        if (missing > 0) {
            val extendLeft = minOf(start, missing)
            start -= extendLeft
            end = (end + (missing - extendLeft)).coerceAtMost(words.size)
        }
        val excerpt = words.subList(start, end).joinToString(" ")
        val selectedTerms = hits.filter {
            it.start >= start && it.endExclusive <= end
        }.map { it.term }.distinct()
        if (selectedTerms.size < 2) return null
        return excerpt to selectedTerms
    }

    fun eligibleMissions(missions: List<AuthenticListeningMission>): List<AuthenticListeningMission> {
        val trusted = ContentTrustGate.gate(emptyList(), missions).passedListening
        return trusted.filter { mission ->
            val hasContext = if (mission.transcriptOrigin == "NONE") {
                // Listen-only: the real feed is the source; no transcript is claimed.
                mission.podcastFeedId.isNotBlank()
            } else {
                mission.transcriptDe.trim().split(Regex("\\s+")).count { it.isNotBlank() } >= 80
            }
            hasContext &&
                mission.comprehensionProbes.isNotEmpty() &&
                collocationHits(mission).map { it.term }.distinct().size >= 2 &&
                mission.speakingReactionPromptDe.isNotBlank()
        }
    }

    fun selectMission(
        missions: List<AuthenticListeningMission>,
        focusSkills: Set<C1SkillDomain>,
        weakPillars: Set<C1Pillar>,
        epochDay: Long
    ): AuthenticListeningMission? {
        val eligible = eligibleMissions(missions)
        if (eligible.isEmpty()) return null
        val best = eligible.maxOf { score(it, focusSkills, weakPillars) }
        val tier = eligible.filter { score(it, focusSkills, weakPillars) == best }
        if (tier.size == 1) return tier.first()
        val week = Math.floorDiv(epochDay, 7L)
        val order = tier.sortedBy { tiebreak(it.id, week) }
        return order[Math.floorMod(epochDay, tier.size.toLong()).toInt()]
    }

    private fun score(mission: AuthenticListeningMission, focusSkills: Set<C1SkillDomain>, weakPillars: Set<C1Pillar>): Int {
        var value = 0
        if (mission.mappedPillar in weakPillars) value += 4
        if (C1SkillDomain.LISTENING in focusSkills) value += 3
        if (C1SkillDomain.SPEAKING in focusSkills) value += 2
        if (C1SkillDomain.VOCABULARY in focusSkills || C1SkillDomain.GRAMMAR in focusSkills) value += 2
        return value
    }

    private fun tiebreak(id: String, seed: Long): Long {
        val mixed = (id.hashCode().toLong() * 0x9E3779B97F4A7C15uL.toLong()) xor (seed * 0x2545F4914F6CDD1DL)
        return if (mixed == Long.MIN_VALUE) 0L else kotlin.math.abs(mixed)
    }

    fun assembleFromMission(
        mission: AuthenticListeningMission,
        epochDay: Long,
        requestedMinutes: Int = 35
    ): AuthenticLessonPlan {
        require(requestedMinutes in 5..60)
        require(eligibleMissions(listOf(mission)).isNotEmpty()) {
            "A seven-stage session requires a trusted transcript/audio source, comprehension task and language targets."
        }
        val duration = requestedMinutes.coerceIn(5, 60)
        val depth = when {
            duration <= 10 -> Depth(80, 2, 1, 1, 12)
            duration <= 20 -> Depth(220, 2, 1, 1, 35)
            duration <= 30 -> Depth(360, 3, 2, 2, 55)
            duration <= 40 -> Depth(520, 4, 3, 2, 75)
            duration <= 50 -> Depth(680, 5, 4, 3, 95)
            else -> Depth(900, 6, mission.comprehensionProbes.size.coerceIn(1, 6), 3, 120)
        }

        val excerpt = requireNotNull(transcriptExcerpt(mission, depth.transcriptWords)) {
            "The selected source no longer contains two usable collocations in one transcript excerpt."
        }
        val inputText = excerpt.first
        val inputWordCount = inputText.split(Regex("\\s+")).count { it.isNotBlank() }
        val terms = excerpt.second.take(depth.collocations)
        val probes = mission.comprehensionProbes.take(depth.probes)
        val audioSeconds = (mission.segmentEndSec - mission.segmentStartSec).coerceAtLeast(1)
        val discoverSeconds = if (duration <= 10) 20 else 35
        val inputSeconds = (inputWordCount * 60.0 / 250.0).toInt() + probes.size * 25 + 20
        val languageSeconds = 70 + terms.size * 20
        val listeningSeconds = audioSeconds * depth.audioPlays +
            (if (isListenOnlyPractice(mission, SessionPhase.LISTEN.ordinal)) 0 else probes.size * 25) + 20
        val produceSeconds = 45 + (depth.outputWords * 60.0 / 120.0).toInt()
        val refineSeconds = 40 + (depth.outputWords * 60.0 / 35.0).toInt()
        val retainSeconds = 20 + (terms.size + 1) * 12
        val lessonKey = AuthenticLessonStore.lessonKey(epochDay, mission.id)

        fun prompt(ordinal: Int, skill: C1SkillDomain, title: String, context: String, instruction: String, objective: String) =
            AdaptiveProductionPrompt(
                promptId = "auth_" + mission.id + "_" + epochDay + "_" + ordinal,
                promptIndex = ordinal, skill = skill, titleDe = title, contextDe = context,
                instructionDe = instruction, targetObjectiveDe = objective,
                sourceResourceTitle = mission.title, sourceResourceUrl = mission.externalUrl
            )

        val sourceContext = if (mission.transcriptOrigin == "NONE") {
            "Quelle: " + mission.sourceName + " · " + mission.title +
                ". Kein Transkript verfügbar — die folgenden Angaben sind verifizierte Quellmetadaten und Hörziele, keine Medienabschrift."
        } else {
            "Quelle: " + mission.sourceName + " · " + mission.title +
                ". Der folgende Text ist der im Lernmaterial hinterlegte Übungskontext, keine unabhängig verifizierte Medienabschrift."
        }
        val discover = stage(
            lessonKey, 0, SessionPhase.DISCOVER, DailyBeatType.SPONTANEOUS_SPEAKING,
            "Entdecken: " + mission.title, "Vorwissen aktivieren, bevor Text und Audio geöffnet werden.",
            discoverSeconds, mission.mappedPillar, 18f,
            "Ohne Quelle und ohne Notizen sprechen.",
            prompt(0, C1SkillDomain.SPEAKING, "Vorwissen aktivieren: " + mission.title,
                "Thema: " + mission.title + ". Quelle: " + mission.sourceName + ".",
                "Bevor du den Beitrag öffnest: Formuliere zwei Hypothesen zur möglichen Hauptaussage. Erkläre, was du bereits über das Thema weißt und welche Frage du beim Hören klären möchtest.",
                "Erwartungen bilden und Vorwissen aktivieren, ohne den Inhalt vorwegzunehmen.")
        )
        val input = stage(
            lessonKey, 1, SessionPhase.INPUT, DailyBeatType.TEXTBOOK_VISUAL_BLUEPRINT,
            "Input: " + mission.title, "Quellengebundene Lektüre mit Verständnisaufgaben.",
            inputSeconds, mission.mappedPillar, 18f,
            "Lies den Textausschnitt. Bestimme These, Belege und Haltung; beantworte die Verständnisfragen.",
            prompt(1, C1SkillDomain.READING, "Kernaussage und Belege verstehen",
                sourceContext + "\\n\\n" + inputText,
                "Lies den bereitgestellten Übungskontext. Bestimme die zentrale These, zwei tragende Informationen und die Haltung der dargestellten Position. Erkläre anschließend in eigenen Worten, wie ein Beleg die These stützt.",
                "Explizite und implizite Aussagen aus einem anspruchsvollen C1-Übungskontext erschließen.")
        )
        val language = stage(
            lessonKey, 2, SessionPhase.LANGUAGE, DailyBeatType.ADAPTIVE_PRODUCTION,
            "Language: Wortschatz und Grammatik", "Ausdrücke und Satzmuster werden aus demselben Übungskontext extrahiert.",
            languageSeconds, mission.mappedPillar, 17f,
            "Erkläre Bedeutung, Register und grammatische Funktion der Ausdrücke; bilde eigene Beispiele.",
            prompt(2, C1SkillDomain.GRAMMAR, "Ausdrücke und Satzmuster herausarbeiten",
                sourceContext + "\\nZielausdrücke aus dem Übungskontext: " + terms.joinToString(" · ") + "\\n\\n" + inputText,
                "Arbeite die Zielausdrücke im Kontext heraus. Erkläre für jeden Ausdruck die Bedeutung und das passende Register. Suche im Übungskontext ein komplexes Satzmuster, bestimme seine grammatische Funktion und formuliere einen eigenen Beispielsatz.",
                "Wortschatz, Kollokationen und Grammatik im Übungskontext bewusst wahrnehmen.")
        )
        val listen = stage(
            lessonKey, 3, SessionPhase.LISTEN, DailyBeatType.NATIVE_MEDIA_IMMERSION,
            "Listen: " + mission.title, "Authentisches Audio mit wiederholtem Hören und Verständnisaufgaben.",
            listeningSeconds, mission.mappedPillar, 19f,
            "Höre " + depth.audioPlays + "-mal. Beim ersten Hören ohne Transkript Notizen machen; beantworte danach Verständnisfragen.",
            prompt(3, C1SkillDomain.LISTENING, "Hörverstehen: Hauptthese und Details",
                "Quelle: " + mission.sourceName + ". " + mission.spokenFeaturesNoteDe,
                "Höre den Beitrag und beantworte die Fragen zum Gehörten. Notiere die Hauptthese, zwei Belege und eine erkennbare Haltung. Verlasse dich beim ersten Durchgang nicht auf den Text.",
                "Authentische gesprochene Sprache verstehen und Informationen gewichten.")
        ).copy(authenticListeningMission = mission, quizProbes = probes)
        val produce = stage(
            lessonKey, 4, SessionPhase.PRODUCE, DailyBeatType.SPONTANEOUS_SPEAKING,
            "Produce: Eigene Position entwickeln", "Eigenständige Argumentation zum Quelleninhalt statt Wiedergabe.",
            produceSeconds, mission.mappedPillar, 17f,
            "Antworte ohne Vorbereitung und übernimm keine Formulierungen aus der Quelle.",
            prompt(4, C1SkillDomain.SPEAKING, "Eine eigenständige Position vertreten",
                "Thema: " + mission.title + ". Quelle: " + mission.sourceName + ". Nutze dein Vorwissen und deine eigene Perspektive.",
                "Beziehe eigenständig Position zur zentralen Frage des Beitrags. Begründe sie mit zwei Argumenten und einem konkreten Beispiel. Fasse den Beitrag nicht nur zusammen und übernimm keine Sätze aus dem Quellenmaterial. Zielumfang: etwa " + depth.outputWords + " Wörter.",
                "Eine zusammenhängende, differenzierte C1-Stellungnahme aus eigener Sprachproduktion formulieren.")
        )
        val refine = stage(
            lessonKey, 5, SessionPhase.REFINE, DailyBeatType.ADAPTIVE_PRODUCTION,
            "Refine: Antwort gezielt verbessern", "Die bewertete Erstfassung wird anhand konkreter Rückmeldung überarbeitet.",
            refineSeconds, mission.mappedPillar, 16f,
            "Lies die Rückmeldung zur vorherigen Antwort. Überarbeite Inhalt, Präzision und Register.",
            prompt(5, C1SkillDomain.WRITING, "Die eigene Antwort präzisieren",
                "Die ursprüngliche Antwort und die Bewertung aus dem vorherigen Schritt werden hier eingeblendet.",
                "Überarbeite deine vorherige Antwort anhand der angezeigten Bewertung. Korrigiere die zwei wichtigsten Schwächen und formuliere die zentrale Aussage natürlicher und präziser neu. Erhalte deine ursprüngliche Position. Zielumfang: etwa " + depth.outputWords + " Wörter.",
                "Eine bewertete Erstfassung gezielt reformulieren und die Verbesserung selbstständig umsetzen.")
        )
        val retain = stage(
            lessonKey, 6, SessionPhase.RETAIN, DailyBeatType.ADAPTIVE_PROBE_BURST,
            "Retain: Ohne Vorlage abrufen", "Geschlossener Abruf ohne Quelltext, Notizen oder vorherige Antworten.",
            retainSeconds, mission.mappedPillar, 16f,
            "Quelltext und Notizen bleiben geschlossen. Rufe die Inhalte aus dem Gedächtnis ab.",
            prompt(6, C1SkillDomain.RETENTION, "Wissen ohne Vorlage zurückholen",
                "Geschlossener Abruf. Keine Quelle, keine Notizen und keine früheren Antworten anzeigen.",
                "Ohne den Beitrag, deine Notizen oder frühere Antworten anzusehen: Nenne die zentrale Aussage in eigenen Worten, erinnere dich an zwei wichtige Details und verwende zwei heute bearbeitete Ausdrücke in neuen Sätzen. Prüfe deine Antwort erst nach dem Absenden.",
                "Inhalte zeitversetzt und ohne Hinweisreiz aus dem Gedächtnis abrufen.")
        )

        val objective = "Ein Thema aus einer Quelle verstehen, sprachlich analysieren, eigenständig beurteilen und ohne Vorlage abrufen."
        val ordered = listOf(discover, input, language, listen, produce, refine, retain).map { beat ->
            val ordinal = requireNotNull(beat.authenticLessonStageOrdinal)
            val prepared = if (isListenOnlyPractice(mission, ordinal)) {
                val listenSelfCheck = beat.sessionPhase == SessionPhase.LISTEN
                val recallSelfCheck = beat.sessionPhase == SessionPhase.RETAIN
                val selfCheck = listenSelfCheck || recallSelfCheck
                val (title, instruction) = when (beat.sessionPhase) {
                    SessionPhase.DISCOVER -> "Vorwissen aktivieren" to
                        "Notiere für dich eine offene Frage zum Thema. Eine Vermutung ist noch keine Aussage der Folge."
                    SessionPhase.INPUT -> "Das Hören vorbereiten" to
                        "Schau auf Thema und Hörziele. Entscheide, worauf du zuerst achten möchtest. Ein Transkript steht für diesen Schritt nicht zur Verfügung."
                    SessionPhase.LANGUAGE -> "Zielausdrücke vorbereiten" to
                        "Überlege dir zu zwei Zielausdrücken je eine eigene Verwendung. Es sind Lernziele, keine Zitate aus der Folge."
                    SessionPhase.LISTEN -> "Hören und selbst prüfen" to
                        "Hör die Folge beim Anbieter. Halte für dich Hauptaussage und Belege fest. Prüfe sie am Beitrag selbst, ohne Wertung."
                    SessionPhase.RETAIN -> "Ohne Vorlage erinnern" to
                        "Lass Quelle, Notizen und frühere Antworten geschlossen. Erinnere dich an die Hauptaussage und ein Detail oder nenne offen, was fehlt. Prüfe danach für dich am Beitrag nach. Es gibt keine Bewertung."
                    else -> error("Unexpected listen-only phase")
                }
                beat.copy(
                    title = title,
                    controllerReason = when {
                        listenSelfCheck -> "Originalton mit Selbstkontrolle ohne Wertung"
                        recallSelfCheck -> "Geschlossener Abruf ohne Wertung oder Lösungsvorgabe"
                        else -> "Vorbereitung auf den Hörbeitrag ohne Wertung"
                    },
                    adaptation = beat.adaptation?.copy(modifiedConstraintDe = instruction,
                        adaptationBadge = if (selfCheck) "SELBSTKONTROLLE · OHNE WERTUNG" else "VORBEREITUNG · OHNE WERTUNG"),
                    quizProbes = if (selfCheck) emptyList() else beat.quizProbes,
                    adaptiveProductionPrompts = listOf(beat.adaptiveProductionPrompts.single().copy(
                        titleDe = title,
                        sourceResourceTitle = if (recallSelfCheck) null else mission.title,
                        sourceResourceUrl = if (recallSelfCheck) null else mission.externalUrl,
                        skill = if (recallSelfCheck) C1SkillDomain.RETENTION else C1SkillDomain.LISTENING,
                        contextDe = if (recallSelfCheck) ""
                            else "Quelle: ${mission.sourceName} · ${mission.title}. Hörziele: ${terms.joinToString(" · ")}.",
                        instructionDe = instruction,
                        targetObjectiveDe = when {
                            listenSelfCheck -> "Hauptaussage und Belege am Originalton selbst prüfen."
                            recallSelfCheck -> "Erinnerung ohne Hinweise selbst prüfen, ohne daraus einen Messwert abzuleiten."
                            else -> "Die Hörarbeit vorbereiten, ohne den Inhalt vorwegzunehmen."
                        }
                    )),
                    authenticPracticeOnly = true
                )
            } else beat
            prepared.copy(
                sessionProfileId = SessionProfile.IMMERSION.id,
                sessionObjectiveDe = objective,
                sessionAnchorId = mission.id
            )
        }
        return AuthenticLessonPlan(
            mission.id, epochDay, mission.title, mission.sourceName, duration, ordered
        )
    }

    private fun stage(
        lessonKey: String, ordinal: Int, phase: SessionPhase, type: DailyBeatType,
        title: String, reason: String, seconds: Int, pillar: C1Pillar, evpm: Float,
        constraint: String, prompt: AdaptiveProductionPrompt
    ): DailySessionBeat {
        val duration = seconds.coerceAtLeast(1)
        return DailySessionBeat(
            id = "beat_" + lessonKey + "_" + ordinal, sectorNumber = ordinal + 1,
            beatType = type, title = title, controllerReason = reason,
            estimatedMinutes = SessionActivityDurationEstimator.ceilMinutes(duration),
            playableDurationSeconds = duration, targetPillar = pillar, evPerMinute = evpm,
            adaptation = BeatAdaptationSpec("AUTHENTIC LESSON · " + phase.labelDe.uppercase(), constraint, 8, 1f, 1),
            adaptiveProductionPrompts = listOf(prompt),
            authenticLessonId = lessonKey,
            authenticLessonStageId = lessonKey + "_stage_" + ordinal,
            authenticLessonStageOrdinal = ordinal, sessionPhase = phase
        )
    }

    fun todaysLesson(
        missions: List<AuthenticListeningMission>, focusSkills: Set<C1SkillDomain>,
        weakPillars: Set<C1Pillar>, epochDay: Long, requestedMinutes: Int = 35
    ): AuthenticLessonPlan? {
        val mission = selectMission(missions, focusSkills, weakPillars, epochDay) ?: return null
        return assembleFromMission(mission, epochDay, requestedMinutes)
    }

    private data class Depth(
        val transcriptWords: Int, val collocations: Int, val probes: Int,
        val audioPlays: Int, val outputWords: Int
    )
}
