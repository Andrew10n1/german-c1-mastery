package com.example.audio

import java.util.Locale
import kotlin.math.abs
import kotlin.math.log10
import kotlin.math.roundToInt
import kotlin.math.sqrt


data class PhonemeCategoryScore(
    val category: GermanPhonemeCategory,
    val scorePercent: Int?,
    val sampleCount: Int
)

data class AcousticTelemetrySummary(
    val durationSec: Float?,
    val fricativeSharpnessRatio: Float?,
    val stressDynamicRangeDb: Float?,
    val estimatedWpm: Int?,
    val energyRms: Float?
)

data class PhonemeAcousticEvidence(
    val durationSec: Float,
    val zeroCrossingRate: Float,
    val rms: Float
)



data class GermanPhonemeReport(
    val overallAccuracyPercent: Int?,
    val transcriptAnalyzed: String,
    val wordBreakdown: List<PhonemeWordFeedback>,
    val categoryScores: List<PhonemeCategoryScore>,
    val acousticSummary: AcousticTelemetrySummary,
    val primaryCoachingTipDe: String,
    val geminiAudioFeedbackDe: String? = null,
    val hasCloudAudioAssessment: Boolean = false,
    val alignmentEvents: List<PhonemeAlignmentEvent> = emptyList(),
    val hasModelEstimatedPhonemeAlignment: Boolean = false
)

/**
 * Pure-Kotlin German Phonetic + Acoustic DSP Analyzer tailored for C1 precision.
 * Inspects both raw PCM16 waveform dynamics (ZCR fricative sharpness, syllable stress dB dynamic range,
 * speaking pace) and German grapheme-to-phoneme targets ([ç]/[x], ü/ö, [ʁ]/[ɐ], sp/st, Auslaut, C1 stress).
 */
object GermanPhonemeAnalyzer {

    fun computePhonemeAcousticEvidence(
        pcm16Mono: ByteArray,
        startFraction: Float,
        endFraction: Float,
        sampleRate: Int = 16_000
    ): PhonemeAcousticEvidence {
        if (pcm16Mono.size < 4) return PhonemeAcousticEvidence(0f, 0f, 0f)
        val sampleCount = pcm16Mono.size / 2
        val start = (sampleCount * startFraction.coerceIn(0f, 1f)).toInt()
        val end = (sampleCount * endFraction.coerceIn(0f, 1f)).toInt().coerceAtLeast(start + 1)
        var crossings = 0
        var sumSquares = 0.0
        var previous = 0
        for (i in start until end.coerceAtMost(sampleCount)) {
            val sample = ((pcm16Mono[i * 2 + 1].toInt() shl 8) or
                (pcm16Mono[i * 2].toInt() and 0xFF))
            val normalized = sample / 32768.0
            sumSquares += normalized * normalized
            if (i > start && ((sample >= 0 && previous < 0) || (sample < 0 && previous >= 0))) crossings++
            previous = sample
        }
        val count = (end - start).coerceAtLeast(1)
        return PhonemeAcousticEvidence(
            durationSec = count.toFloat() / sampleRate.coerceAtLeast(8000),
            zeroCrossingRate = crossings.toFloat() / count,
            rms = sqrt(sumSquares / count).toFloat()
        )
    }

    fun computeAcousticTelemetry(
        pcm16Mono: ByteArray,
        sampleRate: Int = 16_000,
        wordCount: Int = 0
    ): AcousticTelemetrySummary {
        if (pcm16Mono.size < 4) return AcousticTelemetrySummary(null, null, null, null, null)

        val sampleCount = pcm16Mono.size / 2
        val durationSec = sampleCount.toFloat() / sampleRate.coerceAtLeast(8000)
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
        } else null

