#!/usr/bin/env python3
"""Bug-pattern sweep for German C1 Mastery (29 Nov 2026).

Scans the repo tree for the bug CLASSES the whole-app bug scan of 29 Nov 2026
actually found (177 findings: P0 3, P1 52, P2 122 — see
`docs/qa/bug-prevention-2026-11-29.md` and
`files/bug-scan/report-2026-11-29.md` in the goal workspace). Every check
below is derived from a real finding in that baseline report; no pattern
was invented.

Checks (each is one function; each finding carries file:line + the matched
text so a human can triage it in seconds):

1. force_unwrap — `!!` in Kotlin code (P0-1 class is the sibling
   `repeat(lineCount - 1)`; `!!` sites in the baseline: A-13
   `session.activeBeat!!`, P2-9 `sleepTimer!!`, E-P2-14 `result!!`).
   String literals and comments are blanked before matching, so a `!!`
   inside a user-visible string is not flagged.
2. repeat_negative — `repeat(<expr with a subtraction>)`, e.g.
   `repeat(lineCount - 1)` (P0-1, `DsSkeleton.kt:79-81`: `repeat(-1)` throws
   `IllegalArgumentException` and crashes the screen).
3. division_by_subtraction — a divisor written as `(x - 1)` (P2-26:
   `AnchorWaveformHero` divides by `barCount - 1`, which is 0 when
   `barCount == 1`).
4. unstructured_concurrency — `GlobalScope`, `runBlocking(` and
   `MainScope(` in shipped code (D-37: fire-and-forget `MainScope()` per
   plan build; `runBlocking` on a calling thread blocks it).
5. swallowed_exception — `catch` blocks whose body is empty or
   comment-only (the scan's "catch-all swallows" sweep).
6. unsafe_first — `.first()` on a collection that may be empty (S-05
   `section.tasks.first()`, E-P1-6 `pillarSnapshots.first()`, A-17,
   D21 `getModuleForPillar`). `.firstOrNull()` is safe and never flagged;
   receivers that cannot be empty (`listOf(...)`, `.entries`, `.values()`)
   are excluded.
7. unsafe_valueof — `.valueOf(` on a model/JSON-controlled string (D-06:
   `WritingOriginalValidity.valueOf(...)` throws on any unexpected token;
   C-D5: `UnitVisualMotionStyle.valueOf(...)`). `String.valueOf` never
   throws and is excluded.
8. map_getvalue — `Map.getValue(key)` (E-P2-10: dock icons use
   `Map.getValue`, which throws if a key is ever missing; B P2-15).
9. todo_marker — `TODO` / `FIXME` in shipped code (the scan's sweep).
10. room_migration — the highest-value check (P0-2/C-D1 and P0-3/C-D2):
    parse the `Migration(a, b)` objects in `AppDatabase.kt` and the Room
    schema JSONs under `app/schemas/`, then verify (a) the migration chain
    is contiguous from its first version to the declared database version,
    (b) every entity table in the latest schema has a `CREATE TABLE` in
    some migration, (c) every entity column in the latest schema is created
    by some migration (`CREATE TABLE` column list or `ALTER TABLE ... ADD
    COLUMN`), (d) the `@Database version` matches the latest schema export.
    Only migration SQL counts: a table Room creates from the entity on a
    fresh install has no upgrade path, which is exactly the defect. A chain
    that starts above v1 is accepted only when `AppDatabase.kt` records
    why (e.g. "chain starts at 3 by design" / "v1/v2 never shipped") —
    otherwise it is flagged, because an undocumented start is how P0-3
    happened. Also flags `Migration` objects defined but not registered in
    the `migrations` list.

Policy: the script is fail-closed. It exits 1 when any check finds
anything, 0 when clean, and 2 only when it cannot run (repo root missing,
`AppDatabase.kt` or the schema directory absent). It never invents a
finding: every finding quotes the matched text.

Triage workflow: a finding is either fixed, or reviewed as safe and added
to ALLOWLIST below as (check, path-substring, snippet-substring) with a
reason in the comment. The allowlist is empty at first: the first run's
output is the triage input, and the weekly scan reports only NEW findings
against the baseline (see the prevention doc).

Usage:
    python3 scripts/bug_pattern_sweep.py [--root <repo root>] [--json <path>]
"""

