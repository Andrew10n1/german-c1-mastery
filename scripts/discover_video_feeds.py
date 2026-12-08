# Finds German VIDEO podcast feeds (enclosures video/*) via iTunes search and checks each feed itself.
# Usage: python3 -I scripts/discover_video_feeds.py OUT.json
import json, sys, time, urllib.request, urllib.parse, re, urllib.parse as up
UA = "Mozilla/5.0 (SonareFeedCheck)"
TERMS = ["tagesschau Video", "tagesschau in 100 Sekunden", "ZDF", "ZDFheute", "Terra X", "logo Kindernachrichten", "Dokumentation", "Wissen Video", "Quarks", "Deutsche Welle Video",
         "DW Deutsch lernen Video", "Nachrichtenleicht", "ARD Mediathek", "MDR Video", "NDR Video", "WDR Video", "BR Video", "SWR Video", "Harald Lesch", "Doku Geschichte",
         "Politik Video Erklärt", "Terra X History", "Maus Sendung", "neuneinhalb", "Planet Schule", "Wissenschaft erklärt", "Euromaxx", "Kulturzeit", "Titel Thesen Temperamente",
         "Panorama", "Monitor", "Frontal", "Weltspiegel", "Auslandsjournal", "heute journal", "Anne Will", "Hart aber fair", "Maischberger", "Lanz", "Maybrit Illner", "Presseclub",
         "ARTE Journal", "3sat", "Nano", "Kurzdoku", "Reportage Video", "Mensch Leute", "SRF Video", "ORF Video", "funk Video", "Y-Kollektiv", "STRG_F", "Reporter", "MrWissen2go"]
def get(u, t=25): return urllib.request.urlopen(urllib.request.Request(u, headers={"User-Agent": UA}), timeout=t).read()
found = {}
for t in TERMS:
    try: d = json.loads(get("https://itunes.apple.com/search?" + urllib.parse.urlencode({"term": t, "country": "de", "media": "podcast", "limit": 25})))
    except Exception as e: print("search fail", t); continue
    for r in d.get("results", []):
        fu = r.get("feedUrl")
        if fu and fu not in found: found[fu] = {"name": r.get("collectionName"), "artist": r.get("artistName"), "episodes": r.get("trackCount"), "itunes": r.get("collectionViewUrl")}
    time.sleep(1)
print("candidates", len(found)); out = []
for fu, m in found.items():
    try: x = get(fu).decode("utf-8", "replace")
    except Exception: continue
    enc = re.findall(r'<enclosure[^>]*?url="([^"]+)"[^>]*?type="(video/[^"]+)"', x) or [(b, a) for a, b in re.findall(r'<enclosure[^>]*?type="(video/[^"]+)"[^>]*?url="([^"]+)"', x)]
    lang = (re.search(r"<language>([^<]+)</language>", x) or [None, ""])[1]
    last = (re.search(r"<pubDate>([^<]+)</pubDate>", x) or [None, ""])[1]
    if len(enc) < 5 or not lang.lower().startswith("de"): continue
    out.append({**m, "feedUrl": fu, "videoEnclosures": len(enc), "lastPub": last, "sampleUrl": enc[0][0], "host": up.urlparse(enc[0][0]).hostname})
    print("OK", m["artist"], "|", m["name"], len(enc), last, up.urlparse(enc[0][0]).hostname)
json.dump(out, open(sys.argv[1], "w", encoding="utf-8"), ensure_ascii=False, indent=1); print("video feeds", len(out))
