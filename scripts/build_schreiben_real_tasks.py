#!/usr/bin/env python3
"""Build c1_schreiben_tasks_real.json: C1 Schreibaufgaben whose source texts and model texts are real (12 Dec 2026).

Owner wave 3/4: C1 writing tasks (Erörterung, summaries, formal letters) with model answers from real sources. Every
model text and source text here is cut verbatim (wiki markup stripped) from a German Wikipedia article at a fixed
revision, read from the official Wikimedia dump (dumps.wikimedia.org, multistream + index, HTTP range requests). The
task wording (situation, Leitpunkte) is written by Claude and labelled so in the app.

Zusammenfassung: the learner summarises body sections; the model is the article's own lead (Einleitung), which
human editors wrote as a summary of the whole article. Erörterung: the model is a real argumentative section of the
article (pros and cons in prose). No formal-letter source with verbatim modern text was reachable from the build
sandbox, so this file has no FORMELLER_BRIEF tasks.

Usage: python3 scripts/build_schreiben_real_tasks.py [--cache /tmp/wiki]
Needs: mwparserfromhell (pip), curl.
"""
import argparse, bisect, bz2, json, os, re, subprocess, sys
import xml.etree.ElementTree as ET

try:
    import mwparserfromhell as mw
except ImportError:  # pragma: no cover
    sys.exit("pip install mwparserfromhell")

DUMP = "https://dumps.wikimedia.org/dewiki/latest/"
IDX = "dewiki-latest-pages-articles-multistream-index.txt.bz2"
MULTI = "dewiki-latest-pages-articles-multistream.xml.bz2"
OUT = os.path.join(os.path.dirname(__file__), "..", "app", "src", "main", "assets", "c1_schreiben_tasks_real.json")
LICENCE = "CC BY-SA 4.0"
LICENCE_URL = "https://creativecommons.org/licenses/by-sa/4.0/deed.de"
LABEL = "Aufgabe von Claude formuliert (KI). Ausgangstext und Vorbild sind echte Texte aus der Wikipedia, mit Quelle."

# Templates whose removal drops no running text (navigation, maintenance, references).
DROP_OK = {"hauptartikel", "siehe auch", "belege fehlen", "veraltet", "überarbeiten", "internetquelle", "literatur",
           "anker", "dieser artikel", "redundanztext", "begriffsklärungshinweis", "dewiki", "commons", "wiktionary", "toc", "toc limit", "neutralität", "lückenhaft"}

# Inline templates that carry running text: replaced by their text (a quotation gets German quotation marks).
INLINE_TEXT = {"zitat", "\"", "lang", "nowrap", "zahl"}

CRITERIA_ZF = [
    ("inhalt", "Inhalt", "Die wichtigsten Aussagen des Textes stehen drin, Nebensächliches fehlt, nichts ist erfunden."),
    ("eigene_worte", "Eigene Worte", "Der Text ist in eigenen Worten geschrieben, nicht abgeschrieben; keine eigene Meinung."),
    ("aufbau", "Aufbau", "Ein Einleitungssatz nennt Thema und Quelle; die Punkte folgen logisch aufeinander."),
    ("sprache", "Sprache", "Sachlicher Stil, Präsens, indirekte Rede oder Konjunktiv I, wo Meinungen wiedergegeben werden."),
]
CRITERIA_ER = [
    ("argumente", "Argumente", "Argumente dafür und dagegen, jeweils begründet und mit Beispiel."),
    ("position", "Eigene Position", "Am Ende steht eine klare, abgewogene eigene Meinung."),
    ("aufbau", "Aufbau", "Einleitung, Hauptteil, Schluss; Konnektoren verbinden die Gedanken."),
    ("sprache", "Sprache", "Sachlich, präzise, abwechslungsreiche Satzstrukturen."),
]

