#!/usr/bin/env python3
"""Build the Hörbuch clip set from LibriVox recordings + the Project Gutenberg text the readers
used (7 Dec 2026). Runs on a networked machine (the GitHub runner, see
.github/workflows/hoerbuch-clips.yml): downloads section MP3s from archive.org, runs Vosk ASR,
aligns the ASR words to the BOOK text (scripts/hoerbuch_align.py), cuts 45-90 s clips on sentence
boundaries and writes assets + JSON. No German text is written by us: transcripts are the book's
own sentences; audio is the human reading.

Usage:
  python3 scripts/build_hoerbuch_clips.py --config scripts/hoerbuch_works.json \
      --model /path/to/vosk-model-small-de-0.15 --out app/src/main/assets/hoerbuch [--only id,id]
"""
from __future__ import annotations

import argparse
import json
import os
import subprocess
import sys
import tempfile
import time
import urllib.request

sys.path.insert(0, os.path.dirname(__file__))
import hoerbuch_align as h  # noqa: E402

UA = "SonareHoerbuchBuilder/1 (private study app; contact via repository owner)"


def fetch(url: str, dest: str | None = None, retries: int = 4) -> bytes | None:
    last = None
    for i in range(retries):
        try:
            req = urllib.request.Request(url, headers={"User-Agent": UA})
            with urllib.request.urlopen(req, timeout=120) as r:
                data = r.read()
            if dest:
                with open(dest, "wb") as f:
                    f.write(data)
                return None
            return data
        except Exception as e:  # noqa: BLE001
            last = e
            time.sleep(2 + 3 * i)
    raise RuntimeError(f"fetch failed {url}: {last}")


def librivox_sections(book_id: str) -> dict:
    raw = fetch(f"https://librivox.org/api/feed/audiobooks?format=json&id={book_id}&extended=1")
    return json.loads(raw)["books"][0]


def to_wav16k(src: str, dst: str) -> None:
    subprocess.run(["ffmpeg", "-y", "-loglevel", "error", "-i", src, "-ac", "1", "-ar", "16000", dst], check=True)


def asr_words(model, wav_path: str) -> list[h.AsrWord]:
    from vosk import KaldiRecognizer  # imported lazily: unit tests do not need it
    import wave

    wf = wave.open(wav_path, "rb")
    rec = KaldiRecognizer(model, wf.getframerate())
    rec.SetWords(True)
    words: list[h.AsrWord] = []

    def take(res_json: str):
        res = json.loads(res_json)
        for w in res.get("result", []):
            words.append(h.AsrWord(w["word"], float(w["start"]), float(w["end"])))

    while True:
        data = wf.readframes(8000)
        if not data:
            break
        if rec.AcceptWaveform(data):
            take(rec.Result())
    take(rec.FinalResult())
    return words


def cut_clip(src: str, start: float, end: float, dst: str) -> None:
    subprocess.run(
        ["ffmpeg", "-y", "-loglevel", "error", "-ss", f"{start:.2f}", "-to", f"{end:.2f}", "-i", src,
         "-ac", "1", "-ar", "22050", "-c:a", "libmp3lame", "-b:a", "40k", dst],
        check=True,
    )


def clean_markup(raw: str) -> str:
    """Optional per-work clean-up of Gutenberg transcription markup (footnote markers [12],
    /gesperrt/ and #fett# spans). Used only for works that set "cleanMarkup": true, so the sentence
    text of already-built works stays byte-identical."""
    import re
    s = re.sub(r"\[\d+\]", "", raw)
    s = re.sub(r"/([^/\n]{1,60})/", r"\1", s)
    return s.replace("#", "")


def rare_share(tokens: list[str], ranks: dict) -> float:
    toks = [t for t in tokens if len(t) > 3]
    if not toks:
        return 0.0
    return round(sum(1 for t in toks if ranks.get(t, 99999) > 5000) / len(toks), 3)