from __future__ import annotations

import argparse
import json
import re
import sys
from dataclasses import dataclass, field
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent

# 2 Dec 2026 (Instinct, audit F6): after the 1 Dec module split the sweep scans
# every <module>/src/main tree and reads schemas from data-local.
APP_MAIN = Path("src/main")  # relative to each module directory
SCHEMAS_DIR = Path("data-local/schemas/com.example.data.local.AppDatabase")


def main_trees(root: Path) -> list[Path]:
    """Every <module>/src/main directory directly under the repo root."""
    return sorted(p for p in root.glob("*/src/main") if p.is_dir())
KT_SUFFIXES = {".kt", ".java"}
TODO_SUFFIXES = {".kt", ".java", ".xml"}

# Reviewed-safe sites, as (check, repo-relative-path-substring,
# snippet-substring). A finding is suppressed only when all three match.
# Empty at 29 Nov 2026: nothing has been reviewed yet — the first run's
# output is the triage input. Add entries here with a dated reason, never
# to hide a real gap.
ALLOWLIST: list[tuple[str, str, str]] = []


@dataclass
class Finding:
    check: str
    file: str
    line: int
    message: str
    snippet: str = ""

    def as_dict(self) -> dict:
        return {
            "check": self.check,
            "file": self.file,
            "line": self.line,
            "message": self.message,
            "snippet": self.snippet,
        }


# ---------------------------------------------------------------------------
# Text views
# ---------------------------------------------------------------------------

_STRING_RE = re.compile(
    r'"""(?:[^"]|"[^"]|""[^"])*"""|"(?:\\.|[^"\\])*"',
    re.DOTALL,
)
_LINE_COMMENT_RE = re.compile(r"//[^\n]*")
_BLOCK_COMMENT_RE = re.compile(r"/\*.*?\*/", re.DOTALL)


def _blank(match: re.Match[str]) -> str:
    """Replace matched text with spaces, preserving newlines (so line
    numbers in the blanked view still match the original file)."""
    return "".join("\n" if ch == "\n" else " " for ch in match.group(0))


def strip_strings_only(text: str) -> str:
    """Blank string literals only, keeping comments (and line numbers).

    Used by the TODO check: a TODO marker lives in a comment, while the
    word "TODO" inside a string literal is data — e.g. the placeholder
    list `listOf("Lorem", "TODO", "N/A")` in AiOutputGuard, or a prompt
    telling the model not to emit "TODO" text.
    """
    return _STRING_RE.sub(_blank, text)


def strip_comments_and_strings(text: str) -> str:
    """Blank string literals and comments, keeping line numbers intact.

    Limitation (documented, not hidden): code inside `${...}` string
    templates is blanked along with the string, so patterns inside a
    template expression are not scanned.
    """
    text = _STRING_RE.sub(_blank, text)
    text = _BLOCK_COMMENT_RE.sub(_blank, text)
    text = _LINE_COMMENT_RE.sub(_blank, text)
    return text


def scan_kotlin_files(root: Path) -> list[tuple[str, str, str]]:
    """(repo-relative path, raw text, blanked text) for every Kotlin/Java
    file under app/src/main, plus raw text for .xml files (TODO check)."""
    scanned: list[tuple[str, str, str]] = []
    paths = [p for base in main_trees(root) for p in sorted(base.rglob("*"))]
    for path in paths:
        if not path.is_file():
            continue
        suffix = path.suffix.lower()
        if suffix not in KT_SUFFIXES and suffix != ".xml":
            continue
        try:
            raw = path.read_text(encoding="utf-8", errors="ignore")
        except OSError:
            continue
        rel = str(path.relative_to(root))
        scanned.append((rel, raw, strip_comments_and_strings(raw)))
    return scanned


# ---------------------------------------------------------------------------
# Helpers
# ---------------------------------------------------------------------------

def _line_number(text: str, pos: int) -> int:
    return text.count("\n", 0, pos) + 1


def _line_at(text: str, pos: int) -> str:
    start = text.rfind("\n", 0, pos) + 1
    end = text.find("\n", pos)
    if end == -1:
        end = len(text)
    return text[start:end].strip()


