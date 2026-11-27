package com.example.domain.engine

import com.example.audio.PodcastRssClient
import com.example.domain.model.AuthenticListeningMission
import com.example.domain.model.C1ReadingPassage
import java.net.URI
import java.util.Locale

/**
 * Content trust gating (master-spec §2 "No fake links / B1-as-C1 / filler" and the
 * 26 Nov review: "no provenance filter on the selection path").
 *
 * Applied where the session composer builds its content pools, BEFORE selection:
 * any reading passage or listening mission without verified provenance (a real
 * named source and, for listening, either a direct audio URL on an approved
 * publisher host or a registered live-verified feed the player can resolve)
 * never reaches the selection path. The gate fails closed: items whose
 * provenance cannot be established are dropped, not trusted by default.
 */
object ContentTrustGate {

    /** Publisher hosts vetted by the media audits (25/26 Nov). */
    private val trustedAudioHosts = setOf(
        "swr-pd.ard-mcdn.de",
        "podcast-mp3.dradio.de",
        "ondemand-mp3.dradio.de",
        "pdodswr-a.akamaihd.net",
        "radiodownloaddw-a.akamaihd.net",
        "download.deutschlandfunk.de",
        "audio.podigee-cdn.net"
    )

    data class GateReport(
        val passedReading: List<C1ReadingPassage>,
        val passedListening: List<AuthenticListeningMission>,
        val droppedReading: Int,
        val droppedListening: Int,
        val dropReasons: List<String>
    )

    fun gate(
        readingPassages: List<C1ReadingPassage>,
        listeningMissions: List<AuthenticListeningMission>
    ): GateReport {
        val reasons = mutableListOf<String>()

        val passedReading = readingPassages.filter { passage ->
            val ok = passage.source.isNotBlank() &&
                !passage.source.startsWith("http", ignoreCase = true) &&
                passage.text.isNotBlank() &&
                passage.comprehensionTasks.isNotEmpty() &&
                passage.cefrLevel in setOf("B2", "C1", "B2+", "C1+")
            if (!ok) reasons += "reading:" + passage.id
            ok
        }

        val passedListening = listeningMissions.filter { mission ->
            val host = trustedAudioHost(mission.audioUrl)
            // Provenance is a direct vetted-host URL or a registered live-verified
            // feed (PodcastRssClient): the bundled missions stream today's episode
            // from the feed instead of hard-coding a perishable episode URL.
            val audioOk = host != null ||
                mission.podcastFeedId.isNotBlank() && PodcastRssClient.feedForId(mission.podcastFeedId) != null
            // Transcript provenance: AI-generated transcripts never count as
            // authentic episode material (they are synthetic practice, not the
            // real episode's transcript). NONE means "listen without transcript"
            // — an honest alternative when no real transcript exists.
            val transcriptOk = when (mission.transcriptOrigin) {
                "NONE" -> true
                "PUBLISHER" -> mission.transcriptDe.isNotBlank()
                // AI_GENERATED, UNKNOWN, blank, or any unrecognized value:
                // fail closed — never treat unverified provenance as authentic.
                else -> false
            }
            val ok = mission.authenticityVerified &&
                mission.sourceName.isNotBlank() &&
                audioOk &&
                transcriptOk &&
                mission.segmentEndSec > mission.segmentStartSec
            if (!ok) {
                val dropReason = when {
                    mission.transcriptOrigin == "AI_GENERATED" -> "synthetic transcript (AI_GENERATED)"
                    !transcriptOk -> "missing transcript"
                    else -> ""
                }
                reasons += "listening:" + mission.id + "(host=" +
                    (host ?: "invalid") + ",verified=" + mission.authenticityVerified +
                    (if (dropReason.isNotBlank()) ", " + dropReason else "") + ")"
            }
            ok
        }

        return GateReport(
            passedReading = passedReading,
            passedListening = passedListening,
            droppedReading = readingPassages.size - passedReading.size,
            droppedListening = listeningMissions.size - passedListening.size,
            dropReasons = reasons
        )
    }

    /**
     * Accept only an HTTPS URL whose parsed hostname is on the publisher allowlist.
     * URI parsing avoids treating user-info, ports, query strings or malformed
     * authorities as part of a hostname. A trailing DNS root dot and host casing
     * are normalized before the exact allowlist comparison.
     */
    private fun trustedAudioHost(rawUrl: String): String? {
        val uri = runCatching { URI(rawUrl.trim()) }.getOrNull() ?: return null
        if (!uri.isAbsolute || !uri.scheme.equals("https", ignoreCase = true)) return null
        if (uri.rawUserInfo != null || (uri.port != -1 && uri.port != 443)) return null

        val host = uri.host
            ?.trimEnd('.')
            ?.lowercase(Locale.ROOT)
            ?.takeIf { it.isNotBlank() }
            ?: return null

        return host.takeIf { it in trustedAudioHosts }
    }
}
