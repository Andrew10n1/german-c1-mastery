package com.example.data.curriculum

import android.content.Context
import com.example.domain.model.C1SpeakingPromptSpec
import com.example.domain.model.C1AssessmentTask
import com.example.domain.model.C1OwnedDialogueBrief
import com.example.domain.model.AuthenticListeningMission
import com.example.domain.model.C1ReadingPassage
import com.example.domain.model.C1Pillar
import com.example.domain.model.C1QuizItem
import com.example.domain.model.C1VocabCard
import com.example.domain.model.ConversationScenarioItem
import com.example.domain.model.FootballTacticalScenario
import com.example.domain.model.GoetheSpeakingScenario
import com.example.domain.model.MediaImmersionMission
import com.example.domain.model.ContextTrack
import com.example.domain.model.MediationScenarioItem
import com.example.domain.model.PersonalizedExercise
import com.example.domain.model.PersonalizedLibraryBundle
import com.example.domain.model.RepoCurriculumUnit
import com.example.domain.model.ScenarioFamily
import com.example.domain.model.TrackCharacter
import com.example.domain.model.TrackRoleplayScenario
import com.example.domain.model.TrackStoryArc
import com.example.domain.model.VisualLessonModule
import com.example.domain.model.WritingPromptSpec
import com.example.domain.model.asReadingPassage
import com.example.domain.model.YearReleaseAuditReport

class C1CurriculumRepository(context: Context? = null) : com.example.domain.engine.CurriculumGateway {
    companion object {
        @Volatile private var instance: C1CurriculumRepository? = null
        fun getInstance(context: Context? = null): C1CurriculumRepository =
            instance ?: synchronized(this) {
                instance ?: C1CurriculumRepository(context).also { instance = it }
            }
    }
    private val realReadingReplacements: RealReadingReplacementStore by lazy { RealReadingReplacementStore(context) }
    private val bundle: LoadedRepoBundle by lazy {
        val loaded = RepoBundleLoader.load(context)
        // Per-unit hide-AI switch (Track A2): a unit whose reading has a real
        // human-authored replacement (text + QA'd items) serves it everywhere -
        // session beats, quiz pool and long-reading player all read content.reading.
        loaded.copy(units = loaded.units.map { unit ->
            val r = realReadingReplacements.replacementFor(unit.id) ?: return@map unit
            unit.copy(content = unit.content.copy(
                reading = r.text,
                readingTitle = r.title,
                readingProvenance = r.provenance,
                readingQuestions = r.questions
            ))
        })
    }
    private val yearExpansion: LoadedYearExpansion by lazy { YearExpansionLoader.load(context) }
    private val personalizedBundle: PersonalizedLibraryBundle by lazy { PersonalizedLibraryLoader.load(context) }

    // Authentic-content-first migration (owner directive, 1 Dec 2026): per-unit
    // verified authentic reading anchors. Empty until the curated mapping asset ships;
    // loaders fail closed, so this never breaks the existing curriculum.
    private val authenticReadings: AuthenticReadingLoader.LoadReport by lazy {
        AuthenticReadingLoader.load(context)
    }

    // Generate families & exercises from authentic missions
    private val generatedContent: Pair<List<ScenarioFamily>, List<PersonalizedExercise>> by lazy {
        ScenarioFamilyGenerator.generateAllFamiliesAndExercises(yearExpansion.authenticListeningMissions)
    }

    private val mergedVocab: List<C1VocabCard> by lazy {
        (yearExpansion.extraVocabCards.filter { !it.register.contains("derb", ignoreCase = true) } +
            PersonalizedLibraryLoader.extractContextualExpressionCards(personalizedBundle) +
            bundle.repoVocabCards +
            C1VocabAndQuizData.vocabCards
        ).distinctBy { it.expression.lowercase().trim() }
    }

    private val mergedQuiz: List<C1QuizItem> by lazy {
        (yearExpansion.extraQuizProbes +
            PrecisionTaskLoader.load(context) +
            GrammarBankLoader.load(context, HumanReviewSources.approvedGrammarIds(context)) +
            bundle.repoQuizItems +
            C1VocabAndQuizData.quizItems
        ).distinctBy { it.id }
    }