def _matching_paren(text: str, open_pos: int) -> int:
    """Index of the ')' matching the '(' at open_pos, or -1."""
    depth = 0
    for i in range(open_pos, len(text)):
        ch = text[i]
        if ch == "(":
            depth += 1
        elif ch == ")":
            depth -= 1
            if depth == 0:
                return i
    return -1


def _is_allowed(finding: Finding) -> bool:
    for check, path_sub, snippet_sub in ALLOWLIST:
        if (
            finding.check == check
            and path_sub in finding.file
            and snippet_sub in finding.snippet
        ):
            return True
    return False


# ---------------------------------------------------------------------------
# Pattern checks (all run on the blanked view unless noted)
# ---------------------------------------------------------------------------

def check_force_unwrap(scanned: list[tuple[str, str, str]], findings: list[Finding]) -> int:
    checked = 0
    for rel, _raw, blanked in scanned:
        if not rel.endswith((".kt", ".java")):
            continue
        checked += 1
        for match in re.finditer(r"!!", blanked):
            line = _line_number(blanked, match.start())
            snippet = _line_at(blanked, match.start())
            finding = Finding(
                "force_unwrap", rel, line,
                "Force unwrap (!!) — throws NullPointerException if the receiver is null.",
                snippet,
            )
            if not _is_allowed(finding):
                findings.append(finding)
    return checked


def check_repeat_negative(scanned: list[tuple[str, str, str]], findings: list[Finding]) -> int:
    checked = 0
    for rel, _raw, blanked in scanned:
        if not rel.endswith((".kt", ".java")):
            continue
        checked += 1
        for match in re.finditer(r"\brepeat\s*\(", blanked):
            close = _matching_paren(blanked, match.end() - 1)
            if close == -1:
                continue
            arg = blanked[match.end():close].replace("->", "")
            if "-" in arg and not _coerced_non_negative(arg):
                line = _line_number(blanked, match.start())
                snippet = _line_at(blanked, match.start())
                finding = Finding(
                    "repeat_negative", rel, line,
                    "repeat() with a subtraction in its argument — a negative count "
                    "throws IllegalArgumentException (P0-1 class: repeat(lineCount - 1)).",
                    snippet,
                )
                if not _is_allowed(finding):
                    findings.append(finding)
    return checked


_COERCE_RE = re.compile(r"\.coerceAtLeast\(\s*(\d+(?:\.\d+)?)[fF]?\s*\)\s*$")
_COERCE_PREFIX_RE = re.compile(r"\.coerceAtLeast\(\s*(\d+(?:\.\d+)?)[fF]?\s*\)")


def _coerced_non_negative(expr: str) -> bool:
    """True when the expression ends with .coerceAtLeast(<non-negative
    literal>), which guarantees the value cannot go negative (the P0-1 fix
    shape: repeat((lineCount - 1).coerceAtLeast(0)))."""
    match = _COERCE_RE.search(expr.strip())
    if match is None:
        return False
    try:
        return float(match.group(1)) >= 0
    except ValueError:
        return False


def _has_top_level_minus(expr: str) -> bool:
    """True when the expression contains a subtraction at paren depth 0
    (e.g. `barCount - 1`). A minus nested inside a call — `1f + exp(-a)`
    — cannot make the whole divisor zero and does not count."""
    depth = 0
    for i, ch in enumerate(expr):
        if ch == "(":
            depth += 1
        elif ch == ")":
            depth -= 1
        elif ch == "-" and depth == 0 and i > 0:
            if expr[i:i + 2] == "->":
                continue
            if expr[i - 1] in "(,":
                continue
            return True
    return False


