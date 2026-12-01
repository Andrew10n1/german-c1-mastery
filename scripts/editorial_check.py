#!/usr/bin/env python3
"""Free automated editorial review pipeline for the German C1 corpus.

No paid API required. Three layers:

1. Local/offline lexical check (always runs): C1 marker density, sentence
   complexity, and over-use of very frequent words (using de_frequency_ranks.json).
2. LanguageTool grammar/style check (optional): pass --languagetool-url with a
   local LanguageTool server (free) or the public non-commercial API.
   Requests are bounded and rate-limited.
3. Local LLM second pass (optional): pass --ollama-url and --ollama-model to run
   a contextual editorial review on your own hardware (e.g. Ollama + qwen2.5).

Output: a JSON report under docs/content/editorial-review-report.json.
This is a triage tool, not a human sign-off. See editorial-review-checklist.md.
"""

from __future__ import annotations

import argparse
import json
import re
import sys
import time
import urllib.error
import urllib.parse
import urllib.request
from pathlib import Path
from typing import Any

ROOT = Path(__file__).resolve().parent.parent
BUNDLE = ROOT / "app/src/main/assets/c1_repo_bundle.json"
ANCHORS = ROOT / "app/src/main/assets/c1_authentic_readings.json"
FREQ = ROOT / "app/src/main/assets/de_frequency_ranks.json"
REPORT = ROOT / "docs/content/editorial-review-report.json"
READING_FILES = [
    "c1_reading_passages.json",
    "c1_reading_passages_long.json",
    "c1_reading_passages_expansion.json",
]

C1_MARKERS = [
    "insofern", "insbesondere", "jedoch", "zwar", "dennoch", "gleichwohl",
    "ferner", "des Weiteren", "im Hinblick auf", "angesichts", "trotz",
    "aufgrund", "mittels", "ungeachtet", "hinsichtlich",
]


def words(text: str) -> list[str]:
    return [w for w in re.split(r"\s+", text.strip()) if w]


def sentences(text: str) -> list[str]:
    return [s for s in re.split(r"[.!?]+", text) if len(s.strip()) > 5]


def lexical_check(text: str, freq: dict[str, int]) -> dict[str, Any]:
    w = words(text)
    if not w:
        return {"wordCount": 0, "score": 0}
    lower = " " + " ".join(w).lower() + " "
    marker_count = sum(1 for m in C1_MARKERS if f" {m.lower()} " in lower)
    frequent = sum(1 for token in w if freq.get(token.strip(".,;:()\"„“").lower(), 99999) < 2000)
    sent = sentences(text)
    avg_sentence = len(w) / max(len(sent), 1)
    score = 0
    score += 30 if 600 <= len(w) <= 1000 else (20 if 500 <= len(w) <= 1100 else 10)
    score += 30 if avg_sentence >= 18 else (25 if avg_sentence >= 15 else (15 if avg_sentence >= 12 else 5))
    score += min(40, int((marker_count / len(w)) * 2000))
    return {
        "wordCount": len(w),
        "avgWordsPerSentence": round(avg_sentence, 1),
        "c1Markers": marker_count,
        "veryFrequentWordRatio": round(frequent / len(w), 3),
        "c1GateScore": score,
    }


def languagetool_check(text: str, url: str, max_chars: int = 18000, delay: float = 3.0) -> list[dict[str, Any]]:
    """Post a bounded chunk to LanguageTool. Returns match dicts.

    The public API (api.languagetool.org/v2/check) requires form-encoded
    parameters; a JSON body is rejected with HTTP 400 ("Missing 'text' or
    'data' parameter"), which this function used to swallow into an empty
    list — so a run against the public API silently reported zero matches
    for every item. Fixed 28 Nov 2026 (automated content checks): the
    request is now form-encoded. A local server that accepted JSON still
    works, since form-encoding is the documented transport for /v2/check.
    """
    chunk = text[:max_chars]
    data = urllib.parse.urlencode(
        {"text": chunk, "language": "de-DE", "level": "picky"}
    ).encode("utf-8")
    req = urllib.request.Request(
        url,
        data=data,
        headers={"Content-Type": "application/x-www-form-urlencoded", "User-Agent": "german-c1-editorial-check/1.0"},
    )
    try:
        with urllib.request.urlopen(req, timeout=60) as response:
            payload = json.loads(response.read().decode("utf-8"))
    except (urllib.error.URLError, TimeoutError) as exc:
        print(f"LanguageTool unavailable: {exc}", file=sys.stderr)
        return []
    time.sleep(delay)  # respect public API rate limits
    return [
        {
            "message": match.get("message", ""),
            "offset": match.get("offset", 0),
            "length": match.get("length", 0),
            "rule": match.get("rule", {}).get("id", ""),
        }
        for match in payload.get("matches", [])
    ]


