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
            websiteUrl = "https://www.tagesschau.de/tagesthemen/podcast-tt-video-100.html", tags = setOf("NACHRICHTEN", "POLITIK"), video = true
        ),
        PodcastFeedSpec(
            id = "video_heute_journal", name = "heute journal", categoryDe = "Nachrichtenmagazin · ZDF",
            rssUrl = "https://www.zdf.de/rss/podcast/video/zdf/nachrichten/heute-journal",
            websiteUrl = "https://www.zdf.de/nachrichten/heute-journal", tags = setOf("NACHRICHTEN", "POLITIK"), video = true
        ),
        PodcastFeedSpec(
            id = "video_swr_aktuell_bw", name = "SWR Aktuell Baden-Württemberg", categoryDe = "Regionalnachrichten · SWR",
            rssUrl = "https://www.swr.de/~podcast/swraktuell/baden-wuerttemberg/swr-aktuell-bw-podcast-100.xml",
            websiteUrl = "https://www.swr.de/swraktuell/baden-wuerttemberg/swr-aktuell-bw-podcast-100.html", tags = setOf("NACHRICHTEN"), video = true
        ),
        PodcastFeedSpec(
            id = "video_panorama", name = "Panorama", categoryDe = "Politikmagazin · Das Erste (NDR)",
            rssUrl = "https://www.ndr.de/podcast/panorama286.xml",
            websiteUrl = "https://www.ndr.de/fernsehen/sendungen/panorama/podcast", tags = setOf("POLITIK", "GESELLSCHAFT"), video = true
        ),
        PodcastFeedSpec(
            id = "video_terra_x_lesch", name = "Terra X Lesch & Co", categoryDe = "Wissenschaft · ZDF",
            rssUrl = "https://www.zdf.de/rss/podcast/video/zdf/dokumentation/terra-x/lesch-und-co",
            websiteUrl = "https://www.zdf.de/dokumentation/terra-x", tags = setOf("WISSEN"), video = true
        ),
        PodcastFeedSpec(
            id = "video_dw_video_thema", name = "Video-Thema (DW Deutsch lernen)", categoryDe = "Lernvideo mit Untertiteln · Deutsche Welle",
            rssUrl = "https://rss.dw.com/xml/DKpodcast_videothema_de",
            websiteUrl = "https://www.dw.com/videothema", tags = setOf("GESELLSCHAFT"), video = true
        ),
        PodcastFeedSpec(
            id = "video_extra3", name = "extra 3", categoryDe = "Satire · NDR",
            rssUrl = "https://www.ndr.de/podcast/extradrei196.xml",
            websiteUrl = "https://www.ndr.de/fernsehen/sendungen/extra_3/", tags = setOf("POLITIK", "UNTERHALTUNG"), video = true
        )
    )

    /** Media hosts the feeds served their video files from on 8 Dec 2026. */
    val mediaHosts: Set<String> = setOf(
        "tagesschau-progressive.ard-mcdn.de", "podfileszdf-a.akamaihd.net", "swr-dl.ard-mcdn.de",
        "ndr-progressive.ard-mcdn.de", "tvdownloaddw-a.akamaihd.net"
    )
}
