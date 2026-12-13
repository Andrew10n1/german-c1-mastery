#!/usr/bin/env python3
"""Build the everyday spoken German scenario packs ("Alltagsdeutsch") from the German Wiktionary dump (12 Dec 2026).

Owner direction (12 Dec 2026): everyday spoken German (Umgangssprache) is the core of the app. Andrés works at Mercedes
(plant and office talk), coaches football and lives in Stuttgart; he cannot follow coworkers' fast, idiomatic speech and
speaks in the most basic form. The packs hold real colloquial expressions, idioms, particles and Swabian words, each with
the meaning and example sentences written by Wiktionary editors (CC BY-SA 4.0). No expression, meaning or example is
written here. What this script adds is only sorting: which pack and situation an entry belongs to (from Wiktionary's
own subject labels plus keyword matches in the entry's own text) and which communicative function it serves.

Usage:
  python3 scripts/build_alltag_packs.py --wiktionary dewiktionary-latest-pages-articles.xml.bz2 \
      --ranks app/src/main/assets/de_frequency_ranks.json --out app/src/main/assets/c1_alltag_packs.json
  (--wiktionary also accepts a JSONL of {"t": title, "x": wikitext} German pages, for fast reruns.)
Stdlib only, deterministic.
"""
import argparse
import bz2
import json
import re
import sys
from urllib.parse import quote

LICENCE = "CC BY-SA 4.0"
LICENCE_URL = "https://creativecommons.org/licenses/by-sa/4.0/deed.de"

# Register labels that make a sense everyday spoken German.
SPOKEN = {"ugs.", "umgangssprachlich", "salopp", "Jugendsprache", "jugendsprachlich", "scherzhaft", "scherzh.",
          "Jargon", "Fußballjargon", "Sportjargon", "familiär", "derb", "flapsig", "Umgangssprache", "ugs"}
SWABIAN = {"schwäbisch", "Schwäbisch", "süddeutsch", "Süddeutschland", "südd.", "südwestdeutsch", "Südwestdeutschland",
           "alemannisch", "badisch", "württembergisch"}
# Senses with these labels are out: dated, foreign-regional (owner: no Austrian/Swiss), or not spoken register.
DROP = {"veraltet", "veraltend", "vatd.", "va.", "Bedva.", "tlwva.", "historisch", "hist.", "Österreich", "österr.",
        "österreichisch", "Schweiz", "schweiz.", "schweizerisch", "bairisch", "Bayern", "norddeutsch", "Norddeutschland",
        "gehoben", "geh.", "bildungssprachlich", "bildungsspr.", "DDR", "selten", "vulgär", "vulg.", "Seemannssprache",
        "Jägersprache", "Soldatensprache", "Militär", "Gaunersprache", "Rotwelsch", "abwertend", "abw.", "berlinisch",
        "Berlin", "sächsisch", "Sachsen", "rheinisch", "westfälisch", "Ruhrgebiet", "Kiezdeutsch", "nordd.", "Liechtenstein",
        "Südtirol", "Luxemburg", "Ostdeutschland", "ostmitteldeutsch", "gaunersprachlich", "berlinerisch", "fränkisch", "hessisch", "pfälzisch", "kölsch",
        "plattdeutsch", "niederdeutsch", "mundartlich", "Elsass", "Studentensprache", "Bibel", "biblisch", "dichterisch",
        "poetisch", "Amtssprache", "fachsprachlich", "fachspr.", "Medizin", "Rechtssprache"}
# Expression kinds: Wiktionary part-of-speech headings.
IDIOM_POS = {"Redewendung", "Sprichwort", "Grußformel"}
PARTICLE_TITLES = {"halt", "eben", "doch", "mal", "ja", "schon", "eh", "wohl", "denn", "bloß", "ruhig", "einfach", "gell",
                   "gelle", "ne", "nee", "na", "also", "jetzt", "eigentlich", "überhaupt", "etwa", "auch", "nur", "vielleicht",
                   "sowieso", "irgendwie", "quasi", "echt", "voll", "total", "krass", "genau", "okay", "naja", "gelt"}
# Sexual and slur vocabulary stays out of a daily drill (same list as the Swabian bank).
EXCLUDE = re.compile(r"fotz|penis|hure|schwanz|\bsex|arsch|scheiß|pimmel|vagina|fick|nutte|schlampe|hoden|busen|"
                     r"pisse|kack|titte|wichs|schwul|neger|zigeuner|kanake|spast|behindert|jude|bumsen|vögeln|puff\b|"
                     r"nazi|hitler|suff|besoffen|kotz|furz|rotz|onanie|orgas|geil|kiffen|nackt", re.I)

