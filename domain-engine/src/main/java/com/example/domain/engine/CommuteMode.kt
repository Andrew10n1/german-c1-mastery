package com.example.domain.engine

import java.util.Locale

/**
 * Commute mode, pure domain layer (Dec 2026). Screen-free listening and
 * shadowing blocks that feed study minutes. No Android types here.
 *
 * ASSUMED parameters (no human data behind them, MODEL-ONLY reasoning):
 * passive listening counts 0.5 of its time, shadowing counts 1.0, one
 * block is 12 minutes, credit per day is capped at 150 minutes.
 */
enum class CommuteLicense(val id: String, val needsAttribution: Boolean) {
    PUBLIC_DOMAIN("public-domain", false),
    CC0("cc0", false),
    CC_BY("cc-by", true),
    CC_BY_SA("cc-by-sa", true),

    /** Text we own, voiced by the on-device TTS voice. No third-party licence. */
    OWNED_TTS("owned-tts", false)
}

data class CommuteSource(
    val label: String,
    val license: CommuteLicense,
    val creditLine: String = ""
)

data class CommuteItem(
    val id: String,
    val textDe: String,
    val source: CommuteSource,
    /** Offline audio file path when the item is a recording, null when it is TTS. */
    val audioPath: String? = null
)

enum class CommuteBlockKind(val creditWeight: Double) {
    LISTEN(0.5),
    SHADOW(1.0)
}

data class CommuteBlock(
    val kind: CommuteBlockKind,
    val items: List<CommuteItem>,
    val targetSeconds: Int
)

object CommuteContentGate {
    /** An item is playable only with a known free licence and, where required, a credit line. */
    fun accepts(item: CommuteItem): Boolean {
        if (item.textDe.isBlank()) return false
        val s = item.source
        return !(s.license.needsAttribution && s.creditLine.isBlank())
    }
}

object CommuteSessionPlanner {
    const val BLOCK_SECONDS = 12 * 60
    private const val SHADOW_SHARE_PERCENT = 40
    private const val MAX_SHADOW_WORDS = 14

    /**
     * Builds one listen block, then (only when [shadowingEnabled]) one shadow
     * block. Shadow items are short sentences; sentences that contain a weak
     * word from the pronunciation queue come first.
     */
    fun plan(
        pool: List<CommuteItem>,
        weakWords: List<String> = emptyList(),
        shadowingEnabled: Boolean = false,
        blockSeconds: Int = BLOCK_SECONDS
    ): List<CommuteBlock> {
        val usable = pool.filter(CommuteContentGate::accepts)
        if (usable.isEmpty()) return emptyList()
        val blocks = mutableListOf<CommuteBlock>()
        if (!shadowingEnabled) {
            return listOf(CommuteBlock(CommuteBlockKind.LISTEN, usable, blockSeconds))
        }
        val shadowSeconds = blockSeconds * SHADOW_SHARE_PERCENT / 100
        blocks += CommuteBlock(CommuteBlockKind.LISTEN, usable, blockSeconds - shadowSeconds)
        val weak = weakWords.map { it.lowercase(Locale.GERMANY) }.toSet()
        val shadowItems = usable
            .filter { ShadowingCoverageScorer.tokenize(it.textDe).size <= MAX_SHADOW_WORDS }
            .sortedBy { item ->
                val hits = ShadowingCoverageScorer.tokenize(item.textDe).count { it in weak }
                -hits
            }
        if (shadowItems.isNotEmpty()) {
            blocks += CommuteBlock(CommuteBlockKind.SHADOW, shadowItems, shadowSeconds)
        }
        return blocks
    }
}

/** Minutes credited by commute blocks, kept apart from in-app session minutes. */
class CommuteMinutesLedger(private val dailyCapMinutes: Int = 150) {
    private var creditedSecondsToday = 0.0

    /** Adds [activeSeconds] of really playing/speaking time. Pauses must not be passed in. */
    fun record(kind: CommuteBlockKind, activeSeconds: Int): Int {
        if (activeSeconds <= 0) return creditedMinutes()
        val capSeconds = dailyCapMinutes * 60.0
        creditedSecondsToday = minOf(capSeconds, creditedSecondsToday + activeSeconds * kind.creditWeight)
        return creditedMinutes()
    }

    fun creditedMinutes(): Int = (creditedSecondsToday / 60.0).toInt()

    fun resetForNewDay() {
        creditedSecondsToday = 0.0
    }
}

enum class CommuteCommand { REPEAT, SLOWER, FASTER, NEXT, PAUSE, RESUME, STOP }

object CommuteVoiceCommandParser {
    private val table: List<Pair<CommuteCommand, List<String>>> = listOf(
        CommuteCommand.REPEAT to listOf("wiederholen", "nochmal", "noch mal"),
        CommuteCommand.SLOWER to listOf("langsamer"),
        CommuteCommand.FASTER to listOf("schneller"),
        CommuteCommand.NEXT to listOf("weiter", "nächste", "naechste"),
        CommuteCommand.PAUSE to listOf("pause", "halt"),
        CommuteCommand.RESUME to listOf("fortsetzen", "los"),
        CommuteCommand.STOP to listOf("stopp", "stop", "ende", "beenden")
    )

    /** Returns the command when the short utterance clearly holds one; long speech is not a command. */
    fun parse(utterance: String): CommuteCommand? {
        val tokens = ShadowingCoverageScorer.tokenize(utterance)
        if (tokens.isEmpty() || tokens.size > 3) return null
        val joined = tokens.joinToString(" ")
        return table.firstOrNull { (_, words) -> words.any { joined == it || joined.contains(it) } }?.first
    }
}
