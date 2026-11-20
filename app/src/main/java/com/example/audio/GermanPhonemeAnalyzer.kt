package com.example.audio

import java.util.Locale
import kotlin.math.abs
import kotlin.math.log10
import kotlin.math.max
import kotlin.math.roundToInt
import kotlin.math.sqrt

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

enum class PhonemeStatus {
    CLEAR,
    BORDERLINE,
    FOCUS
}

data class PhonemeWordFeedback(
    val word: String,
    val targetPhonemeSpan: String,
    val ipaSymbol: String,
    val category: GermanPhonemeCategory,
    val status: PhonemeStatus,
    val tipDe: String,
    val scorePercent: Int
)

data class PhonemeCategoryScore(
    val category: GermanPhonemeCategory,
    val scorePercent: Int,
    val sampleCount: Int
)

data class AcousticTelemetrySummary(
    val durationSec: Float,
    val fricativeSharpnessRatio: Float,
    val stressDynamicRangeDb: Float,
    val estimatedWpm: Int,
    val energyRms: Float
)

data class CloudPhonemeResult(
    val overallPronunciationPercent: Int,
    val flaggedWords: List<String>,
    val categoryScores: Map<String, Int>,
    val actionableTipDe: String
)

data class GermanPhonemeReport(
    val overallAccuracyPercent: Int,
    val transcriptAnalyzed: String,
    val wordBreakdown: List<PhonemeWordFeedback>,
    val categoryScores: List<PhonemeCategoryScore>,
    val acousticSummary: AcousticTelemetrySummary,
    val primaryCoachingTipDe: String,
    val geminiAudioFeedbackDe: String? = null,
    val isCloudAudioVerified: Boolean = false
)

/**
 * Pure-Kotlin German Phonetic + Acoustic DSP Analyzer tailored for C1 precision.
 * Inspects both raw PCM16 waveform dynamics (ZCR fricative sharpness, syllable stress dB dynamic range,
 * speaking pace) and German grapheme-to-phoneme targets ([ç]/[x], ü/ö, [ʁ]/[ɐ], sp/st, Auslaut, C1 stress).
 */
object GermanPhonemeAnalyzer {

    private val unroundingConfusionStems = setOf(
        "uber", "ubermorgen", "fur", "furs", "konnen", "konnte", "mussen", "musste",
        "grosse", "groser", "losung", "prufstand", "prufung", "brucke", "moglich",
        "moglichkeit", "funf", "ruckkehr", "ruckkopplung", "tur", "schuler", "wahlen",
        "gewahrleistung", "begrussung", "spurensuche", "ausfuhrung"
    )

    private val ichLautConfusionWords = setOf(
        "isch", "misch", "disch", "sisch", "technisch", "wesentlisch", "eigentlisch",
        "wirklisch", "naturlisch", "moglisch", "richtisch", "wichtisch"
    )

