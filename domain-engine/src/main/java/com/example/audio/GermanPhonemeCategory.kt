package com.example.audio

enum class GermanPhonemeCategory(
    val id: String,
    val labelDe: String,
    val ipaBadge: String,
    val articulationTipDe: String
) {
    ICH_ACH_CH(
        id = "ich_ach_ch",
        labelDe = "Ich/Ach-Laut",
        ipaBadge = "[ç] / [x]",
        articulationTipDe = "Nach i, e, ä, ö, ü, ei, eu Zungenrücken weich heben [ç] (kein ‚sch‘!). Nach a, o, u, au hinten reiben [x]."
    ),
    UMLAUT_ROUNDING(
        id = "umlaut_rounding",
        labelDe = "Umlaute ü/ö",
        ipaBadge = "[yː] / [øː]",
        articulationTipDe = "Zunge vorn wie bei ‚i‘/‚e‘ lassen und gleichzeitig Lippen eng nach vorn runden."
    ),
    UVULAR_R_VOCALIC(
        id = "uvular_r",
        labelDe = "R-Laut & -er",
        ipaBadge = "[ʁ] / [ɐ]",
        articulationTipDe = "Anlaut-R weich am Gaumenzäpfchen reiben (nicht rollen). Endung ‚-er‘ locker als kurzes [ɐ] ausklingen lassen."
    ),
    INITIAL_SP_ST_CLUSTERS(
        id = "sp_st_auslaut",
        labelDe = "Anlaut & Auslaut",
        ipaBadge = "[ʃp/ʃt] · -p/-t/-k",
        articulationTipDe = "‚sp-‘/‚st-‘ am Wortanfang als ‚schp-/scht-‘ sprechen; ‚-b/-d/-g‘ am Silbenende hart aussprechen."
    ),
    C1_WORD_STRESS(
        id = "c1_stress",
        labelDe = "C1-Wortakzent",
        ipaBadge = "Betonung & [ə]",
        articulationTipDe = "Untrennbare Vorsilben (ver-, be-, ent-, ge-) kurz und unbetont [ə] halten; den Wortstamm klar betonen."
    )
}
