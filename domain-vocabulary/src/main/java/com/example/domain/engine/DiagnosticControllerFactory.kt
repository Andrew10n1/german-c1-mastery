package com.example.domain.engine

import android.content.Context
import com.example.ai.GeminiC1Service
import com.example.data.curriculum.C1CurriculumRepository
import com.example.data.local.AppDatabase
import com.example.data.resource.GermanLearningResourceDiscovery
import com.example.domain.model.LearnerProfileDefaults
import com.example.domain.vocabulary.VocabularyFrequencyRanker

/**
 * App-side factory for the context-based DiagnosticController construction that
 * used to be the controller's secondary constructor (moved out during the
 * :domain-engine module split, 1 Dec 2026): the engine module cannot construct
 * app classes like C1CurriculumRepository or GeminiC1Service, so the wiring
 * lives here in :app. Behavior is identical to the old constructor.
 */
fun createDiagnosticController(
    context: Context,
    geminiService: GeminiCoachingPort = GeminiC1Service(),
    learnerProfileProvider: () -> String = { LearnerProfileDefaults.NEUTRAL },
    database: AppDatabase = AppDatabase.getInstance(context.applicationContext),
    // Lane A personalisation (3 Dec 2026, Instinct): the profile spine the
    // narratives consume via pick(); defaults keep behavior unchanged.
    personalisationProfileProvider: () -> com.example.data.resource.PersonalisationProfile = { com.example.data.resource.PersonalisationProfile() },
    // 3 Dec 2026, Instinct: scheduling engine + per-learner target retention.
    srsSchedulingConfigProvider: () -> SrsSchedulingConfig = { SrsSchedulingConfig() }
): DiagnosticController = DiagnosticController(
    dao = database.diagnosticDao(),
    curriculum = C1CurriculumRepository(context.applicationContext),
    geminiService = geminiService,
    learnerProfileProvider = learnerProfileProvider,
    lessonDao = database.authenticLessonDao(),
    savedVocabularyDao = database.savedVocabularyDao(),
    articleResourcesProvider = {
        GermanLearningResourceDiscovery.curatedForExplore(context.applicationContext)
    },
    // Frequency backbone for new-card introduction order (steal #6).
    // If the asset is missing the queue silently keeps its old order -
    // an honest degradation, never a crash.
    vocabularyRanker = try {
        VocabularyFrequencyRanker.fromAssetJson(
            context.applicationContext.assets.open("de_frequency_ranks.json")
                .bufferedReader().use { it.readText() }
        )
    } catch (e: Exception) {
        null
    },
    contentAssetDao = database.contentAssetDao(),
    cachedArticleDao = database.cachedArticleDao(),
    // Lane O field banks (3 Dec 2026, Instinct). The assets may not exist yet;
    // a missing or malformed bank degrades to an empty list and the Coach /
    // Debrief texts stay exactly the neutral defaults.
    personalisationProfileProvider = personalisationProfileProvider,
    fieldErrorFeedbackProvider = lazyAsset("c1_field_error_feedback.json", context) {
        com.example.data.resource.FieldErrorFeedback.fromJsonArray(it)
    },
    fieldScenarioProvider = lazyAsset("c1_field_scenarios.json", context) {
        com.example.data.resource.FieldScenario.fromJsonArray(it)
    },
    srsSchedulingConfigProvider = srsSchedulingConfigProvider
)

private fun <T> lazyAsset(
    name: String,
    context: Context,
    parse: (String) -> List<T>
): () -> List<T> {
    val loaded = lazy(LazyThreadSafetyMode.SYNCHRONIZED) {
        try {
            context.applicationContext.assets.open(name).bufferedReader().use { parse(it.readText()) }
        } catch (e: Exception) {
            emptyList()
        }
    }
    return { loaded.value }
}
