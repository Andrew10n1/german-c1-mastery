package com.example.domain.engine

import com.example.data.local.AiGeneratedVocabEntity
import com.example.data.local.SavedWordSenseEntity
import com.example.domain.model.C1Pillar
import com.example.domain.model.C1VocabCard
import com.example.domain.model.VisualDiagramType

fun buildActiveVocabList(
    aiVocab: List<AiGeneratedVocabEntity>,
    prunedIds: Set<String>,
    curriculum: CurriculumGateway,
    geminiService: GeminiCoachingPort,
    savedWords: List<SavedWordSenseEntity> = emptyList()
): List<C1VocabCard> {
        val dynamic = aiVocab.mapNotNull { entity ->
            val pillar = C1Pillar.entries.find { it.id == entity.pillarId } ?: return@mapNotNull null
            val diagram = runCatching { VisualDiagramType.valueOf(entity.diagramTypeName) }
                .getOrElse { geminiService.diagramForPillar(pillar) }
            C1VocabCard(
                id = entity.id,
                pillar = pillar,
                expression = entity.expression,
                grammarTag = entity.grammarTag,
                register = entity.register,
                meaningEn = entity.meaningEn,
                exampleDe = entity.exampleDe,
                trapWarning = entity.trapWarning,
                visualHint = entity.visualHint,
                diagramType = diagram,
                isAiGenerated = true
            )
        }
        // Saved personal vocabulary joins the same queue (item 23): its cards share
        // the saved-word SRS state and can never collide with curriculum or AI ids.
        val savedCards = SavedWordSessionInjection.practiceCards(savedWords)
        val active = (dynamic + savedCards + curriculum.getAllVocabCards()).filterNot { it.id in prunedIds }
        return active.ifEmpty { curriculum.getAllVocabCards() }
    }