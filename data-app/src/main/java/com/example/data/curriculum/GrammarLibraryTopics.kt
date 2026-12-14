package com.example.data.curriculum

import com.example.domain.engine.GrammarPatternCatalog
import com.example.domain.errorjournal.MistakeCategory

/** A free, human-written reference page for a topic (opened in the browser, nothing is copied). */
data class GrammarReference(val label: String, val url: String)

/**
 * One topic of the grammar library (12 Dec 2026, owner wave 4). A topic groups catalogue patterns (whose real bank
 * sentences become the examples) and is what a mistake opens.
 *
 * [explanationDe] is a short explanation drafted by a model and shown with the "modellgeschätzt" label (owner rule 1);
 * the examples are real sentences and the [reference] is a human-written page.
 */
data class GrammarLibraryTopic(
    val id: String,
    val titleDe: String,
    val explanationDe: String,
    /** Catalogue pattern ids ([GrammarPatternCatalog]) whose real sentences illustrate the topic. */
    val patternIds: List<String> = emptyList(),
    /** Fehler-Journal categories that open this topic when no catalogued pattern matches the mistake. */
    val journalCategories: Set<MistakeCategory> = emptySet(),
    /** Mistake-ledger archetype ids (ErrorArchetype.id) that open this topic. */
    val archetypeIds: Set<String> = emptySet(),
    val reference: GrammarReference? = null
)

/** A library topic with up to [GrammarLibraryTopics.MAX_EXAMPLES] real sentences. */
data class GrammarTopicEntry(val topic: GrammarLibraryTopic, val examples: List<GrammarLibraryExample>)

/**
 * The short grammar library: the topics Andrés's mistakes actually fall into (verb position and adjective endings
 * first, see the learner profile), every catalogue pattern inside exactly one topic. Pure and deterministic.
 */
object GrammarLibraryTopics {
    const val MAX_EXAMPLES = 3

    /** Shown under every explanation. */
    const val EXPLANATION_LABEL = "Erklärung modellgeschätzt: von einem Modell verfasst, nicht von Menschen geprüft."
    const val EXAMPLE_LABEL = "Echter Satz"

    private const val UMICH = "https://sites.lsa.umich.edu/german-resources/grammatik/"
    private fun umich(slug: String, label: String) = GrammarReference("$label (University of Michigan, englisch)", "$UMICH$slug/")

