"""Merges shard outputs into app/src/main/assets/native_speed/clips.json (keeps earlier clips whose id is not rebuilt,
newest first per feed, at most maxPerFeed per feed) and writes a build report next to it."""
import glob, json, os, sys, time

HERE = os.path.dirname(os.path.abspath(__file__))
out_dir = sys.argv[2] if len(sys.argv) > 2 else "app/src/main/assets/native_speed"
run = json.load(open(os.path.join(HERE, "run.json"), encoding="utf-8"))
os.makedirs(out_dir, exist_ok=True)
path = os.path.join(out_dir, "clips.json")
old = json.load(open(path, encoding="utf-8"))["clips"] if os.path.exists(path) else []
new, log, model = [], [], None
for f in sorted(glob.glob(os.path.join(sys.argv[1], "**", "*.json"), recursive=True)):
    d = json.load(open(f, encoding="utf-8"))
    new += d["clips"]; log += d["log"]; model = d.get("model")
by_id = {c["id"]: c for c in old}
by_id.update({c["id"]: c for c in new})
active = {s["id"] for s in json.load(open(os.path.join(HERE, "sources.json"), encoding="utf-8"))["sources"] if s.get("active", True)}
per_feed = {}
for c in sorted(by_id.values(), key=lambda c: (c["feedId"], c.get("pubDate") or "", c["startMs"])):
    if c["feedId"] in active:
        per_feed.setdefault(c["feedId"], []).append(c)
cap = int(run.get("maxPerFeed", 6))
clips = [c for cs in per_feed.values() for c in cs[-cap:]]
clips.sort(key=lambda c: (c["feedId"], c["startMs"]))
json.dump({"schemaVersion": 1, "built": time.strftime("%Y-%m-%d"),
           "asr": {"engine": "faster-whisper", "model": model},
           "noticeDe": "Maschinell transkribiert (Whisper) – modellgeschätzt, nicht von Menschen geprüft. Ton: Originalfolge des Anbieters.",
           "clips": clips}, open(path, "w", encoding="utf-8"), ensure_ascii=False, separators=(",", ":"))
json.dump({"log": log}, open(os.path.join(HERE, "last_build_report.json"), "w", encoding="utf-8"), ensure_ascii=False, indent=1)
print("clips total", len(clips), "new", len(new))
