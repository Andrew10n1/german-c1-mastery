package com.example.domain.alltag

import com.example.audio.PublishedTranscriptCue

/**
 * Fast informal listening tied to the packs (12 Dec 2026). Real talk podcasts from the live feed registry; the
 * dictation lines are the publisher's transcript cues that carry everyday speech: a pack expression, a modal
 * particle or a spoken short form. Nothing is written: the cue text is the publisher's.
 */
object AlltagListening {
    /** Preferred feeds per pack (ids in assets/podcasts/feed_registry.json); any informal feed is the fallback. */
    val PACK_FEEDS: Map<String, List<String>> = mapOf(
        "fussball" to listOf("podcannstatt"),
        "arbeit" to listOf("hotel_matze", "baywatch_berlin", "mord_auf_ex", "freakshow", "dlfn_wirtschaft"),
        "alltag" to listOf("schwaebisch_fuer_anfaenger", "swr1_leute", "sag_bloss", "hotel_matze", "dlfn_liebe")
    )

    /** Feed ids in the order to try for [packId]: the pack's own, then every other informal feed in [registry]. */
    fun feedOrder(packId: String, registry: List<Pair<String, String>>): List<String> {
        val ids = registry.map { it.first }.toSet()
        val own = PACK_FEEDS[packId].orEmpty().filter { it in ids }
        val informal = registry.filter { it.second == "umgangssprachlich" }.map { it.first }
        return (own + informal).distinct()
    }

    data class TaggedCue(val cue: PublishedTranscriptCue, val expressions: List<String>, val markers: List<String>)

    /** Cues that carry everyday speech, with what was found in each (expressions first). */
    fun tag(cues: List<PublishedTranscriptCue>, packExpressions: List<AlltagExpression>): List<TaggedCue> =
        cues.mapNotNull { c ->
            val text = c.text
            if (text.isBlank()) return@mapNotNull null
            val exprs = AlltagMatcher.findIn(text, packExpressions).map { it.expression }.take(3)
            val tokens = AlltagMatcher.tokens(text)
            val markers = SpokenNaturalness.PARTICLES.filter { p -> tokens.drop(1).contains(p) } +
                tokens.filter { it.endsWith("'s") || it in SHORT }.distinct()
            if (exprs.isEmpty() && markers.isEmpty()) null else TaggedCue(c, exprs, markers.take(3))
        }

    private val SHORT = setOf("hab", "nen", "nem", "nix", "nich", "grad", "nee", "nö", "is", "isch", "net", "gell")

    /**
     * Cues for the fast dictation: the tagged ones ranked expressions first. When fewer than [min] are tagged the
     * whole transcript is used (it is still an informal source).
     */
    fun dictationCues(cues: List<PublishedTranscriptCue>, packExpressions: List<AlltagExpression>, min: Int = 4): List<PublishedTranscriptCue> {
        val tagged = tag(cues, packExpressions)
        if (tagged.size < min) return cues
        return tagged.sortedByDescending { it.expressions.size * 2 + it.markers.size }.map { it.cue }
    }
}