def check_division_by_subtraction(scanned: list[tuple[str, str, str]], findings: list[Finding]) -> int:
    checked = 0
    for rel, _raw, blanked in scanned:
        if not rel.endswith((".kt", ".java")):
            continue
        checked += 1
        for match in re.finditer(r"/\s*\(", blanked):
            close = _matching_paren(blanked, match.end() - 1)
            if close == -1:
                continue
            divisor = blanked[match.end():close].replace("->", "")
            if not _has_top_level_minus(divisor):
                continue
            after = blanked[close + 1:close + 40]
            guard = _COERCE_PREFIX_RE.match(after.lstrip())
            if guard is not None and float(guard.group(1)) >= 0:
                continue
            line = _line_number(blanked, match.start())
            snippet = _line_at(blanked, match.start())
            finding = Finding(
                "division_by_subtraction", rel, line,
                "Division by an expression with a top-level subtraction — the divisor "
                "can be 0 (P2-26 class: divide by barCount - 1).",
                snippet,
            )
            if not _is_allowed(finding):
                findings.append(finding)
    return checked


_UNSTRUCTURED_RE = [
    (re.compile(r"\bGlobalScope\b"), "GlobalScope — unstructured coroutine, not tied to any lifecycle; prefer a scoped launcher."),
    (re.compile(r"\brunBlocking\b"), "runBlocking — blocks the calling thread; never use on Main or in a suspend function."),
    (re.compile(r"\bMainScope\b"), "MainScope() — a fire-and-forget scope with no lifecycle; prefer a ViewModel/lifecycle scope."),
]


def check_unstructured_concurrency(scanned: list[tuple[str, str, str]], findings: list[Finding]) -> int:
    checked = 0
    for rel, _raw, blanked in scanned:
        if not rel.endswith((".kt", ".java")):
            continue
        checked += 1
        for pattern, message in _UNSTRUCTURED_RE:
            for match in pattern.finditer(blanked):
                line_text = _line_at(blanked, match.start())
                if line_text.startswith("import "):
                    continue
                line = _line_number(blanked, match.start())
                finding = Finding("unstructured_concurrency", rel, line, message, line_text)
                if not _is_allowed(finding):
                    findings.append(finding)
    return checked


def check_swallowed_exceptions(scanned: list[tuple[str, str, str]], findings: list[Finding]) -> int:
    checked = 0
    for rel, _raw, blanked in scanned:
        if not rel.endswith((".kt", ".java")):
            continue
        checked += 1
        for match in re.finditer(r"\bcatch\s*\([^)]*\)\s*\{", blanked):
            open_pos = match.end() - 1
            depth = 0
            close = -1
            for i in range(open_pos, len(blanked)):
                if blanked[i] == "{":
                    depth += 1
                elif blanked[i] == "}":
                    depth -= 1
                    if depth == 0:
                        close = i
                        break
            if close == -1:
                continue
            body = blanked[open_pos + 1:close].strip()
            if body == "":
                line = _line_number(blanked, match.start())
                snippet = _line_at(blanked, match.start())
                finding = Finding(
                    "swallowed_exception", rel, line,
                    "catch block with an empty body — the exception is swallowed silently.",
                    snippet,
                )
                if not _is_allowed(finding):
                    findings.append(finding)
    return checked


_LITERAL_RECEIVERS = ("listOf(", "setOf(", "arrayOf(")


def check_unsafe_first(scanned: list[tuple[str, str, str]], findings: list[Finding]) -> int:
    checked = 0
    for rel, _raw, blanked in scanned:
        if not rel.endswith((".kt", ".java")):
            continue
        checked += 1
        for match in re.finditer(r"\.first\(\)", blanked):
            line_text = _line_at(blanked, match.start())
            before = line_text[: line_text.find(".first()")]
            if any(lit in before for lit in _LITERAL_RECEIVERS):
                continue
            if ".entries.first()" in line_text or ".values().first()" in line_text:
                continue
            if _is_flow_first(before):
                continue
            line = _line_number(blanked, match.start())
            finding = Finding(
                "unsafe_first", rel, line,
                ".first() on a possibly-empty collection — throws NoSuchElementException; "
                "use firstOrNull() with an empty-state branch.",
                line_text,
            )
            if not _is_allowed(finding):
                findings.append(finding)
    return checked


_FLOW_FIRST_RE = re.compile(r"\b\w+Flow\b")


def _is_flow_first(before: str) -> bool:
    """True when .first() is a Flow terminal operator, not a collection
    call: DataStore `.data.first()` and DAO `observe*().first()` suspend
    for the first emission and never throw NoSuchElementException."""
    return (
        re.search(r"\.data\b", before) is not None
        or "observe" in before
        or _FLOW_FIRST_RE.search(before) is not None
    )