REGION_TEXT = re.compile(r"berlin|österreich|schweiz|bair|bayer|norddeutsch|wienerisch|sächsisch|rheinisch|veraltet|"
                         r"gaunersprach|soldatensprach|ddr\b|kölsch|hessisch|westfäl|ruhrgebiet", re.I)

PACKS = [
    {"id": "arbeit", "titleDe": "Arbeit: Werk, Büro, Kollegen",
     "situations": [
         {"id": "arbeit_kollegen", "titleDe": "Unter Kollegen"},
         {"id": "arbeit_besprechung", "titleDe": "Besprechung und Projekt"},
         {"id": "arbeit_werk", "titleDe": "Werk, Technik, Auto"},
         {"id": "arbeit_chef", "titleDe": "Chef, Stress, Feierabend"}]},
    {"id": "fussball", "titleDe": "Fußball: Training, Spieltag, Kabine",
     "situations": [
         {"id": "fussball_training", "titleDe": "Training"},
         {"id": "fussball_spieltag", "titleDe": "Spieltag"},
         {"id": "fussball_kabine", "titleDe": "Kabine und Ansprache"},
         {"id": "fussball_eltern", "titleDe": "Eltern und Verein"}]},
    {"id": "alltag", "titleDe": "Alltag: Stuttgart, Freunde, Erledigungen",
     "situations": [
         {"id": "alltag_freunde", "titleDe": "Freunde und Feierabend"},
         {"id": "alltag_einkaufen", "titleDe": "Einkaufen und Geld"},
         {"id": "alltag_amt", "titleDe": "Ämter und Termine"},
         {"id": "alltag_stuttgart", "titleDe": "Stuttgart und Schwäbisch"}]},
]

# Keyword stems matched (case-insensitive, word start) against the entry's own headword, meaning and examples.
SITUATION_KEYS = {
    "fussball_spieltag": r"tor\b|tore\b|toren\b|torwart|torschütz|elfmeter|abseits|schiri|schiedsrichter|stürmer|keeper|"
                         r"halbzeit|anpfiff|abpfiff|flanke|foul|liga\b|bundesliga|tabelle|derby|spieltag|stadion|fans?\b|"
                         r"kicker|kicken|fußball|abstieg|aufstieg|pokal|gegentor|ausgleich|meisterschaft|elf\b|platzverweis|"
                         r"gelbe karte|rote karte|sieg\b|siege\b|unentschieden",
    "fussball_training": r"training|trainier|trainer|kondition|ball\b|bälle|pass\b|pässe|dribbel|mannschaft|spieler|"
                         r"aufwärm|sprint|schuss\b|schießen|abwehr|verteidig|angriff|team\b|teams\b|sport",
    "fussball_kabine": r"kabine|ansprache|motivier|anfeuer|kampfgeist|gewinnen|gewonnen|verlieren|verloren|niederlage|"
                       r"zusammenhalt|kämpfen|einsatz|durchhalten|gas geben|zähne zusammenbeißen",
    "fussball_eltern": r"verein\b|vereins|eltern|jugendmannschaft|nachwuchs|ehrenamt|mitglied",
    "arbeit_werk": r"werk\b|werks|werkstatt|fabrik|maschine|motor|auto\b|autos\b|wagen\b|fahrzeug|technik|schicht\b|"
                   r"schichten|fließband|montage|halle\b|werkzeug|schraub|reparier|panne|getriebe|blech\b|lack\b|"
                   r"vollgas|bremse|reifen|tüv|karre|kiste\b|schrott|mercedes|daimler|benz|ingenieur",
    "arbeit_besprechung": r"besprechung|meeting|sitzung|projekt|plan\b|pläne|planen|planung|termin|vorschlag|diskussion|"
                          r"entscheid|ergebnis|verhandl|argument|präsentation|frist\b|deadline|kunde\b|kunden|auftrag|"
                          r"vertrag|zahlen\b",
    "arbeit_chef": r"chef|vorgesetzt|boss\b|stress|überstunde|feierabend|urlaub|kündig|entlass|gehalt|lohn\b|"
                   r"beförder|arbeitsplatz|firma|betrieb\b|abteilung|bewerb|job\b|jobs\b|maloche|schuften|ackern",
    "arbeit_kollegen": r"kolleg|arbeit|mitarbeiter|büro|kantine|pause\b|tratsch|klatsch|lästern|gerücht|schleim|"
                       r"angeber|faul\b|blaumachen|krankfeiern",
    "alltag_einkaufen": r"geld\b|euro\b|teuer|billig|kaufen|gekauft|einkauf|laden\b|supermarkt|bezahl|preis\b|"
                        r"preise\b|kosten|sparen|pleite|knete|kohle\b|kasse\b|rechnung|schnäppchen|bäcker|markt\b",
    "alltag_amt": r"amt\b|ämter|behörde|antrag|formular|beamte|bürokratie|ausweis|anmeld|stempel|vorschrift|"
                  r"polizei|strafzettel|papierkram",
    "alltag_freunde": r"freund|kumpel|party|feier\b|feiern|kneipe|bier\b|trinken|essen\b|kino\b|wochenende|treffen|"
                      r"quatsch|plauder|spaß|witz|lachen|verabred|nachbar|wetter",
}
SITUATION_ORDER = ["fussball_spieltag", "fussball_kabine", "fussball_training", "fussball_eltern", "arbeit_werk",
                   "arbeit_besprechung", "arbeit_chef", "arbeit_kollegen", "alltag_einkaufen", "alltag_amt", "alltag_freunde"]