    val all: List<GrammarLibraryTopic> = listOf(
        GrammarLibraryTopic(
            id = "verbstellung",
            titleDe = "Verbstellung: Hauptsatz und Nebensatz",
            explanationDe = "Im Hauptsatz steht das konjugierte Verb an zweiter Stelle, auch wenn etwas anderes als das Subjekt " +
                "vorne steht: „Morgen fahre ich nach Ulm.“ Im Nebensatz mit weil, dass, obwohl, wenn oder nachdem rückt es " +
                "ans Ende: „…, weil ich morgen nach Ulm fahre.“ Steht der Nebensatz vorne, folgt sofort das Verb des Hauptsatzes: " +
                "„Weil es regnet, bleiben wir drin.“",
            patternIds = listOf("konnektor_kausal", "konnektor_konzessiv", "konnektor_temporal"),
            journalCategories = setOf(MistakeCategory.WORD_ORDER),
            archetypeIds = setOf("WORD_ORDER_KLAMMER"),
            reference = umich("wortstellung", "Word Order")
        ),
        GrammarLibraryTopic(
            id = "adjektivendungen",
            titleDe = "Adjektivendungen",
            explanationDe = "Die Endung zeigt Genus, Kasus und Numerus, wenn der Artikel es nicht schon tut. Nach der/die/das " +
                "reicht meist -e oder -en („der neue Kollege, mit dem neuen Kollegen“). Nach ein/kein/mein ohne Endung trägt das " +
                "Adjektiv das Signal („ein neuer Kollege, ein neues Auto“). Ohne Artikel nimmt es die Artikelendung („mit gutem Grund“).",
            patternIds = listOf("partizipialattribut", "adjektivendung"),
            journalCategories = setOf(MistakeCategory.CASE_ENDING),
            archetypeIds = setOf("PARTICIPLE_AGREEMENT"),
            reference = umich("adjektivendungen", "Adjective Endings")
        ),
        GrammarLibraryTopic(
            id = "kasus_praeposition",
            titleDe = "Kasus nach Präpositionen",
            explanationDe = "Manche Präpositionen legen den Kasus fest: mit, nach, bei, seit, von, zu, aus immer Dativ " +
                "(„mit dem Team“); durch, für, gegen, ohne, um immer Akkusativ. In, an, auf, über, unter, vor, hinter, neben, " +
                "zwischen: Wohin? Akkusativ, Wo? Dativ. Im formellen Text verlangen wegen, trotz, aufgrund, infolge den Genitiv.",
            patternIds = listOf("praep_dativ", "praep_genitiv"),
            archetypeIds = setOf("CASE_GOVERNMENT"),
            reference = umich("prepositions", "Prepositions")
        ),
        GrammarLibraryTopic(
            id = "genus_artikel",
            titleDe = "Genus und Artikel",
            explanationDe = "Das Genus lernt man am sichersten mit dem Nomen zusammen. Einige Endungen helfen: -ung, -heit, " +
                "-keit, -schaft, -ion sind feminin, -chen und -lein neutral, -ling und -ismus maskulin. Bei Komposita " +
                "bestimmt das letzte Wort den Artikel: das Auto, aber der Autoschlüssel.",
            journalCategories = setOf(MistakeCategory.GENDER_ARTICLE),
            reference = umich("basic-chart", "Basic Chart: der/das/die")
        ),
        GrammarLibraryTopic(
            id = "verb_praeposition",
            titleDe = "Verben mit Präposition und feste Wendungen",
            explanationDe = "Viele Verben haben eine feste Präposition, die man nicht aus dem Englischen übersetzen kann: " +
                "warten auf, sich freuen auf/über, abhängen von, sich kümmern um. Natürlich klingt man, wenn man die ganze " +
                "Verbindung als Einheit lernt, nicht das Verb allein.",
            journalCategories = setOf(MistakeCategory.WORD_CHOICE),
            archetypeIds = setOf("REGISTER_COLLOCATION"),
            reference = umich("prepositional-verbs", "Prepositional Verbs")
        ),
        GrammarLibraryTopic(
            id = "funktionsverbgefuege",
            titleDe = "Funktionsverbgefüge",
            explanationDe = "Nomen und Verb bilden eine feste Einheit, das Verb trägt kaum eigene Bedeutung: in Betracht ziehen " +
                "(= erwägen), zur Verfügung stellen, Stellung nehmen. Typisch für formelle Texte und Besprechungen; im Gespräch " +
                "reicht oft das einfache Verb.",
            patternIds = listOf("funktionsverbgefuege"),
            reference = GrammarReference("Funktionsverbgefüge (Wikipedia)", "https://de.wikipedia.org/wiki/Funktionsverbgef%C3%BCge")
        ),
        GrammarLibraryTopic(
            id = "umgangssprache",
            titleDe = "Umgangssprache und Register",
            explanationDe = "Gesprochen verschleifen Formen (gehts, haste, aufm) und kleine Partikeln färben den Ton: " +
                "„Das ist halt so“, „Komm doch mal vorbei.“ Unter Kollegen und auf dem Platz klingt das natürlich; in einer " +
                "formellen Mail schreibt man die vollen Formen und lässt die meisten Partikeln weg.",
            patternIds = listOf("umgangssprache_kontraktion", "umgangssprache_partikel", "umgangssprache_wort"),
            journalCategories = setOf(MistakeCategory.REGISTER),
            reference = GrammarReference("Modalpartikel (Wikipedia)", "https://de.wikipedia.org/wiki/Modalpartikel")
        ),
        GrammarLibraryTopic(
            id = "konjunktiv2",
            titleDe = "Konjunktiv II",
            explanationDe = "Für Irreales, Wünsche und höfliche Bitten. Bei sein, haben, den Modalverben und einigen häufigen " +
                "Verben nimmt man die eigene Form (wäre, hätte, könnte, käme), sonst würde + Infinitiv: „Ich würde das anders " +
                "machen.“ Vergangenes: hätte/wäre + Partizip II („Das hätte ich nicht gedacht.“).",
            patternIds = listOf("konjunktiv2"),
            archetypeIds = setOf("MOOD_MODALITY"),
            reference = umich("konjunktiv2", "Subjunctive II")
        ),
        GrammarLibraryTopic(
            id = "passiv",
            titleDe = "Passiv",
            explanationDe = "werden + Partizip II rückt die Handlung in den Vordergrund: „Das Auto wird heute repariert.“ " +
                "Mit Modalverb steht werden am Ende: „Das muss noch geprüft werden.“ Wer handelt, folgt mit von + Dativ, " +
                "wenn es überhaupt wichtig ist.",
            patternIds = listOf("passiv", "passiv_modal"),
            reference = umich("passiv", "Passive")
        ),
        GrammarLibraryTopic(
            id = "konnektoren",
            titleDe = "Konnektoren: Zweck, Art, Folge, Bedingung",
            explanationDe = "damit nennt den Zweck, indem die Art und Weise, sodass die Folge, falls und sofern eine Bedingung. " +
                "Alle leiten einen Nebensatz ein, das Verb steht am Ende: „Ich rufe an, damit du Bescheid weißt.“",
            patternIds = listOf("konnektor_final_modal", "konnektor_konditional"),
            reference = umich("konjunktionen", "Conjunctions")
        ),
        GrammarLibraryTopic(
            id = "adjektiv_adverb",
            titleDe = "Adjektiv als Adverb",
            explanationDe = "Beschreibt ein Adjektiv das Verb, bleibt es ohne Endung: „Er spricht schnell“, nicht „schnelle“. " +
                " Eine Endung bekommt es nur vor einem Nomen.",
            patternIds = listOf("adverbial_endungslos")
        ),
        GrammarLibraryTopic(
            id = "grossschreibung",
            titleDe = "Groß- und Kleinschreibung",
            explanationDe = "Nomen schreibt man groß, auch wenn sie aus Verben oder Adjektiven entstehen: das Lernen, beim " +
                "Fahren, etwas Neues. Die Anrede Sie/Ihr ist groß, du in Mails darf groß oder klein sein.",
            patternIds = listOf("grossschreibung"),
            journalCategories = setOf(MistakeCategory.SPELLING),
            reference = GrammarReference("Groß- und Kleinschreibung (Duden)", "https://www.duden.de/sprachwissen/sprachratgeber/Gross-und-Kleinschreibung")
        )
    )

