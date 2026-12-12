package com.example.data.resource

/**
 * Interest topics (3 Dec 2026, Instinct). Every feed item carries a topic set: the topics
 * declared on its feed (c1_content_sources.json "topics") plus keyword hits in the title and
 * summary. "Für dich", the Entdecken ranking and the Tagesplan article pick use [matchCount],
 * so a chosen topic selects content instead of nudging a score.
 */
object InterestTopics {
    /** Same names as the Profil interest chips (10 Dec 2026: Politik, Geschichte and Gesundheit added once each had at least nine feeds). */
    val ALL: List<String> = listOf("Technologie", "Wissenschaft", "Gesellschaft", "Wirtschaft", "Kultur", "Umwelt", "Sport", "Politik", "Geschichte", "Gesundheit", "Baden-Württemberg")

    private val keywords: Map<String, List<String>> = mapOf(
        "Technologie" to listOf("technik", "technolog", "digital", "software", "internet", "künstliche intelligenz", "ki-", "roboter", "elektroauto", "batterie", "cyber", "algorithm", "chip", "smartphone", "daten"),
        "Wissenschaft" to listOf("forsch", "studie", "wissenschaft", "physik", "chemie", "biolog", "medizin", "universität", "astronom", "gehirn", "genetik"),
        "Gesellschaft" to listOf("gesellschaft", "bildung", "migration", "rente", "familie", "integration", "protest", "demokratie", "soziale", "wohnen", "gleichberechtigung"),
        "Wirtschaft" to listOf("wirtschaft", "konjunktur", "inflation", "unternehmen", "industrie", "börse", "dax", "export", "arbeitsmarkt", "zoll", "autobauer", "automobil", "haushalt", "steuer"),
        "Kultur" to listOf("kultur", "kunst", "film", "kino", "musik", "theater", "literatur", "buch", "museum", "ausstellung", "festival", "konzert"),
        "Umwelt" to listOf("umwelt", "klima", "energie", "co2", "nachhaltig", "erneuerbar", "artenschutz", "naturschutz", "emission", "windkraft", "solar"),
        "Sport" to listOf("sport", "fußball", "fussball", "bundesliga", "trainer", "meisterschaft", "olympi", "turnier", "tennis", "handball", "formel 1", "spieltag", "wm-", "em-"),
        "Politik" to listOf("politik", "bundestag", "bundesregierung", "kanzler", "wahl", "koalition", "partei", "eu-", "europäische union", "außenpolitik", "ministerium", "parlament"),
        "Geschichte" to listOf("geschichte", "historisch", "weltkrieg", "mittelalter", "antike", "jahrhundert", "ddr", "kaiserreich", "nationalsozial", "revolution", "archiv"),
        "Gesundheit" to listOf("gesundheit", "medizin", "krankheit", "therapie", "arzt", "klinik", "ernährung", "schlaf", "psycholog", "impf", "pflege", "krebs"),
        // Home region (12 Dec 2026, owner lives in Stuttgart): Stuttgart and Baden-Württemberg news, Swabian life and dialect.
        "Baden-Württemberg" to listOf(
            "stuttgart", "schwäb", "baden-württemberg", "württemberg", "vfb", "kehrwoche", "spätzle",
            "esslingen", "ludwigsburg", "böblingen", "tübingen", "reutlingen", "heilbronn", "in ulm", "karlsruhe", "mannheim",
            "heidelberg", "freiburg", "konstanz", "pforzheim", "schwäbische alb", "neckar", "bodensee", "landtag in stuttgart"
        )
    )

    /** Topics of one item: feed-declared topics plus keyword matches in title and summary. */
    fun topicsOf(resource: GermanLearningResource): Set<String> {
        val text = "${resource.title} ${resource.summaryDe}".lowercase()
        val hits = keywords.filter { (_, words) -> words.any { it in text } }.keys
        return resource.topics + hits
    }

    /** Topics found in free text (title, source name, text start); used for items that are not a [GermanLearningResource]. */
    fun topicsOfText(vararg parts: String): Set<String> {
        val text = parts.joinToString(" ").take(2000).lowercase()
        return keywords.filter { (_, words) -> words.any { it in text } }.keys
    }

    /** Every [VARIETY_PERIOD]-th rotation ignores interests, so C1 breadth never narrows to the chosen chips only. */
    const val VARIETY_PERIOD = 4

    /**
     * Candidates that fit one of [selected] when there are any and today is not a variety day; otherwise [items] unchanged.
     * Order is kept, so the caller's own ranking (level fit, recency) still decides within the preferred group.
     */
    fun <T> preferMatching(items: List<T>, selected: Set<String>, rotation: Int, topicsOf: (T) -> Set<String>): List<T> {
        if (selected.isEmpty() || Math.floorMod(rotation, VARIETY_PERIOD) == 0) return items
        val matching = items.filter { item -> topicsOf(item).any { t -> selected.any { it.equals(t, ignoreCase = true) } } }
        return if (matching.isEmpty()) items else matching
    }

    /** Number of the user's selected topics this item belongs to. */
    fun matchCount(resource: GermanLearningResource, selected: Set<String>): Int {
        if (selected.isEmpty()) return 0
        val topics = topicsOf(resource)
        return selected.count { sel -> topics.any { it.equals(sel, ignoreCase = true) } }
    }

    fun matches(resource: GermanLearningResource, selected: Set<String>): Boolean = matchCount(resource, selected) > 0
}