    private val allExercisesCache: List<PersonalizedExercise> by lazy {
        (personalizedBundle.exercises + generatedContent.second).distinctBy { it.id }
    }

    private val allFamiliesCache: List<ScenarioFamily> by lazy {
        (personalizedBundle.scenarioFamilies + generatedContent.first).distinctBy { it.id }
    }

    private val auditReport: YearReleaseAuditReport by lazy {
        yearExpansion.rawAuditReport.copy(
            totalMultiSpeakerScenarios = allExercisesCache.size,
            totalContextualVocabChunks = mergedVocab.size,
            totalAdaptiveIrtProbes = mergedQuiz.size,
            totalTextbookUnits = bundle.units.size,
            totalLiveMediaMissions = yearExpansion.mediaMissions.size + yearExpansion.authenticListeningMissions.size
        )
    }

    /**
     * Parse the three asset bundles in parallel and build the merged pools, off the main thread,
     * so the first screen never waits on JSON parsing. Safe to call repeatedly (lazy is synchronized).
     *
     * D21 (29 Nov 2026): warm-up used to swallow loader failures (runCatching
     * with the result discarded), so a broken asset looked "handled" and the
     * first real access re-ran the failing loader — on whatever thread called
     * it, e.g. Compose on main — and threw there. warmUp() now returns the
     * names of the loads that failed (empty list = everything loaded), so the
     * caller can surface or log the failure instead of discovering it on a
     * screen. Callers that ignore the return value keep working: the only
     * production caller is DiagnosticController.warmUpCurriculum(), a
     * statement call. (Since the loaders themselves became fail-safe in Push
     * 4, a failure here now means something worse than a bad entry — e.g. an
     * unreadable asset file — and the lazy delegates serve the empty fallback
     * rather than throwing on first access.)
     */
    override fun warmUp(): List<String> {
        val loaders: List<Pair<String, () -> Any>> = listOf(
            "repoBundle" to { bundle },
            "yearExpansion" to { yearExpansion },
            "personalizedBundle" to { personalizedBundle },
            "mergedQuiz" to { mergedQuiz },
            "mergedVocab" to { mergedVocab },
            "allExercises" to { allExercisesCache },
        )
        val failures = arrayOfNulls<String>(loaders.size)
        val threads = loaders.mapIndexed { index, (name, load) ->
            Thread {
                runCatching { load() }.onFailure { failures[index] = "$name: ${it.message}" }
            }.apply { isDaemon = true; start() }
        }
        threads.forEach { it.join() }
        return failures.filterNotNull()
    }

    override fun getSpeakingPrompts(): List<C1SpeakingPromptSpec> = yearExpansion.speakingPrompts

    fun getAssessmentTasks(): List<C1AssessmentTask> = yearExpansion.assessmentTasks

    // Production briefs are audit inputs only, never learner-facing dialogue.
    fun getOwnedDialogueBriefsForAudit(): List<C1OwnedDialogueBrief> = yearExpansion.ownedDialogueBriefs

    override fun getStages(): List<String> = bundle.stages

    override fun getAllRepoUnits(): List<RepoCurriculumUnit> = bundle.units

    override fun getRepoUnitById(unitId: String): RepoCurriculumUnit? =
        bundle.units.find { it.id == unitId }

    override fun getPersonalizedLibrary(): PersonalizedLibraryBundle = personalizedBundle

    /** Lane O's field-scenario overlays, kept out of the library contract (3 Dec 2026, Instinct). */
    override fun getFieldExercises(): List<PersonalizedExercise> = yearExpansion.fieldExercises

    override fun getPersonalizedExerciseById(id: String): PersonalizedExercise? =
        allExercisesCache.find { it.id == id }

    fun getAllGeneratedFamilies(): List<ScenarioFamily> = generatedContent.first

    fun getAllGeneratedExercises(): List<PersonalizedExercise> = generatedContent.second

    fun getAllFamilies(): List<ScenarioFamily> = allFamiliesCache

    fun getAllExercises(): List<PersonalizedExercise> = allExercisesCache

    override fun getMediaImmersionMissions(): List<MediaImmersionMission> = yearExpansion.mediaMissions

