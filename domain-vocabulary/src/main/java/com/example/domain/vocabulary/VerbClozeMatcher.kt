package com.example.domain.vocabulary

/**
 * Cloze matching for single verbs whose surface form changes (4 Dec 2026, Instinct): separable verbs
 * ("anfangen": "Der Film fängt um acht an."), strong verbs with ablaut ("gehen": "ging", "gegangen")
 * and inseparable-prefix strong verbs ("verstehen": "verstand"). Only the finite or attached verb form
 * is blanked; a separated prefix stays visible as a cue. Null when nothing safe matches, so the caller
 * keeps its previous behaviour. Not covered: imperatives of e/i-changing verbs beyond the listed forms,
 * Konjunktiv II of weak verbs, verbs with a doubled prefix, and ambiguous prefixes (durch-, über-, unter-, hinter-, wider-).
 */
object VerbClozeMatcher {
    data class Match(val range: IntRange, val answer: String)

    private class Strong(val er: String, val pret: String, val pp: String)

    private val strong: Map<String, Strong> = """
beginnen|beginnt|begann|begonnen
gewinnen|gewinnt|gewann|gewonnen
verlieren|verliert|verlor|verloren
empfehlen|empfiehlt|empfahl|empfohlen
gelingen|gelingt|gelang|gelungen
genießen|genießt|genoss|genossen
geschehen|geschieht|geschah|geschehen
vergessen|vergisst|vergaß|vergessen
erschrecken|erschrickt|erschrak|erschrocken
erwerben|erwirbt|erwarb|erworben
bewerben|bewirbt|bewarb|beworben
vermeiden|vermeidet|vermied|vermieden
verzeihen|verzeiht|verzieh|verziehen
befehlen|befiehlt|befahl|befohlen
beißen|beißt|biss|gebissen
biegen|biegt|bog|gebogen
bieten|bietet|bot|geboten
binden|bindet|band|gebunden
bitten|bittet|bat|gebeten
bleiben|bleibt|blieb|geblieben
brechen|bricht|brach|gebrochen
brennen|brennt|brannte|gebrannt
bringen|bringt|brachte|gebracht
denken|denkt|dachte|gedacht
dringen|dringt|drang|gedrungen
essen|isst|aß|gegessen
fahren|fährt|fuhr|gefahren
fallen|fällt|fiel|gefallen
fangen|fängt|fing|gefangen
finden|findet|fand|gefunden
fliegen|fliegt|flog|geflogen
fliehen|flieht|floh|geflohen
fließen|fließt|floss|geflossen
frieren|friert|fror|gefroren
geben|gibt|gab|gegeben
gehen|geht|ging|gegangen
gelten|gilt|galt|gegolten
gießen|gießt|goss|gegossen
gleichen|gleicht|glich|geglichen
gleiten|gleitet|glitt|geglitten
graben|gräbt|grub|gegraben
greifen|greift|griff|gegriffen
halten|hält|hielt|gehalten
hängen|hängt|hing|gehangen
heben|hebt|hob|gehoben
heißen|heißt|hieß|geheißen
helfen|hilft|half|geholfen
kennen|kennt|kannte|gekannt
klingen|klingt|klang|geklungen
kommen|kommt|kam|gekommen
kriechen|kriecht|kroch|gekrochen
laden|lädt|lud|geladen
lassen|lässt|ließ|gelassen
laufen|läuft|lief|gelaufen
leiden|leidet|litt|gelitten
leihen|leiht|lieh|geliehen
lesen|liest|las|gelesen
liegen|liegt|lag|gelegen
lügen|lügt|log|gelogen
messen|misst|maß|gemessen
nehmen|nimmt|nahm|genommen
nennen|nennt|nannte|genannt
raten|rät|riet|geraten
reiben|reibt|rieb|gerieben
reißen|reißt|riss|gerissen
reiten|reitet|ritt|geritten
rennen|rennt|rannte|gerannt
riechen|riecht|roch|gerochen
rufen|ruft|rief|gerufen
scheiden|scheidet|schied|geschieden
scheinen|scheint|schien|geschienen
schieben|schiebt|schob|geschoben
schießen|schießt|schoss|geschossen
schlafen|schläft|schlief|geschlafen
schlagen|schlägt|schlug|geschlagen
schließen|schließt|schloss|geschlossen
schmelzen|schmilzt|schmolz|geschmolzen
schneiden|schneidet|schnitt|geschnitten
schreiben|schreibt|schrieb|geschrieben
schreien|schreit|schrie|geschrien
schweigen|schweigt|schwieg|geschwiegen
schwimmen|schwimmt|schwamm|geschwommen
schwören|schwört|schwor|geschworen
sehen|sieht|sah|gesehen
singen|singt|sang|gesungen
sinken|sinkt|sank|gesunken
sitzen|sitzt|saß|gesessen
sprechen|spricht|sprach|gesprochen
springen|springt|sprang|gesprungen
stehen|steht|stand|gestanden
stehlen|stiehlt|stahl|gestohlen
steigen|steigt|stieg|gestiegen
sterben|stirbt|starb|gestorben
stinken|stinkt|stank|gestunken
stoßen|stößt|stieß|gestoßen
streichen|streicht|strich|gestrichen
streiten|streitet|stritt|gestritten
tragen|trägt|trug|getragen
treffen|trifft|traf|getroffen
treiben|treibt|trieb|getrieben
treten|tritt|trat|getreten
trinken|trinkt|trank|getrunken
tun|tut|tat|getan
wachsen|wächst|wuchs|gewachsen
waschen|wäscht|wusch|gewaschen
weisen|weist|wies|gewiesen
wenden|wendet|wandte|gewandt
werben|wirbt|warb|geworben
werfen|wirft|warf|geworfen
wiegen|wiegt|wog|gewogen
wissen|weiß|wusste|gewusst
ziehen|zieht|zog|gezogen
zwingen|zwingt|zwang|gezwungen
""".trim().lines().associate { line ->
        val p = line.split("|")
        p[0] to Strong(p[1], p[2], p[3])
    }

