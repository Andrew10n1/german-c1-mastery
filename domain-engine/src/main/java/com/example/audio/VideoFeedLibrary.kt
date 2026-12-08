package com.example.audio

/**
 * Video feeds (8 Dec 2026): publisher RSS feeds whose episodes are direct MP4 files. Each feed was fetched on 8 Dec 2026 and had
 * German-language items with `<enclosure type="video/mp4">` on a host that [com.example.domain.engine.VideoSourcePolicy] permits
 * (checked by `VideoFeedParsingTest`). Titles and videos come from the publisher at play time; nothing is copied into the app.
 */
object VideoFeedLibrary {
    val feeds: List<PodcastFeedSpec> = listOf(
        PodcastFeedSpec(
            id = "video_tagesschau_100s", name = "tagesschau in 100 Sekunden", categoryDe = "Nachrichten · ARD-aktuell",
            rssUrl = "https://www.tagesschau.de/multimedia/sendung/tagesschau_in_100_sekunden/podcast-ts100-video-100~podcast.xml",
            websiteUrl = "https://www.tagesschau.de/multimedia/sendung/tagesschau_in_100_sekunden", tags = setOf("NACHRICHTEN"), video = true
        ),
        PodcastFeedSpec(
            id = "video_tagesschau_20uhr", name = "tagesschau (20 Uhr)", categoryDe = "Nachrichten · ARD-aktuell",
            rssUrl = "https://www.tagesschau.de/multimedia/sendung/tagesschau_20_uhr/podcast-ts2000-video-100~podcast.xml",
            websiteUrl = "https://www.tagesschau.de/multimedia/sendung/tagesschau_20_uhr", tags = setOf("NACHRICHTEN"), video = true
        ),
        PodcastFeedSpec(
            id = "video_tagesthemen", name = "tagesthemen", categoryDe = "Nachrichtenmagazin · ARD-aktuell",
            rssUrl = "https://www.tagesschau.de/multimedia/sendung/tagesthemen/podcast-tt-video-100~podcast.xml",
            websiteUrl = "https://www.tagesschau.de/multimedia/sendung/tagesthemen", tags = setOf("NACHRICHTEN", "POLITIK"), video = true
        )
    )

    /** Media hosts the feeds served their video files from on 8 Dec 2026. */
    val mediaHosts: Set<String> = setOf("tagesschau-progressive.ard-mcdn.de")
}