def check_unsafe_valueof(scanned: list[tuple[str, str, str]], findings: list[Finding]) -> int:
    checked = 0
    for rel, _raw, blanked in scanned:
        if not rel.endswith((".kt", ".java")):
            continue
        checked += 1
        for match in re.finditer(r"\.valueOf\s*\(", blanked):
            line_text = _line_at(blanked, match.start())
            if "String.valueOf(" in line_text:
                continue
            line = _line_number(blanked, match.start())
            finding = Finding(
                "unsafe_valueof", rel, line,
                ".valueOf() on a model/JSON-controlled string — throws IllegalArgumentException "
                "on any unexpected token (D-06 class); parse leniently with a safe default.",
                line_text,
            )
            if not _is_allowed(finding):
                findings.append(finding)
    return checked


def check_map_getvalue(scanned: list[tuple[str, str, str]], findings: list[Finding]) -> int:
    checked = 0
    for rel, _raw, blanked in scanned:
        if not rel.endswith((".kt", ".java")):
            continue
        checked += 1
        for match in re.finditer(r"\.getValue\s*\(", blanked):
            line_text = _line_at(blanked, match.start())
            if line_text.startswith("import ") or "operator fun getValue" in line_text:
                continue
            line = _line_number(blanked, match.start())
            finding = Finding(
                "map_getvalue", rel, line,
                "Map.getValue(key) — throws NoSuchElementException if the key is missing; "
                "use getOrDefault / getOrElse (E-P2-10 class).",
                line_text,
            )
            if not _is_allowed(finding):
                findings.append(finding)
    return checked


def check_todo_markers(scanned: list[tuple[str, str, str]], findings: list[Finding]) -> int:
    checked = 0
    for rel, raw, _blanked in scanned:
        if not any(rel.endswith(suffix) for suffix in TODO_SUFFIXES):
            continue
        checked += 1
        # Strings blanked, comments kept: the word TODO inside a string
        # literal is data, not a marker.
        view = strip_strings_only(raw)
        for match in re.finditer(r"\b(TODO|FIXME)\b", view):
            line = _line_number(view, match.start())
            snippet = _line_at(view, match.start())
            finding = Finding(
                "todo_marker", rel, line,
                f"{match.group(1)} marker in shipped code — resolve it or track it, do not ship it silently.",
                snippet,
            )
            if not _is_allowed(finding):
                findings.append(finding)
    return checked


# ---------------------------------------------------------------------------
# Room schema-vs-migration cross-check (P0-2/C-D1, P0-3/C-D2)
# ---------------------------------------------------------------------------

_MIGRATION_RE = re.compile(r"\bMigration\(\s*(\d+)\s*,\s*(\d+)\s*\)")
_MIGRATION_OBJECT_RE = re.compile(
    r"(?:private\s+)?(?:val|var)\s+(MIGRATION_\d+_\d+)\s*=\s*object\s*:\s*Migration\(\s*(\d+)\s*,\s*(\d+)\s*\)"
)
_MIGRATIONS_LIST_RE = re.compile(
    r"(?:internal\s+)?val\s+migrations\s*:\s*List<Migration>\s*=\s*listOf\((.*?)\)",
    re.DOTALL,
)
_CREATE_TABLE_RE = re.compile(
    r"CREATE\s+TABLE\s+(?:IF\s+NOT\s+EXISTS\s+)?[`\"]?([A-Za-z_][\w]*)[`\"]?\s*\(",
    re.IGNORECASE,
)
_ALTER_TABLE_RE = re.compile(
    r"ALTER\s+TABLE\s+[`\"]?([A-Za-z_][\w]*)[`\"]?\s+ADD\s+COLUMN\s+[`\"]?([A-Za-z_][\w]*)",
    re.IGNORECASE,
)
_EXEC_SQL_RE = re.compile(r"\bexecSQL\(\s*(?:\"\"\"(.*?)\"\"\"|\"(.*?)\")", re.DOTALL)
_CONSTRAINT_STARTERS = ("PRIMARY", "FOREIGN", "UNIQUE", "CHECK", "CONSTRAINT")