SUBJECT_LABELS = {
    "fussball_spieltag": {"Fußball", "Fußballjargon"},
    "fussball_training": {"Sport", "Ballsport", "Sportjargon"},
    "arbeit_werk": {"Technik", "Kfz", "Kfz-Wesen", "Kraftfahrzeugtechnik", "Fahrzeugtechnik", "Straßenverkehr", "Handwerk",
                    "Industrie", "Maschinenbau", "Elektrotechnik"},
    "arbeit_besprechung": {"Wirtschaft", "Handel", "Management", "Arbeitswelt"},
    "alltag_einkaufen": {"Finanzwesen", "Bankwesen", "Gastronomie"},
    "alltag_amt": {"Verwaltung", "Bürokratie"},
}

# Communicative functions for "Was willst du sagen?": keyword stems in the Wiktionary meaning (the plain version).
FUNCTIONS = [
    ("nicht_verstehen", "Etwas nicht verstehen", r"verstehen|begreif|begriff|kapier|unklar|verwirr"),
    ("zustimmen", "Zustimmen", r"zustimm|einverstanden|zustimmung|richtig|bejah|bestätig|recht haben|genau so"),
    ("ablehnen", "Ablehnen, Nein sagen", r"ablehn|verweiger|keinesfalls|auf keinen fall|nicht wollen|nicht bereit|abweis"),
    ("aerger", "Ärger und Frust", r"ärger|wütend|wut|zorn|aufreg|empör|genervt|nerv|frust|sauer|verstimm"),
    ("ueberraschung", "Überraschung", r"überrasch|erstaun|verwunder|unerwartet|staunen|fassungslos"),
    ("erschoepft", "Müde, fertig, krank", r"müde|erschöpf|kraftlos|krank|schlapp|schwach|schlaf"),
    ("stress", "Viel zu tun, Stress, Eile", r"stress|eile|eilig|hetz|beschäftigt|viel arbeit|hart arbeiten|schuften|sich beeil|schnell"),
    ("loben", "Loben und begeistert sein", r"lob|hervorragend|ausgezeichnet|großartig|gelung|begeister|sehr gut|toll|bewunder"),
    ("kritisieren", "Kritisieren, Meinung sagen", r"kritis|tadel|vorwurf|vorwürf|zurechtweis|schimpf|rüge|meinung sagen|beschwer"),
    ("motivieren", "Motivieren, anfeuern", r"ermutig|anfeuer|mut machen|anstreng|durchhalt|einsatz|antreib|aufmunter|motivier"),
    ("scheitern", "Fehler, Pech, Scheitern", r"scheiter|misslingen|misslung|fehler|misserfolg|schiefgeh|versag|pech|verlier|niederlage|kaputt"),
    ("geld", "Geld", r"geld|teuer|billig|bezahl|kosten|spar|pleite|verschwend|reich|arm\b"),
    ("reden", "Reden, Gerede, Tratsch", r"rede|sprech|erzähl|gerede|schwatz|plauder|tratsch|klatsch|lästern|gerücht|schweig"),
    ("uebertreiben", "Lügen, übertreiben, angeben", r"lüg|übertreib|angeb|prahl|täusch|schwindel|betrüg|hochstap"),
    ("angst", "Angst und Sorge", r"angst|fürcht|furcht|sorge|nervös|feige|mut\b"),
    ("schluss", "Aufhören, Schluss machen", r"aufhör|beend|schluss|abbrech|aufgeb|kündig"),
    ("egal", "Egal, kein Interesse", r"egal|gleichgültig|kein interesse|nicht interessier|unwichtig|belanglos"),
    ("dumm", "Dumm, unklug", r"dumm|unklug|töricht|naiv|einfältig|begriffsstutzig|verrückt"),
    ("erfolg", "Erfolg, es klappt", r"erfolg|gelingen|schaffen|klappen|gewinn|sieg|glück"),
    ("aufgeben_warten", "Abwarten, nichts tun", r"abwart|warten|faul|nichts tun|untätig|zögern|aufschieb|bummel"),
]

