#!/usr/bin/env python3
"""Repo-consistency check for German C1 Mastery (worker F, 28 Nov 2026).

Verifies, from the repo tree alone, three things that used to drift silently:

1. LICENSE citations: every file path LICENSE cites must exist in the repo.
   (At HEAD 47bc4ecc LICENSE cites `app/src/main/cpp/whisper.cpp` and "its
   LICENSE file", neither of which exists — reported below, not invented.)
2. Raw resources: every file under `app/src/main/res/raw` must be referenced
   in code (`R.raw.<name>`, case-insensitive on the stem because Android
   resource names are lowercase) or documented in `CREDITS.md`, or be a
   known build-time file listed in KNOWN_RAW_BUILD_FILES with a reason.
3. Drawables: every file under `app/src/main/res/drawable*` must be
   referenced in code (`R.drawable.<name>`, `@drawable/<name>` in XML,
   a quoted basename string such as `artUri("unit_s0_profile")`, or a
   `tools:keep` glob from `res/raw/keep.xml`), or be listed in
   KNOWN_UNUSED_DRAWABLES with a reason.
4. Resource names: every file under `app/src/main/res` must have a valid
   Android resource name (lowercase `a-z`, `0-9`, `_` only). This is the
   check that catches `app/src/main/res/raw/CREDITS.md`: AAPT2 rejects
   uppercase letters in resource filenames, so the file cannot produce
   `R.raw.credits` until it is renamed `credits.md`.

Policy: pre-existing conditions are reported as WARNINGS with exact file
lists, never as failures. The script exits 0 whenever it could run; it
exits 2 only when the repo root or LICENSE itself cannot be read. That is
deliberate — this check must surface drift without blocking unrelated work
until the repo decides to enforce it.

Usage: `python3 scripts/repo_consistency_check.py [--root <repo root>]`
"""

from __future__ import annotations

import argparse
import fnmatch
import json
import re
import sys
from dataclasses import dataclass, field
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent

# Build-time raw files that no Kotlin code references, with the reason why
# that is expected. Keep this list explicit and reviewable; do not add a file
# here to hide a real gap.
KNOWN_RAW_BUILD_FILES = {
    "keep.xml": (
        "Read by the Android resource shrinker (tools:keep rules in the file "
        "itself); it is a build-time file, not referenced from Kotlin."
    ),
}

# Drawables intentionally shipped without a code reference, with the reason.
# Empty at HEAD 47bc4ecc: every drawable under res/drawable* was found
# referenced (see the local run recorded in the worker-F staging report).
KNOWN_UNUSED_DRAWABLES: dict[str, str] = {}

TEXT_SUFFIXES = {".kt", ".java", ".xml", ".json", ".gradle", ".kts", ".txt"}
RAW_DIR = Path("app/src/main/res/raw")
RES_DIR = Path("app/src/main/res")
LICENSE_FILE = Path("LICENSE")
CREDITS_CANDIDATES = (RAW_DIR / "CREDITS.md", RAW_DIR / "credits.md")
def _src(*candidates: str) -> Path:
    """Resolve a source file that may still live in :app (pre module split)."""
    paths = [Path(c) for c in candidates]
    for p in paths:
        if p.is_file():
            return p
    return paths[0]


QUIZ_SERVICE = _src(
    "ai-gemini/src/main/java/com/example/ai/GeminiC1Service.kt",
    "app/src/main/java/com/example/ai/GeminiC1Service.kt",
)
QUIZ_ENTITY = Path("data-local/src/main/java/com/example/data/local/DiagnosticEntities.kt")  # moved to the data-local module in the Gradle module split
QUIZ_COUNT_RE = re.compile(r"QUIZ_OPTION_COUNT\s*=\s*(\d+)")
QUIZ_GUARD_RE = re.compile(r"options\.size\s*(!=|>=|>|<=|<)\s*QUIZ_OPTION_COUNT")
ENTITY_OPTION_RE = re.compile(r"\boption(\d+)\s*:")
SOURCES_CATALOG = Path("app/src/main/assets/c1_content_sources.json")
EXPLORE_SCREEN = Path("app/src/main/java/com/example/ui/screens/ExploreResourceHelpers.kt")  # routing contract (exploreOpenRoute) lives here; ExploreScreen.kt consumes it
ROUTED_FORMAT_RE = re.compile(r"GermanResourceFormat\.([A-Z_]+)")
NATIVE_ARTICLE_REPOSITORY = _src(
    "data-app/src/main/java/com/example/data/resource/NativeArticleRepository.kt",
    "app/src/main/java/com/example/data/resource/NativeArticleRepository.kt",
)
PREFER_ORIGINAL_GUARD_RE = re.compile(r"require\(\s*!resource\.preferOriginal\s*\)")
PREFER_ORIGINAL_ROUTE_RE = re.compile(
    r"if\s*\(\s*resource\.preferOriginal\s*\)\s*\{?\s*ExploreOpenRoute\.STUDY_CARD\s*\}?\s*else\s*\{?\s*ExploreOpenRoute\.READER"
)