def _split_top_level_commas(body: str) -> list[str]:
    parts: list[str] = []
    depth = 0
    current: list[str] = []
    for ch in body:
        if ch == "(":
            depth += 1
        elif ch == ")":
            depth -= 1
        if ch == "," and depth == 0:
            parts.append("".join(current))
            current = []
        else:
            current.append(ch)
    if current:
        parts.append("".join(current))
    return parts


def parse_migration_sql(text: str) -> tuple[dict[str, set[str]], set[str]]:
    """(table -> columns created, tables with a CREATE TABLE) from every
    execSQL string literal in the text."""
    columns: dict[str, set[str]] = {}
    created: set[str] = set()
    for match in _EXEC_SQL_RE.finditer(text):
        sql = match.group(1) if match.group(1) is not None else match.group(2)
        if sql is None:
            continue
        for create in _CREATE_TABLE_RE.finditer(sql):
            table = create.group(1)
            created.add(table)
            open_pos = sql.find("(", create.end() - 1)
            if open_pos == -1:
                continue
            close = _matching_paren(sql, open_pos)
            if close == -1:
                continue
            body = sql[open_pos + 1:close]
            cols = columns.setdefault(table, set())
            for item in _split_top_level_commas(body):
                item = item.strip()
                if not item:
                    continue
                first = item.split()[0].strip('`"[]')
                if first.upper() in _CONSTRAINT_STARTERS:
                    continue
                cols.add(first)
        for alter in _ALTER_TABLE_RE.finditer(sql):
            columns.setdefault(alter.group(1), set()).add(alter.group(2))
    return columns, created


def _migration_blocks(text: str) -> list[tuple[int, int, int]]:
    """(start, end, from_version, to_version) for every Migration(a, b)
    object body in the text."""
    blocks = []
    for match in _MIGRATION_RE.finditer(text):
        open_pos = text.find("{", match.end())
        if open_pos == -1:
            continue
        depth = 0
        close = -1
        for i in range(open_pos, len(text)):
            if text[i] == "{":
                depth += 1
            elif text[i] == "}":
                depth -= 1
                if depth == 0:
                    close = i
                    break
        if close != -1:
            blocks.append((open_pos, close, int(match.group(1)), int(match.group(2))))
    return blocks


def load_schema_jsons(root: Path) -> tuple[dict, list[str]]:
    """(latest schema database object, parse errors). Latest = highest
    database.version among app/schemas/**/*.json."""
    schemas_dir = root / SCHEMAS_DIR
    latest: dict | None = None
    latest_version = -1
    errors: list[str] = []
    for path in sorted(schemas_dir.rglob("*.json")):
        try:
            data = json.loads(path.read_text(encoding="utf-8"))
        except (OSError, json.JSONDecodeError) as exc:
            errors.append(f"{path.relative_to(root)}: {exc}")
            continue
        db = data.get("database", data)
        version = db.get("version")
        if not isinstance(version, int):
            errors.append(f"{path.relative_to(root)}: no integer database.version")
            continue
        if version > latest_version:
            latest_version = version
            latest = db
    return (latest or {}), errors