PARTICLE_LABELS = {"Modalpartikel", "Abtönungspartikel", "Gesprächspartikel", "Partikel", "Antwortpartikel", "Interjektion",
                   "Fokuspartikel", "Gradpartikel"}


def open_pages(path):
    """Yield (title, wikitext) for German pages from a dump (.xml.bz2) or a JSONL cache."""
    if path.endswith(".jsonl"):
        with open(path, encoding="utf-8") as fh:
            for line in fh:
                d = json.loads(line)
                yield d["t"], d["x"]
        return
    from xml.etree.ElementTree import iterparse
    for _, el in iterparse(bz2.open(path), events=("end",)):
        if el.tag.rsplit("}", 1)[-1] != "page":
            continue
        ns = el.find("{*}ns")
        title = el.find("{*}title").text
        rev = el.find("{*}revision")
        text = rev.find("{*}text").text if rev is not None else None
        if ns is not None and ns.text == "0" and text and "({{Sprache|Deutsch}})" in text:
            yield title, text
        el.clear()


def german_section(text):
    m = re.search(r"^== .*\(\{\{Sprache\|Deutsch\}\}\) ==$", text, re.M)
    if not m:
        return None
    rest = text[m.end():]
    n = re.search(r"^== [^=]", rest, re.M)
    return rest[: n.start()] if n else rest


def pos_sections(sec):
    """Yield (pos, body) per part-of-speech heading."""
    parts = re.split(r"^=== (.*) ===$", sec, flags=re.M)
    for i in range(1, len(parts) - 1, 2):
        m = re.search(r"\{\{Wortart\|([^|}]+)\|Deutsch\}\}", parts[i])
        if m:
            yield m.group(1), parts[i + 1]


def block(body, name):
    m = re.search(r"\{\{" + re.escape(name) + r"\}\}\n(.*?)(?:\n\n|\n\{\{|\n=|\Z)", body, re.S)
    return m.group(1) if m else ""


def sense_ids(tag):
    """'[1, 2]' / '[1–3]' / '[2a]' -> set of top-level ints."""
    out = set()
    for part in re.split(r",", tag):
        part = part.strip()
        r = re.match(r"(\d+)\s*[–-]\s*(\d+)", part)
        if r:
            out.update(range(int(r.group(1)), int(r.group(2)) + 1))
            continue
        d = re.match(r"(\d+)", part)
        if d:
            out.add(int(d.group(1)))
    return out


def numbered_lines(blk):
    for line in blk.split("\n"):
        m = re.match(r"^:\[([^\]]+)\]\s*(.*)$", line)
        if m:
            yield sense_ids(m.group(1)), m.group(2)


def labels_of(raw):
    labels = []
    for m in re.finditer(r"\{\{K\|([^}]*)\}\}", raw):
        for p in m.group(1).split("|"):
            if "=" not in p and p.strip():
                labels.append(p.strip())
    for m in re.finditer(r"\{\{([^|}]+)(?:\|:)?\}\}", raw):
        name = m.group(1).strip()
        if name in SPOKEN or name in SWABIAN or name in DROP:
            labels.append(name)
    for m in re.finditer(r"''\[?\[?([^'\]:]+?)\]?\]?:?''", raw[:60]):
        for p in re.split(r",\s*", m.group(1)):
            labels.append(p.strip().rstrip(":"))
    return labels


def clean_wiki(raw):
    s = re.sub(r"<ref[^>]*/>", "", raw)
    s = re.sub(r"<ref.*?</ref>", "", s, flags=re.S)
    s = re.sub(r"<!--.*?-->", "", s, flags=re.S)
    s = re.sub(r"\{\{K\|[^}]*\}\}", "", s)
    s = re.sub(r"\{\{(?:ugs\.|umgangssprachlich|salopp|scherzhaft|übertr\.|übertragen|fig\.)(?:\|:)?\}\}:?", "", s)
    s = re.sub(r"\{\{[^{}]*\}\}", "", s)
    s = re.sub(r"\[\[(?:[^|\]]*\|)?([^\]]+)\]\]", r"\1", s)
    s = s.replace("'''", "").replace("''", "")
    s = re.sub(r"<[^>]+>", "", s)
    s = re.sub(r"\s+", " ", s).strip()
    s = re.sub(r"^[;:,\s]+", "", s)
    return s


