package com.example.domain.engine

import com.example.domain.model.AuthenticListeningMission
import com.example.domain.model.AuthenticReadingAnchor
import com.example.domain.model.C1Pillar
import com.example.domain.model.C1QuizItem
import com.example.domain.model.C1ReadingPassage
import com.example.domain.model.C1SpeakingPromptSpec
import com.example.domain.model.C1VocabCard
import com.example.domain.model.ConversationScenarioItem
import com.example.domain.model.FootballTacticalScenario
import com.example.domain.model.MediaImmersionMission
import com.example.domain.model.MediationScenarioItem
import com.example.domain.model.PersonalizedExercise
import com.example.domain.model.PersonalizedLibraryBundle
import com.example.domain.model.RepoCurriculumUnit
import com.example.domain.model.TrackStoryArc
import com.example.domain.model.VisualLessonModule
import com.example.domain.model.WritingPromptSpec
import com.example.domain.model.YearReleaseAuditReport

/**
 * The read-only curriculum surface the domain engine needs.
 *
 * Implemented by com.example.data.curriculum.C1CurriculumRepository in :app.
 * The interface lives in :domain-engine so the engine never depends on the
 * app module; every return type is a :core-model type. Method set mirrors
 * exactly the repository members the engine calls (1 Dec 2026, stage 4b).
 */
interface CurriculumGateway {
    /** Warms all loaders; returns loader failure labels (empty = all loaded). */
    fun warmUp(): List<String>
    fun getSpeakingPrompts(): List<C1SpeakingPromptSpec>
    fun getStages(): List<String>
    fun getAllRepoUnits(): List<RepoCurriculumUnit>
    fun getRepoUnitById(unitId: String): RepoCurriculumUnit?
    fun getPersonalizedLibrary(): PersonalizedLibraryBundle
    /**
     * Lane O's field-scenario overlays (3 Dec 2026, Instinct): lean, register-variant
     * exercises kept out of the personalized library's content contract. Consumers merge
     * them at read time; default empty so other gateways stay valid.
     */
    fun getFieldExercises(): List<PersonalizedExercise> = emptyList()
    fun getPersonalizedExerciseById(id: String): PersonalizedExercise?
    fun getMediaImmersionMissions(): List<MediaImmersionMission>
    fun getMediaImmersionMissionById(id: String): MediaImmersionMission?
    fun getAuthenticListeningMissions(): List<AuthenticListeningMission>
    fun getWritingPrompts(): List<WritingPromptSpec>
    fun getReadingPassages(): List<C1ReadingPassage>
    /** All loaded anchors (only units with a curated mapping entry). */
    fun getAllAuthenticAnchors(): List<AuthenticReadingAnchor>
    fun getYearAuditReport(): YearReleaseAuditReport
    fun getConversations(): List<ConversationScenarioItem>
    fun getMediations(): List<MediationScenarioItem>
    fun getFootballScenarios(): List<FootballTacticalScenario>
    fun getTrackStoryArcs(): List<TrackStoryArc>
    fun getModuleById(id: String): VisualLessonModule?
    fun getModulesForPillar(pillar: C1Pillar): List<VisualLessonModule>
    fun getModuleForPillar(pillar: C1Pillar): VisualLessonModule
    fun getAllVocabCards(): List<C1VocabCard>
    fun getAllQuizItems(): List<C1QuizItem>
    /** Sourced real-sentence cloze as quiz items (12 Dec 2026); kept out of [getAllQuizItems] on purpose. */
    fun getRealClozeProbes(): List<C1QuizItem> = emptyList()
}
