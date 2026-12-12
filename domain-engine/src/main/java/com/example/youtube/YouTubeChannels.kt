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
        ),
        // 12 Dec 2026 (owner: "way more" informal sources; his weak spot is fast everyday speech). Ids read from each
        // channel page on 12 Dec 2026. UMGANGSSPRACHE = everyday, unscripted or comedy speech; SCHWAEBISCH = Swabian.
        YouTubeChannelSource(
            "yt_dodokay", "UClY8BUrfUgw3q9y8TErw8Ag", "dodokay", "Schwäbische Synchros und Comedy",
            setOf("Kultur", "Baden-Württemberg"), setOf("UMGANGSSPRACHE", "SCHWAEBISCH"), "https://www.youtube.com/@dodokay"
        ),
        YouTubeChannelSource(
            "yt_timundjani", "UCTNPwWujn2Gn0ydM_SAi9xA", "TimundJani", "Schwäbische Comedy aus Ludwigsburg",
            setOf("Kultur", "Baden-Württemberg"), setOf("UMGANGSSPRACHE", "SCHWAEBISCH"), "https://www.youtube.com/@TimundJani"
        ),
        YouTubeChannelSource(
            "yt_vfb", "UCNjHTx_URHNiZvjW-uzIf4Q", "VfB Stuttgart 1893", "Fußball aus Stuttgart: Interviews und Hinter den Kulissen",
            setOf("Sport", "Baden-Württemberg"), setOf("UMGANGSSPRACHE"), "https://www.youtube.com/@vfb"
        ),
        YouTubeChannelSource(
            "yt_kicker", "UCQEHrmmI8kKJ6kAiQdQUjgg", "kicker", "Fußball-Interviews und Analysen",
            setOf("Sport"), setOf("UMGANGSSPRACHE"), "https://www.youtube.com/@kicker"
        ),
        YouTubeChannelSource(
            "yt_sport1", "UCPj_Vtw0hKnhJapQuATBUrA", "SPORT1", "Fußball-Talk (Doppelpass) und Sportnews",
            setOf("Sport"), setOf("UMGANGSSPRACHE"), "https://www.youtube.com/@SPORT1"
        ),
        YouTubeChannelSource(
            "yt_jp_performance", "UC1-VOKyTJrgLiBeiJqzeIUQ", "JP Performance", "Autos und Tuning, Werkstatt-Alltag",
            setOf("Technologie", "Wirtschaft"), setOf("UMGANGSSPRACHE"), "https://www.youtube.com/@jpperformance"
        ),
        YouTubeChannelSource(
            "yt_malmedie", "UCH-6PlcqMPaWuoNdx35Vq3g", "MatthiasMalmedie", "Autotests im lockeren Ton",
            setOf("Technologie", "Wirtschaft"), setOf("UMGANGSSPRACHE"), "https://www.youtube.com/@MatthiasMalmedie"
        ),
        YouTubeChannelSource(
            "yt_ams", "UCLINPbYQ9sy6qc-TqtBeVnw", "auto motor und sport", "Autotests und Messen (Stuttgarter Verlag)",
            setOf("Technologie", "Wirtschaft"), emptySet(), "https://www.youtube.com/@automotorundsport"
        ),
        YouTubeChannelSource(
            "yt_autobild", "UCJrXOOtvmGn4CF7aYaJwuHA", "AUTO BILD", "Autotests, Erlkönige, Crashtests",
            setOf("Technologie", "Wirtschaft"), emptySet(), "https://www.youtube.com/@Autobild"
        ),
        YouTubeChannelSource(
            "yt_hotel_matze", "UCjRo7YkneL44wPDUW-aQoww", "Hotel Matze", "Lange Interviewgespräche",
            setOf("Gesellschaft", "Kultur"), setOf("UMGANGSSPRACHE"), "https://www.youtube.com/@HotelMatze"
        ),
        YouTubeChannelSource(
            "yt_leeroy", "UCDW1yldFKWrfjrr78aP5Nkw", "Leeroy will's wissen!", "Interviews mit Menschen und ihren Geschichten",
            setOf("Gesellschaft"), setOf("UMGANGSSPRACHE"), "https://www.youtube.com/@leeroywillswissen"
        ),
        YouTubeChannelSource(
            "yt_phil_laude", "UCwCpW0IbR0Z2WJryfENq7jw", "Phil Laude", "Comedy und Alltagssketche (Almania)",
            setOf("Kultur", "Gesellschaft"), setOf("UMGANGSSPRACHE"), "https://www.youtube.com/@PhilLaude"
        ),
        YouTubeChannelSource(
            "yt_freshtorge", "UCr3LVdbgOcW4NZEpo0VHnxw", "Freshtorge", "Comedy-Sketche",
            setOf("Kultur"), setOf("UMGANGSSPRACHE"), "https://www.youtube.com/@freshtorge"
        ),
        YouTubeChannelSource(
            "yt_real_life_guys", "UCn0ITRHWS64_zRz5WWeQBkQ", "The Real Life Guys", "Bastelprojekte und Abenteuer",
            setOf("Technologie"), setOf("UMGANGSSPRACHE"), "https://www.youtube.com/@TheRealLifeGuys"
        ),
        YouTubeChannelSource(
            "yt_kliemannsland", "UCLKPfqBGqL4gaEvegb_If0Q", "Kliemannsland", "Selberbauen auf dem Hof",
            setOf("Kultur"), setOf("UMGANGSSPRACHE"), "https://www.youtube.com/@Kliemannsland"
        ),
        YouTubeChannelSource(
            "yt_herr_anwalt", "UCOfQ0nZG7YClwNSaL-xULKQ", "Herr Anwalt", "Recht im Alltag, locker erklärt",
            setOf("Gesellschaft"), setOf("UMGANGSSPRACHE"), "https://www.youtube.com/@HerrAnwalt"
        ),
        YouTubeChannelSource(
            "yt_doktor_whatson", "UCesjlAoEgN_Sz_cKTvKEmmw", "Doktor Whatson", "Wissenschaft und Zukunft",
            setOf("Wissenschaft", "Technologie"), emptySet(), "https://www.youtube.com/@DoktorWhatson"
        ),
        YouTubeChannelSource(
            "yt_maithinkx", "UCyHDQ5C6z1NDmJ4g6SerW8g", "MAITHINK X", "Wissenschaft schnell erklärt · ZDFneo",
            setOf("Wissenschaft", "Gesundheit"), emptySet(), "https://www.youtube.com/@maithinkx"
        )
    )

    /** Channels whose speech is everyday / informal ([tags] UMGANGSSPRACHE). */
    val informal: List<YouTubeChannelSource> get() = channels.filter { "UMGANGSSPRACHE" in it.tags }

    /**
     * The channels whose feeds are read on [epochDay]: [informalSlots] from the informal channels and the rest from the
     * others, each list walked round-robin by day so every channel comes up. With no informal channels all slots rotate
     * over the full list.
     */
    fun dailyPick(epochDay: Int, count: Int = 3, informalSlots: Int = 2): List<YouTubeChannelSource> {
        val inf = informal
        val other = channels.filter { it !in inf }
        if (inf.isEmpty() || other.isEmpty()) return (0 until minOf(count, channels.size)).map { channels[Math.floorMod(epochDay * count + it, channels.size)] }
        val i = minOf(informalSlots, count, inf.size)
        val o = minOf(count - i, other.size)
        return (0 until i).map { inf[Math.floorMod(epochDay * i + it, inf.size)] } +
            (0 until o).map { other[Math.floorMod(epochDay * o + it, other.size)] }
    }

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