    override fun getMediaImmersionMissionById(id: String): MediaImmersionMission? =
        yearExpansion.mediaMissions.find { it.id == id }

    override fun getAuthenticListeningMissions(): List<AuthenticListeningMission> =
        yearExpansion.authenticListeningMissions

    fun getAuthenticListeningMissionById(id: String): AuthenticListeningMission? =
        yearExpansion.authenticListeningMissions.find { it.id == id }

    fun getGoetheSpeakingScenarios(): List<GoetheSpeakingScenario> =
        yearExpansion.goetheSpeakingScenarios

    fun getGoetheSpeakingScenarioById(id: String): GoetheSpeakingScenario? =
        yearExpansion.goetheSpeakingScenarios.find { it.id == id }

    override fun getWritingPrompts(): List<WritingPromptSpec> =
        yearExpansion.writingPrompts

    override fun getReadingPassages(): List<C1ReadingPassage> =
        bundle.units.map { it.asReadingPassage() } + yearExpansion.readingPassages

    fun getReadingPassageById(id: String): C1ReadingPassage? =
        getReadingPassages().find { it.id == id }

    /** The unit's verified authentic reading anchor, or null when none exists yet. */
    fun getAuthenticAnchor(unitId: String): com.example.domain.model.AuthenticReadingAnchor? =
        authenticReadings.anchors[unitId]

    /** All loaded anchors (only units with a curated mapping entry). */
    override fun getAllAuthenticAnchors(): List<com.example.domain.model.AuthenticReadingAnchor> =
        bundle.units.mapNotNull { authenticReadings.anchors[it.id] }

    /** Validation issues from the anchor mapping load; empty = clean or not present. */
    fun getAuthenticAnchorIssues(): List<String> = authenticReadings.issues

    fun getWritingPromptById(id: String): WritingPromptSpec? =
        yearExpansion.writingPrompts.find { it.id == id }

    override fun getYearAuditReport(): YearReleaseAuditReport = auditReport

    override fun getConversations(): List<ConversationScenarioItem> = bundle.conversations

    override fun getMediations(): List<MediationScenarioItem> = bundle.mediations

    // ------------------------------------------------------------------
    // Fachgebiet-aware selectors (3 Dec 2026, Instinct, lane L).
    //
    // Every overload takes the PersonalisationProfile as a parameter (never raw
    // preferences) and orders its pool with profile.pick(): best field/topic match
    // first, original order when the profile is empty or nothing matches. The
    // no-arg getters above are untouched, so every existing caller keeps today's
    // neutral behavior. Scoring, rubrics and item content are never modified.
    // ------------------------------------------------------------------

    /** Fachgebiet ids whose context tracks contain [track]; the field signal for untagged items. */
    private fun trackFieldTags(track: ContextTrack): Set<String> =
        com.example.data.resource.Fachgebiet.ALL
            .filter { track.id in it.contextTrackIds }
            .map { it.id }
            .toSet()

    fun getSpeakingPrompts(profile: com.example.data.resource.PersonalisationProfile): List<C1SpeakingPromptSpec> =
        profile.pick(getSpeakingPrompts()) { it.tags + setOf(it.title, it.category) }

    fun getGoetheSpeakingScenarios(profile: com.example.data.resource.PersonalisationProfile): List<GoetheSpeakingScenario> =
        profile.pick(getGoetheSpeakingScenarios()) { trackFieldTags(it.contextTrack) + it.topic }

    fun getWritingPrompts(profile: com.example.data.resource.PersonalisationProfile): List<WritingPromptSpec> =
        profile.pick(getWritingPrompts()) { trackFieldTags(it.contextTrack) + it.topic }

    fun getReadingPassages(profile: com.example.data.resource.PersonalisationProfile): List<C1ReadingPassage> =
        profile.pick(getReadingPassages()) { setOf(it.domain, it.textType, it.title) }

    fun getAuthenticListeningMissions(profile: com.example.data.resource.PersonalisationProfile): List<AuthenticListeningMission> =
        profile.pick(getAuthenticListeningMissions()) { trackFieldTags(it.contextTrack) + it.title }