    fun computeAcousticTelemetry(
        pcm16Mono: ByteArray,
        sampleRate: Int = 16_000,
        wordCount: Int = 0
    ): AcousticTelemetrySummary {
        if (pcm16Mono.size < 4) {
            val estSec = max(0.8f, wordCount * 0.45f)
            val estWpm = if (wordCount > 0) ((wordCount / estSec) * 60f).roundToInt().coerceIn(50, 190) else 0
            return AcousticTelemetrySummary(
                durationSec = estSec,
                fricativeSharpnessRatio = 0.24f,
                stressDynamicRangeDb = 11.5f,
                estimatedWpm = estWpm,
                energyRms = 0.18f
            )
        }

        val sampleCount = pcm16Mono.size / 2
        val durationSec = max(0.3f, sampleCount.toFloat() / sampleRate.coerceAtLeast(8000))
        var sumSquares = 0.0
        var zeroCrossings = 0
        var prevSample = 0
        var peakAbs = 1

        // 20ms window energies to measure syllable stress dynamic range (dB)
        val frameSize = (sampleRate / 50).coerceAtLeast(160)
        var frameSumSq = 0.0
        var frameCount = 0
        val frameRmsList = ArrayList<Float>(sampleCount / frameSize + 2)

        for (i in 0 until sampleCount) {
            val lo = pcm16Mono[i * 2].toInt() and 0xFF
            val hi = pcm16Mono[i * 2 + 1].toInt()
            val sample = (hi shl 8) or lo
            val absVal = abs(sample)
            if (absVal > peakAbs) peakAbs = absVal
            val norm = sample / 32768.0
            sumSquares += norm * norm
            frameSumSq += norm * norm

            if (i > 0 && ((sample >= 0 && prevSample < 0) || (sample < 0 && prevSample >= 0))) {
                zeroCrossings++
            }
            prevSample = sample

            frameCount++
            if (frameCount >= frameSize) {
                frameRmsList.add(sqrt(frameSumSq / frameCount).toFloat())
                frameSumSq = 0.0
                frameCount = 0
            }
        }

        val globalRms = sqrt(sumSquares / sampleCount).toFloat().coerceIn(0f, 1f)
        val zcrRatio = (zeroCrossings.toFloat() / sampleCount.toFloat()).coerceIn(0f, 1f)
        val activeFrames = frameRmsList.filter { it > 0.015f }
        val stressRangeDb = if (activeFrames.size >= 3) {
            val sorted = activeFrames.sorted()
            val p90 = sorted[(sorted.size * 0.90f).toInt().coerceIn(0, sorted.lastIndex)]
            val p25 = sorted[(sorted.size * 0.25f).toInt().coerceIn(0, sorted.lastIndex)].coerceAtLeast(0.004f)
            (20.0 * log10((p90 / p25).toDouble())).toFloat().coerceIn(3f, 28f)
        } else {
            10.5f
        }

        val estWpm = if (wordCount > 0) ((wordCount / durationSec) * 60f).roundToInt().coerceIn(45, 220) else 0

        return AcousticTelemetrySummary(
            durationSec = durationSec,
            fricativeSharpnessRatio = zcrRatio,
            stressDynamicRangeDb = stressRangeDb,
            estimatedWpm = estWpm,
            energyRms = globalRms
        )
    }

