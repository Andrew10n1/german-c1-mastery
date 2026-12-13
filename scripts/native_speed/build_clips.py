"""Native-speed clips, step 2 (12 Dec 2026): short windows of real informal German talk (football, Stuttgart/Swabian,
work, everyday chat), transcribed on a GitHub runner with faster-whisper, so the app gets timed lines for podcasts whose
publishers ship no transcript. The audio is NOT copied: the app streams the publisher's own episode file and seeks to the
clip window. The transcript is machine-made and labelled as such in the app (modellgeschätzt).

Usage: python3 -I scripts/native_speed/build_clips.py --shard i --shards n --out OUT.json
Reads scripts/native_speed/sources.json and run.json.
"""
from __future__ import annotations

import argparse, json, os, re, subprocess, sys, tempfile, time, urllib.request
from email.utils import parsedate_to_datetime

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import clip_logic as L  # noqa: E402

HERE = os.path.dirname(os.path.abspath(__file__))
UA = "Mozilla/5.0 (Linux; Android 14) SonareClip/1.0"


def get(url, timeout=30, headers=None):
    h = {"User-Agent": UA}
    h.update(headers or {})
    return urllib.request.urlopen(urllib.request.Request(url, headers=h), timeout=timeout)


def tag(x, name):
    m = re.search(rf"<{name}[^>]*>(?:<!\[CDATA\[)?(.*?)(?:\]\]>)?</{name}>", x, re.S)
    return re.sub(r"\s+", " ", m.group(1)).strip() if m else None


def episodes(feed_url, n):
    x = get(feed_url).read().decode("utf-8", "replace")
    out = []
    for it in re.split(r"<item[\s>]", x)[1:]:
        enc = re.search(r'<enclosure[^>]*url="([^"]+)"[^>]*>', it)
        if not enc or not re.search(r'type="audio/', enc.group(0)):
            continue
        pub = tag(it, "pubDate")
        try:
            ts = parsedate_to_datetime(pub).timestamp() if pub else 0
        except Exception:  # noqa: BLE001
            ts = 0
        out.append({"title": (tag(it, "title") or "").replace("&amp;", "&"), "audioUrl": enc.group(1).replace("&amp;", "&"),
                    "pubDate": pub, "ts": ts, "link": tag(it, "link"), "duration": L.parse_duration(tag(it, "itunes:duration")),
                    "hasTranscript": "<podcast:transcript" in it})
    out.sort(key=lambda e: -e["ts"])
    return out[:n]


def total_size(url, ua):
    try:
        r = get(url, headers={"Range": "bytes=0-1", "User-Agent": ua})
        cr = r.headers.get("Content-Range") or ""
        return (int(cr.split("/")[-1]) if "/" in cr and cr.split("/")[-1].isdigit() else None), r.geturl()
    except Exception:  # noqa: BLE001
        return None, None


def dynamic_ads(url):
    """Two requests that look like different listeners. Different file sizes mean the host stitches ads per request,
    which would move every timestamp, so such feeds are skipped."""
    a, final = total_size(url, UA)
    time.sleep(1)
    b, _ = total_size(url, "Mozilla/5.0 (iPhone; CPU iPhone OS 17_0) AppleCoreMedia/1.0")
    return (a is None or b is None or a != b), a, final


def cut(url, start, seconds, wav):
    subprocess.run(["ffmpeg", "-nostdin", "-loglevel", "error", "-y", "-ss", str(start), "-t", str(seconds),
                    "-user_agent", UA, "-i", url, "-ac", "1", "-ar", "16000", wav], check=True, timeout=600)


def read_wav(path):
    import wave
    import numpy as np
    with wave.open(path, "rb") as w:
        return np.frombuffer(w.readframes(w.getnframes()), dtype=np.int16).astype(np.float32) / 32768.0


