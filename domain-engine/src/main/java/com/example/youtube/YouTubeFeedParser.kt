package com.example.youtube

/** One video of a channel feed. [published] is the ISO-8601 string from the feed. */
data class YouTubeVideoItem(
    val videoId: String,
    val channelId: String,
    val channelName: String,
    val title: String,
    val published: String,
    val thumbnailUrl: String?,
    val description: String,
    /** The feed links Shorts as /shorts/ID. Shorts are vertical clips; the daily session skips them. */
    val isShort: Boolean
)

/** Parser for the official channel Atom feed. Tolerant: a broken entry is skipped, a feed without entries yields an empty list. */
object YouTubeFeedParser {
    private val ENTRY = Regex("<entry>(.*?)</entry>", RegexOption.DOT_MATCHES_ALL)
    private fun tag(block: String, name: String): String? =
        Regex("<$name(?:\\s[^>]*)?>(.*?)</$name>", RegexOption.DOT_MATCHES_ALL).find(block)?.groupValues?.get(1)?.let(::decode)

    private fun decode(raw: String): String = raw.trim()
        .replace("<![CDATA[", "").replace("]]>", "")
        .replace("&lt;", "<").replace("&gt;", ">").replace("&quot;", "\"").replace("&apos;", "'").replace("&#39;", "'")
        .replace("&amp;", "&")

    /** `yt:channelId` in the feed header omits the "UC" prefix; entries carry the full id. */
    fun parse(xml: String, fallbackChannelId: String = ""): List<YouTubeVideoItem> =
        ENTRY.findAll(xml).mapNotNull { m ->
            val b = m.groupValues[1]
            val id = tag(b, "yt:videoId")?.takeIf(YouTubeEmbed::isValidId) ?: return@mapNotNull null
            val title = tag(b, "title")?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
            val href = Regex("<link rel=\"alternate\" href=\"([^\"]+)\"").find(b)?.groupValues?.get(1).orEmpty()
            YouTubeVideoItem(
                videoId = id,
                channelId = tag(b, "yt:channelId")?.let { if (it.startsWith("UC")) it else "UC$it" } ?: fallbackChannelId,
                channelName = Regex("<author>.*?<name>(.*?)</name>", RegexOption.DOT_MATCHES_ALL).find(b)?.groupValues?.get(1)?.let(::decode).orEmpty(),
                title = title,
                published = tag(b, "published").orEmpty(),
                thumbnailUrl = Regex("<media:thumbnail url=\"([^\"]+)\"").find(b)?.groupValues?.get(1)?.takeIf { it.startsWith("https://") },
                description = tag(b, "media:description").orEmpty().take(600),
                isShort = "/shorts/" in href
            )
        }.toList()
}