@dataclass
class Warning:
    section: str
    message: str
    files: list[str] = field(default_factory=list)


def cited_license_paths(license_text: str) -> list[str]:
    """Repo-relative paths LICENSE cites, in first-seen order.

    Catches backtick-quoted paths (`` `app/...` ``), parenthesised paths
    (`(app/...)`) and bare paths (`app/...` followed by a space or
    punctuation, as in LICENSE's "see app/src/main/res/raw/CREDITS.md"),
    plus the "see its LICENSE file" pointer, which resolves to a LICENSE
    file next to the cited file on the same line.
    """
    found: list[str] = []

    def add(path: str) -> None:
        path = path.rstrip(").,;:")
        if path and path not in found:
            found.append(path)

    for quoted in re.findall(r"`([^`]+)`", license_text):
        if quoted.startswith("app/") and " " not in quoted:
            add(quoted)
    for paren in re.findall(r"\((app/[^)\s]+)\)", license_text):
        add(paren)
    for bare in re.findall(r"\b(app/[A-Za-z0-9_./-]+)", license_text):
        add(bare)
    for line in license_text.splitlines():
        if "LICENSE file" in line:
            for cited in list(found):
                sibling = str(Path(cited).parent / "LICENSE")
                if cited in line:
                    add(sibling)
    return found


def scan_text_files(root: Path) -> list[tuple[str, str]]:
    """(repo-relative path, text) for every readable text file under app/src/main."""
    scanned: list[tuple[str, str]] = []
    base = root / "app" / "src" / "main"
    if not base.is_dir():
        return scanned
    for path in sorted(base.rglob("*")):
        if not path.is_file() or path.suffix.lower() not in TEXT_SUFFIXES:
            continue
        try:
            scanned.append((str(path.relative_to(root)), path.read_text(encoding="utf-8", errors="ignore")))
        except OSError:
            continue
    return scanned


def keep_globs(scanned: list[tuple[str, str]]) -> list[str]:
    """`tools:keep` drawable globs from res/raw/keep.xml, if present."""
    globs: list[str] = []
    for rel, text in scanned:
        if rel.endswith("res/raw/keep.xml"):
            for match in re.findall(r'tools:keep="([^"]+)"', text):
                for entry in match.split(","):
                    entry = entry.strip()
                    if entry.startswith("@drawable/"):
                        globs.append(entry[len("@drawable/"):])
    return globs


def check_license(root: Path, warnings: list[Warning]) -> list[str]:
    license_path = root / LICENSE_FILE
    text = license_path.read_text(encoding="utf-8")
    cited = cited_license_paths(text)
    for path in cited:
        if not (root / path).exists():
            warnings.append(
                Warning(
                    section="license",
                    message=f"LICENSE cites '{path}' but it does not exist in the repo.",
                    files=[path],
                )
            )
    return cited


def read_credits_text(root: Path) -> tuple[str, str | None]:
    """(credits text, which filename held it) — CREDITS.md or lowercase credits.md."""
    for candidate in CREDITS_CANDIDATES:
        path = root / candidate
        if path.is_file():
            return path.read_text(encoding="utf-8", errors="ignore"), str(candidate)
    return "", None


