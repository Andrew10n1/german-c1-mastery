package com.example.ui.screens

import java.security.MessageDigest

internal const val SHADOWING_SESSION_SIZE = 5

internal fun shadowCueKey(item: HoerbuchDiktatItem): String {
    val input = listOf(item.clip.id, item.clip.audioFile, item.sentence.startMs, item.sentence.endMs, item.sentence.text)
        .joinToString("\u0000")
    return MessageDigest.getInstance("SHA-256").digest(input.toByteArray(Charsets.UTF_8)).take(16)
        .joinToString("") { (it.toInt() and 255).toString(16).padStart(2, '0') }
}

internal fun shadowRound(items: List<HoerbuchDiktatItem>, round: Int): List<HoerbuchDiktatItem> {
    if (items.isEmpty()) return emptyList()
    val start = (round.coerceAtLeast(0).toLong() * SHADOWING_SESSION_SIZE % items.size).toInt()
    return (0 until minOf(items.size, SHADOWING_SESSION_SIZE)).map { items[(start + it) % items.size] }
}

/** Only a recognized result or an explicit skip can advance a slot. A retry replaces that slot. */
internal data class ShadowRoundState(val deck: List<String>, val position: Int = 0, val outcomes: Map<String, Int> = emptyMap()) {
    val currentKey get() = deck.getOrNull(position)
    val finished get() = deck.isNotEmpty() && position == deck.size
    val coverage get() = deck.mapNotNull { outcomes[it]?.takeIf { result -> result in 0..100 } }
    val skipped get() = deck.count { outcomes[it] == SKIPPED }

    fun record(key: String, percent: Int): ShadowRoundState =
        if (key != currentKey || percent !in 0..100) this else copy(outcomes = outcomes + (key to percent))

    fun advance(key: String): ShadowRoundState =
        if (key != currentKey) this else copy(position = position + 1, outcomes = outcomes + (key to (outcomes[key] ?: SKIPPED)))

    fun save(): String = listOf(deck.joinToString(","), position.toString(), outcomes.entries.joinToString(",") { "${it.key}:${it.value}" })
        .joinToString("|")

    companion object {
        private const val SKIPPED = -1
        fun restore(text: String?, deck: List<String>): ShadowRoundState {
            val fresh = ShadowRoundState(deck)
            val p = text?.split('|')?.takeIf { it.size == 3 } ?: return fresh
            if (p[0] != deck.joinToString(",")) return fresh
            val position = p[1].toIntOrNull()?.takeIf { it in 0..deck.size } ?: return fresh
            val outcomes = linkedMapOf<String, Int>()
            for (raw in p[2].split(',').filter { it.isNotEmpty() }) {
                val key = raw.substringBefore(':')
                val value = raw.substringAfter(':', "").toIntOrNull()?.takeIf { it in SKIPPED..100 } ?: return fresh
                if (key !in deck.take(position + 1) || outcomes.put(key, value) != null) return fresh
            }
            if (deck.take(position).any { it !in outcomes } || deck.getOrNull(position)?.let { outcomes[it] == SKIPPED } == true) return fresh
            return ShadowRoundState(deck, position, outcomes)
        }
    }
}