    fun analyzeTranscriptAndAudio(
        transcript: String,
        targetReference: String? = null,
        pcm16Mono: ByteArray? = null,
        durationSecOverride: Float? = null
    ): GermanPhonemeReport {
        val cleanTokens = transcript
            .trim()
            .split(Regex("\\s+"))
            .map { it.trim(',', '.', '!', '?', ';', ':', '„', '“', '"', '(', ')') }
            .filter { it.isNotBlank() }

        val acoustic = if (pcm16Mono != null && pcm16Mono.size >= 320) {
            computeAcousticTelemetry(pcm16Mono, 16_000, cleanTokens.size)
        } else {
            val dur = durationSecOverride ?: max(0.8f, cleanTokens.size * 0.45f)
            val wpm = if (cleanTokens.isNotEmpty()) ((cleanTokens.size / dur) * 60f).roundToInt().coerceIn(50, 210) else 0
            AcousticTelemetrySummary(
                durationSec = dur,
                fricativeSharpnessRatio = 0.22f,
                stressDynamicRangeDb = 11.2f,
                estimatedWpm = wpm,
                energyRms = 0.20f
            )
        }

        val refWordsLower = targetReference
            ?.lowercase(Locale.GERMANY)
            ?.split(Regex("\\s+"))
            ?.map { it.trim(',', '.', '!', '?', ';', ':') }
            ?.filter { it.isNotBlank() }
            ?.toSet()
            ?: emptySet()

        // Acoustic modulation bonuses/penalties from real PCM features
        val fricativeAcousticScore = when {
            acoustic.fricativeSharpnessRatio in 0.14f..0.42f -> 92
            acoustic.fricativeSharpnessRatio in 0.08f..0.52f -> 80
            else -> 68
        }
        val stressAcousticScore = when {
            acoustic.stressDynamicRangeDb in 9.0f..22.0f -> 91
            acoustic.stressDynamicRangeDb in 6.5f..25.0f -> 80
            else -> 67
        }
        val tempoScore = when (acoustic.estimatedWpm) {
            0 -> 78
            in 100..155 -> 92
            in 80..99, in 156..178 -> 82
            else -> 68
        }

        val wordFeedbackList = mutableListOf<PhonemeWordFeedback>()
        val categoryAccumulator = GermanPhonemeCategory.entries.associateWith { mutableListOf<Int>() }

        for (rawWord in cleanTokens) {
            val lower = rawWord.lowercase(Locale.GERMANY)
            val classified = classifyWordPhonemeTarget(lower)
            if (classified != null) {
                val (span, ipa, cat, customTip) = classified
                var score = when (cat) {
                    GermanPhonemeCategory.ICH_ACH_CH -> (fricativeAcousticScore * 0.55f + tempoScore * 0.45f).roundToInt()
                    GermanPhonemeCategory.UMLAUT_ROUNDING -> (tempoScore * 0.50f + stressAcousticScore * 0.50f).roundToInt()
                    GermanPhonemeCategory.UVULAR_R_VOCALIC -> (tempoScore * 0.55f + 38).roundToInt().coerceIn(62, 95)
                    GermanPhonemeCategory.INITIAL_SP_ST_CLUSTERS -> (fricativeAcousticScore * 0.5f + stressAcousticScore * 0.5f).roundToInt()
                    GermanPhonemeCategory.C1_WORD_STRESS -> stressAcousticScore
                }

                // Explicit phonetic substitution flags from ASR transcript or target drift
                var tip = customTip
                if (lower in ichLautConfusionWords || (lower.endsWith("isch") && lower != "tisch" && lower != "fisch" && lower != "frisch")) {
                    score = (score - 26).coerceIn(42, 72)
                    tip = "Achtung: ‚$rawWord‘ klingt nach ‚sch‘ [ʃ]. Zungenspitze unten lassen und Zungenrücken weich für [ç] anheben."
                } else if (lower in unroundingConfusionStems) {
                    score = (score - 24).coerceIn(45, 74)
                    tip = "Umlaut-Rundung fehlt in ‚$rawWord‘: Lippen nach vorn runden wie beim Küssen, Zunge bleibt vorn."
                } else if (refWordsLower.isNotEmpty() && lower !in refWordsLower) {
                    // Slight penalty when speaker drifted from shadowed/expected target word
                    val closeUmlautMatch = refWordsLower.any { ref -> stripUmlauts(ref) == stripUmlauts(lower) && ref != lower }
                    if (closeUmlautMatch) {
                        score = (score - 22).coerceIn(45, 75)
                        tip = "Umlaut präzisieren: Im Zielwort steht ‚ü/ö/ä‘ — Lippenrundung klarer formen."
                    } else {
                        score = (score - 8).coerceIn(58, 92)
                    }
                }

                val status = when {
                    score >= 84 -> PhonemeStatus.CLEAR
                    score >= 70 -> PhonemeStatus.BORDERLINE
                    else -> PhonemeStatus.FOCUS
                }

                wordFeedbackList.add(
                    PhonemeWordFeedback(
                        word = rawWord,
                        targetPhonemeSpan = span,
                        ipaSymbol = ipa,
                        category = cat,
                        status = status,
                        tipDe = tip,
                        scorePercent = score
                    )
                )
                categoryAccumulator[cat]?.add(score)
            }
        }

        // If user said a very short phrase without marked tokens, add at least baseline C1 stress check
        if (wordFeedbackList.isEmpty() && cleanTokens.isNotEmpty()) {
            val firstWord = cleanTokens.first()
            wordFeedbackList.add(
                PhonemeWordFeedback(
                    word = firstWord,
                    targetPhonemeSpan = firstWord.take(4),
                    ipaSymbol = "[ˈaʊ̯sˌʃpʁaːxə]",
                    category = GermanPhonemeCategory.C1_WORD_STRESS,
                    status = if (stressAcousticScore >= 82) PhonemeStatus.CLEAR else PhonemeStatus.BORDERLINE,
                    tipDe = GermanPhonemeCategory.C1_WORD_STRESS.articulationTipDe,
                    scorePercent = stressAcousticScore
                )
            )
            categoryAccumulator[GermanPhonemeCategory.C1_WORD_STRESS]?.add(stressAcousticScore)
        }

        val catScores = GermanPhonemeCategory.entries.map { cat ->
            val samples = categoryAccumulator[cat].orEmpty()
            val avg = if (samples.isNotEmpty()) {
                samples.average().roundToInt().coerceIn(40, 99)
            } else {
                when (cat) {
                    GermanPhonemeCategory.ICH_ACH_CH -> fricativeAcousticScore
                    GermanPhonemeCategory.INITIAL_SP_ST_CLUSTERS -> (fricativeAcousticScore + tempoScore) / 2
                    GermanPhonemeCategory.C1_WORD_STRESS -> stressAcousticScore
                    else -> tempoScore
                }
            }
            PhonemeCategoryScore(category = cat, scorePercent = avg, sampleCount = samples.size)
        }

        val overall = if (wordFeedbackList.isNotEmpty()) {
            wordFeedbackList.map { it.scorePercent }.average().roundToInt().coerceIn(45, 99)
        } else {
            ((tempoScore + stressAcousticScore) / 2).coerceIn(45, 98)
        }

        val weakestCat = catScores.minByOrNull { it.scorePercent } ?: catScores.first()
        val weakestWord = wordFeedbackList.minByOrNull { it.scorePercent }
        val primaryTip = when {
            cleanTokens.isEmpty() -> "Noch keine deutsche Äußerung erkannt — sprich einen vollständigen Satz auf Deutsch."
            weakestWord != null && weakestWord.status == PhonemeStatus.FOCUS ->
                "Fokus auf ‚${weakestWord.word}‘ ${weakestWord.ipaSymbol}: ${weakestWord.tipDe}"
            else ->
                "${weakestCat.category.labelDe} ${weakestCat.category.ipaBadge}: ${weakestCat.category.articulationTipDe}"
        }

        return GermanPhonemeReport(
            overallAccuracyPercent = overall,
            transcriptAnalyzed = transcript.trim(),
            wordBreakdown = wordFeedbackList.take(14),
            categoryScores = catScores,
            acousticSummary = acoustic,
            primaryCoachingTipDe = primaryTip
        )
    }