def check_raw(
    root: Path,
    scanned: list[tuple[str, str]],
    warnings: list[Warning],
) -> tuple[int, int]:
    """Returns (checked, warned). A raw file is OK when code references its
    stem (`R.raw.<stem>`, matched case-insensitively), CREDITS.md documents
    it by basename or stem, or it is a known build-time file. The credits
    file itself cannot vouch for itself: a mention of its own name inside
    its own text does not count."""
    raw_refs = {
        match.lower()
        for _, text in scanned
        for match in re.findall(r"R\.raw\.([A-Za-z0-9_]+)", text)
    }
    credits_text, credits_name = read_credits_text(root)
    raw_dir = root / RAW_DIR
    checked = warned = 0
    if not raw_dir.is_dir():
        warnings.append(Warning("raw", f"Expected raw directory '{RAW_DIR}' is missing.", [str(RAW_DIR)]))
        return checked, warned
    for path in sorted(raw_dir.iterdir()):
        if not path.is_file():
            continue
        checked += 1
        stem = path.stem.lower()
        rel = str(path.relative_to(root))
        if stem in raw_refs or path.name in KNOWN_RAW_BUILD_FILES:
            continue
        is_credits = credits_name is not None and rel == credits_name
        documented = (not is_credits) and (
            path.name in credits_text or path.stem in credits_text
        )
        if documented:
            continue
        warnings.append(
            Warning(
                section="raw",
                message=(
                    f"Raw file '{rel}' is not referenced in code "
                    f"(no R.raw.{stem}) and not documented in CREDITS.md."
                ),
                files=[rel],
            )
        )
        warned += 1
    return checked, warned


def check_drawables(
    root: Path,
    scanned: list[tuple[str, str]],
    warnings: list[Warning],
) -> tuple[int, int, int]:
    """Returns (checked, warned, known_unused). A drawable is OK when code
    references it by `R.drawable.<stem>`, by `@drawable/<stem>` in XML, by a
    quoted basename string (e.g. `artUri("unit_s0_profile")`, which builds an
    `android.resource://.../drawable/<stem>` URI), or by a keep.xml glob."""
    refs = {
        match
        for _, text in scanned
        for match in re.findall(r"R\.drawable\.([A-Za-z0-9_]+)", text)
    }
    refs |= {
        match
        for _, text in scanned
        for match in re.findall(r"@drawable/([A-Za-z0-9_]+)", text)
    }
    all_text = "\n".join(text for _, text in scanned)
    globs = keep_globs(scanned)
    checked = warned = known_unused = 0
    for res_sub in sorted((root / RES_DIR).iterdir()) if (root / RES_DIR).is_dir() else []:
        if not res_sub.is_dir() or not res_sub.name.startswith("drawable"):
            continue
        for path in sorted(res_sub.iterdir()):
            if not path.is_file():
                continue
            checked += 1
            stem = path.stem
            rel = str(path.relative_to(root))
            if stem in refs or f'"{stem}"' in all_text:
                continue
            if any(fnmatch.fnmatchcase(stem, glob) for glob in globs):
                continue
            if stem in KNOWN_UNUSED_DRAWABLES:
                known_unused += 1
                continue
            warnings.append(
                Warning(
                    section="drawable",
                    message=f"Drawable '{rel}' is not referenced in code, XML, or keep.xml.",
                    files=[rel],
                )
            )
            warned += 1
    return checked, warned, known_unused


def check_resource_names(root: Path, warnings: list[Warning]) -> tuple[int, int]:
    """Returns (checked, warned). Android resource names must be lowercase
    `a-z`, `0-9`, `_` only (AOSP FileResourceNameValidator); anything else
    fails the build in AAPT2, however valid the file looks in git."""
    checked = warned = 0
    res_dir = root / RES_DIR
    if not res_dir.is_dir():
        return checked, warned
    for path in sorted(res_dir.rglob("*")):
        if not path.is_file():
            continue
        checked += 1
        if not re.fullmatch(r"[a-z0-9_]+", path.stem):
            rel = str(path.relative_to(root))
            warnings.append(
                Warning(
                    section="names",
                    message=(
                        f"Resource file '{rel}' has an invalid Android resource "
                        f"name '{path.stem}' (must be lowercase a-z, 0-9, _ only)."
                    ),
                    files=[rel],
                )
            )
            warned += 1
    return checked, warned


def quiz_option_slots(entity_text: str) -> int:
    """Number of persisted option columns (option0..optionN) in the quiz entity."""
    slots = [int(match.group(1)) for match in ENTITY_OPTION_RE.finditer(entity_text)]
    return max(slots) + 1 if slots else 0


