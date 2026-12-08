# Re-checks podcast_catalogue.json Commons entries against the live Wikimedia Commons API (licence, size, duration, stream URL). Needs network. Usage: python3 -I scripts/check_podcast_catalogue_commons.py app/src/main/assets/podcasts/podcast_catalogue.json
import json, sys, urllib.request, urllib.parse
UA = "SonareCatalogueCheck/1.0 (private learning app)"
cat = json.load(open(sys.argv[1], encoding="utf-8"))
def api(params):
    req = urllib.request.Request("https://commons.wikimedia.org/w/api.php?" + urllib.parse.urlencode(params), headers={"User-Agent": UA})
    return json.load(urllib.request.urlopen(req, timeout=40))
com = [e for e in cat["entries"] if e["pageUrl"].startswith("https://commons.wikimedia.org/wiki/")]
titles = [urllib.parse.unquote(e["pageUrl"].split("/wiki/", 1)[1]).replace("_", " ") for e in com]
d = api({"action": "query", "titles": "|".join(titles), "prop": "imageinfo", "iiprop": "url|size|extmetadata", "format": "json"})
by = {p["title"]: p for p in d["query"]["pages"].values()}
for e, t in zip(com, titles):
    p = by.get(t) or by.get(d.get("query", {}).get("normalized", [{}])[0].get("to", ""))
    if not p or "imageinfo" not in p:
        print("MISSING", t); continue
    ii = p["imageinfo"][0]
    lic = ii["extmetadata"]["LicenseShortName"]["value"]
    dur = ii.get("duration")
    ok_lic = lic.replace(" de", " DE").lower() == e["licenseName"].lower()
    ok_size = ii["size"] == e["audioBytes"]
    ok_dur = dur is not None and abs(round(dur) - e["durationSec"]) <= 1
    ok_url = (e["audioUrl"] is None) or urllib.parse.unquote(e["audioUrl"]) == urllib.parse.unquote(ii["url"].split("?")[0])
    print("OK " if (ok_lic and ok_size and ok_dur and ok_url) else "BAD", e["id"], lic, ok_lic, ok_size, ok_dur, ok_url, dur)