def quote_source(raw):
    """Short label of the cited source of a quoted example, from the citation template's own fields."""
    m = re.search(r"\{\{Per-([^|}]+)", raw)
    if m:
        return m.group(1).strip()
    for key in ("Titel", "titel", "Werk", "hrsg", "Hrsg"):
        m = re.search(r"\|\s*" + key + r"\s*=\s*([^|}]+)", raw)
        if m and m.group(1).strip():
            return clean_wiki(m.group(1).strip())[:60]
    return "Beleg in Wiktionary"


def example_of(raw):
    """(text, quoted_source or None) for a usable example line, else None."""
    if "{{Beispiele fehlen" in raw or "{{fehlend" in raw:
        return None
    quoted = None
    if "<ref" in raw:
        quoted = quote_source(raw)
    text = clean_wiki(raw)
    text = text.strip("„“\"").strip()
    no_ref = re.sub(r"<ref.*?</ref>", "", raw, flags=re.S)
    marked = [clean_wiki(m).strip(" .,!?;:") for m in re.findall(r"''([^']+?)''", no_ref)]
    if quoted is None and re.search(r"\{\{|\}\}|https?://", raw):
        return None
    if not (12 <= len(text) <= 170) or not re.search(r"[A-Za-zÄÖÜäöüß]", text):
        return None
    if text.count("[") or text.count("…") > 1:
        return None
    gap = None
    if len(marked) == 1 and re.fullmatch(r"[A-Za-zÄÖÜäöüß’'-]{2,30}", marked[0]) and \
            len(re.findall(r"(?<![\wÄÖÜäöüß])" + re.escape(marked[0]) + r"(?![\wÄÖÜäöüß])", text)) == 1:
        gap = marked[0]
    return text, quoted, gap


def word_stems(s):
    return re.findall(r"[a-zäöüß]+", s.lower())


def match_any(pattern, text):
    return re.search(r"(?<![a-zäöüß])(?:" + pattern + r")", text.lower()) is not None


# An example sentence only moves an entry into a work or football situation when it names that world plainly;
# otherwise a word like "Einsatz" in an unrelated example would file a money idiom under the team talk.
STRONG_EXAMPLE = {
    "fussball": r"tor\b|tore\b|stürmer|mannschaft|trainer|schiri|schiedsrichter|elfmeter|abseits|stadion|spieler|"
                r"fußball|bundesliga|halbzeit|torwart|verein\b",
    "arbeit": r"kolleg|chef|büro|firma|werk\b|fabrik|arbeit|auto\b|wagen\b|motor|projekt|besprechung|meeting|"
              r"kunde\b|kunden|betrieb\b|schicht\b|feierabend",
    "alltag": r".",
}


def classify(title, meaning, examples, labels, swabian):
    core = " ".join([title, meaning])
    sits = []
    lab = set(labels)
    for sit in SITUATION_ORDER:
        pack = sit.split("_")[0]
        hit = bool(lab & SUBJECT_LABELS.get(sit, set())) or match_any(SITUATION_KEYS[sit], core)
        if not hit:
            hit = any(match_any(STRONG_EXAMPLE[pack], ex) and match_any(SITUATION_KEYS[sit], ex) for ex in examples)
        if hit:
            sits.append(sit)
    if swabian:
        sits.insert(0, "alltag_stuttgart")
    # Daily life is the default home for everyday speech.
    if not sits:
        sits.append("alltag_freunde")
    packs = []
    for s in sits:
        p = s.split("_")[0]
        if p not in packs:
            packs.append(p)
    return packs, sits[:3]


def functions_of(meaning, title):
    out = []
    for fid, _, pat in FUNCTIONS:
        if match_any(pat, meaning) or match_any(pat, title):
            out.append(fid)
    return out[:2]


def plain_synonyms(syn_blk, sense, ranks, title):
    """Plain (standard, frequent) single words listed as synonyms for this sense: the basic way to say it."""
    out = []
    for ids, raw in numbered_lines(syn_blk):
        if sense not in ids:
            continue
        for seg in re.split(r";", raw):
            marker = re.match(r"\s*''\[?\[?([^']+?)\]?\]?:?''", seg)
            mk = marker.group(1).lower() if marker else ""
            if mk and "standard" not in mk and "neutral" not in mk:
                continue
            for w in re.findall(r"\[\[(?:[^|\]]*\|)?([^\]]+)\]\]", seg):
                w = w.strip()
                if w.lower() == title.lower() or " " in w:
                    continue
                r = ranks.get(w.lower())
                if r is not None and r <= 8000:
                    out.append(w)
    seen = []
    for w in out:
        if w not in seen:
            seen.append(w)
    return seen[:4]