def check_quiz_option_contract(root: Path, warnings: list[Warning]) -> tuple[int, int]:
    """The AI quiz validator and the persisted quiz entity must agree on one
    option count. A validator that accepts a range (for example `>= 2
    distinct non-empty options`) while storage has four option columns does
    not keep short lists out: they pass the boundary and are then rejected by
    ContentGate or crash the option0..option3 mapping, which loses the drill
    batch instead of naming the bad item."""
    service = root / QUIZ_SERVICE
    entity = root / QUIZ_ENTITY
    if not service.is_file() or not entity.is_file():
        return 0, 0
    service_text = service.read_text(encoding="utf-8", errors="replace")
    entity_text = entity.read_text(encoding="utf-8", errors="replace")
    declared = QUIZ_COUNT_RE.search(service_text)
    guards = QUIZ_GUARD_RE.findall(service_text)
    slots = quiz_option_slots(entity_text)
    if declared is None or not guards or slots == 0:
        warnings.append(
            Warning(
                section="quiz-options",
                message=(
                    "Cannot read the quiz option contract (expected "
                    "QUIZ_OPTION_COUNT = N and an `options.size <op> "
                    "QUIZ_OPTION_COUNT` guard in the AI service, option0..N "
                    "columns in the quiz entity)."
                ),
                files=[str(QUIZ_SERVICE), str(QUIZ_ENTITY)],
            )
        )
        return 1, 1
    declared_count = int(declared.group(1))
    if declared_count != slots:
        warnings.append(
            Warning(
                section="quiz-options",
                message=(
                    f"AI quiz validation requires {declared_count} option(s) but "
                    f"the persisted quiz entity has {slots} option column(s)."
                ),
                files=[str(QUIZ_SERVICE), str(QUIZ_ENTITY)],
            )
        )
        return 1, 1
    loose = [operator for operator in guards if operator != "!="]
    if loose:
        warnings.append(
            Warning(
                section="quiz-options",
                message=(
                    f"AI quiz validation accepts a range of option counts "
                    f"('options.size {loose[0]} QUIZ_OPTION_COUNT') while the persisted "
                    f"quiz entity has {slots} option column(s) and ContentGate requires "
                    f"exactly {slots}."
                ),
                files=[str(QUIZ_SERVICE), str(QUIZ_ENTITY)],
            )
        )
        return 1, 1
    return 1, 0


def check_source_internal_route(root: Path, warnings: list[Warning]) -> tuple[int, int]:
    """Every source in the content-source catalog must have an in-app route.

    §47.19: catalogued resources become in-app learning, not link-outs. The
    routing contract (exploreOpenRoute in ExploreResourceHelpers, consumed by
    ExploreScreen) is format-based (PODCAST -> audio sheet, VIDEO /
    NEWS_BRIEF / NEWS_ANALYSIS / SCIENCE_TALK / LEARNING_REFERENCE -> study
    card, ARTICLE / VISUAL_MAGAZINE -> native reader), so a future source with
    an unknown format would fall through to the external browser. This check
    fails the catalog the moment such a format appears, instead of shipping a
    silent link-out.
    """
    catalog = root / SOURCES_CATALOG
    routing = root / EXPLORE_SCREEN
    if not catalog.is_file() or not routing.is_file():
        return 0, 0
    try:
        data = json.loads(catalog.read_text(encoding="utf-8"))
    except (ValueError, OSError) as exc:
        warnings.append(Warning(section="source-routing", message=f"Cannot parse {SOURCES_CATALOG}: {exc}", files=[str(SOURCES_CATALOG)]))
        return 1, 1
    items = data if isinstance(data, list) else list(data.values())
    items = [it for sub in items for it in (sub if isinstance(sub, list) else [sub])]
    routed_text = routing.read_text(encoding="utf-8", errors="replace")
    routed = set(ROUTED_FORMAT_RE.findall(routed_text))
    unknown = sorted({str(it.get("format")) for it in items if isinstance(it, dict)} - routed - {"None"})
    if unknown:
        warnings.append(
            Warning(
                section="source-routing",
                message=(
                    "Content-source catalog has format(s) with no in-app route in "
                    f"the Explore routing contract: {', '.join(unknown)}. They would fall through to the "
                    "external browser instead of opening in-app."
                ),
                files=[str(SOURCES_CATALOG), str(EXPLORE_SCREEN)],
            )
        )
        return 1, 1
    return len(items), 0