def check_room_migrations(root: Path, findings: list[Finding]) -> dict:
    """Returns stats: migrations found, latest schema version, tables and
    columns checked. Findings are appended for: a missing chain link, a
    table with no CREATE TABLE in any migration, a column in the latest
    schema created by no migration, a Migration defined but not registered,
    and an unparseable schema JSON."""
    db_path = None
    for base in main_trees(root):
        for path in base.rglob("AppDatabase.kt"):
            db_path = path
            break
        if db_path is not None:
            break
    stats = {"migrations": 0, "schema_version": None, "tables": 0, "columns": 0}
    if db_path is None:
        raise FileNotFoundError("AppDatabase.kt not found under any <module>/src/main")
    rel = str(db_path.relative_to(root))
    text = db_path.read_text(encoding="utf-8", errors="ignore")

    latest, parse_errors = load_schema_jsons(root)
    for error in parse_errors:
        findings.append(Finding(
            "room_migration", str(SCHEMAS_DIR), 0,
            f"Schema JSON unparseable: {error}", error,
        ))
    version = latest.get("version")
    stats["schema_version"] = version
    entities = latest.get("entities", []) if isinstance(latest, dict) else []
    expected: dict[str, set[str]] = {}
    for entity in entities:
        table = entity.get("tableName")
        if not table:
            continue
        cols = {
            f.get("columnName")
            for f in entity.get("fields", [])
            if f.get("columnName")
        }
        expected[table] = cols
    stats["tables"] = len(expected)
    stats["columns"] = sum(len(cols) for cols in expected.values())

    # Migration chain from the Migration(a, b) objects.
    pairs = set()
    for match in _MIGRATION_RE.finditer(text):
        pairs.add((int(match.group(1)), int(match.group(2))))
    stats["migrations"] = len(pairs)

    # Only SQL inside a Migration object body counts as an upgrade path.
    created_columns: dict[str, set[str]] = {}
    created_tables: set[str] = set()
    for start, end, _a, _b in _migration_blocks(text):
        cols, tables = parse_migration_sql(text[start:end + 1])
        created_tables |= tables
        for table, colset in cols.items():
            created_columns.setdefault(table, set()).update(colset)

    db_version_match = re.search(r"version\s*=\s*(\d+)", text)
    db_version = int(db_version_match.group(1)) if db_version_match else None
    stats["db_version"] = db_version
    version_line = _line_number(text, db_version_match.start()) if db_version_match else 0
    if db_version is not None and isinstance(version, int) and db_version != version:
        findings.append(Finding(
            "room_migration", rel, version_line,
            f"AppDatabase declares version {db_version} but the latest schema export "
            f"is v{version} — the v{db_version} schema export is missing, so the newest "
            f"migration's columns cannot be verified against an export (D9 class: "
            f"schema exports 17.json and 24.json were already missing).",
            f"version = {db_version} vs latest schema v{version}",
        ))

    target = version
    if db_version is not None and (not isinstance(version, int) or db_version > version):
        target = db_version
    if pairs and isinstance(target, int):
        min_from = min(a for a, _b in pairs)
        stats["chain_start"] = min_from
        if min_from > 1:
            justified = (
                re.search(rf"chain starts at {min_from}\b", text, re.IGNORECASE) is not None
                or re.search(r"never shipped", text, re.IGNORECASE) is not None
            )
            stats["chain_start_justified"] = justified
            if not justified:
                findings.append(Finding(
                    "room_migration", rel, 0,
                    f"Migration chain starts at v{min_from} with no recorded justification "
                    f"in AppDatabase.kt — confirm v1..v{min_from - 1} never shipped and record "
                    f"that decision in a dated comment, or add the missing migrations "
                    f"(P0-3/C-D2 class).",
                    f"chain starts at v{min_from}, unjustified",
                ))
        for start_v in range(min_from, target):
            if (start_v, start_v + 1) not in pairs:
                findings.append(Finding(
                    "room_migration", rel, version_line,
                    f"No migration from {start_v} to {start_v + 1}: a device holding a v{start_v} "
                    f"database has no upgrade path to v{target} — Room throws "
                    f"IllegalStateException on first open (P0-3/C-D2 class).",
                    f"Migration({start_v}, {start_v + 1}) missing",
                ))

    for table, cols in sorted(expected.items()):
        if table not in created_tables:
            findings.append(Finding(
                "room_migration", rel, 0,
                f"Table '{table}' has no CREATE TABLE in any migration — it exists only "
                f"because Room creates it from the entity on a fresh install; an upgrade "
                f"from an older database has no path to create it (P0-3/C-D2 class).",
                f"CREATE TABLE {table} missing",
            ))
        else:
            missing = sorted(cols - created_columns.get(table, set()))
            if missing:
                findings.append(Finding(
                    "room_migration", rel, 0,
                    f"Table '{table}' is missing columns in every migration: "
                    f"{', '.join(missing)} — the latest schema expects them but no "
                    f"migration creates them, so Room's post-migration validation fails "
                    f"on upgrade (P0-2/C-D1 class).",
                    f"{table}: missing {', '.join(missing)}",
                ))

    defined = {
        (match.group(1), int(match.group(2)), int(match.group(3)))
        for match in _MIGRATION_OBJECT_RE.finditer(text)
    }
    listed_match = _MIGRATIONS_LIST_RE.search(text)
    listed = set(re.findall(r"MIGRATION_\d+_\d+", listed_match.group(1))) if listed_match else set()
    for name, _a, _b in sorted(defined):
        if name not in listed:
            findings.append(Finding(
                "room_migration", rel, 0,
                f"Migration object {name} is defined but not registered in the "
                f"migrations list — it never runs.",
                name,
            ))
    return stats


