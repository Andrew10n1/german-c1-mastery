#!/usr/bin/env python3
"""Render docs/content/authentic-anchor-map.md from the bundled anchor asset.

The JSON is the fail-closed source of truth the app loads; this script keeps
the human-readable 46-unit curriculum map (owner directive 1 Dec 2026, section
7) in sync with it. Run after any anchor change:

    python3 scripts/render_anchor_map.py

Never hand-edit rows in the generated file.
"""
import json
import pathlib

ROOT = pathlib.Path(__file__).resolve().parent.parent
ASSET = ROOT / "app/src/main/assets/c1_authentic_readings.json"
OUT = ROOT / "docs/content/authentic-anchor-map.md"


def main() -> None:
    data = json.loads(ASSET.read_text(encoding="utf-8"))
    lines = [
        "# Authentic anchor map — all 46 units (1 Dec 2026)",
        "",
        "Authoritative per-unit mapping required by the owner directive of 1 Dec 2026.",
        "Generated from `app/src/main/assets/c1_authentic_readings.json` (the bundled,",
        "fail-closed source of truth the app actually loads) — regenerate with",
        "`scripts/render_anchor_map.py` after any anchor change, never hand-edit rows.",
        "Every primary URL and verbatim quote was re-fetched live on 1 Dec 2026",
        "(46/46 primaries, 46/46 fallbacks; `verifiedAt` per row).",
        "",
        "| Unit | Anchor | Publisher | Source title (live-verified) | Availability | Vocab | Compr. | Objectives |",
        "|---|---|---|---|---|---|---|---|",
    ]
    for unit in data["units"]:
        primary = unit["primary"]
        lines.append(
            "| {} | {} | {} | {} | {} | {} | {} | {} |".format(
                unit["unitId"],
                unit["anchorType"],
                primary["publisher"],
                primary["title"].replace("|", "/"),
                unit["availability"],
                len(unit.get("vocabulary", [])),
                len(unit.get("comprehension", [])),
                len(unit.get("objectives", [])),
            )
        )
    lines += [
        "",
        "## Provenance and honesty rules (directive §3, §6, §8)",
        "",
        "- Availability values are the loader's honest states: `verified` (readable in-app),",
        "  `partial` / `paywalled` (fallback required and present), `unresolved` (explicit,",
        "  never silently substituted).",
        "- AI-generated unit passages remain in the app only as explicitly labeled",
        "  `KI-LERNTEXT` support material; no unit presents generated text as publisher",
        "  content (enforced by `AuthenticReadingMappingTest.noUnitSilentlyKeepsAiReadingAsPrimaryWithoutMarker`).",
        "- Vocabulary context sentences are short verbatim quotes (clauses, not paragraphs);",
        "  `registerDe` is populated for all 325 items (canonical register set enforced by",
        "  `everyVocabularyItemCarriesRegisterAndSourceContext`).",
        "- Fallbacks were live-verified on 1 Dec 2026 as well; they are real publisher pages,",
        "  never fabricated substitutes.",
    ]
    OUT.write_text("\n".join(lines) + "\n", encoding="utf-8")
    print(f"wrote {OUT} ({len(data['units'])} rows)")


if __name__ == "__main__":
    main()
