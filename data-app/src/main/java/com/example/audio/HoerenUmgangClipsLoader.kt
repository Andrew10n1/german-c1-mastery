package com.example.audio

import android.content.Context
import android.util.Log
import org.json.JSONObject

/**
 * Real colloquial listening clips with exercises (10 Dec 2026, owner directive item 7c).
 *
 * Streams the publisher's own audio and ships only derived exercises, with no copy of the audio
 * or its transcript. The episode's existing on-device transcript path stays separate. Malformed,
 * unlabelled or orphaned entries are dropped and listed in [HoerenUmgangClips.skipped].
 */
data class HoerenClipExerciseMc(
    val id: String,
    val questionDe: String,
    val options: List<String>,
    val correctIndex: Int,
    val explanationDe: String
)

data class HoerenClipExerciseRegister(
    val id: String,
    val questionDe: String,
    val answerDe: String,
    val explanationDe: String
)

data class HoerenClipVocab(
    val id: String,
    val expression: String,
    val contextDe: String,
    val explanationDe: String,
    val formalEquivalentDe: String,
    val exampleDe: String
)

data class HoerenUmgangClip(
    val id: String,
    /** Resolves to an rss_stream entry in podcasts/podcast_catalogue.json (source of licence + audio). */
    val catalogueEntryId: String,
    val showId: String,
    val titleDe: String,
    val publisher: String,
    val audioUrl: String,
    val startSec: Int,
    val durationSec: Int,
    val licenseName: String,
    val attributionDe: String,
    val levelDe: String,
    val focusDe: String,
    val exerciseLabelDe: String,
    val mc: List<HoerenClipExerciseMc>,
    val register: List<HoerenClipExerciseRegister>,
    val vocab: List<HoerenClipVocab>
) {
    val endSec: Int get() = startSec + durationSec

    /** A timestamp makes sense only against the exact source and extent it was reviewed against. */
    fun matches(entry: PodcastCatalogueEntry): Boolean =
        entry.verification == PodcastVerification.RSS_STREAM && entry.isStreamable &&
            catalogueEntryId == entry.id && showId == entry.showId && audioUrl == entry.audioUrl &&
            licenseName == entry.licenseName && endSec <= (entry.durationSec ?: 0)
}

data class HoerenUmgangClips(
    val noticeDe: String,
    val reviewStatus: String,
    val clips: List<HoerenUmgangClip>,
    /** "id: reason" for every clip the parser refused. Empty for a healthy asset. */
    val skipped: List<String>
) {
    companion object {
        val EMPTY = HoerenUmgangClips("", "", emptyList(), emptyList())
    }
}

object HoerenUmgangClipsLoader {
    private const val TAG = "HoerenUmgangClips"
    const val FILE = "c1_hoeren_umgang_clips.json"

    fun load(context: Context?): Result<HoerenUmgangClips> {
        if (context == null) return Result.failure(IllegalStateException("no context"))
        return runCatching {
            val raw = context.assets.open(FILE).bufferedReader().use { it.readText() }
            parse(JSONObject(raw), emptySet())
        }.onFailure { runCatching { Log.w(TAG, "$FILE unusable: ${it.message}") } }
    }

