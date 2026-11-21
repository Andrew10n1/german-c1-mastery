package com.example.domain.model

import com.example.ui.icons.AppIcon

enum class C1Pillar(
    val id: String,
    val shortLabel: String,
    val titleDe: String,
    val subtitleEn: String,
    val examWeight: Float,
    val icon: AppIcon
) {
    NOMINALISIERUNG(
        id = "nominalisierung",
        shortLabel = "Nominalstil",
        titleDe = "Nominalisierung & Genitiv",
        subtitleEn = "Transform clauses into dense academic noun phrases",
        examWeight = 0.20f,
        icon = AppIcon.GRAMMAR
    ),
    KONJUNKTIV(
        id = "konjunktiv",
        shortLabel = "Konjunktiv",
        titleDe = "Konjunktiv I & II",
        subtitleEn = "Reported speech, hedging & counterfactual precision",
        examWeight = 0.16f,
        icon = AppIcon.GRAMMAR
    ),
    SATZGEFUEGE(
        id = "satzgefuege",
        shortLabel = "Satzgefüge",
        titleDe = "Satzklammer & Partizipien",
        subtitleEn = "Extended left-branching attributes & complex syntax",
        examWeight = 0.18f,
        icon = AppIcon.GRAMMAR
    ),
    NOMEN_VERB(
        id = "nomen_verb",
        shortLabel = "Funktionsverb",
        titleDe = "Nomen-Verb-Verbindungen",
        subtitleEn = "C1 academic & institutional collocations",
        examWeight = 0.18f,
        icon = AppIcon.VOCABULARY
    ),
    MODALPARTIKELN(
        id = "modalpartikeln",
        shortLabel = "Partikeln",
        titleDe = "Modalpartikeln & Nuancen",
        subtitleEn = "Pragmatic attitude, softening & rhetorical emphasis",
        examWeight = 0.12f,
        icon = AppIcon.CONVERSATION
    ),
    RHETORIK(
        id = "rhetorik",
        shortLabel = "Rhetorik",
        titleDe = "Wissenschaftliche Rhetorik",
        subtitleEn = "Goethe & TestDaF argumentation, concession & synthesis",
        examWeight = 0.16f,
        icon = AppIcon.WRITE
    )
}

enum class C1SkillDomain(val id: String, val labelDe: String) {
    LISTENING("LISTENING", "Hörverstehen"),
    READING("READING", "Leseverstehen"),
    SPEAKING("SPEAKING", "Sprechen"),
    WRITING("WRITING", "Schreiben"),
    GRAMMAR("GRAMMAR", "Grammatik"),
    VOCABULARY("VOCABULARY", "Wortschatz"),
}
