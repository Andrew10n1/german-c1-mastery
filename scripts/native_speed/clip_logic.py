"""Pure logic for native-speed clips (12 Dec 2026). No network, no audio, no whisper import, so it is unit-tested
offline (test_clip_logic.py). Nothing here writes German: cue text is exactly what the speech recogniser heard.
"""
from __future__ import annotations

import hashlib
import re

VOWEL_GROUP = re.compile(r"[aeiouyäöü]+", re.I)
WORD = re.compile(r"[^\W\d_]+(?:['’][^\W\d_]+)?", re.UNICODE)
# Markers of spoken, informal German (fillers, particles, clipped forms). Counted, never shown as content.
INFORMAL = {
    "halt", "eben", "ne", "nee", "nö", "jo", "joa", "ey", "alter", "krass", "geil", "irgendwie", "quasi", "sozusagen",
    "genau", "echt", "voll", "mega", "bisschen", "bissle", "gell", "hald", "ha", "hä", "naja", "na", "okay", "ok",
    "hab", "is", "nich", "nicht'", "nix", "haste", "biste", "kannste", "weißte", "gibt's", "gibts", "geht's", "gehts",
    "isses", "isch", "net", "mer", "mal", "doch", "schon", "eigentlich", "einfach", "so", "ja", "ähm", "äh", "hm", "mhm",
    "boah", "oh", "keine", "ahnung", "digga", "bro", "safe", "cringe", "lol",
}
MAX_CUE_WORDS = 12
MAX_CUE_MS = 6500


def syllables(word: str) -> int:
    return max(1, len(VOWEL_GROUP.findall(word)))


def windows(duration_s: float | None, clip_s: int, count: int) -> list[int]:
    """Start seconds of up to [count] clip windows: skip the first 12% (intro, sponsor read) and the last 8%."""
    if not duration_s or duration_s < clip_s * 1.6:
        return [30] if (duration_s or 0) >= clip_s + 40 or not duration_s else []
    lo, hi = duration_s * 0.12, duration_s * 0.92 - clip_s
    if hi <= lo:
        return [int(lo)]
    if count == 1:
        return [int((lo + hi) / 2)]
    step = (hi - lo) / (count - 1)
    return [int(lo + i * step) for i in range(count)]


def parse_duration(raw: str | None) -> float | None:
    if not raw:
        return None
    raw = raw.strip()
    try:
        if ":" in raw:
            parts = [float(p) for p in raw.split(":")]
            s = 0.0
            for p in parts:
                s = s * 60 + p
            return s
        return float(raw)
    except ValueError:
        return None


def build_cues(words: list[dict], offset_ms: int) -> list[dict]:
    """Group recognised words {w, s, e, p} (seconds, prob) into short timed lines; times become episode-absolute ms."""
    cues: list[dict] = []
    cur: list[dict] = []

    def flush():
        if not cur:
            return
        text = "".join(w["w"] for w in cur).strip()
        text = re.sub(r"\s+", " ", text)
        if WORD.search(text):
            probs = [w["p"] for w in cur]
            cues.append({
                "t": text,
                "s": offset_ms + int(round(cur[0]["s"] * 1000)),
                "e": offset_ms + int(round(cur[-1]["e"] * 1000)),
                "c": round(sum(probs) / len(probs), 3),
                "m": round(min(probs), 3),
            })
        cur.clear()

    for w in words:
        if cur:
            gap = w["s"] - cur[-1]["e"]
            span = (w["e"] - cur[0]["s"]) * 1000
            ends = cur[-1]["w"].strip()[-1:] in ".!?"
            if gap > 0.9 or (ends and len(cur) >= 4) or len(cur) >= MAX_CUE_WORDS or span > MAX_CUE_MS:
                flush()
        cur.append(w)
    flush()
    return cues


def speech_stats(cues: list[dict]) -> dict:
    """Tempo from what was actually spoken: words and syllables over the time inside cues (pauses between lines excluded)."""
    words = [m.group(0) for c in cues for m in WORD.finditer(c["t"])]
    talk_ms = sum(max(0, c["e"] - c["s"]) for c in cues)
    if not words or talk_ms <= 0:
        return {"words": 0, "wpm": 0, "sps": 0.0, "informalPerMin": 0.0, "confidence": 0.0}
    minutes = talk_ms / 60000
    informal = sum(1 for w in words if w.lower() in INFORMAL)
    conf = sum(c["c"] for c in cues) / len(cues)
    return {
        "words": len(words),
        "wpm": int(round(len(words) / minutes)),
        "sps": round(sum(syllables(w) for w in words) / (talk_ms / 1000), 2),
        "informalPerMin": round(informal / minutes, 1),
        "confidence": round(conf, 3),
    }


def accept(stats: dict, clip_ms: int, cues: list[dict], language_prob: float) -> str | None:
    """Reason to drop a clip, or None. Drops music/ads (little speech), non-German, and low-confidence recognition."""
    talk = sum(c["e"] - c["s"] for c in cues)
    if language_prob < 0.8:
        return "language"
    if talk < clip_ms * 0.55:
        return "little-speech"
    if stats["words"] < 120:
        return "few-words"
    if stats["confidence"] < 0.72:
        return "low-confidence"
    return None


def clip_id(feed_id: str, audio_url: str, start_ms: int) -> str:
    h = hashlib.sha1(f"{audio_url}#{start_ms}".encode()).hexdigest()[:10]
    return f"ns_{feed_id}_{h}"
