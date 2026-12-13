"""Native-speed sources, step 1 (12 Dec 2026): find German spoken-talk feeds for the owner's weak spot (fast, informal
everyday speech: football, Stuttgart/Swabian, work, daily life) and check each feed itself.

Runs on a GitHub runner (the authoring sandbox cannot reach publisher hosts). For every candidate feed it records:
language, number of audio enclosures, newest episode date, and whether episodes carry a published transcript
(<podcast:transcript>). Also re-checks every feed the app already ships (PodcastFeedLibrary.kt, feed_registry.json) for
transcript tags. Writes one JSON report; changes nothing in the app.

Usage: python3 -I scripts/native_speed/discover.py OUT.json
"""
import json, re, sys, time, urllib.parse, urllib.request
from concurrent.futures import ThreadPoolExecutor

UA = "Mozilla/5.0 (SonareFeedCheck)"
TERMS = [
    "VfB Stuttgart", "VfB Podcast", "Stuttgart", "Stuttgart Podcast", "Schwäbisch", "Schwaben", "Schwäbisch Mundart",
    "Mundart", "Baden-Württemberg", "SWR3", "SWR", "DASDING", "Stuttgarter Zeitung", "Kickers Stuttgart",
    "Bundesliga", "Fußball Podcast", "Fußballtrainer", "Amateurfußball", "Kreisliga", "Jugendtrainer Fußball", "Fußball Taktik",
    "Fußball Fans", "2. Bundesliga", "Comedy Podcast", "Laberpodcast", "Freunde quatschen", "Talk Podcast deutsch",
    "Straßenumfrage", "Umgangssprache", "Alltag", "Arbeitsalltag", "Arbeit Kollegen", "Job Podcast", "Schichtarbeit",
    "Autoindustrie", "Automobil", "Auto Podcast", "Werkstatt", "Handwerk", "Ingenieur", "Kantine", "Büro Podcast",
    "Mercedes", "Porsche", "Bosch", "Männer Podcast", "Familie Alltag", "Jugendsprache", "Comedy Talk",
]
NOT_DE = re.compile(r"österreich|wien|vienna|schweiz|zürich|srf|orf|bern|basel|ö3|fm4", re.I)


def get(url, timeout=25):
    return urllib.request.urlopen(urllib.request.Request(url, headers={"User-Agent": UA}), timeout=timeout).read()


def check_feed(url):
    try:
        x = get(url).decode("utf-8", "replace")
    except Exception as e:  # noqa: BLE001
        return {"ok": False, "error": str(e)[:80]}
    items = re.split(r"<item[\s>]", x)[1:]
    enc = sum(1 for it in items if re.search(r'<enclosure[^>]+type="(audio|video)/', it))
    tr = [it for it in items if "<podcast:transcript" in it]
    types = sorted(set(re.findall(r'<podcast:transcript[^>]+type="([^"]+)"', x)))
    lang = (re.search(r"<language>\s*([^<\s]+)", x) or [None, ""])[1]
    last = (re.search(r"<pubDate>([^<]+)</pubDate>", x) or [None, ""])[1]
    durs = [d for d in re.findall(r"<itunes:duration>([^<]+)</itunes:duration>", x)[:10]]
    return {"ok": True, "language": lang, "episodes": len(items), "enclosures": enc, "lastPub": last.strip(),
            "transcriptEpisodes": len(tr), "transcriptTypes": types, "durations": durs,
            "title": (re.search(r"<title>(?:<!\[CDATA\[)?([^<\]]+)", x) or [None, ""])[1].strip()}


def main(out):
    found = {}
    for t in TERMS:
        try:
            d = json.loads(get("https://itunes.apple.com/search?" + urllib.parse.urlencode(
                {"term": t, "country": "de", "media": "podcast", "limit": 30, "lang": "de_de"})))
        except Exception as e:  # noqa: BLE001
            print("search fail", t, e)
            time.sleep(3)
            continue
        for r in d.get("results", []):
            fu = r.get("feedUrl")
            if fu and fu not in found:
                found[fu] = {"source": "itunes:" + t, "name": r.get("collectionName"), "artist": r.get("artistName"),
                             "genre": r.get("primaryGenreName"), "itunes": r.get("collectionViewUrl")}
        time.sleep(1.2)
    lib = open("domain-engine/src/main/java/com/example/audio/PodcastFeedLibrary.kt", encoding="utf-8").read()
    for fid, name, url in re.findall(r'id = "([^"]+)", name = "([^"]+)".*?rssUrl = "([^"]+)"', lib):
        found.setdefault(url, {"source": "library", "name": name, "libraryId": fid})
    for f in json.load(open("app/src/main/assets/podcasts/feed_registry.json", encoding="utf-8"))["feeds"]:
        found.setdefault(f["feedUrl"], {"source": "registry", "name": f["title"], "registryId": f["id"]})
    cand = {u: m for u, m in found.items() if not NOT_DE.search(f"{m.get('artist') or ''} {m.get('name') or ''}")}
    print("candidates", len(cand))
    with ThreadPoolExecutor(12) as ex:
        res = dict(zip(cand, ex.map(check_feed, cand)))
    rows = []
    for u, m in cand.items():
        r = res[u]
        rows.append({**m, "feedUrl": u, **r})
    rows.sort(key=lambda r: (-(r.get("transcriptEpisodes") or 0), r.get("name") or ""))
    json.dump({"checkedOn": time.strftime("%Y-%m-%d"), "feeds": rows}, open(out, "w", encoding="utf-8"), ensure_ascii=False, indent=1)
    for r in rows:
        if r.get("transcriptEpisodes"):
            print("TRANSCRIPT", r["transcriptEpisodes"], r.get("transcriptTypes"), r.get("name"), r["feedUrl"])
    print("ok feeds", sum(1 for r in rows if r.get("ok")), "with transcripts", sum(1 for r in rows if r.get("transcriptEpisodes")))


if __name__ == "__main__":
    main(sys.argv[1])
