# Adds Wikimedia Commons German video files to podcast_catalogue.json. Licence, size, duration, author and date are read from the
# Commons API (extmetadata); nothing is typed by hand. Idempotent. Needs network.
# Usage: python3 -I scripts/add_commons_video_entries.py app/src/main/assets/podcasts/podcast_catalogue.json
import json, re, sys, time, html, urllib.request, urllib.parse
UA = "SonareCatalogueCheck/1.0 (private learning app)"
SHOWS = {
 "planet_wissen": ("Planet Wissen", "SWR / WDR / BR", "https://commons.wikimedia.org/wiki/Category:Planet_Wissen",
   "Erklärfilme zu Geschichte, Natur und Kultur. Bei Wikimedia Commons als Videodateien unter CC BY-SA 4.0.", "Planet Wissen"),
 "br_lernen": ("BR: Faust und Dramenanalyse", "Bayerischer Rundfunk", "https://commons.wikimedia.org/wiki/Category:Creative_Commons_videos_by_Bayerischer_Rundfunk",
   "Szenische Lesungen und Textanalyse aus Schule und Studium. Bei Wikimedia Commons unter CC BY 3.0.", "Bayerischer Rundfunk"),
 "erklaer": ("Erklärvideos", "Verschiedene Anbieter", "https://commons.wikimedia.org/wiki/Category:Explanatory_videos_in_German",
   "Kurze deutsche Erklärvideos zu Technik, Umwelt und Gesellschaft. Lizenz je Datei bei Wikimedia Commons.", None),
}
FILES = {
 "planet_wissen": ["Der Kalte Krieg - Planet Wissen.webm","Die Berliner Mauer - Planet Wissen.webm","Die Hanse - Planet Wissen.webm","Das Mittelalter - Planet Wissen.webm",
   "Die Industrielle Revolution - Planet Wissen.webm","Die Französische Revolution und Napoleon - Planet Wissen.webm","Der Golfstrom - Planet Wissen.webm",
   "Der fruchtbare Lössboden - Planet Wissen.webm","Claude Monet - Planet Wissen.webm","Die Erfindungen von Leonardo da Vinci - Planet Wissen.webm"],
 "br_lernen": ["Goethes Faust Szenische Lesung Studierzimmer - YouTube.webm","Goethes Faust Szenische Lesung Marthens Garten - YouTube.webm","Analyse und Interpretation dramatischer Texte - YouTube.webm"],
 "erklaer": ["Künstliche Intelligenz in 2 Minuten erklärt – Was ist eigentlich KI.webm","KI in der Medizin – Einsatzmöglichkeiten und Potenziale.webm","Das Netz - Eine kurze Geschichte des Internets.webm",
   "Das Netz - Wie funktioniert eine Suchmaschine.webm","Das Netz - Wie gelangt eine Nachricht durchs Netz.webm","Freihandelsabkommen.webm","Big Data einfach erklärt.webm",
   "Internet der Dinge einfach erklärt.webm","Das Moor erklärt- So schützen Moore unser Klima.webm","Die Plastikflasche – Plastikverschmutzung erklärt.webm",
   "Erklärvideo Fotosynthese.webm","Free Software Foundation Europe - Public Money, Public Code (de).webm"],
}
LIC = {"CC BY 3.0": "https://creativecommons.org/licenses/by/3.0/", "CC BY 4.0": "https://creativecommons.org/licenses/by/4.0/",
       "CC BY-SA 3.0": "https://creativecommons.org/licenses/by-sa/3.0/", "CC BY-SA 4.0": "https://creativecommons.org/licenses/by-sa/4.0/"}
def api(params):
    params["format"] = "json"
    u = "https://commons.wikimedia.org/w/api.php?" + urllib.parse.urlencode(params)
    for _ in range(8):
        try: return json.load(urllib.request.urlopen(urllib.request.Request(u, headers={"User-Agent": UA}), timeout=40))
        except Exception: time.sleep(50)
    raise SystemExit("API unreachable")