def main():
    ap = argparse.ArgumentParser()
    ap.add_argument("--shard", type=int, default=0)
    ap.add_argument("--shards", type=int, default=1)
    ap.add_argument("--out", required=True)
    a = ap.parse_args()
    run = json.load(open(os.path.join(HERE, "run.json"), encoding="utf-8"))
    sources = [s for s in json.load(open(os.path.join(HERE, "sources.json"), encoding="utf-8"))["sources"] if s.get("active", True)]
    only = set(filter(None, (run.get("only") or "").split(",")))
    if only:
        sources = [s for s in sources if s["id"] in only]
    mine = [s for i, s in enumerate(sources) if i % a.shards == a.shard]
    from faster_whisper import WhisperModel  # noqa: E402
    model = WhisperModel(run.get("model", "large-v3-turbo"), device="cpu", compute_type="int8",
                         cpu_threads=os.cpu_count() or 4)
    clip_s = int(run.get("clipSeconds", 240))
    clips, log = [], []
    for s in mine:
        try:
            eps = episodes(s["feedUrl"], int(run.get("episodesPerFeed", 2)))
        except Exception as e:  # noqa: BLE001
            log.append({"feed": s["id"], "error": f"feed: {e}"[:120]}); continue
        for ep in eps:
            dyn, size, final = dynamic_ads(ep["audioUrl"])
            if dyn:
                log.append({"feed": s["id"], "episode": ep["title"], "skip": "dynamic-ads-or-no-range"}); continue
            for start in L.windows(ep["duration"], clip_s, int(run.get("windowsPerEpisode", 2))):
                t0 = time.time()
                with tempfile.TemporaryDirectory() as d:
                    wav = os.path.join(d, "c.wav")
                    try:
                        cut(ep["audioUrl"], start, clip_s, wav)
                        # 13 Dec: faster-whisper's own decoder (PyAV) failed on the runner with "open() got an
                        # unexpected keyword argument 'metadata_errors'"; hand it samples read from the wav instead.
                        segs, info = model.transcribe(read_wav(wav), beam_size=2, word_timestamps=True, vad_filter=True,
                                                      condition_on_previous_text=False)
                        words = [{"w": w.word, "s": w.start, "e": w.end, "p": w.probability}
                                 for seg in segs for w in (seg.words or [])]
                    except Exception as e:  # noqa: BLE001
                        log.append({"feed": s["id"], "episode": ep["title"], "start": start, "error": str(e)[:120]}); continue
                lang_p = info.language_probability if info.language == "de" else 0.0
                cues = L.build_cues(words, start * 1000)
                stats = L.speech_stats(cues)
                why = L.accept(stats, clip_s * 1000, cues, lang_p)
                log.append({"feed": s["id"], "episode": ep["title"], "start": start, "lang": info.language,
                            "langP": round(info.language_probability, 3), "drop": why, "secs": round(time.time() - t0), **stats})
                print(s["id"], start, why, stats, f"{time.time() - t0:.0f}s", flush=True)
                if why:
                    continue
                clips.append({
                    "id": L.clip_id(s["id"], ep["audioUrl"], start * 1000),
                    "feedId": s["id"], "show": s["name"], "publisher": s.get("publisher"), "websiteUrl": s.get("websiteUrl"),
                    "episodeTitle": ep["title"], "episodeUrl": ep["link"], "audioUrl": ep["audioUrl"],
                    "audioBytes": size, "pubDate": ep["pubDate"],
                    "startMs": start * 1000, "endMs": start * 1000 + clip_s * 1000,
                    "topics": s.get("topics", []), "accent": s.get("accent"),
                    **{k: stats[k] for k in ("wpm", "sps", "informalPerMin", "confidence", "words")},
                    "cues": cues,
                })
    json.dump({"clips": clips, "log": log, "model": run.get("model", "large-v3-turbo")},
              open(a.out, "w", encoding="utf-8"), ensure_ascii=False)
    print("clips", len(clips))


if __name__ == "__main__":
    main()