def ollama_review(text: str, url: str, model: str) -> str:
    prompt = (
        "Du bist ein C1-Deutschlektor. Prüfe den folgenden Text nur auf "
        "Grammatik, Idiomatik, Register und C1-Niveau. Antworte mit einer kurzen "
        "Liste konkreter Beanstandungen oder 'KEINE BEFUNDE'. Text:\n" + text[:12000]
    )
    data = json.dumps({"model": model, "prompt": prompt, "stream": False}).encode("utf-8")
    req = urllib.request.Request(
        url,
        data=data,
        headers={"Content-Type": "application/json"},
    )
    try:
        with urllib.request.urlopen(req, timeout=180) as response:
            payload = json.loads(response.read().decode("utf-8"))
    except (urllib.error.URLError, TimeoutError) as exc:
        print(f"Ollama unavailable: {exc}", file=sys.stderr)
        return ""
    return str(payload.get("response", "")).strip()


def collect_texts() -> list[dict[str, str]]:
    bundle = json.loads(BUNDLE.read_text(encoding="utf-8"))
    items: list[dict[str, str]] = []
    for unit in bundle["curriculumUnits"]:
        content = unit["content"]
        items.append({"id": unit["id"] + ":reading", "text": content["reading"]})
        items.append({"id": unit["id"] + ":grammar", "text": content["grammar"]})
    for filename in READING_FILES:
        path = ROOT / "app/src/main/assets" / filename
        for passage in json.loads(path.read_text(encoding="utf-8"))["readingPassages"]:
            items.append({"id": passage["id"], "text": passage["text"]})
    # 1 Dec 2026 (Instinct): the authentic anchor layer (46 units) carries its
    # own curated German (summaries, vocabulary, comprehension, prompts) and
    # was never swept - include it.
    if ANCHORS.is_file():
        for unit in json.loads(ANCHORS.read_text(encoding="utf-8"))["units"]:
            parts = [unit.get("summaryDe", "")]
            for v in unit.get("vocabulary", []):
                parts += [v.get("expression", ""), v.get("contextSentenceDe", ""), v.get("meaningDe", "")]
            for c in unit.get("comprehension", []):
                parts += [c.get("question", ""), *c.get("options", []), c.get("explanationDe", "")]
            parts += [unit.get("speakingPromptDe", ""), unit.get("writingPromptDe", "")]
            parts += [g.get("patternDe", "") for g in unit.get("grammarPatterns", [])]
            items.append({"id": unit["unitId"] + ":anchor", "text": "\n".join(p for p in parts if p)})
    return items


def main(argv: list[str] | None = None) -> int:
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--languagetool-url", default="", help="LanguageTool check endpoint (local or public)")
    parser.add_argument("--ollama-url", default="", help="Ollama generate endpoint")
    parser.add_argument("--ollama-model", default="qwen2.5:14b", help="Local model for second pass")
    parser.add_argument("--max-items", type=int, default=0, help="Limit items (0 = all)")
    args = parser.parse_args(argv)

    freq = json.loads(FREQ.read_text(encoding="utf-8"))
    items = collect_texts()
    if args.max_items:
        items = items[: args.max_items]

    report: dict[str, Any] = {
        "note": "Automated triage only; not a human editorial sign-off.",
        "itemCount": len(items),
        "items": [],
    }
    for idx, item in enumerate(items, 1):
        entry: dict[str, Any] = {"id": item["id"], **lexical_check(item["text"], freq["ranks"])}
        if args.languagetool_url:
            entry["languageToolMatches"] = languagetool_check(item["text"], args.languagetool_url)
        if args.ollama_url:
            entry["ollamaReview"] = ollama_review(item["text"], args.ollama_url, args.ollama_model)
        report["items"].append(entry)
        if idx % 20 == 0:
            print(f"checked {idx}/{len(items)}", file=sys.stderr)

    REPORT.write_text(json.dumps(report, ensure_ascii=False, indent=2), encoding="utf-8")
    print(f"wrote {REPORT} ({len(items)} items)")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