def spoken_synonyms(syn_blk):
    """(sense, word) pairs marked as colloquial alternatives in a plain entry's synonym list."""
    out = []
    for ids, raw in numbered_lines(syn_blk):
        for seg in re.split(r";", raw):
            marker = re.match(r"\s*''\[?\[?([^']+?)\]?\]?:?''", seg)
            if not marker:
                continue
            mk = marker.group(1).lower()
            if not any(k in mk for k in ("umgangssprachlich", "ugs", "salopp", "jugendsprach", "familiär")):
                continue
            if any(k in mk for k in ("österr", "schweiz", "nordd", "bair", "veraltet", "vulgär", "berlin")):
                continue
            for w in re.findall(r"\[\[(?:[^|\]]*\|)?([^\]]+)\]\]", seg):
                for s in ids:
                    out.append((s, w.strip()))
    return out


def content_commonness(title, ranks):
    """Largest frequency rank among the expression's content words (lower = more common words)."""
    stop = {"sich", "etwas", "jemandem", "jemanden", "jemand", "jemandes", "etw", "jmdm", "jmdn", "einem", "einen", "einer",
            "eine", "ein", "der", "die", "das", "den", "dem", "des", "und", "oder", "nicht", "auf", "in", "im", "an", "am"}
    words = [w for w in word_stems(title) if w not in stop and len(w) > 2]
    if not words:
        return 0
    return max(ranks.get(w, 99999) for w in words)


def slug(s):
    s = s.lower().replace("ä", "ae").replace("ö", "oe").replace("ü", "ue").replace("ß", "ss")
    return re.sub(r"[^a-z0-9]+", "-", s).strip("-")[:40]


def provenance(title):
    return {
        "source": "de.wiktionary.org",
        "sourceUrl": "https://de.wiktionary.org/wiki/" + quote(title.replace(" ", "_")),
        "author": "Wiktionary-Autorinnen und -Autoren (Versionsgeschichte des Eintrags)",
        "licence": LICENCE,
    }