TASKS = [
    dict(id="real_zf_kehrwoche", format="ZUSAMMENFASSUNG", article="Schwäbische Kehrwoche",
         topic="Die schwäbische Kehrwoche",
         situation="Eine neue Kollegin ist gerade nach Stuttgart gezogen und hat im Treppenhaus ein Schild „Kehrwoche“ gefunden. Sie bittet Sie um eine kurze schriftliche Erklärung.",
         task="Fassen Sie den Text für die Kollegin zusammen.",
         points=["Was ist die Kehrwoche?", "Woher kommt sie?", "Wie läuft sie heute ab?", "Nur das Wichtigste, in eigenen Worten, ohne eigene Meinung"],
         source=["Geschichte", "Abschaffung 1988", "Heutige Durchführung", "Rolle der Kehrwoche im Schwabendiskurs"],
         model=["LEAD"], minWords=80, target="80-120", register="sachlich"),
    dict(id="real_zf_50plus1", format="ZUSAMMENFASSUNG", article="50+1-Regel",
         topic="Die 50+1-Regel im deutschen Fußball",
         situation="Die Spieler Ihrer Mannschaft fragen, warum in der Bundesliga kein Investor einen Verein kaufen kann. Sie schreiben für die Mannschafts-Gruppe eine kurze Zusammenfassung.",
         task="Fassen Sie den Text zusammen.",
         points=["Was regelt die 50+1-Regel?", "Warum gibt es sie?", "Welche Ausnahmen gibt es?", "Sachlich, in eigenen Worten"],
         source=["Entwicklung und Hintergrund"], model=["LEAD"], minWords=90, target="90-140", register="sachlich"),
    dict(id="real_zf_tempolimit", format="ZUSAMMENFASSUNG", article="Tempolimit",
         topic="Die Debatte um das Tempolimit",
         situation="In Ihrer Abteilung wird über ein Tempolimit auf Autobahnen diskutiert. Ihre Teamleitung bittet Sie um eine neutrale Zusammenfassung der Debatte für das nächste Meeting.",
         task="Fassen Sie den Text neutral zusammen.",
         points=["Worum geht es?", "Welche Ziele nennen die Befürworter?", "Was sagen die Kritiker?", "Neutral, ohne eigene Meinung"],
         source=["Deutschland", "Ziele", "Gegenargumente", "Umfragen in Deutschland"], model=["LEAD"],
         minWords=100, target="100-150", register="sachlich"),
    dict(id="real_zf_fachkraefte", format="ZUSAMMENFASSUNG", article="Fachkräftemangel",
         topic="Fachkräftemangel",
         situation="Für den Newsletter des Betriebsrats sollen Sie einen langen Fachtext über den Fachkräftemangel kurz zusammenfassen.",
         task="Fassen Sie den Text zusammen.",
         points=["Was bedeutet Fachkräftemangel?", "Welche Folgen hat er?", "Was wird dagegen getan?", "Sachlich, in eigenen Worten"],
         source=["Folgen eines Fachkräftemangels", "Maßnahmen gegen Fachkräftemangel", "Ausschöpfung des inländischen Erwerbspersonenpotenzials"],
         model=["LEAD"], minWords=80, target="80-120", register="sachlich"),
    dict(id="real_er_tempolimit", format="EROERTERUNG", article="Tempolimit",
         topic="Tempolimit auf deutschen Autobahnen?",
         situation="Ihre Werkszeitung fragt Beschäftigte der Autoindustrie nach ihrer Meinung: Sollte es auf deutschen Autobahnen ein allgemeines Tempolimit geben?",
         task="Schreiben Sie eine Erörterung für die Werkszeitung.",
         points=["Führen Sie in das Thema ein", "Argumente für ein Tempolimit, mit Beispiel", "Argumente dagegen, mit Beispiel", "Wägen Sie ab und begründen Sie Ihre eigene Position", "Schließen Sie mit einem Fazit"],
         source=[], model=["LEAD", "Ziele", "Gegenargumente"], minWords=200, target="200-280", register="formell"),
    dict(id="real_er_50plus1", format="EROERTERUNG", article="50+1-Regel",
         topic="Investoren im Profifußball: Soll die 50+1-Regel fallen?",
         situation="Ein Fußballmagazin sammelt Beiträge von Trainern aus dem Amateurfußball: Sollen Investoren die Mehrheit an Bundesligavereinen übernehmen dürfen?",
         task="Schreiben Sie eine Erörterung für das Magazin.",
         points=["Führen Sie in das Thema ein", "Was spricht für die Regel?", "Was spricht gegen sie?", "Ihre begründete eigene Position", "Fazit"],
         source=[], model=["Kritik"], minWords=200, target="200-280", register="formell"),
    dict(id="real_er_4tagewoche", format="EROERTERUNG", article="4-Tage-Woche",
         topic="Die 4-Tage-Woche im eigenen Betrieb?",
         situation="Ihr Unternehmen prüft die 4-Tage-Woche. Die Personalabteilung bittet um schriftliche Stellungnahmen aus den Teams.",
         task="Schreiben Sie eine Erörterung.",
         points=["Führen Sie in das Thema ein", "Argumente dafür, mit Beispiel", "Argumente dagegen, mit Beispiel", "Ihre begründete eigene Position", "Fazit"],
         source=[], model=["Höhere Produktivität und bessere Work-Life-Balance", "Mittel gegen den Fachkräftemangel", "Klimaschutz"],
         modelNote="Der echte Text sammelt nur die Argumente der Befürworter. Die Gegenseite musst du selbst finden.",
         minWords=200, target="200-280", register="formell"),
    dict(id="real_er_fachkraefte", format="EROERTERUNG", article="Fachkräftemangel",
         topic="Gibt es wirklich einen Fachkräftemangel?",
         situation="In einer Diskussionsrunde Ihrer Gewerkschaft wird gefragt, ob der Fachkräftemangel real ist oder übertrieben wird. Sie sollen vorab einen schriftlichen Beitrag verfassen.",
         task="Schreiben Sie eine Erörterung.",
         points=["Führen Sie in das Thema ein", "Was spricht dafür, dass der Mangel real ist?", "Was spricht dafür, dass er übertrieben wird?", "Ihre begründete Position", "Fazit"],
         source=[], model=["Diskussionen von Ökonomen, Sozialwissenschaftlern und Politikern in Deutschland"], minWords=200, target="200-280", register="formell"),
]


