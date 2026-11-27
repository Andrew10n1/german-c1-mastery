package com.example.domain.engine

import com.example.audio.PublishedTranscript
import com.example.audio.PodcastTranscriptRepository
import com.example.domain.model.C1SkillDomain
import org.json.JSONObject

/**
 * Tier-1 video ingestion: captions are fetched and reviewed at curation time,
 * never scraped from the player at runtime. A video resource arrives through
 * the live feed with metadata only; the curated bank attaches its caption track
 * afterwards, in two states:
 *
 *  - auto_transcript: the raw auto-generated track, fetched by the curation
 *    script. NEVER served for study — raw auto-captions teach C1 learners the
 *    transcriber's errors (our quality edge over LinguaCap-style consumers).
 *  - reviewed_transcript: a human-checked track, embedded verbatim in the bank.
 *    Only this state is served for tap-to-practice study.
 *
 * No transcript text is invented here: an entry without a reviewed track
 * reports honestly why it is not served.
 */
object VideoTranscriptIngestion {

    enum class ReviewState(val id: String, val badgeDe: String) {
        METADATA_ONLY("metadata_only", "Noch kein Untertiteltrack kuratiert"),
        AUTO_FETCHED("auto_transcript", "Automatisch erzeugt – ungeprüft"),
        REVIEWED("reviewed_transcript", "Redaktionell geprüft");

        companion object {
            fun fromId(raw: String?): ReviewState =
                entries.find { it.id.equals(raw?.trim(), ignoreCase = true) } ?: METADATA_ONLY
        }
    }

    data class CuratedVideoEntry(
        val videoId: String,
        val titleDe: String,
        val sourceName: String,
        val pageUrl: String,
        val review: ReviewState,
        val relatedSkills: Set<C1SkillDomain>,
        val noticeDe: String?,
        val captionTrackUrl: String?,
        val transcriptVtt: String?,
        /** Optional permitted direct media URL for native playback; null when only a page exists. */
        val directVideoUrl: String? = null
    ) {
        companion object {
            fun fromJson(o: JSONObject): CuratedVideoEntry = CuratedVideoEntry(
                videoId = o.getString("videoId"),
                titleDe = o.getString("titleDe"),
                sourceName = o.getString("sourceName"),
                pageUrl = o.getString("pageUrl"),
                review = ReviewState.fromId(o.optString("review", "metadata_only")),
                relatedSkills = o.optJSONArray("relatedSkills")?.let { array ->
                    (0 until array.length()).mapNotNull { C1SkillDomain.fromId(array.optString(it)) }.toSet()
                } ?: emptySet(),
                noticeDe = if (o.isNull("noticeDe")) null
                    else o.optString("noticeDe").takeIf { it.isNotBlank() },
                captionTrackUrl = if (o.isNull("captionTrackUrl")) null
                    else o.optString("captionTrackUrl").takeIf { it.isNotBlank() },
                transcriptVtt = if (o.isNull("transcriptVtt")) null
                    else o.optString("transcriptVtt").takeIf { it.isNotBlank() },
                directVideoUrl = if (o.isNull("directVideoUrl")) null
                    else o.optString("directVideoUrl").takeIf { it.isNotBlank() }
            )
        }
    }

    data class VideoStudyTranscript(
        val entry: CuratedVideoEntry,
        val transcript: PublishedTranscript
    ) {
        val provenance: String = "REVIEWED_VIDEO_TRANSCRIPT"
        val badgeDe: String = ReviewState.REVIEWED.badgeDe
    }

    sealed interface StudyOutcome {
        data class Served(val study: VideoStudyTranscript) : StudyOutcome
        data class NotServed(val reasonDe: String, val review: ReviewState) : StudyOutcome
    }

    /** Canonical form for matching a live feed resource URL to a curated entry. */
    fun normalizeUrl(url: String): String = url.trim()
        .substringBefore('#')
        .substringBefore('?')
        .trimEnd('/')
        .lowercase()

    fun matchEntry(entries: List<CuratedVideoEntry>, resourceUrl: String): CuratedVideoEntry? {
        val target = normalizeUrl(resourceUrl)
        return entries.find { normalizeUrl(it.pageUrl) == target }
    }

    /**
     * The review gate: only a reviewed track becomes study content. The
     * declared review state and the presence of an actual track must agree —
     * a reviewed entry with a missing/unreadable track reports a failure
     * instead of falling back to auto text.
     */
    fun serveForStudy(entry: CuratedVideoEntry): StudyOutcome = when (entry.review) {
        ReviewState.METADATA_ONLY -> StudyOutcome.NotServed(
            entry.noticeDe
                ?: "Für dieses Video ist noch kein Untertiteltrack kuratiert. Nutze die Lernkarte und den Originalton.",
            entry.review
        )
        ReviewState.AUTO_FETCHED -> StudyOutcome.NotServed(
            "Automatisch erzeugte Untertitel werden erst nach redaktioneller Prüfung freigeschaltet – ungeprüfte Auto-Untertitel würden Abschriftenfehler zum Lernstoff machen.",
            entry.review
        )
        ReviewState.REVIEWED -> {
            val raw = entry.transcriptVtt?.takeIf { it.isNotBlank() }
            if (raw == null) StudyOutcome.NotServed(
                "Als geprüft markiert, aber der Transkripttext fehlt in dieser Version – bitte zurückmelden.",
                entry.review
            )
            else try {
                val mime = if ("-->" in raw) "text/vtt" else "text/plain"
                StudyOutcome.Served(
                    VideoStudyTranscript(
                        entry,
                        PodcastTranscriptRepository.parse(raw, mime, entry.captionTrackUrl ?: entry.pageUrl)
                    )
                )
            } catch (cancelled: kotlinx.coroutines.CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                StudyOutcome.NotServed(
                    "Geprüftes Transkript konnte nicht gelesen werden: ${error.message ?: "Unbekannter Fehler"}.",
                    entry.review
                )
            }
        }
    }
}