def build(pages, ranks):
    entries = {}
    reverse = []  # (plain headword, sense, colloquial word)
    for title, text in pages:
        sec = german_section(text)
        if not sec or EXCLUDE.search(title) or len(title) > 48:
            continue
        for pos, body in pos_sections(sec):
            means = block(body, "Bedeutungen")
            syn = block(body, "Synonyme") + "\n" + block(body, "Sinnverwandte Wörter")
            if pos in ("Substantiv", "Adjektiv", "Verb", "Adverb") and ("umgangssprachlich" in syn or "salopp" in syn):
                for s, w in spoken_synonyms(syn):
                    reverse.append((title, s, w))
            if pos in ("Deklinierte Form", "Konjugierte Form", "Toponym", "Nachname", "Vorname", "Abkürzung",
                       "Eigenname", "Buchstabe", "Suffix", "Präfix", "Gebundenes Lexem"):
                continue
            examples = {}
            for ids, raw in numbered_lines(block(body, "Beispiele")):
                ex = example_of(raw)
                if not ex:
                    continue
                for s in ids:
                    examples.setdefault(s, []).append(ex)
            for ids, raw in numbered_lines(means):
                if len(ids) != 1:
                    continue
                sense = next(iter(ids))
                labels = labels_of(raw)
                lab = set(labels)
                is_particle = title in PARTICLE_TITLES and (lab & PARTICLE_LABELS or pos in PARTICLE_LABELS)
                spoken = bool(lab & SPOKEN)
                explicit_swabian = bool(lab & {"schwäbisch", "Schwäbisch", "württembergisch"})
                swabian = explicit_swabian or (bool(lab & SWABIAN) and not lab & (DROP - {"regional"}))
                idiom = pos in IDIOM_POS
                # Football words are everyday speech for a coach (training, matchday), so the subject label alone counts.
                football = bool(lab & {"Fußball", "Fußballjargon"})
                if not (spoken or swabian or idiom or is_particle or football):
                    continue
                if lab & DROP and not (swabian and lab & {"schwäbisch", "Schwäbisch"}):
                    continue
                meaning = clean_wiki(raw)
                if not meaning or len(meaning) > 220 or EXCLUDE.search(meaning) or REGION_TEXT.search(meaning):
                    continue
                exs = [e for e in examples.get(sense, []) if not EXCLUDE.search(e[0])]
                # Editor-written examples first, then quoted ones.
                exs.sort(key=lambda e: e[1] is not None)
                gaps = [(t, g) for t, q, g in exs if g and q is None]
                if not exs:
                    continue
                commonness = content_commonness(title, ranks)
                if idiom and not spoken and commonness > 20000:
                    continue
                # A single colloquial word that never shows up among the 50,000 most frequent subtitle words is rare
                # in speech; it would crowd out the expressions coworkers actually use.
                if not idiom and not swabian and not is_particle and not football and " " not in title and commonness > 50000:
                    continue
                kind = "fussballwort" if football and not spoken and not idiom else "partikel" if is_particle else ("schwaebisch" if swabian and not spoken else
                       ("redewendung" if idiom else ("wendung" if " " in title else "wort")))
                packs, sits = classify(title, meaning, [e[0] for e in exs], labels, swabian)
                if is_particle:
                    packs, sits = ["arbeit", "fussball", "alltag"], ["alltag_freunde"]
                key = (title, sense, pos)
                entries[key] = {
                    "id": "ad-" + slug(title) + "-" + str(sense) + ("" if pos not in ("Verb",) else "v"),
                    "expression": title,
                    "kind": kind,
                    "partOfSpeech": pos,
                    "meaning": meaning,
                    "register": ", ".join(sorted(l for l in lab if l in SPOKEN or l in SWABIAN)) or
                                ("Redewendung" if idiom else "Gesprächspartikel"),
                    "plain": plain_synonyms(syn, sense, ranks, title),
                    "examples": [{"text": t, **({"quotedFrom": q} if q else {})} for t, q, _ in exs[:3]],
                    "_gaps": gaps[:2],
                    "packs": packs,
                    "situations": sits,
                    "functions": functions_of(meaning, title),
                    "commonness": commonness,
                    **provenance(title),
                }
    # Reverse links: a plain word whose Wiktionary entry lists this expression as its colloquial synonym.
    by_title = {}
    for (t, s, p), e in entries.items():
        by_title.setdefault(t, []).append(e)
    for plain, _, word in reverse:
        if ranks.get(plain.lower(), 99999) > 8000 or " " in plain:
            continue
        for e in by_title.get(word, []):
            if plain not in e["plain"] and plain.lower() != word.lower() and len(e["plain"]) < 6:
                e["plain"].append(plain)
    # One expression per headword: its spoken senses become a list (at most three), packs and situations are merged.
    merged = {}
    for e in entries.values():
        m = merged.get(e["expression"])
        sense = {k: e[k] for k in ("meaning", "plain", "examples")}
        gaps = e.pop("_gaps")
        if m is None:
            e["id"] = "ad-" + slug(e["expression"])
            e["senses"] = [sense]
            e["_gaps"] = gaps
            for k in ("meaning", "plain", "examples"):
                del e[k]
            merged[e["expression"]] = e
            continue
        if len(m["senses"]) < 3:
            m["senses"].append(sense)
            m["_gaps"] = m["_gaps"] + gaps
        for k in ("packs", "situations", "functions"):
            for v in e[k]:
                if v not in m[k]:
                    m[k].append(v)
        m["situations"] = m["situations"][:4]
        m["functions"] = m["functions"][:3]
        if m["kind"] == "wort" and e["kind"] in ("partikel", "schwaebisch"):
            m["kind"] = e["kind"]
    seen = set()
    uniq = []
    for e in merged.values():
        while e["id"] in seen:
            e["id"] += "-x"
        seen.add(e["id"])
        uniq.append(e)
    return uniq


CLOZE_KINDS = ("wort", "fussballwort", "schwaebisch", "partikel")


def cloze_items(kept, seed=20261212):
    """Probe items for the daily quiz pool: the expression's own form, marked by the Wiktionary editor in the example,
    is gapped; distractors are the marked forms of other pack entries of the same part of speech (real words)."""
    import random
    rnd = random.Random(seed)
    pool = {}
    for e in kept:
        if e["kind"] in CLOZE_KINDS:
            for _, g in e["_gaps"]:
                pool.setdefault((e["partOfSpeech"], g[0].isupper()), set()).add(g)
    items = []
    for e in sorted(kept, key=lambda e: e["id"]):
        if e["kind"] not in CLOZE_KINDS or not e["_gaps"]:
            continue
        sentence, gap = e["_gaps"][0]
        cands = sorted(pool.get((e["partOfSpeech"], gap[0].isupper()), set()) - {gap})
        cands = [c for c in cands if c.lower() != gap.lower() and c.lower() not in sentence.lower()]
        if len(cands) < 3:
            continue
        opts = rnd.sample(cands, 3) + [gap]
        rnd.shuffle(opts)
        gapped = re.sub(r"(?<![\wÄÖÜäöüß])" + re.escape(gap) + r"(?![\wÄÖÜäöüß])", "____", sentence, count=1)
        items.append({
            "id": "alltag-" + e["id"][3:],
            "pillar": "MODALPARTIKELN",
            "topic": "alltag_" + e["situations"][0],
            "type": "cloze_mc",
            "prompt": "Welches Wort stand im Originalsatz?",
            "sentence_gap": gapped,
            "answer": gap,
            "options": opts,
            "source": "de.wiktionary.org",
            "source_title": e["expression"],
            "source_url": e["sourceUrl"],
            "author": e["author"],
            "licence": LICENCE,
            "licence_url": LICENCE_URL,
            "register_label": e["register"],
            "processing": "deterministic: editor-written Wiktionary example, gap = the form the editor marked in "
                          "italics, distractors = marked forms of other Alltagsdeutsch entries (same part of speech); "
                          "no text written",
        })
    return items