def fetch_index(cache):
    path = os.path.join(cache, "idx.txt")
    if not os.path.exists(path):
        raw = os.path.join(cache, "idx.bz2")
        subprocess.run(["curl", "-sS", "-o", raw, DUMP + IDX], check=True)
        with bz2.open(raw, "rt", encoding="utf-8") as f, open(path, "w", encoding="utf-8") as out:
            out.write(f.read())
    offs, titles = [], {}
    with open(path, encoding="utf-8") as f:
        for line in f:
            o, _i, t = line.rstrip("\n").split(":", 2)
            titles[t] = int(o)
            if not offs or offs[-1] != int(o):
                offs.append(int(o))
    return offs, titles


def fetch_page(title, offs, titles):
    o = titles[title]
    k = bisect.bisect_right(offs, o)
    end = str(offs[k] - 1) if k < len(offs) else ""
    data = subprocess.run(["curl", "-sS", "-r", f"{o}-{end}", DUMP + MULTI], capture_output=True, check=True).stdout
    root = ET.fromstring("<r>" + bz2.decompress(data).decode("utf-8") + "</r>")
    for p in root.findall("page"):
        if p.findtext("title") == title:
            rev = p.find("revision")
            return rev.findtext("text"), rev.findtext("id")
    raise SystemExit("page not found: " + title)