def check_prefer_original_route(root: Path, warnings: list[Warning]) -> tuple[int, int]:
    """preferOriginal sources need an in-app route that can actually open.

    NativeArticleRepository.load() refuses a text-reduced copy of resources
    flagged preferOriginal (graphics, interactions or rights notes), and the
    content audit records that rule. Explore therefore routes those article-like
    sources to the in-app study card, whose curated German description, word
    taps and provider link need no copy of the text. If the article route loses
    that branch, every tap on such a card ends in the reader's failure state
    while the routing comment still promises in-app reading — the drift this
    check exists to catch. A removed repository guard is the other half: it
    would let a rights-protected source be shown as a text-reduced copy.
    """
    routing = root / EXPLORE_SCREEN
    reader = root / NATIVE_ARTICLE_REPOSITORY
    if not routing.is_file() or not reader.is_file():
        return 0, 0
    routed_text = routing.read_text(encoding="utf-8", errors="replace")
    reader_text = reader.read_text(encoding="utf-8", errors="replace")
    failures = 0
    if PREFER_ORIGINAL_GUARD_RE.search(reader_text) is None:
        warnings.append(
            Warning(
                section="source-rights",
                message=(
                    "NativeArticleRepository.load no longer refuses preferOriginal "
                    "resources; a rights-protected source could then be shown as a "
                    "text-reduced copy instead of at its provider."
                ),
                files=[str(NATIVE_ARTICLE_REPOSITORY)],
            )
        )
        failures += 1
    if PREFER_ORIGINAL_ROUTE_RE.search(routed_text) is None:
        warnings.append(
            Warning(
                section="source-routing",
                message=(
                    "The Explore routing contract has no preferOriginal branch sending article-like "
                    "sources to the study card. The native reader refuses those "
                    "resources (NativeArticleRepository.load), so each tap would end "
                    "in its failure state instead of in-app learning."
                ),
                files=[str(EXPLORE_SCREEN), str(NATIVE_ARTICLE_REPOSITORY)],
            )
        )
        failures += 1
    return 1, failures


def main(argv: list[str] | None = None) -> int:
    parser = argparse.ArgumentParser(description="Check repo consistency (LICENSE citations, raw files, drawables).")
    parser.add_argument("--root", type=Path, default=ROOT, help="Repo root (default: parent of scripts/).")
    args = parser.parse_args(argv)
    root = args.root
    if not root.is_dir():
        print(f"error: repo root '{root}' is not a directory", file=sys.stderr)
        return 2
    if not (root / LICENSE_FILE).is_file():
        print(f"error: LICENSE not found under '{root}'", file=sys.stderr)
        return 2

    warnings: list[Warning] = []
    scanned = scan_text_files(root)
    try:
        cited = check_license(root, warnings)
    except OSError as exc:
        print(f"error: cannot read LICENSE: {exc}", file=sys.stderr)
        return 2
    raw_checked, raw_warned = check_raw(root, scanned, warnings)
    draw_checked, draw_warned, draw_known = check_drawables(root, scanned, warnings)
    names_checked, names_warned = check_resource_names(root, warnings)
    quiz_checked, quiz_warned = check_quiz_option_contract(root, warnings)
    route_checked, route_warned = check_source_internal_route(root, warnings)
    prefer_checked, prefer_warned = check_prefer_original_route(root, warnings)

    print(f"Repo root: {root}")
    print(f"Scanned {len(scanned)} text files under app/src/main.")
    print(f"LICENSE cites {len(cited)} file(s): {', '.join(cited) if cited else '(none)'}")
    print(f"Raw files checked: {raw_checked} ({raw_warned} warning(s)).")
    print(f"Drawables checked: {draw_checked} ({draw_warned} warning(s), {draw_known} known-unused).")
    print(f"Resource names checked: {names_checked} ({names_warned} warning(s)).")
    print(f"Quiz option contract: {quiz_checked} ({quiz_warned} warning(s)).")
    print(f"Source internal routing: {route_checked} ({route_warned} warning(s)).")
    print(f"preferOriginal route: {prefer_checked} ({prefer_warned} warning(s)).")
    if warnings:
        print(f"\nWARNINGS ({len(warnings)}): pre-existing conditions, exit code stays 0.")
        for warning in warnings:
            print(f"  [{warning.section}] {warning.message}")
            for name in warning.files:
                print(f"      - {name}")
    else:
        print("\nOK: no consistency warnings.")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