    fun byId(id: String): GrammarLibraryTopic? = all.firstOrNull { it.id == id }

    /** The topic that holds catalogue pattern [patternId], or null. */
    fun forPattern(patternId: String): GrammarLibraryTopic? = all.firstOrNull { patternId in it.patternIds }

    /**
     * Topic for a Fehler-Journal mistake: the catalogued pattern of the corrected form first (it is the most specific),
     * then the category's default topic. GRAMMAR and PRONUNCIATION have no default.
     */
    fun forJournalMistake(category: MistakeCategory, wrongForm: String, correctForm: String): GrammarLibraryTopic? =
        GrammarPatternCatalog.forMistake(category, wrongForm, correctForm)?.let { forPattern(it.id) }
            ?: all.firstOrNull { category in it.journalCategories }

    /** Topic for a journal category alone (insights rows), or null. */
    fun forJournalCategory(category: MistakeCategory): GrammarLibraryTopic? = all.firstOrNull { category in it.journalCategories }

    /** Topic for a mistake-ledger archetype id, or null. */
    fun forArchetype(archetypeId: String): GrammarLibraryTopic? = all.firstOrNull { archetypeId in it.archetypeIds }

    /** Up to [MAX_EXAMPLES] real sentences, spread over the topic's patterns (round robin, shortest first in each). */
    fun entry(topic: GrammarLibraryTopic, items: List<GrammarClozeItem>): GrammarTopicEntry {
        val perPattern = topic.patternIds.mapNotNull { id ->
            GrammarPatternCatalog.all.firstOrNull { it.id == id }?.let { GrammarLibrary.examples(it, items, MAX_EXAMPLES) }
        }
        val picked = ArrayList<GrammarLibraryExample>()
        var round = 0
        while (picked.size < MAX_EXAMPLES && perPattern.any { round < it.size }) {
            perPattern.forEach { list -> if (round < list.size && picked.size < MAX_EXAMPLES) picked += list[round] }
            round++
        }
        return GrammarTopicEntry(topic, picked.distinctBy { it.sentence })
    }
}