# ---------------------------------------------------------------------------
# Driver
# ---------------------------------------------------------------------------

CHECKS = [
    ("force_unwrap", check_force_unwrap),
    ("repeat_negative", check_repeat_negative),
    ("division_by_subtraction", check_division_by_subtraction),
    ("unstructured_concurrency", check_unstructured_concurrency),
    ("swallowed_exception", check_swallowed_exceptions),
    ("unsafe_first", check_unsafe_first),
    ("unsafe_valueof", check_unsafe_valueof),
    ("map_getvalue", check_map_getvalue),
    ("todo_marker", check_todo_markers),
]


def main(argv: list[str] | None = None) -> int:
    parser = argparse.ArgumentParser(
        description="Sweep German C1 Mastery for the bug-pattern classes found by the 29 Nov 2026 whole-app bug scan."
    )
    parser.add_argument("--root", type=Path, default=ROOT, help="Repo root (default: parent of scripts/).")
    parser.add_argument("--json", type=Path, default=None, help="Write the machine-readable report (JSON) to this path.")
    args = parser.parse_args(argv)
    root = args.root
    if not root.is_dir():
        print(f"error: repo root '{root}' is not a directory", file=sys.stderr)
        return 2
    if not main_trees(root):
        print(f"error: no <module>/{APP_MAIN} found under '{root}'", file=sys.stderr)
        return 2
    if not (root / SCHEMAS_DIR).is_dir():
        print(f"error: '{SCHEMAS_DIR}' not found under '{root}'", file=sys.stderr)
        return 2

    findings: list[Finding] = []
    scanned = scan_kotlin_files(root)
    counts: dict[str, int] = {}
    for name, func in CHECKS:
        before = len(findings)
        func(scanned, findings)
        counts[name] = len(findings) - before

    try:
        room_stats = check_room_migrations(root, findings)
    except FileNotFoundError as exc:
        print(f"error: {exc}", file=sys.stderr)
        return 2
    counts["room_migration"] = len(findings) - sum(counts.values())

    findings.sort(key=lambda f: (f.check, f.file, f.line))
    total = len(findings)
    report = {
        "repo_root": str(root),
        "checks": {
            name: {"findings": counts.get(name, 0)}
            for name, _ in CHECKS
        } | {"room_migration": {"findings": counts.get("room_migration", 0)}},
        "room_stats": room_stats,
        "files_scanned": len(scanned),
        "total_findings": total,
        "passed": total == 0,
        "findings": [f.as_dict() for f in findings],
    }
    if args.json is not None:
        args.json.parent.mkdir(parents=True, exist_ok=True)
        args.json.write_text(json.dumps(report, indent=2), encoding="utf-8")

    print(f"Repo root: {root}")
    print(f"Scanned {len(scanned)} Kotlin/Java/XML files under <module>/{APP_MAIN}.")
    print(
        f"Room: {room_stats['migrations']} migrations, latest schema v{room_stats['schema_version']}, "
        f"{room_stats['tables']} tables, {room_stats['columns']} columns checked."
    )
    for name, _ in CHECKS:
        print(f"  {name}: {counts.get(name, 0)} finding(s)")
    print(f"  room_migration: {counts.get('room_migration', 0)} finding(s)")
    if total == 0:
        print("\nOK: no bug-pattern findings.")
        return 0
    shown = findings[:100]
    print(f"\nFINDINGS ({total}) — exit code 1:")
    for finding in shown:
        print(f"  [{finding.check}] {finding.file}:{finding.line} — {finding.message}")
        if finding.snippet:
            print(f"      {finding.snippet[:160]}")
    if total > len(shown):
        print(f"  ... and {total - len(shown)} more (see --json output).")
    return 1


if __name__ == "__main__":
    raise SystemExit(main())
