package com.example.data.resource

/**
 * Interest topics (3 Dec 2026, Instinct). Every feed item carries a topic set: the topics
 * declared on its feed (c1_content_sources.json "topics") plus keyword hits in the title and
 * summary. "Für dich", the Entdecken ranking and the Tagesplan article pick use [matchCount],
 * so a chosen topic selects content instead of nudging a score.
 */
object InterestTopics {
    /** Same seven names as the Profil interest chips. */
    val ALL: List<String> = listOf("Technologie", "Wissenschaft", "Gesellschaft", "Wirtschaft", "Kultur", "Umwelt", "Sport")

    private val keywords: Map<String, List<String>> = mapOf(
        "Technologie" to listOf("technik", "technolog", "digital", "software", "internet", "künstliche intelligenz", "ki-", "roboter", "elektroauto", "batterie", "cyber", "algorithm", "chip", "smartphone", "daten"),
        "Wissenschaft" to listOf("forsch", "studie", "wissenschaft", "physik", "chemie", "biolog", "medizin", "universität", "astronom", "gehirn", "genetik"),
        "Gesellschaft" to listOf("gesellschaft", "bildung", "migration", "rente", "familie", "integration", "protest", "demokratie", "soziale", "wohnen", "gleichberechtigung"),
        "Wirtschaft" to listOf("wirtschaft", "konjunktur", "inflation", "unternehmen", "industrie", "börse", "dax", "export", "arbeitsmarkt", "zoll", "autobauer", "automobil", "haushalt", "steuer"),
        "Kultur" to listOf("kultur", "kunst", "film", "kino", "musik", "theater", "literatur", "buch", "museum", "ausstellung", "festival", "konzert"),
        "Umwelt" to listOf("umwelt", "klima", "energie", "co2", "nachhaltig", "erneuerbar", "artenschutz", "naturschutz", "emission", "windkraft", "solar"),
        "Sport" to listOf("sport", "fußball", "fussball", "bundesliga", "trainer", "meisterschaft", "olympi", "turnier", "tennis", "handball", "formel 1", "spieltag", "wm-", "em-")
    )

    /** Topics of one item: feed-declared topics plus keyword matches in title and summary. */
    fun topicsOf(resource: GermanLearningResource): Set<String> {
        val text = "${resource.title} ${resource.summaryDe}".lowercase()
        val hits = keywords.filter { (_, words) -> words.any { it in text } }.keys
        return resource.topics + hits
    }

    /** Number of the user's selected topics this item belongs to. */
    fun matchCount(resource: GermanLearningResource, selected: Set<String>): Int {
        if (selected.isEmpty()) return 0
        val topics = topicsOf(resource)
        return selected.count { sel -> topics.any { it.equals(sel, ignoreCase = true) } }
    }

    fun matches(resource: GermanLearningResource, selected: Set<String>): Boolean = matchCount(resource, selected) > 0
}
