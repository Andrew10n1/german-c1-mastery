package com.example.domain.model

/** The exact same text/questions power the unit, quiz pool and long-reading player. */
fun RepoCurriculumUnit.asReadingPassage(): C1ReadingPassage = C1ReadingPassage(
    id = "unit_reading_$id", domain = "GENERAL_C1", textType = "Eigener C1-Übungstext",
    cefrLevel = "C1-Zielniveau, nicht extern zertifiziert",
    wordCount = content.reading.split(Regex("\\s+")).count { it.isNotBlank() },
    // 12 Dec 2026: never say "kein Verlagstext" twice when the provenance already says it.
    source = content.readingProvenance.let { p ->
        if (p.contains("kein Verlagstext")) p else "$p · eigenständiger Übungstext, kein Verlagstext"
    },
    title = content.readingTitle.ifBlank { title }, text = content.reading,
    comprehensionTasks = content.readingQuestions.ifEmpty {
        listOf(ReadingComprehensionTask("Kernaussage", content.question, content.options,
            content.correctOption, content.explanation))
    }
)