def main(argv=None):
    ap = argparse.ArgumentParser()
    ap.add_argument("--wiktionary", required=True)
    ap.add_argument("--ranks", required=True)
    ap.add_argument("--spoken-ranks", help="word frequency list 'word count' per line (OpenSubtitles, hermitdave)")
    ap.add_argument("--curation", help="JSON {drop: [headwords]}: editorial selection (what to leave out), never text")
    ap.add_argument("--out", required=True)
    ap.add_argument("--cloze-out", help="also write the daily-probe cloze bank (ids alltag-...)")
    ap.add_argument("--max-per-situation", type=int, default=80)
    a = ap.parse_args(argv)
    ranks = json.load(open(a.ranks, encoding="utf-8"))["ranks"]
    ranks = {k.lower(): v for k, v in ranks.items()} if isinstance(ranks, dict) else {w.lower(): i + 1 for i, w in enumerate(ranks)}
    if a.spoken_ranks:
        # Film and TV subtitles are the closest free proxy for spoken frequency; they rank which words are common.
        for i, line in enumerate(open(a.spoken_ranks, encoding="utf-8")):
            w = line.split(" ")[0].strip().lower()
            if w and w not in ranks:
                ranks[w] = i + 1
            elif w:
                ranks[w] = min(ranks[w], i + 1)
    items = build(open_pages(a.wiktionary), ranks)
    if a.curation:
        cur = json.load(open(a.curation, encoding="utf-8"))
        drop = set(cur.get("drop", []))
        items = [e for e in items if e["expression"] not in drop]
    # Cap each primary situation to its most common entries so the packs stay focused.
    kept, per = [], {}
    def rank_key(e):
        labelled_spoken = e["kind"] in ("wort", "wendung") or "ugs" in e["register"] or "salopp" in e["register"]
        editor_example = "quotedFrom" not in e["senses"][0]["examples"][0]
        return (not labelled_spoken and e["kind"] == "redewendung", not editor_example, e["commonness"], len(e["expression"]))

    for e in sorted(items, key=rank_key):
        primary = e["situations"][0]
        cap = a.max_per_situation * (3 if primary == "alltag_freunde" else 1)
        if e["kind"] == "partikel" or per.get(primary, 0) < cap:
            per[primary] = per.get(primary, 0) + 1
            kept.append(e)
    kept.sort(key=lambda e: e["id"])
    if a.cloze_out:
        cz = cloze_items(kept)
        with open(a.cloze_out, "w", encoding="utf-8") as fh:
            json.dump(cz, fh, ensure_ascii=False, indent=1)
            fh.write("\n")
        print(f"{len(cz)} cloze probes", file=sys.stderr)
    for e in kept:
        del e["commonness"]
        del e["_gaps"]
    doc = {
        "version": 1,
        "provenance": {
            "built": "12 Dec 2026 by scripts/build_alltag_packs.py from the German Wiktionary dump",
            "licence": LICENCE, "licenceUrl": LICENCE_URL,
            "note": "Expressions, meanings and examples are Wiktionary editors' text, unchanged apart from wiki markup "
                    "removal. Pack, situation and function are keyword sorting by the script; no text is written.",
        },
        "packs": PACKS,
        "functions": [{"id": f, "titleDe": t} for f, t, _ in FUNCTIONS],
        "expressions": kept,
    }
    with open(a.out, "w", encoding="utf-8") as fh:
        json.dump(doc, fh, ensure_ascii=False, indent=1)
        fh.write("\n")
    print(f"{len(kept)} expressions of {len(items)} candidates; per situation: {dict(sorted(per.items()))}", file=sys.stderr)


if __name__ == "__main__":
    main()
