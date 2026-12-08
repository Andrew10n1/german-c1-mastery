# Re-checks podcast_catalogue.json archive.org entries against archive.org metadata (licenseurl, file size, length). Needs network. Usage: python3 -I scripts/check_podcast_catalogue_archive.py app/src/main/assets/podcasts/podcast_catalogue.json
import json, sys, urllib.request, urllib.parse
UA = "SonareCatalogueCheck/1.0 (private learning app)"
cat = json.load(open(sys.argv[1], encoding="utf-8"))
for e in cat["entries"]:
    u = e.get("audioUrl") or ""
    if not u.startswith("https://archive.org/download/"):
        continue
    item, fname = u[len("https://archive.org/download/"):].split("/", 1)
    d = json.load(urllib.request.urlopen(urllib.request.Request("https://archive.org/metadata/" + item, headers={"User-Agent": UA}), timeout=40))
    lic = d["metadata"].get("licenseurl")
    f = next((x for x in d["files"] if x["name"] == fname), None)
    sizes_ok = f is not None and int(f["size"]) == e["audioBytes"]
    # derivative mp3 length is unreliable for VBR; compare with the original flac/ogg length
    lens = [float(x["length"]) for x in d["files"] if x.get("length") and x["name"].endswith((".flac", ".ogg"))]
    dur_ok = any(abs(l - e["durationSec"]) <= 1 for l in lens)
    print("OK " if (lic and "by/3.0/de" in lic and sizes_ok and dur_ok) else "BAD", e["id"], lic, f is not None, sizes_ok, dur_ok, d["metadata"].get("title"))