    /**
     * @param catalogueIds ids of the shipped podcast catalogue entries, so clips pointing nowhere are
     * refused. Tests pass the real set; app wiring should pass PodcastCatalogue entry ids.
     */
    fun parse(root: JSONObject, catalogueIds: Set<String>): HoerenUmgangClips {
        val skipped = mutableListOf<String>()
        val clips = mutableListOf<HoerenUmgangClip>()
        val arr = root.optJSONArray("clips")
        if (arr != null) for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            runCatching { parseClip(o, catalogueIds, clips.map { it.id }.toSet()) }
                .onSuccess { clips += it }
                .onFailure { skipped += "${o.optString("id", "?")}: ${it.message}" }
        }
        skipped.forEach { runCatching { Log.w(TAG, "skipped $it") } }
        return HoerenUmgangClips(root.optString("noticeDe"), root.optString("reviewStatus"), clips, skipped)
    }

    private fun JSONObject.optNonBlank(key: String): String? =
        if (isNull(key)) null else optString(key).trim().takeIf { it.isNotEmpty() }

    private fun parseClip(o: JSONObject, catalogueIds: Set<String>, seenIds: Set<String>): HoerenUmgangClip {
        val id = o.getString("id").trim()
        require(id.isNotEmpty()) { "empty id" }
        require(id !in seenIds) { "duplicate id" }
        val catId = o.getString("catalogueEntryId").trim()
        if (catalogueIds.isNotEmpty()) require(catId in catalogueIds) { "unknown catalogue entry $catId" }
        val audioUrl = o.getString("audioUrl")
        require(audioUrl.startsWith("https://")) { "audioUrl must be https" }
        val startSec = o.optInt("startSec", -1)
        val durationSec = o.optInt("durationSec", -1)
        require(durationSec in 30..300) { "durationSec must be a 30 to 300 second excerpt" }
        require(startSec in 0..(Int.MAX_VALUE / 1000 - durationSec)) { "startSec out of range" }
        require(!o.has("transcriptDe")) { "publisher transcripts may not be bundled" }
        val focus = o.optNonBlank("focusDe") ?: error("focusDe missing")
        val eLabel = o.optNonBlank("exerciseLabelDe") ?: error("exerciseLabelDe missing")
        require(eLabel.contains("nicht von Menschen")) { "exercises must carry the not-human-reviewed label" }
        val ex = o.getJSONObject("exercises")
        val mc = ex.optJSONArray("mc")?.let { a ->
            (0 until a.length()).mapNotNull { a.optJSONObject(it) }.map { q ->
                val opts = q.getJSONArray("options")
                val options = (0 until opts.length()).map { opts.getString(it).trim() }
                require(options.size == 4 && options.none { it.isEmpty() } && options.toSet().size == 4) { "mc needs 4 distinct options" }
                val ci = q.optInt("correctIndex", -1)
                require(ci in 0..3) { "mc correctIndex out of range" }
                require(q.optString("explanationDe").trim().length > 10) { "mc needs a real explanation" }
                HoerenClipExerciseMc(
                    q.getString("id").trim().also { require(it.isNotEmpty()) { "empty mc id" } },
                    q.getString("questionDe").trim().also { require(it.isNotEmpty()) { "empty mc question" } },
                    options, ci, q.getString("explanationDe").trim()
                )
            }
        }.orEmpty()
        val reg = ex.optJSONArray("register")?.let { a ->
            (0 until a.length()).mapNotNull { a.optJSONObject(it) }.map { q ->
                HoerenClipExerciseRegister(
                    q.getString("id").trim().also { require(it.isNotEmpty()) { "empty register id" } },
                    q.getString("questionDe").trim().also { require(it.isNotEmpty()) { "empty register question" } },
                    q.getString("answerDe").trim().also { require(it.isNotEmpty()) { "empty register answer" } },
                    q.getString("explanationDe").trim().also { require(it.isNotEmpty()) { "empty register explanation" } }
                )
            }
        }.orEmpty()
        val voc = ex.optJSONArray("vocab")?.let { a ->
            (0 until a.length()).mapNotNull { a.optJSONObject(it) }.map { v ->
                HoerenClipVocab(
                    v.getString("id").trim().also { require(it.isNotEmpty()) { "empty vocab id" } },
                    v.getString("expression").trim().also { require(it.isNotEmpty()) { "empty expression" } },
                    v.getString("contextDe").trim().also { require(it.isNotEmpty()) { "empty contextDe" } },
                    v.getString("explanationDe").trim().also { require(it.isNotEmpty()) { "empty vocab explanation" } },
                    v.getString("formalEquivalentDe").trim().also { require(it.isNotEmpty()) { "empty formal equivalent" } },
                    v.getString("exampleDe").trim().also { require(it.isNotEmpty()) { "empty example" } }
                )
            }
        }.orEmpty()
        require(mc.isNotEmpty() && reg.isNotEmpty() && voc.isNotEmpty()) { "a clip needs mc, register and vocab exercises" }
        val exerciseIds = mc.map { it.id } + reg.map { it.id } + voc.map { it.id }
        require(exerciseIds.toSet().size == exerciseIds.size) { "duplicate exercise id" }
        return HoerenUmgangClip(
            id = id, catalogueEntryId = catId,
            showId = o.optNonBlank("showId") ?: error("showId missing"),
            titleDe = o.getString("titleDe").trim(),
            publisher = o.optNonBlank("publisher") ?: error("publisher missing"),
            audioUrl = audioUrl, startSec = startSec, durationSec = durationSec,
            licenseName = o.optNonBlank("licenseName") ?: error("licenseName missing"),
            attributionDe = o.optNonBlank("attributionDe") ?: error("attributionDe missing"),
            levelDe = o.optNonBlank("levelDe") ?: "C1",
            focusDe = focus, exerciseLabelDe = eLabel,
            mc = mc, register = reg, vocab = voc
        )
    }
}