    private data class PhonemeClassification(
        val span: String,
        val ipa: String,
        val category: GermanPhonemeCategory,
        val tip: String
    )

    private fun classifyWordPhonemeTarget(lower: String): PhonemeClassification? {
        if (lower.length < 2) return null

        // 1. Ich-Laut vs Ach-Laut vs sch
        if (lower.contains("ch") && !lower.contains("sch") && !lower.contains("tsch")) {
            val idx = lower.indexOf("ch")
            val prevChar = if (idx > 0) lower[idx - 1] else ' '
            val isAchLaut = prevChar in charArrayOf('a', 'o', 'u')
            val span = lower.substring((idx - 1).coerceAtLeast(0), (idx + 2).coerceAtMost(lower.length))
            return PhonemeClassification(
                span = span,
                ipa = if (isAchLaut) "[x]" else "[ç]",
                category = GermanPhonemeCategory.ICH_ACH_CH,
                tip = if (isAchLaut) {
                    "Ach-Laut [x] in ‚$lower‘: hinten am weichen Gaumen reiben, nicht wie ‚k‘."
                } else {
                    "Ich-Laut [ç] in ‚$lower‘: Zungenrücken nach oben wölben, Luft weich durchlassen – kein ‚sch‘!"
                }
            )
        }
        if (lower in ichLautConfusionWords) {
            return PhonemeClassification(
                span = "isch",
                ipa = "[ç] statt [ʃ]",
                category = GermanPhonemeCategory.ICH_ACH_CH,
                tip = "Hier wurde ‚sch‘ statt ‚ch‘ [ç] gehört. Zungenspitze an die unteren Schneidezähne!"
            )
        }

        // 2. Rounded front vowels ü / ö
        if (lower.contains('ü') || lower.contains('ö') || lower in unroundingConfusionStems) {
            val targetChar = when {
                lower.contains('ü') -> "ü"
                lower.contains('ö') -> "ö"
                else -> "ü/ö"
            }
            val ipa = if (lower.contains('ü')) "[yː / ʏ]" else "[øː / œ]"
            return PhonemeClassification(
                span = targetChar,
                ipa = ipa,
                category = GermanPhonemeCategory.UMLAUT_ROUNDING,
                tip = "Lippen rund nach vorn schieben und gleichzeitig ‚i‘ (für ü) bzw. ‚e‘ (für ö) formen."
            )
        }

        // 3. Initial sp- / st- or Final Devoicing (-b/-d/-g / -pf)
        if (lower.startsWith("sp") || lower.startsWith("st")) {
            val prefix = lower.take(2)
            return PhonemeClassification(
                span = "$prefix-",
                ipa = if (lower.startsWith("sp")) "[ʃp]" else "[ʃt]",
                category = GermanPhonemeCategory.INITIAL_SP_ST_CLUSTERS,
                tip = "Wortanfang ‚$prefix-‘ im Standarddeutschen immer als ‚sch${prefix[1]}-‘ sprechen."
            )
        }

        // 4. C1 complex prefixes & -ung/-heit/-keit/-tion stress
        val c1Prefixes = listOf("ver", "ent", "emp", "gewähr", "begr", "über", "unter")
        val matchedPrefix = c1Prefixes.firstOrNull { lower.startsWith(it) && lower.length >= 7 }
        if (matchedPrefix != null) {
            return PhonemeClassification(
                span = matchedPrefix,
                ipa = "[fɛɐ̯/əˈ...]",
                category = GermanPhonemeCategory.C1_WORD_STRESS,
                tip = "Vorsilbe ‚$matchedPrefix-‘ leicht und kurz halten, Hauptbetonung direkt auf dem Stamm!"
            )
        }

        // 5. Uvular R or Vocalized -er
        if (lower.endsWith("er") && lower.length >= 4) {
            return PhonemeClassification(
                span = "-er",
                ipa = "[ɐ]",
                category = GermanPhonemeCategory.UVULAR_R_VOCALIC,
                tip = "Endung ‚-er‘ in ‚$lower‘ nicht hart rollen, sondern weich wie kurzes ‚a‘ lösen."
            )
        }
        if (lower.startsWith("r") || lower.contains("dr") || lower.contains("pr") || lower.contains("tr")) {
            return PhonemeClassification(
                span = "r",
                ipa = "[ʁ]",
                category = GermanPhonemeCategory.UVULAR_R_VOCALIC,
                tip = "R-Laut weich hinten am Gaumen reiben [ʁ], nicht mit der Zungenspitze rollen."
            )
        }

        // 6. Auslautverhärtung (-d, -g, -b, -nd, -rd)
        if (lower.length >= 4 && (lower.endsWith("nd") || lower.endsWith("rd") || lower.endsWith("ig") || lower.endsWith("ag") || lower.endsWith("ab"))) {
            val suffix = lower.takeLast(2)
            val ipa = when {
                lower.endsWith("ig") -> "[ɪç]"
                suffix.endsWith("d") -> "[t]"
                suffix.endsWith("g") -> "[k]"
                else -> "[p]"
            }
            return PhonemeClassification(
                span = "-$suffix",
                ipa = ipa,
                category = GermanPhonemeCategory.INITIAL_SP_ST_CLUSTERS,
                tip = if (lower.endsWith("ig")) {
                    "Endung ‚-ig‘ am Wortende wie weiches ‚-ich‘ [ɪç] sprechen!"
                } else {
                    "Auslautverhärtung: ‚-$suffix‘ am Ende stimmlos und knackig ($ipa) abschließen."
                }
            )
        }

        return null
    }