def sections(wikitext):
    code = mw.parse(wikitext)
    out = {}
    for shared in code.get_sections(levels=None, include_lead=True, flat=True):
        sec = mw.parse(str(shared))  # an independent copy: edits must not shift the other sections
        heads = sec.filter_headings()
        name = heads[0].title.strip_code().strip() if heads else "LEAD"
        for h in heads:
            sec.remove(h)
        for tag in sec.filter_tags(recursive=False):
            if str(tag.tag).lower() in ("ref", "gallery", "table", "math", "div", "score"):
                try:
                    sec.remove(tag)
                except ValueError:
                    pass
        for wl in sec.filter_wikilinks(recursive=False):
            t = str(wl.title).strip().lower()
            if t.startswith(("datei:", "file:", "bild:", "image:", "kategorie:")):
                try:
                    sec.remove(wl)
                except ValueError:
                    pass
        for tpl in sec.filter_templates(recursive=False):
            tname = str(tpl.name).strip().lower()
            if tname in INLINE_TEXT:
                key = "Text" if tpl.has("Text") else ("1" if tpl.has("1") else None)
                if key is not None:
                    body = tpl.get(key).value.strip_code().strip()
                    sec.replace(tpl, ("„%s“" % body) if tname in ("zitat", '"') else body)
        lost = sorted({str(t.name).strip().lower() for t in sec.filter_templates(recursive=False)} - DROP_OK)
        text = sec.strip_code(normalize=True, collapse=True)
        lines = [re.sub(r"\s+", " ", l).strip() for l in text.split("\n")]
        lines = [l for l in lines if l and not re.match(r"^(mini|miniatur|hochkant|alternativtext=)", l)]
        out[name] = ("\n".join(lines), lost)
    return out


def pick(secs, names, title):
    parts = []
    for n in names:
        if n not in secs:
            raise SystemExit(f"{title}: no section {n!r}")
        text, lost = secs[n]
        if lost:
            raise SystemExit(f"{title}/{n}: templates would drop text: {lost}")
        parts.append(text)
    return "\n\n".join(p for p in parts if p)


def main():
    ap = argparse.ArgumentParser()
    ap.add_argument("--cache", default="/tmp/wiki")
    args = ap.parse_args()
    os.makedirs(args.cache, exist_ok=True)
    offs, titles = fetch_index(args.cache)
    pages = {}
    out = []
    for t in TASKS:
        a = t["article"]
        if a not in pages:
            pages[a] = fetch_page(a, offs, titles)
        wikitext, rev = pages[a]
        secs = sections(wikitext)
        model = pick(secs, t["model"], a)
        source = pick(secs, t["source"], a) if t["source"] else None
        crit = CRITERIA_ZF if t["format"] == "ZUSAMMENFASSUNG" else CRITERIA_ER
        named = ["Einleitung" if m == "LEAD" else "„%s“" % m.strip("„“") for m in t["model"]]
        what = "Einleitung" if t["model"] == ["LEAD"] else ("Abschnitte " if len(named) > 1 else "Abschnitt ") + ", ".join(named)
        out.append({
            "id": t["id"], "format": t["format"], "topicDe": t["topic"], "situationDe": t["situation"],
            "taskDe": t["task"], "leitpunkteDe": t["points"], "minWords": t["minWords"], "targetWords": t["target"],
            "register": t["register"],
            "criteria": [{"key": k, "labelDe": l, "maxPoints": 5, "descriptorDe": d} for k, l, d in crit],
            "label": LABEL,
            "sourceTextDe": source,
            "modelAnswer": model,
            "modelReal": True,
            "modelSourceDe": f"Wikipedia, Artikel „{a}“, {what}, Version {rev}. Autorinnen und Autoren der deutschsprachigen Wikipedia, {LICENCE}.",
            "modelSourceUrl": f"https://de.wikipedia.org/w/index.php?oldid={rev}",
            "modelNoteDe": t.get("modelNote") or (
                "Die Einleitung fasst den ganzen Artikel zusammen, nicht nur den Auszug oben. Sie zeigt, wie knapp und sachlich eine Zusammenfassung sein darf."
                if t["format"] == "ZUSAMMENFASSUNG" else
                "Echter Sachtext mit Argumenten, kein Schulaufsatz: Einleitung, eigene Abwägung und Schluss musst du selbst schreiben."),
            "license": LICENCE, "licenseUrl": LICENCE_URL,
        })
    with open(OUT, "w", encoding="utf-8") as f:
        json.dump(out, f, ensure_ascii=False, indent=1)
        f.write("\n")
    for o in out:
        print(o["id"], len(o["modelAnswer"]), len(o["sourceTextDe"] or ""))


if __name__ == "__main__":
    main()