def txt(s): return html.unescape(re.sub(r"<[^>]+>", "", s or "")).strip()
path = sys.argv[1]
cat = json.load(open(path, encoding="utf-8"))
have = {e["id"] for e in cat["entries"]}
# the five unchecked link cards are replaced by verified entries
cat["entries"] = [e for e in cat["entries"] if e["verification"] == "verified"]
cat["shows"] = [s for s in cat["shows"] if s["id"] not in {"uibk_zfw", "bundestag", "ccc", "tagesschau"}]
sids = {s["id"] for s in cat["shows"]}
for sid, (title, pub, url, note, _) in SHOWS.items():
    if sid not in sids: cat["shows"].append({"id": sid, "title": title, "publisher": pub, "websiteUrl": url, "noteDe": note})
n = 0
for sid, names in FILES.items():
    for i in range(0, len(names), 5):
        chunk = names[i:i+5]
        d = api({"action": "query", "titles": "|".join("File:" + x for x in chunk), "prop": "imageinfo",
                 "iiprop": "url|size|mime|extmetadata", "iiextmetadatafilter": "LicenseShortName|Artist|DateTimeOriginal|DateTime|ImageDescription"})
        time.sleep(4)
        d2 = api({"action": "query", "titles": "|".join("File:" + x for x in chunk), "prop": "videoinfo", "viprop": "duration"})
        dur = {p["title"]: (p.get("videoinfo") or [{}])[0].get("duration") for p in d2["query"]["pages"].values()}
        for p in d["query"]["pages"].values():
            ii = (p.get("imageinfo") or [None])[0]
            if not ii: print("MISSING", p["title"]); continue
            em = ii["extmetadata"]; lic = em["LicenseShortName"]["value"]
            if lic not in LIC: print("SKIP licence", p["title"], lic); continue
            if ii["mime"] != "video/webm": print("SKIP mime", p["title"]); continue
            name = p["title"][5:]; base = re.sub(r"\.webm$", "", name)
            eid = "cv_" + re.sub(r"[^a-z0-9]+", "_", base.lower().replace("ä","ae").replace("ö","oe").replace("ü","ue").replace("ß","ss")).strip("_")[:40]
            if eid in have: continue
            artist = txt(em.get("Artist", {}).get("value")) or SHOWS[sid][4] or "siehe Commons"
            date = (em.get("DateTimeOriginal", {}).get("value") or em.get("DateTime", {}).get("value") or "")
            m = re.search(r"(\d{4})-(\d{2})-(\d{2})", date); year = re.search(r"(\d{4})", date)
            page = "https://commons.wikimedia.org/wiki/File:" + urllib.parse.quote(name.replace(" ", "_"))
            mb = round(ii["size"] / 1e6)
            title = re.sub(r" - (Planet Wissen|YouTube)$", "", base)
            cat["entries"].append({
              "id": eid, "showId": sid, "title": title, "publisher": SHOWS[sid][1], "language": "de",
              "durationSec": round(dur.get(p["title"]) or 0) or None, "audioBytes": ii["size"],
              "licenseName": lic, "licenseUrl": LIC[lic],
              "attributionDe": f"„{title}“, {artist}. Lizenz {lic} ({LIC[lic]}). Quelle: {page} (Wikimedia Commons).",
              "verification": "verified",
              "verificationNoteDe": f"Lizenz, Urheber und Quelle am 8. Dez. 2026 über die Metadaten der Datei bei Wikimedia Commons (API, Feld Lizenz) abgelesen: {lic}. Die Aufnahme selbst wurde nicht nachgehört. Die Datei ist ein Video (WebM, {mb} MB).",
              "verifiedOn": "2026-12-08", "mediaKind": "video", "audioUrl": None, "pageUrl": page,
              "publishedOn": m.group(0) if m else None, "topicDe": None, "transcript": "keins", "transcriptUrl": None, "transcriptMimeType": None,
              "levelNoteDe": "Gesprochenes Deutsch mit Bildern. Niveau nicht geprüft, Einschätzung nur nach Format.", "warningDe": None})
            n += 1; print("ADD", eid, lic, mb, "MB", dur.get(p["title"]))
cat["updated"] = "2026-12-08"
json.dump(cat, open(path, "w", encoding="utf-8"), ensure_ascii=False, indent=2); print("added", n)