def main() -> int:
    ap = argparse.ArgumentParser()
    ap.add_argument("--config", default="scripts/hoerbuch_works.json")
    ap.add_argument("--model", required=True)
    ap.add_argument("--out", default="app/src/main/assets/hoerbuch")
    ap.add_argument("--only", default="")
    ap.add_argument("--ranks", default="app/src/main/assets/de_frequency_ranks.json")
    ap.add_argument("--cache", default="", help="directory for cached section MP3 + Vosk words (re-runs skip download+ASR)")
    ap.add_argument("--merge", action="store_true",
                    help="keep works/clips already in the output JSON that are not rebuilt now (use with --only)")
    args = ap.parse_args()

    from vosk import Model, SetLogLevel
    SetLogLevel(-1)
    model = Model(args.model)
    cfg = json.load(open(args.config, encoding="utf-8"))
    ranks = json.load(open(args.ranks, encoding="utf-8"))["ranks"]
    only = {x for x in args.only.split(",") if x}
    os.makedirs(os.path.join(args.out, "clips"), exist_ok=True)

    out_works, out_clips, report = [], [], []
    for work in cfg["works"]:
        if only and work["id"] not in only:
            continue
        print(f"== {work['id']}", flush=True)
        local = os.path.join(os.path.dirname(__file__), "hoerbuch_texts", f"pg{work['gutenbergId']}.txt")
        if os.path.isfile(local):   # pinned copy of the exact public-domain text (provenance)
            raw = open(local, encoding="utf-8").read()
        else:
            raw = fetch(f"https://www.gutenberg.org/cache/epub/{work['gutenbergId']}/pg{work['gutenbergId']}.txt").decode("utf-8")
        body = h.strip_gutenberg(raw)
        if work.get("cleanMarkup"):
            body = clean_markup(body)
        if work.get("textStartMarker"):          # skip front matter / table of contents (marker must occur after it)
            k = body.rfind(work["textStartMarker"]) if work.get("textStartLast") else body.find(work["textStartMarker"])
            if k >= 0:
                body = body[k:]
        sentences, flat = h.book_sentences(body)
        lv = librivox_sections(work["librivoxBookId"])
        by_no = {int(s["section_number"]): s for s in lv["sections"]}
        wk = {k: work[k] for k in ("id", "title", "author", "year", "register", "librivoxUrl", "archiveId", "gutenbergId", "textSource", "note")}
        for k in ("licence", "textEdition", "pickNote"):   # extra provenance, present for works added 9 Dec 2026+
            if work.get(k):
                wk[k] = work[k]
        wk["sections"] = []
        for sec_no in work["sections"]:
            sec = by_no[sec_no]
            url = sec["listen_url"].replace("http://", "https://")
            with tempfile.TemporaryDirectory() as td:
                mp3 = os.path.join(td, "s.mp3")
                wav = os.path.join(td, "s.wav")
                cpath = os.path.join(args.cache, f"{work['id']}_{sec_no}") if args.cache else ""
                if cpath and os.path.isfile(cpath + ".mp3"):
                    mp3 = cpath + ".mp3"
                else:
                    fetch(url, mp3)
                    if cpath:
                        os.makedirs(args.cache, exist_ok=True)
                        with open(mp3, "rb") as a, open(cpath + ".mp3", "wb") as b:
                            b.write(a.read())
                if cpath and os.path.isfile(cpath + ".words.json"):
                    words = [h.AsrWord(*w) for w in json.load(open(cpath + ".words.json", encoding="utf-8"))]
                else:
                    to_wav16k(mp3, wav)
                    words = asr_words(model, wav)
                    if cpath:
                        json.dump([(w.word, w.start, w.end) for w in words], open(cpath + ".words.json", "w", encoding="utf-8"))
                norm = [h.norm_token(w.word) for w in words]
                keep = [i for i, t in enumerate(norm) if t]
                words = [words[i] for i in keep]
                norm = [norm[i] for i in keep]
                win = h.locate_window(norm, flat)
                if win is None:
                    print(f"  section {sec_no}: no window found ({len(words)} asr words) - skipped", flush=True)
                    report.append({"work": work["id"], "section": sec_no, "status": "no-window", "asrWords": len(words)})
                    continue
                lo, hi = win
                mapping = h.align_tokens(norm, flat[lo:hi], lo)
                timed = h.time_sentences(sentences, mapping, words, lo, hi)
                clips = h.pick_clips(timed, max_clips=work.get("maxClipsPerSection"))
                print(f"  section {sec_no}: {len(words)} asr words, window {lo}-{hi}, "
                      f"{sum(t.good for t in timed)}/{len(timed)} good sentences, {len(clips)} clips", flush=True)
                report.append({"work": work["id"], "section": sec_no, "status": "ok", "asrWords": len(words),
                               "goodSentences": sum(t.good for t in timed), "sentences": len(timed), "clips": len(clips)})
                wk["sections"].append({"no": sec_no, "title": sec["title"], "playtimeSec": int(sec["playtime"]), "sourceUrl": url,
                                           "reader": ", ".join(r["display_name"] for r in sec["readers"])})
                for ci, c in enumerate(clips, 1):
                    cid = f"{work['id']}_s{sec_no:02d}_{ci:02d}"
                    cut_clip(mp3, c.start, c.end, os.path.join(args.out, "clips", cid + ".mp3"))
                    sents = h.sentence_times_rel(c)
                    toks = [t for s in c.sentences for t in [h.norm_token(x) for x in h.TOKEN_RE.findall(s.text)] if t]
                    out_clips.append({
                        "id": cid, "workId": work["id"], "sectionNo": sec_no, "sectionTitle": sec["title"],
                        "reader": ", ".join(r["display_name"] for r in sec["readers"]),
                        "startInSection": round(c.start, 2), "endInSection": round(c.end, 2),
                        "durationSec": round(c.duration, 1), "audioFile": f"clips/{cid}.mp3",
                        "matchCoverage": round(c.coverage, 3), "words": len(toks),
                        "avgSentenceWords": round(len(toks) / len(sents), 1), "rareShare": rare_share(toks, ranks),
                        "sentences": sents,
                    })
        out_works.append(wk)

    out_json = os.path.join(args.out, "hoerbuch_clips.json")
    rep_json = os.path.join(args.out, "build_report.json")
    if args.merge and os.path.isfile(out_json):
        old = json.load(open(out_json, encoding="utf-8"))
        rebuilt = {w["id"] for w in out_works}
        out_works = [w for w in old["works"] if w["id"] not in rebuilt] + out_works
        out_clips = [c for c in old["clips"] if c["workId"] not in rebuilt] + out_clips
        if os.path.isfile(rep_json):
            report = [r for r in json.load(open(rep_json, encoding="utf-8")) if r["work"] not in rebuilt] + report

    result = {
        "format": "hoerbuch-v1",
        "labels": {
            "audioDe": "Echte Stimme: Freiwillige von LibriVox (gemeinfrei)",
            "textDe": "Echter Text: Projekt Gutenberg (gemeinfrei) – nicht von uns geschrieben",
            "alignDe": "Satzzeiten per Spracherkennung (Vosk, Apache 2.0) automatisch zugeordnet, nicht von Menschen angehört",
            "textNoteDe": "Gelesen wurde evtl. eine andere Ausgabe: kleine Abweichungen zwischen Text und Stimme sind möglich.",
        },
        "processing": "ASR (vosk-model-small-de) -> difflib alignment to book text -> sentence-boundary cuts (ffmpeg, mono 22.05 kHz, mp3 40 kbit/s)",
        "audioChecked": "script only, not by ear",
        "builtAt": time.strftime("%Y-%m-%d", time.gmtime()),
        # A work without a single usable clip is not shipped (the app and its tests expect every work to have clips).
        "works": [w for w in out_works if any(c["workId"] == w["id"] for c in out_clips)],
        "clips": out_clips,
    }
    with open(out_json, "w", encoding="utf-8") as f:
        json.dump(result, f, ensure_ascii=False, indent=1)
    with open(rep_json, "w", encoding="utf-8") as f:
        json.dump(report, f, ensure_ascii=False, indent=1)
    print(f"wrote {len(out_clips)} clips from {len(out_works)} works")
    return 0 if out_clips else 1


if __name__ == "__main__":
    sys.exit(main())
