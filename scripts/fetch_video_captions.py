#!/usr/bin/env python3
"""Tier-1 curation tool: fetch a video's caption track BEFORE it enters the app.

The app never scrapes captions at runtime. The editor runs this script, reviews
the downloaded track (fix auto-caption errors, drop non-German cue noise), then
pastes the cleaned text into app/src/main/assets/c1_video_transcripts.json and
flips the entry's "review" to "reviewed_transcript". Until that human step the
entry stays "auto_transcript" and the app refuses to serve it for study.

Sources supported:
  --arte <programId>   ARTE program (e.g. 104120-000-A): resolves the public
                       player config API, picks the German caption track and
                       downloads its VTT.
  --vtt-url <url>      A direct VTT/SRT URL you already have from the
                       publisher's player.

The script only downloads and validates; it never marks anything "reviewed".
"""

import argparse
import json
import re
import sys
import urllib.request

MAX_BYTES = 1_500_000  # same cap as PodcastTranscriptRepository.parse
GERMAN_MARKERS = re.compile(
    r"\b(der|die|das|und|nicht|ist|sich|mit|für|auch|dass|durch|werden|sehr)\b"
)


def http_get(url: str) -> str:
    req = urllib.request.Request(url, headers={"User-Agent": "Mozilla/5.0"})
    with urllib.request.urlopen(req, timeout=30) as resp:
        data = resp.read(MAX_BYTES + 1)
    if len(data) > MAX_BYTES:
        raise SystemExit(f"Track exceeds {MAX_BYTES} bytes — too large for the app")
    text = data.decode("utf-8", errors="replace")
    if text.lstrip().lower().startswith(("<!doctype html", "<html")):
        raise SystemExit("Got a web page, not a caption track")
    return text


def arte_caption_url(program_id: str, lang: str = "de") -> str | None:
    url = f"https://api.arte.tv/api/player/v2/config/{lang}/{program_id}"
    cfg = json.loads(http_get(url))
    attrs = cfg["data"]["attributes"]
    title = attrs.get("metadata", {}).get("title")
    if title:
        print(f"Programme: {title}", file=sys.stderr)
    captions = attrs.get("captions") or []
    for cap in captions:  # prefer the original German track
        if cap.get("lang", "").startswith(lang) and cap.get("url"):
            return cap["url"]
    for cap in captions:
        if cap.get("url"):
            return cap["url"]
    return None


def validate_vtt(raw: str) -> dict:
    blocks = [b for b in re.split(r"\n\s*\n", raw.replace("\r\n", "\n")) if "-->" in b]
    if not blocks:
        raise SystemExit("No timed cues found — not a usable caption track")
    times = []
    for block in blocks:
        stamp = re.search(r"(\d+:\d+:\d+[.,]\d+)\s*-->", block)
        if stamp:
            h, m, s = re.split(":", stamp.group(1).replace(",", "."))
            times.append(int(h) * 3600 + int(m) * 60 + float(s))
    if times != sorted(times):
        raise SystemExit("Cue timings are not monotonic — track is corrupt")
    cue_lines = []
    for block in blocks:
        lines = block.strip().split("\n")
        timing = next(i for i, line in enumerate(lines) if "-->" in line)
        cue_lines.extend(lines[timing + 1:])
    text = re.sub(r"<[^>]+>", " ", " ".join(cue_lines))
    words = re.findall(r"\w+", text.lower())
    german_hits = len(GERMAN_MARKERS.findall(text.lower()))
    if not words or german_hits / len(words) < 0.08:
        raise SystemExit(
            f"Only {german_hits} of {len(words)} words are common German function "
            "words — wrong track language?"
        )
    return {
        "cues": len(blocks),
        "duration_min": round(times[-1] / 60, 1) if times else 0,
        "chars": len(text),
    }


def main() -> None:
    ap = argparse.ArgumentParser(description=__doc__)
    src = ap.add_mutually_exclusive_group(required=True)
    src.add_argument("--arte", metavar="PROGRAM_ID")
    src.add_argument("--vtt-url", metavar="URL")
    ap.add_argument("--lang", default="de")
    ap.add_argument("--out", help="Write candidate JSON here instead of stdout")
    args = ap.parse_args()

    if args.arte:
        caption_url = arte_caption_url(args.arte, args.lang)
        if not caption_url:
            raise SystemExit(
                "This programme has no caption track in the player config — "
                "pick one with Untertitel (UT) available."
            )
        print(f"Caption track: {caption_url}", file=sys.stderr)
    else:
        caption_url = args.vtt_url

    raw = http_get(caption_url)
    stats = validate_vtt(raw)
    print(f"Validated: {stats['cues']} cues, {stats['duration_min']} min, "
          f"{stats['chars']} chars", file=sys.stderr)

    candidate = {
        "videoId": "REPLACE_ME",
        "titleDe": "REPLACE_ME",
        "sourceName": "REPLACE_ME",
        "pageUrl": "REPLACE_ME",
        "review": "auto_transcript",
        "relatedSkills": ["LISTENING", "VOCABULARY"],
        "noticeDe": "Automatisch erzeugter Untertiteltrack; redaktionelle Prüfung ausstehend.",
        "captionTrackUrl": caption_url,
        "transcriptVtt": raw.strip(),
    }
    out = args.out
    payload = json.dumps(candidate, ensure_ascii=False, indent=2)
    if out:
        with open(out, "w", encoding="utf-8") as fh:
            fh.write(payload)
        print(f"Candidate written to {out} — now review the text by hand, fill in "
              "videoId/titleDe/pageUrl, then set review to reviewed_transcript.",
              file=sys.stderr)
    else:
        print(payload)


if __name__ == "__main__":
    main()
