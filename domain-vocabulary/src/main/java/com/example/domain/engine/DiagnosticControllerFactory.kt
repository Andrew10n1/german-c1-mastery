package com.example.domain.engine

import android.content.Context
import com.example.ai.GeminiC1Service
import com.example.data.curriculum.C1CurriculumRepository
import com.example.data.curriculum.FieldBankKind
import com.example.data.curriculum.FieldBankLoader
import com.example.data.local.AppDatabase
import com.example.data.resource.FieldErrorFeedback
import com.example.data.resource.FieldScenario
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
    personalisationProfileProvider: () -> com.example.data.resource.PersonalisationProfile = { com.example.data.resource.PersonalisationProfile() }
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
    // Lane O field banks via Lane M's FieldBankLoader (3 Dec 2026, Instinct):
    // load() never throws and caches; a missing or empty bank gives an empty
    // list and the Coach / Debrief texts keep the neutral defaults.
    personalisationProfileProvider = personalisationProfileProvider,
    fieldErrorFeedbackProvider = {
        FieldBankLoader.load(context.applicationContext, FieldBankKind.ERROR_FEEDBACK).map { item ->
            FieldErrorFeedback(
                id = item.id,
                fieldId = item.fieldId ?: "",
                pillarId = item.json.optString("pillarId"),
                archetypeId = item.json.optString("archetypeId"),
                skillDomain = item.json.optString("skillDomain"),
                contextSnippet = item.json.optString("contextSnippet"),
                situationDe = item.json.optString("situationDe"),
                typicalErrorDe = item.json.optString("typicalErrorDe"),
                correctedDe = item.json.optString("correctedDe"),
                explanationDe = item.json.optString("explanationDe"),
                explanationDeInformell = item.json.optString("explanationDeInformell"),
                c1AlternativesDe = item.json.optJSONArray("c1AlternativesDe")
                    ?.let { a -> (0 until a.length()).map { a.getString(it) } } ?: emptyList(),
                tags = item.tags
            )
        }
    },
    fieldScenarioProvider = {
        FieldBankLoader.load(context.applicationContext, FieldBankKind.SCENARIOS).map { item ->
            FieldScenario(
                id = item.id,
                scenarioFamilyId = item.json.optString("scenarioFamilyId"),
                title = item.json.optString("title"),
                skill = item.json.optString("skill"),
                context = item.json.optString("context"),
                subRegister = item.json.optString("subRegister"),
                difficulty = item.json.optString("difficulty"),
                tags = item.tags
            )
        }
    }
)