    private val separable = listOf(
        "zusammen", "entgegen", "gegenüber", "weiter", "zurück", "zurecht", "vorbei", "voraus", "hervor", "heraus",
        "hinaus", "herein", "hinein", "nieder", "vorüber", "empor", "statt", "heim", "fort", "fest", "frei", "teil", "los",
        "weg", "dar", "her", "hin", "ab", "an", "auf", "aus", "bei", "ein", "mit", "nach", "vor", "zu", "um"
    ).sortedByDescending { it.length }

    private val inseparable = listOf("miss", "emp", "ent", "ver", "zer", "be", "er", "ge")

    private fun stemOf(inf: String) = if (inf.endsWith("en")) inf.dropLast(2) else inf.dropLast(1)

    private fun umlaut(s: String): String? {
        val i = s.indexOfFirst { it == 'a' || it == 'o' || it == 'u' }
        if (i < 0) return null
        if (s[i] == 'a' && i + 1 < s.length && s[i + 1] == 'u') return null
        val m = when (s[i]) { 'a' -> 'ä'; 'o' -> 'ö'; else -> 'ü' }
        return s.replaceRange(i, i + 1, m.toString())
    }

    /** Finite and imperative forms of a strong base verb. */
    private fun strongFinite(inf: String, s: Strong): Set<String> {
        val stem = stemOf(inf)
        val out = mutableSetOf<String>()
        listOf("e", "en", "st", "est", "t", "et", "").forEach { out += stem + it }
        out += s.er; out += s.er + "st"; out += s.er.dropLast(1) + "st"; out += s.er.dropLast(1)
        out += s.pret; out += s.pret + "st"; out += s.pret + "t"
        out += if (s.pret.endsWith("e")) listOf(s.pret + "n", s.pret + "st", s.pret + "t") else listOf(s.pret + "en", s.pret + "est", s.pret + "et")
        for (k in listOfNotNull(s.pret, umlaut(s.pret))) {
            val b = if (k.endsWith("e")) k else k + "e"
            out += listOf(b, b + "n", b.dropLast(1) + "est", b.dropLast(1) + "et", b + "st", b + "t")
        }
        return out.filter { it.length >= 2 }.toSet()
    }

    private fun weakFinite(inf: String): Set<String> {
        val stem = stemOf(inf)
        val out = mutableSetOf<String>()
        listOf("e", "en", "st", "est", "t", "et", "te", "ten", "test", "tet", "").forEach { out += stem + it }
        return out.toSet()
    }

    private fun stripGe(pp: String) = if (pp.startsWith("ge") && pp.length > 4) pp.drop(2) else pp

    /** Forms that stay one word with their prefix, per kind. */
    private class Forms(val detachedFinite: Set<String>, val separablePrefix: String?, val attached: Set<String>)

    private fun formsFor(infRaw: String): Forms? {
        val inf = infRaw.lowercase()
        strong[inf]?.let { return Forms(emptySet(), null, strongFinite(inf, it) + inf + it.pp) }
        for (p in separable) {
            if (!inf.startsWith(p) || inf.length < p.length + 4) continue
            val base = inf.removePrefix(p)
            val s = strong[base]
            if (s != null) {
                val fin = strongFinite(base, s)
                return Forms(fin, p, fin.map { p + it }.toSet() + (p + base) + (p + "zu" + base) + (p + s.pp))
            }
            if (base.endsWith("en") || base.endsWith("ern") || base.endsWith("eln")) {
                val stem = stemOf(base)
                val fin = weakFinite(base)
                val pp = setOf("ge" + stem + "t", "ge" + stem + "et")
                return Forms(fin, p, fin.map { p + it }.toSet() + (p + base) + (p + "zu" + base) + pp.map { p + it })
            }
        }
        for (p in inseparable) {
            if (!inf.startsWith(p) || inf.length < p.length + 4) continue
            val base = inf.removePrefix(p)
            val s = strong[base] ?: continue
            val fin = strongFinite(base, s).map { p + it }.toSet()
            return Forms(emptySet(), null, fin + inf + (p + stripGe(s.pp)) + (p + "zu" + base).takeIf { false }.let { emptySet<String>() })
        }
        return null
    }

    /** [core] are the expression words after filler removal; only a single lowercase verb token is handled. */
    fun match(core: List<String>, sentence: String): Match? {
        val words = core.filter { !it.startsWith("(") && !it.endsWith(")") }.map { it.trim(',', '.', ';') }
        val verb = words.singleOrNull() ?: return null
        if (verb.length < 5 || !verb[0].isLowerCase() || !(verb.endsWith("en") || verb.endsWith("ern") || verb.endsWith("eln") || verb.endsWith("un"))) return null
        val forms = formsFor(verb) ?: return null
        val tokens = Regex("[\\p{L}]+").findAll(sentence).toList()
        for ((i, t) in tokens.withIndex()) {
            val w = t.value.lowercase()
            if (w in forms.attached) return Match(t.range, t.value)
            if (forms.separablePrefix != null && w in forms.detachedFinite) {
                if (tokens.drop(i + 1).any { it.value.equals(forms.separablePrefix, ignoreCase = true) }) return Match(t.range, t.value)
            }
        }
        return null
    }
}
