#!/usr/bin/env python3
"""Run the reviewed AI-evaluation seed against Gemini and fail on output drift."""
from __future__ import annotations

import argparse
import json
import os
import sys
import time
import urllib.error
import urllib.parse
import urllib.request
from pathlib import Path


def load_seed(path: Path) -> dict:
    data = json.loads(path.read_text(encoding="utf-8"))
    cases = data.get("cases")
    if not isinstance(cases, list) or not cases:
        raise ValueError("Golden seed must contain a non-empty cases array.")
    seen = set()
    for case in cases:
        if not isinstance(case, dict):
            raise ValueError("Every golden case must be an object.")
        for required in ("id", "task", "response", "expectedFlags"):
            if required not in case:
                raise ValueError(f"Golden case is missing {required!r}.")
        if case["id"] in seen:
            raise ValueError(f"Duplicate golden case id: {case['id']}")
        seen.add(case["id"])
        if not isinstance(case["expectedFlags"], list) or not all(
            isinstance(flag, str) and flag.strip() for flag in case["expectedFlags"]
        ):
            raise ValueError(f"Invalid expectedFlags for {case['id']}")
    return data


def build_prompt(case: dict, allowed_flags: list[str]) -> str:
    # This case's expected flags are intentionally not included in the request.
    return (
        "You are a strict German C1 response evaluator. Classify the issues or special "
        "judgments evidenced by the response in the context of the task. Some tasks ask "
        "you to inspect feedback or an evaluator judgment itself, not only a learner sentence. "
        "Follow the task framing. Do not invent a language error or flag. "
        "Return only JSON in this exact shape: {\"flags\": [\"...\"]}. "
        "Use only exact strings from the allowed flag vocabulary below. "
        "Return an empty array when no listed flag applies. Each flag may appear at most once.\n\n"
        "Allowed flag vocabulary:\n"
        + json.dumps(allowed_flags, ensure_ascii=False)
        + "\n\nTask:\n"
        + case["task"]
        + "\n\nResponse to evaluate:\n"
        + case["response"]
    )


def extract_flags(payload: dict) -> list[str]:
    try:
        text = payload["candidates"][0]["content"]["parts"][0]["text"]
    except (KeyError, IndexError, TypeError) as error:
        raise ValueError("Gemini response did not contain candidate text.") from error
    parsed = json.loads(text)
    if set(parsed) != {"flags"} or not isinstance(parsed["flags"], list):
        raise ValueError("Gemini output must be exactly {\"flags\": [...]}.")
    if not all(isinstance(flag, str) for flag in parsed["flags"]):
        raise ValueError("Every returned flag must be a string.")
    if len(parsed["flags"]) != len(set(parsed["flags"])):
        raise ValueError("Gemini returned duplicate flags.")
    return sorted(parsed["flags"])


def call_gemini(api_key: str, model: str, prompt: str, timeout: int = 45) -> list[str]:
    url = (
        "https://generativelanguage.googleapis.com/v1beta/models/"
        + urllib.parse.quote(model, safe="")
        + ":generateContent?"
        + urllib.parse.urlencode({"key": api_key})
    )
    body = {
        "contents": [{"role": "user", "parts": [{"text": prompt}]}],
        "generationConfig": {"temperature": 0, "responseMimeType": "application/json"},
    }
    request = urllib.request.Request(
        url,
        data=json.dumps(body).encode("utf-8"),
        headers={"Content-Type": "application/json"},
        method="POST",
    )
    for attempt in range(3):
        try:
            with urllib.request.urlopen(request, timeout=timeout) as response:
                return extract_flags(json.loads(response.read().decode("utf-8")))
        except urllib.error.HTTPError as error:
            body_text = error.read().decode("utf-8", errors="replace")[:1_000]
            if error.code not in (429, 500, 502, 503, 504) or attempt == 2:
                raise RuntimeError(f"Gemini API returned HTTP {error.code}: {body_text}") from error
            time.sleep(2 ** (attempt + 1))
        except (urllib.error.URLError, TimeoutError) as error:
            if attempt == 2:
                raise RuntimeError(f"Gemini request failed: {error}") from error
            time.sleep(2 ** (attempt + 1))
    raise RuntimeError("Gemini retries exhausted.")


def evaluate_seed(seed: dict, api_key: str, model: str) -> dict:
    cases = seed["cases"]
    allowed = sorted({flag for case in cases for flag in case["expectedFlags"]})
    outcomes = []
    for case in cases:
        actual = call_gemini(api_key, model, build_prompt(case, allowed))
        expected = sorted(case["expectedFlags"])
        outcomes.append({
            "id": case["id"],
            "expectedFlags": expected,
            "actualFlags": actual,
            "passed": actual == expected,
        })
        print(
            f"{'PASS' if actual == expected else 'DRIFT'} {case['id']}: "
            f"expected={expected!r} actual={actual!r}"
        )
    return {
        "model": model,
        "caseCount": len(outcomes),
        "passed": all(item["passed"] for item in outcomes),
        "driftCount": sum(not item["passed"] for item in outcomes),
        "results": outcomes,
    }


def main() -> int:
    parser = argparse.ArgumentParser()
    parser.add_argument("--seed", type=Path, default=Path("docs/qa/ai-evaluation-golden-seed.json"))
    parser.add_argument("--output", type=Path, default=Path("build/ai-evaluation-golden/report.json"))
    parser.add_argument("--model", default=os.environ.get("GEMINI_MODEL", "gemini-3.8-flash"))
    parser.add_argument("--api-key", default=os.environ.get("GEMINI_API_KEY"))
    args = parser.parse_args()
    try:
        if not args.api_key:
            raise ValueError("Set GEMINI_API_KEY to run the live golden evaluation.")
        report = evaluate_seed(load_seed(args.seed), args.api_key, args.model)
    except Exception as error:
        report = {"passed": False, "error": str(error)}
    args.output.parent.mkdir(parents=True, exist_ok=True)
    args.output.write_text(json.dumps(report, ensure_ascii=False, indent=2) + "\n", encoding="utf-8")
    print(json.dumps(report, ensure_ascii=False, indent=2))
    return 0 if report.get("passed") else 1


if __name__ == "__main__":
    sys.exit(main())
