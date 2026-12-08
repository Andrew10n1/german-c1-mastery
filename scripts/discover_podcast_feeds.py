# Finds German podcast feeds via the iTunes search API, then checks each feed itself (HTTP 200, RSS with audio enclosures,
# recent episode, language). Writes a JSON report. Usage: python3 -I scripts/discover_podcast_feeds.py OUT.json
import json, sys, time, urllib.request, urllib.parse, re
UA = "Mozilla/5.0 (SonareFeedCheck)"
TERMS = ["Deutschlandfunk", "Deutschlandfunk Kultur", "Deutschlandfunk Nova", "ZEIT ONLINE", "Zeit Wissen", "ZDF", "Terra X", "Quarks", "SWR2", "BR Radiowissen",
         "NDR Info", "WDR 5", "WDR Zeitzeichen", "Deutsche Welle Deutsch", "tagesschau", "Spiegel", "Süddeutsche Zeitung", "FAZ", "Wissenschaft", "Geschichte",
         "Politik", "Literatur", "Philosophie", "Kultur", "Sprache Deutsch", "Hörspiel", "Feature", "Interview", "Wirtschaft", "Gesellschaft", "Psychologie", "Technik",
         "Umwelt Klima", "Reportage", "Radio Essay", "Kunst Musik", "Recht Justiz", "Medizin Gesundheit"]
PUB_OK = re.compile(r"deutschlandfunk|zeit|zdf|quarks|swr|br |br24|bayerischer|ndr|wdr|mdr|hr |rbb|deutsche welle|dw |tagesschau|ard|spiegel|süddeutsche|faz|frankfurter|taz|funk|arte|3sat|phoenix|orf|srf|max planck|helmholtz|bpb|bundeszentrale", re.I)
def get(u, t=25):
    return urllib.request.urlopen(urllib.request.Request(u, headers={"User-Agent": UA}), timeout=t).read()
found = {}
for t in TERMS:
    try:
        d = json.loads(get("https://itunes.apple.com/search?" + urllib.parse.urlencode({"term": t, "country": "de", "media": "podcast", "limit": 25, "lang": "de_de"})))
    except Exception as e:
        print("search fail", t, e); continue
    for r in d.get("results", []):
        fu = r.get("feedUrl")
        if fu and fu not in found: found[fu] = {"name": r.get("collectionName"), "artist": r.get("artistName"), "genre": r.get("primaryGenreName"), "episodes": r.get("trackCount"), "itunes": r.get("collectionViewUrl")}
    time.sleep(1)
print("candidates", len(found))
out = []
for fu, m in found.items():
    if not PUB_OK.search((m["artist"] or "") + " " + (m["name"] or "")): continue
    try:
        x = get(fu).decode("utf-8", "replace")
    except Exception as e:
        print("FEEDFAIL", m["name"], fu, str(e)[:60]); continue
    enc = re.findall(r'<enclosure[^>]+url="([^"]+)"[^>]*type="(audio/[^"]+|video/[^"]+)"', x)
    if not enc: enc = re.findall(r'<enclosure[^>]+type="(audio/[^"]+)"[^>]+url="([^"]+)"', x)
    lang = (re.search(r"<language>([^<]+)</language>", x) or [None, ""])[1]
    last = (re.search(r"<pubDate>([^<]+)</pubDate>", x) or [None, ""])[1]
    if len(enc) < 5 or not lang.lower().startswith("de"):
        print("SKIP", m["name"], len(enc), lang); continue
    out.append({**m, "feedUrl": fu, "enclosures": len(enc), "language": lang, "lastPub": last, "sampleUrl": enc[0][0] if enc[0][0].startswith("http") else enc[0][1]})
    print("OK", m["artist"], "|", m["name"], len(enc), last)
json.dump(out, open(sys.argv[1], "w", encoding="utf-8"), ensure_ascii=False, indent=1)
print("verified feeds", len(out))