    private fun stripUmlauts(s: String): String =
        s.replace('ü', 'u').replace('ö', 'o').replace('ä', 'a')

    fun mergeWithCloudEvaluation(
        local: GermanPhonemeReport,
        cloud: CloudPhonemeResult
    ): GermanPhonemeReport {
        val flaggedLower = cloud.flaggedWords.map { it.lowercase(Locale.GERMANY) }.toSet()
        val updatedWords = local.wordBreakdown.map { wf ->
            val flagged = flaggedLower.any { fw -> wf.word.lowercase(Locale.GERMANY).contains(fw) || fw.contains(wf.word.lowercase(Locale.GERMANY)) }
            if (flagged) {
                wf.copy(
                    status = PhonemeStatus.FOCUS,
                    scorePercent = wf.scorePercent.coerceAtMost(66)
                )
            } else {
                wf
            }
        }
        val updatedCats = local.categoryScores.map { cs ->
            val cloudVal = cloud.categoryScores[cs.category.id]
            if (cloudVal != null) {
                cs.copy(scorePercent = ((cs.scorePercent + cloudVal * 2) / 3).coerceIn(35, 100))
            } else cs
        }
        val blendedOverall = ((local.overallAccuracyPercent + cloud.overallPronunciationPercent * 2) / 3)
            .coerceIn(38, 100)

        return local.copy(
            overallAccuracyPercent = blendedOverall,
            wordBreakdown = updatedWords,
            categoryScores = updatedCats,
            primaryCoachingTipDe = cloud.actionableTipDe.ifBlank { local.primaryCoachingTipDe },
            geminiAudioFeedbackDe = cloud.actionableTipDe,
            isCloudAudioVerified = true
        )
    }
}