        val estWpm = if (wordCount > 0 && durationSec > 0f) {
            ((wordCount / durationSec) * 60f).roundToInt().coerceIn(45, 220)
        } else null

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
            val dur = durationSecOverride?.takeIf { it.isFinite() && it > 0f }
            val wpm = if (dur != null && cleanTokens.isNotEmpty()) {
                ((cleanTokens.size / dur) * 60f).roundToInt().coerceIn(50, 210)
            } else null
            AcousticTelemetrySummary(
                durationSec = dur,
                fricativeSharpnessRatio = null,
                stressDynamicRangeDb = null,
                estimatedWpm = wpm,
                energyRms = null
            )
        }

        val cueTokens = (targetReference?.takeIf { it.isNotBlank() } ?: transcript)
            .trim()
            .split(Regex("\\s+"))
            .map { it.trim(',', '.', '!', '?', ';', ':', '„', '“', '"', '(', ')') }
            .filter { it.isNotBlank() }
        val wordFeedbackList = cueTokens.mapNotNull { rawWord ->
            classifyWordPhonemeTarget(rawWord.lowercase(Locale.GERMANY))?.let { target ->
                PhonemeWordFeedback(
                    word = rawWord,
                    targetPhonemeSpan = target.span,
                    ipaSymbol = target.ipa,
                    category = target.category,
                    status = PhonemeStatus.UNASSESSED,
                    tipDe = target.tip,
                    scorePercent = null
                )
            }
        }
        val categories = GermanPhonemeCategory.entries.map { category ->
            PhonemeCategoryScore(category = category, scorePercent = null, sampleCount = 0)
        }

        val primaryTip = when {
            cleanTokens.isEmpty() -> "Noch keine deutsche Äußerung erkannt — sprich einen vollständigen Satz auf Deutsch."
            else -> "Transkript erkannt. Eine Lautbewertung erfordert zeitlich ausgerichtete Audioevidenz."
        }

        return GermanPhonemeReport(
            overallAccuracyPercent = null,
            transcriptAnalyzed = transcript.trim(),
            wordBreakdown = wordFeedbackList.take(14),
            categoryScores = categories,
            acousticSummary = acoustic,
            primaryCoachingTipDe = primaryTip,
            hasModelEstimatedPhonemeAlignment = false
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
        // 2. Rounded front vowels ü / ö
        if (lower.contains('ü') || lower.contains('ö')) {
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

    /**
     * Track H2 (6 Dec 2026, Instinct): on-device pronunciation scoring from
     * whisper word-level alignment. Each classified word is matched against an
     * aligned word; its score comes from the model's mean token probability,
     * refined by acoustic evidence over the word's own time span when PCM is
     * present. Words without alignment stay UNASSESSED - no invented scores.
     * Same status thresholds as the cloud merge path (84/70).
     */
    fun analyzeWithAlignedAudio(
        transcript: String,
        alignedWords: List<AlignedWord>,
        targetReference: String? = null,
        pcm16Mono: ByteArray? = null
    ): GermanPhonemeReport {
        if (alignedWords.isEmpty()) {
            return analyzeTranscriptAndAudio(transcript, targetReference, pcm16Mono)
        }

        fun normalize(token: String): String = token
            .lowercase(Locale.GERMANY)
            .trim(',', '.', '!', '?', ';', ':', '„', '“', '"', '(', ')')

        val alignedByWord = alignedWords.mapNotNull { word ->
            val key = normalize(word.text)
            if (key.isBlank()) null else key to word
        }.toMap()

        val cueTokens = (targetReference?.takeIf { it.isNotBlank() } ?: transcript)
            .trim()
            .split(Regex("\\s+"))
            .map { it.trim(',', '.', '!', '?', ';', ':', '„', '“', '"', '(', ')') }
            .filter { it.isNotBlank() }

        val totalDurationSec = alignedWords.maxOf { it.end }.toFloat().coerceAtLeast(0.001f)
        val scored = mutableListOf<Pair<PhonemeWordFeedback, Float>>()
        val wordFeedbackList = cueTokens.mapNotNull { rawWord ->
            val target = classifyWordPhonemeTarget(rawWord.lowercase(Locale.GERMANY)) ?: return@mapNotNull null
            val aligned = alignedByWord[rawWord.lowercase(Locale.GERMANY)]
            if (aligned == null) {
                return@mapNotNull PhonemeWordFeedback(
                    word = rawWord,
                    targetPhonemeSpan = target.span,
                    ipaSymbol = target.ipa,
                    category = target.category,
                    status = PhonemeStatus.UNASSESSED,
                    tipDe = target.tip,
                    scorePercent = null
                )
            }
            var score = (aligned.confidence * 100f).roundToInt().coerceIn(0, 100)
            // Acoustic sanity caps, applied only inside the word's own span:
            // a near-zero ZCR under an fricative target, or a span too short
            // for the word, keeps the score out of the CLEAR band.
            if (pcm16Mono != null && pcm16Mono.size >= 320) {
                val startFraction = (aligned.start.toFloat() / totalDurationSec)
                val endFraction = (aligned.end.toFloat() / totalDurationSec)
                val evidence = computePhonemeAcousticEvidence(pcm16Mono, startFraction, endFraction)
                if (target.category == GermanPhonemeCategory.ICH_ACH_CH && evidence.zeroCrossingRate < 0.05f) {
                    score = minOf(score, 55)
                }
                if (evidence.durationSec in 0.001f..0.059f) {
                    score = minOf(score, 69)
                }
            }
            val status = when {
                score >= 84 -> PhonemeStatus.CLEAR
                score >= 70 -> PhonemeStatus.BORDERLINE
                else -> PhonemeStatus.FOCUS
            }
            val feedback = PhonemeWordFeedback(
                word = rawWord,
                targetPhonemeSpan = target.span,
                ipaSymbol = target.ipa,
                category = target.category,
                status = status,
                tipDe = target.tip,
                scorePercent = score,
                startMs = (aligned.start * 1000).roundToInt(),
                endMs = (aligned.end * 1000).roundToInt()
            )
            scored += feedback to aligned.confidence
            feedback
        }

        val categoryScores = GermanPhonemeCategory.entries.map { category ->
            val inCategory = scored.filter { it.first.category == category }
            PhonemeCategoryScore(
                category = category,
                scorePercent = inCategory.map { it.first.scorePercent ?: 0 }.takeIf { it.isNotEmpty() }?.average()?.roundToInt(),
                sampleCount = inCategory.size
            )
        }

        val assessed = scored.map { it.first }
        val overall = assessed.mapNotNull { it.scorePercent }.takeIf { it.isNotEmpty() }?.average()?.roundToInt()
        val weakest = assessed.filter { it.status != PhonemeStatus.CLEAR }.minByOrNull { it.scorePercent ?: 100 }
        val primaryTip = when {
            assessed.isEmpty() -> "Transkript erkannt, aber kein Zielwort konnte im Audio zeitlich verortet werden."
            weakest != null -> "On-Device-Analyse (modellgeschätzt): ${weakest.tipDe}"
            else -> "On-Device-Analyse (modellgeschätzt): alle Ziellaute wirken klar – weiter so."
        }

        val events = scored.filter { it.first.status != PhonemeStatus.CLEAR }.map { (feedback, confidence) ->
            PhonemeAlignmentEvent(
                word = feedback.word,
                phoneme = feedback.targetPhonemeSpan,
                expectedIpa = feedback.ipaSymbol,
                observedSound = "modellgeschätzt",
                observation = "Whisper-Konfidenz ${feedback.scorePercent ?: 0} % (On-Device, modellgeschätzt)",
                startMs = feedback.startMs ?: 0,
                endMs = feedback.endMs ?: 0,
                scorePercent = feedback.scorePercent ?: 0,
                confidence = confidence,
                errorLabel = null
            )
        }

        return GermanPhonemeReport(
            overallAccuracyPercent = overall,
            transcriptAnalyzed = transcript.trim(),
            wordBreakdown = wordFeedbackList.take(14),
            categoryScores = categoryScores,
            acousticSummary = if (pcm16Mono != null && pcm16Mono.size >= 320) {
                computeAcousticTelemetry(pcm16Mono, 16_000, cueTokens.size)
            } else {
                AcousticTelemetrySummary(null, null, null, null, null)
            },
            primaryCoachingTipDe = primaryTip,
            alignmentEvents = events,
            hasModelEstimatedPhonemeAlignment = assessed.isNotEmpty()
        )
    }

    fun mergeWithCloudEvaluation(
        local: GermanPhonemeReport,
        cloud: CloudPhonemeResult
    ): GermanPhonemeReport {
        val flaggedLower = cloud.flaggedWords.map { it.lowercase(Locale.GERMANY) }.toSet()
        val updatedWords = local.wordBreakdown.map { wf ->
            val events = cloud.alignmentEvents.filter { it.word.equals(wf.word, ignoreCase = true) }
            val best = events.minByOrNull { it.scorePercent }
            when {
                best != null -> wf.copy(
                    status = when {
                        best.scorePercent >= 84 -> PhonemeStatus.CLEAR
                        best.scorePercent >= 70 -> PhonemeStatus.BORDERLINE
                        else -> PhonemeStatus.FOCUS
                    },
                    scorePercent = best.scorePercent,
                    startMs = events.minOf { it.startMs },
                    endMs = events.maxOf { it.endMs },
                    tipDe = best.errorLabel ?: wf.tipDe
                )
                else -> wf
            }
        }
        val updatedCats = local.categoryScores.map { cs ->
            val cloudVal = cloud.categoryScores[cs.category.id]
            if (cloudVal != null) {
                cs.copy(scorePercent = cloudVal)
            } else cs
        }

        return local.copy(
            overallAccuracyPercent = cloud.overallPronunciationPercent,
            wordBreakdown = updatedWords,
            categoryScores = updatedCats,
            primaryCoachingTipDe = cloud.actionableTipDe.ifBlank { local.primaryCoachingTipDe },
            geminiAudioFeedbackDe = cloud.actionableTipDe,
            hasCloudAudioAssessment = true,
            alignmentEvents = cloud.alignmentEvents,
            hasModelEstimatedPhonemeAlignment = cloud.alignmentEvents.isNotEmpty()
        )
    }
}
