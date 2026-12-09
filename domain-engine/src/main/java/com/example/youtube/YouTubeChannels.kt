package com.example.youtube

/**
 * YouTube channel registry (9 Dec 2026, owner request). Each channel is read through its official public Atom feed
 * (`https://www.youtube.com/feeds/videos.xml?channel_id=...`) and played through the official IFrame embed
 * ([YouTubeEmbed]). Nothing is downloaded, no stream is extracted, no API key is used.
 *
 * Channel ids were resolved from the channel pages on 9 Dec 2026 and each feed was fetched once to confirm the channel title.
 * [topics] use the Profil interest names ([com.example.data.resource.InterestTopics.ALL]) so the daily-session picker can rank by interest;
 * [tags] carry format tags (UMGANGSSPRACHE, SATIRE, ...), same idea as the podcast feed tags.
 */
data class YouTubeChannelSource(
    val id: String,
    val channelId: String,
    val name: String,
    val categoryDe: String,
    val topics: Set<String>,
    val tags: Set<String> = emptySet(),
    val channelUrl: String
) {
    val feedUrl: String get() = YouTubeChannelRegistry.feedUrl(channelId)
}

object YouTubeChannelRegistry {
    fun feedUrl(channelId: String): String = "https://www.youtube.com/feeds/videos.xml?channel_id=$channelId"

    val channels: List<YouTubeChannelSource> = listOf(
        YouTubeChannelSource(
            "yt_easy_german", "UCbxb2fqe9oNgglAoYqsYOtQ", "Easy German", "Straßeninterviews und Alltagsdeutsch",
            setOf("Gesellschaft", "Kultur"), setOf("UMGANGSSPRACHE"), "https://www.youtube.com/@EasyGerman"
        ),
        YouTubeChannelSource(
            "yt_simplicissimus", "UCKGMHVipEvuZudhHD05FOYA", "Simplicissimus", "Erklärvideos und Geschichten",
            setOf("Gesellschaft", "Geschichte"), emptySet(), "https://www.youtube.com/@Simplicissimus"
        ),
        YouTubeChannelSource(
            "yt_mrwissen2go", "UCZHpIFMfoJJ_1QxNGLJTzyA", "MrWissen2go", "Politik und Gesellschaft erklärt",
            setOf("Politik", "Gesellschaft", "Geschichte"), emptySet(), "https://www.youtube.com/@MrWissen2go"
        ),
        YouTubeChannelSource(
            "yt_dinge_erklaert", "UCwRH985XgMYXQ6NxXDo8npw", "Dinge Erklärt – Kurzgesagt", "Wissenschaft in Animation",
            setOf("Wissenschaft", "Technologie"), emptySet(), "https://www.youtube.com/@KurzgesagtDE"
        ),
        YouTubeChannelSource(
            "yt_terra_x_history", "UCA3mpqm67CpJ13YfA8qAnow", "Terra X History", "Geschichte · ZDF",
            setOf("Geschichte", "Wissenschaft"), emptySet(), "https://www.youtube.com/@TerraXHistory"
        ),
        YouTubeChannelSource(
            "yt_terra_x_lesch", "UC5E9-r42JlymhLPnDv2wHuA", "Terra X Lesch & Co", "Wissenschaft · ZDF",
            setOf("Wissenschaft", "Technologie"), emptySet(), "https://www.youtube.com/@TerraXLeschundCo"
        ),
        YouTubeChannelSource(
            "yt_terra_x_nature", "UCP8e6wK18jJNdJpKkeQDlsA", "Terra X Nature", "Natur und Umwelt · ZDF",
            setOf("Umwelt", "Wissenschaft"), emptySet(), "https://www.youtube.com/@TerraX_Nature"
        ),
        YouTubeChannelSource(
            // 9 Dec 2026 (Instinct): the id first registered here belongs to a music channel
            // named "Holzkopf". The owner means "ein Holzkopf" (animated everyday stories),
            // channel id verified against its official Atom feed on 9 Dec 2026.
            "yt_holzkopf", "UC5fXKHt71tdFS4u5hq997pA", "ein Holzkopf", "Animierte Alltagsgeschichten",
            setOf("Gesellschaft", "Kultur"), setOf("UMGANGSSPRACHE"), "https://www.youtube.com/@einHolzkopf"
        ),
        YouTubeChannelSource(
            "yt_heute_show", "UCFqcNI0NaAA21NS9W3ExCRg", "ZDF heute-show", "Politsatire · ZDF",
            setOf("Politik", "Gesellschaft"), setOf("SATIRE"), "https://www.youtube.com/@heuteshow"
        ),
        YouTubeChannelSource(
            "yt_extra3", "UCjhkuC_Pi85wGjnB0I1ydxw", "extra 3", "Satire · NDR",
            setOf("Politik", "Gesellschaft"), setOf("SATIRE"), "https://www.youtube.com/@extra3"
        ),
        YouTubeChannelSource(
            "yt_arte", "UCLLibJTCy3sXjHLVaDimnpQ", "ARTE.tv Deutsch", "Kultur und Dokumentationen",
            setOf("Kultur", "Gesellschaft"), emptySet(), "https://www.youtube.com/@ARTEde"
        )
    )

    /** Entdecken link-outs that now open the in-app channel instead (9 Dec 2026): the channel's own URL plus the ARTE and Terra X catalogue pages. */
    private val resourceAliases = mapOf(
        "https://www.arte.tv/de/" to "yt_arte",
        "https://www.zdf.de/doku-wissen/terra-x-100" to "yt_terra_x_history"
    )

    fun forResourceUrl(url: String): YouTubeChannelSource? {
        val u = url.trim().trimEnd('/').lowercase()
        return channels.firstOrNull { it.channelUrl.trimEnd('/').lowercase() == u }
            ?: resourceAliases.entries.firstOrNull { it.key.trimEnd('/').lowercase() == u }?.let { byId(it.value) }
    }

    fun byId(id: String): YouTubeChannelSource? = channels.firstOrNull { it.id == id }
}