    fun getConversations(profile: com.example.data.resource.PersonalisationProfile): List<ConversationScenarioItem> =
        profile.pick(getConversations()) { setOf(it.title, it.environment) }

    fun getMediations(profile: com.example.data.resource.PersonalisationProfile): List<MediationScenarioItem> =
        profile.pick(getMediations()) { setOf(it.title, it.mediationType) }

    /** The merged exercise pool ordered for this profile (tags plus track-mapped field ids). */
    fun getAllExercises(profile: com.example.data.resource.PersonalisationProfile): List<PersonalizedExercise> =
        profile.pick((allExercisesCache + yearExpansion.fieldExercises).distinctBy { it.id }) { it.tags + trackFieldTags(it.mappedContextTrack) }

    override fun getFootballScenarios(): List<FootballTacticalScenario> = bundle.footballScenarios

    fun getTrackRoleplayScenarios(): List<TrackRoleplayScenario> = bundle.trackRoleplayScenarios

    fun getTrackRoleplayScenarios(track: ContextTrack): List<TrackRoleplayScenario> =
        bundle.trackRoleplayScenarios.filter { it.contextTrack == track }.sortedBy { it.arcBeat }

    override fun getTrackStoryArcs(): List<TrackStoryArc> = bundle.trackStoryArcs

    fun getTrackStoryArc(track: ContextTrack): TrackStoryArc? =
        bundle.trackStoryArcs.find { it.contextTrack == track }

    fun getTrackCharacters(): List<TrackCharacter> = bundle.trackCharacters

    /** Characters of one track plus the shared learner figure. */
    fun getTrackCharacters(track: ContextTrack): List<TrackCharacter> =
        bundle.trackCharacters.filter { it.contextTrack == track.id || it.contextTrack == "ALL" }

    fun getAllModules(): List<VisualLessonModule> = C1VisualModulesData.modules

    override fun getModuleById(id: String): VisualLessonModule? =
        C1VisualModulesData.modules.find { it.id == id }

    override fun getModulesForPillar(pillar: C1Pillar): List<VisualLessonModule> =
        C1VisualModulesData.modules.filter { it.pillar == pillar }

    // D21 (29 Nov 2026): the fallback was an unguarded .first() — a pillar
    // with zero modules threw NoSuchElementException. The preferred module is
    // still first; otherwise the pillar's first module, otherwise the first
    // module of any pillar. D7 (29 Nov 2026): the 6 older pillars have modules;
    // ADJEKTIV_NOMEN / VERB_ADVERB have none yet, so the last fallback is live
    // for them (they render the first module of any pillar) and latent
    // insurance for the rest. Only a repository with no modules at all
    // still throws — there is no meaningful module to return.
    override fun getModuleForPillar(pillar: C1Pillar): VisualLessonModule =
        getModulesForPillar(pillar).firstOrNull { it.id == preferredModuleIdFor(pillar) }
            ?: getModulesForPillar(pillar).firstOrNull()
            ?: getAllModules().firstOrNull()
            ?: error("No visual lesson modules available at all")

    /** Deterministic module rotation per pillar so mod_relativsatz / mod_passiv are not permanently shadowed by mod_satzgefuege. */
    private fun preferredModuleIdFor(pillar: C1Pillar): String {
        val modules = getModulesForPillar(pillar)
        return if (modules.isEmpty()) "" else modules[Math.abs(pillar.id.hashCode()) % modules.size].id
    }

    fun getModuleByIdAndPillar(id: String, pillar: C1Pillar): VisualLessonModule? =
        C1VisualModulesData.modules.find { it.id == id && it.pillar == pillar }

    override fun getAllVocabCards(): List<C1VocabCard> = mergedVocab

    override fun getAllQuizItems(): List<C1QuizItem> = mergedQuiz

    /** 12 Dec 2026: sourced real-sentence cloze for the daily probe pool (see RealProbeRotation). */
    private val realClozeProbeCache: List<C1QuizItem> by lazy {
        GrammarClozeLoader.load(context).map(GrammarClozeLoader::toQuizItem).distinctBy { it.id }
    }

    override fun getRealClozeProbes(): List<C1QuizItem> = realClozeProbeCache
}
