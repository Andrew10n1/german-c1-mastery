"""Tests for scripts/bug_pattern_sweep.py (29 Nov 2026).

Follows the scripts/test_repo_consistency_check.py pattern: plain unittest,
a temporary repo tree per test, the module imported directly. Each check is
tested with a positive fixture (the bug class from the 29 Nov 2026 whole-app
bug scan is caught) and a negative fixture (clean code passes), plus the
Room cross-check fixtures reproducing the controller_decision_records gap
(P0-2/C-D1) and the missing-migration chain (P0-3/C-D2).
"""

import json
import tempfile
import unittest
from pathlib import Path

import bug_pattern_sweep


def make_tree(tmp: str, files: dict[str, str]) -> Path:
    root = Path(tmp)
    for rel, text in files.items():
        path = root / rel
        path.parent.mkdir(parents=True, exist_ok=True)
        path.write_text(text, encoding="utf-8")
    return root


def scanned(root: Path):
    return bug_pattern_sweep.scan_kotlin_files(root)


def findings_for(check, root: Path):
    found: list = []
    check(scanned(root), found)
    return found


KT = "app/src/main/java/com/example/"


# ---------------------------------------------------------------------------
# Pattern checks
# ---------------------------------------------------------------------------

class ForceUnwrapTest(unittest.TestCase):
    def test_force_unwrap_is_flagged(self):
        with tempfile.TemporaryDirectory() as tmp:
            root = make_tree(tmp, {
                KT + "Session.kt": "val beat = session.activeBeat!!\n",
            })
            found = findings_for(bug_pattern_sweep.check_force_unwrap, root)
            self.assertEqual(len(found), 1)
            self.assertEqual(found[0].check, "force_unwrap")
            self.assertIn("activeBeat!!", found[0].snippet)

    def test_safe_call_is_not_flagged(self):
        with tempfile.TemporaryDirectory() as tmp:
            root = make_tree(tmp, {
                KT + "Session.kt": "val beat = session.activeBeat?.title ?: \"none\"\n",
            })
            self.assertEqual(findings_for(bug_pattern_sweep.check_force_unwrap, root), [])

    def test_unwrap_in_string_or_comment_is_not_flagged(self):
        with tempfile.TemporaryDirectory() as tmp:
            root = make_tree(tmp, {
                KT + "Strings.kt": (
                    'val warning = "Achtung!!"\n'
                    '// never do x!! here\n'
                    '/* y!! is bad */\n'
                ),
            })
            self.assertEqual(findings_for(bug_pattern_sweep.check_force_unwrap, root), [])


class RepeatNegativeTest(unittest.TestCase):
    def test_repeat_with_subtraction_is_flagged(self):
        with tempfile.TemporaryDirectory() as tmp:
            root = make_tree(tmp, {
                KT + "DsSkeleton.kt": (
                    "fun DsSkeletonLines(lineCount: Int = 3) {\n"
                    "    repeat(lineCount - 1) {\n"
                    "    }\n"
                    "}\n"
                ),
            })
            found = findings_for(bug_pattern_sweep.check_repeat_negative, root)
            self.assertEqual(len(found), 1)
            self.assertEqual(found[0].check, "repeat_negative")
            self.assertEqual(found[0].line, 2)

    def test_repeat_with_constant_or_size_is_not_flagged(self):
        with tempfile.TemporaryDirectory() as tmp:
            root = make_tree(tmp, {
                KT + "Bars.kt": "repeat(3) { drawBar(it) }\nrepeat(items.size) { drawBar(it) }\n",
            })
            self.assertEqual(findings_for(bug_pattern_sweep.check_repeat_negative, root), [])

    def test_repeat_guarded_by_coerce_at_least_is_not_flagged(self):
        with tempfile.TemporaryDirectory() as tmp:
            root = make_tree(tmp, {
                KT + "DsSkeleton.kt": (
                    "fun DsSkeletonLines(lineCount: Int = 3) {\n"
                    "    repeat((lineCount - 1).coerceAtLeast(0)) {\n"
                    "    }\n"
                    "}\n"
                ),
            })
            # The P0-1 fix shape: the subtraction is guarded, so the count
            # cannot go negative.
            self.assertEqual(findings_for(bug_pattern_sweep.check_repeat_negative, root), [])


class DivisionBySubtractionTest(unittest.TestCase):
    def test_division_by_count_minus_one_is_flagged(self):
        with tempfile.TemporaryDirectory() as tmp:
            root = make_tree(tmp, {
                KT + "Hero.kt": "val step = width / (barCount - 1)\n",
            })
            found = findings_for(bug_pattern_sweep.check_division_by_subtraction, root)
            self.assertEqual(len(found), 1)
            self.assertEqual(found[0].check, "division_by_subtraction")

    def test_plain_division_is_not_flagged(self):
        with tempfile.TemporaryDirectory() as tmp:
            root = make_tree(tmp, {
                KT + "Hero.kt": "val step = width / barCount\nval rest = total / 2 - 1\n",
            })
            self.assertEqual(findings_for(bug_pattern_sweep.check_division_by_subtraction, root), [])

    def test_nested_minus_and_coerced_divisor_are_not_flagged(self):
        with tempfile.TemporaryDirectory() as tmp:
            root = make_tree(tmp, {
                KT + "Math.kt": (
                    # The minus is nested inside exp(), so the divisor
                    # (1f + exp(...)) cannot be zero.
                    "val logistic = 1f / (1f + exp(-a * (theta - b)))\n"
                    # The divisor is floored at 1, so it cannot be zero.
                    "val sd = total / (size - 1).coerceAtLeast(1)\n"
                ),
            })
            self.assertEqual(findings_for(bug_pattern_sweep.check_division_by_subtraction, root), [])


class UnstructuredConcurrencyTest(unittest.TestCase):
    def test_globalscope_runblocking_mainscope_are_flagged(self):
        with tempfile.TemporaryDirectory() as tmp:
            root = make_tree(tmp, {
                KT + "Worker.kt": (
                    "GlobalScope.launch { work() }\n"
                    "fun sync() = runBlocking { work() }\n"
                    "private val scope = MainScope()\n"
                ),
            })
            found = findings_for(bug_pattern_sweep.check_unstructured_concurrency, root)
            self.assertEqual(len(found), 3)
            self.assertTrue(all(f.check == "unstructured_concurrency" for f in found))

    def test_scoped_launch_is_not_flagged(self):
        with tempfile.TemporaryDirectory() as tmp:
            root = make_tree(tmp, {
                KT + "Worker.kt": (
                    "viewModelScope.launch { work() }\n"
                    "lifecycleScope.launch { work() }\n"
                ),
            })
            self.assertEqual(findings_for(bug_pattern_sweep.check_unstructured_concurrency, root), [])

    def test_import_lines_are_not_flagged(self):
        with tempfile.TemporaryDirectory() as tmp:
            root = make_tree(tmp, {
                KT + "Worker.kt": (
                    "import kotlinx.coroutines.GlobalScope\n"
                    "import kotlinx.coroutines.runBlocking\n"
                    "import kotlinx.coroutines.MainScope\n"
                    "val x = 1\n"
                ),
            })
            self.assertEqual(findings_for(bug_pattern_sweep.check_unstructured_concurrency, root), [])


class SwallowedExceptionTest(unittest.TestCase):
    def test_empty_catch_is_flagged(self):
        with tempfile.TemporaryDirectory() as tmp:
            root = make_tree(tmp, {
                KT + "Loader.kt": "try { load() } catch (e: Exception) {}\n",
            })
            found = findings_for(bug_pattern_sweep.check_swallowed_exceptions, root)
            self.assertEqual(len(found), 1)
            self.assertEqual(found[0].check, "swallowed_exception")

    def test_comment_only_catch_is_flagged(self):
        with tempfile.TemporaryDirectory() as tmp:
            root = make_tree(tmp, {
                KT + "Loader.kt": "try { load() } catch (e: Exception) { /* ignore */ }\n",
            })
            self.assertEqual(len(findings_for(bug_pattern_sweep.check_swallowed_exceptions, root)), 1)

    def test_logging_catch_is_not_flagged(self):
        with tempfile.TemporaryDirectory() as tmp:
            root = make_tree(tmp, {
                KT + "Loader.kt": "try { load() } catch (e: Exception) { Log.e(TAG, \"load failed\", e) }\n",
            })
            self.assertEqual(findings_for(bug_pattern_sweep.check_swallowed_exceptions, root), [])


class UnsafeFirstTest(unittest.TestCase):
    def test_first_on_variable_list_is_flagged(self):
        with tempfile.TemporaryDirectory() as tmp:
            root = make_tree(tmp, {
                KT + "Drills.kt": "val pillar = state.pillarSnapshots.first().pillar\n",
            })
            found = findings_for(bug_pattern_sweep.check_unsafe_first, root)
            self.assertEqual(len(found), 1)
            self.assertEqual(found[0].check, "unsafe_first")

    def test_first_or_null_is_not_flagged(self):
        with tempfile.TemporaryDirectory() as tmp:
            root = make_tree(tmp, {
                KT + "Drills.kt": "val pillar = state.pillarSnapshots.firstOrNull()?.pillar\n",
            })
            self.assertEqual(findings_for(bug_pattern_sweep.check_unsafe_first, root), [])

    def test_first_on_literal_or_enum_entries_is_not_flagged(self):
        with tempfile.TemporaryDirectory() as tmp:
            root = make_tree(tmp, {
                KT + "Stages.kt": (
                    "val first = listOf(1, 2, 3).first()\n"
                    "val stage = ConversationStage.entries.first()\n"
                ),
            })
            self.assertEqual(findings_for(bug_pattern_sweep.check_unsafe_first, root), [])

    def test_first_on_a_flow_is_not_flagged(self):
        with tempfile.TemporaryDirectory() as tmp:
            root = make_tree(tmp, {
                KT + "Prefs.kt": (
                    "val values = dataStore.data.first()\n"
                    "val daily = dao.observeDailyActivity().first()\n"
                    "val current = stateFlow.first()\n"
                ),
            })
            # Flow.first() suspends for the first emission; it never throws
            # NoSuchElementException on an empty collection.
            self.assertEqual(findings_for(bug_pattern_sweep.check_unsafe_first, root), [])


class UnsafeValueOfTest(unittest.TestCase):
    def test_valueof_on_model_string_is_flagged(self):
        with tempfile.TemporaryDirectory() as tmp:
            root = make_tree(tmp, {
                KT + "Eval.kt": (
                    "val validity = WritingOriginalValidity.valueOf(requiredString(t, \"originalValidity\"))\n"
                ),
            })
            found = findings_for(bug_pattern_sweep.check_unsafe_valueof, root)
            self.assertEqual(len(found), 1)
            self.assertEqual(found[0].check, "unsafe_valueof")

    def test_string_valueof_is_not_flagged(self):
        with tempfile.TemporaryDirectory() as tmp:
            root = make_tree(tmp, {
                KT + "Eval.kt": "val text = String.valueOf(count)\n",
            })
            self.assertEqual(findings_for(bug_pattern_sweep.check_unsafe_valueof, root), [])


class MapGetValueTest(unittest.TestCase):
    def test_map_getvalue_is_flagged(self):
        with tempfile.TemporaryDirectory() as tmp:
            root = make_tree(tmp, {
                KT + "Dock.kt": "val icon = icons.getValue(route)\n",
            })
            found = findings_for(bug_pattern_sweep.check_map_getvalue, root)
            self.assertEqual(len(found), 1)
            self.assertEqual(found[0].check, "map_getvalue")

    def test_getordefault_is_not_flagged(self):
        with tempfile.TemporaryDirectory() as tmp:
            root = make_tree(tmp, {
                KT + "Dock.kt": "val icon = icons.getOrDefault(route, Icons.Default)\n",
            })
            self.assertEqual(findings_for(bug_pattern_sweep.check_map_getvalue, root), [])

    def test_import_and_operator_getvalue_are_not_flagged(self):
        with tempfile.TemporaryDirectory() as tmp:
            root = make_tree(tmp, {
                KT + "State.kt": (
                    "import kotlin.properties.ReadOnlyProperty\n"
                    "import androidx.compose.runtime.getValue\n"
                    "operator fun getValue(thisRef: Any?, property: KProperty<*>): Int = 0\n"
                ),
            })
            self.assertEqual(findings_for(bug_pattern_sweep.check_map_getvalue, root), [])


class TodoMarkerTest(unittest.TestCase):
    def test_todo_and_fixme_are_flagged(self):
        with tempfile.TemporaryDirectory() as tmp:
            root = make_tree(tmp, {
                KT + "Work.kt": "// TODO: wire this up\n/* FIXME: leaks */\n",
            })
            found = findings_for(bug_pattern_sweep.check_todo_markers, root)
            self.assertEqual(len(found), 2)
            self.assertTrue(all(f.check == "todo_marker" for f in found))

    def test_clean_code_is_not_flagged(self):
        with tempfile.TemporaryDirectory() as tmp:
            root = make_tree(tmp, {
                KT + "Work.kt": "// done: wired up\nval x = 1\n",
            })
            self.assertEqual(findings_for(bug_pattern_sweep.check_todo_markers, root), [])

    def test_todo_inside_a_string_is_not_flagged(self):
        with tempfile.TemporaryDirectory() as tmp:
            root = make_tree(tmp, {
                KT + "Guard.kt": (
                    "val placeholders = listOf(\"Lorem\", \"TODO\", \"N/A\")\n"
                    "val prompt = \"Do not include placeholder text (TODO, example).\"\n"
                ),
            })
            # The word TODO is data here (a placeholder list and a prompt),
            # not a marker in shipped code.
            self.assertEqual(findings_for(bug_pattern_sweep.check_todo_markers, root), [])


# ---------------------------------------------------------------------------
# Room schema-vs-migration cross-check
# ---------------------------------------------------------------------------

def schema_json(version: int, tables: dict[str, list[str]]) -> str:
    entities = []
    for table, cols in tables.items():
        entities.append({
            "tableName": table,
            "createSql": f"CREATE TABLE IF NOT EXISTS `{table}`",
            "fields": [
                {"fieldPath": c, "columnName": c, "affinity": "TEXT", "notNull": True}
                for c in cols
            ],
            "primaryKey": {"autoGenerate": False, "columnNames": [cols[0]] if cols else []},
            "indices": [],
            "foreignKeys": [],
        })
    return json.dumps({
        "formatVersion": 1,
        "database": {
            "version": version,
            "identityHash": "test",
            "entities": entities,
            "views": [],
            "setupQueries": [],
        },
    })


def app_database_kt(migrations: list[tuple[int, int, str]], version: int = 15,
                    extra_comment: str = "") -> str:
    """migrations: (from, to, SQL body or '' for an empty migration)."""
    parts = [
        "package com.example.data.local",
        "",
        "import androidx.room.Database",
        "import androidx.room.migration.Migration",
        "import androidx.sqlite.db.SupportSQLiteDatabase",
        "",
        f"@Database(entities = [], version = {version}, exportSchema = true)",
        "abstract class AppDatabase {",
        "    companion object {",
    ]
    if extra_comment:
        parts.append(f"        // {extra_comment}")
    names = []
    for frm, to, sql in migrations:
        name = f"MIGRATION_{frm}_{to}"
        names.append(name)
        parts.append(f"        private val {name} = object : Migration({frm}, {to}) {{")
        parts.append("            override fun migrate(db: SupportSQLiteDatabase) {")
        if sql:
            parts.append(f'                db.execSQL("""{sql}""".trimIndent())')
        parts.append("            }")
        parts.append("        }")
    parts.append(
        "        internal val migrations: List<Migration> = listOf("
        + ", ".join(names)
        + ")"
    )
    parts.append("    }")
    parts.append("}")
    return "\n".join(parts) + "\n"


DECISION_COLUMNS_7 = [
    "decisionId", "decisionType", "selectedAction", "rationale",
    "evidenceObservationIdsJson", "controllerVersion", "createdAt",
]
DECISION_COLUMNS_9 = DECISION_COLUMNS_7 + ["confidence", "metadataJson"]
DECISION_CREATE_7 = (
    "CREATE TABLE IF NOT EXISTS controller_decision_records (\n"
    "    decisionId TEXT NOT NULL PRIMARY KEY,\n"
    "    decisionType TEXT NOT NULL,\n"
    "    selectedAction TEXT NOT NULL,\n"
    "    rationale TEXT NOT NULL,\n"
    "    evidenceObservationIdsJson TEXT NOT NULL,\n"
    "    controllerVersion TEXT NOT NULL,\n"
    "    createdAt INTEGER NOT NULL\n"
    ")"
)


class RoomMigrationTest(unittest.TestCase):
    def test_controller_decision_records_gap_is_flagged(self):
        """Reproduces P0-2/C-D1: migration 12->13 creates the table with 7
        columns, but schema v15 expects 9 (confidence, metadataJson)."""
        with tempfile.TemporaryDirectory() as tmp:
            migrations = [(v, v + 1, "") for v in range(1, 12)]
            migrations.append((12, 13, DECISION_CREATE_7))
            migrations += [(13, 14, ""), (14, 15, "")]
            root = make_tree(tmp, {
                "app/src/main/java/com/example/data/local/AppDatabase.kt":
                    app_database_kt(migrations),
                "data-local/schemas/com.example.data.local.AppDatabase/15.json":
                    schema_json(15, {"controller_decision_records": DECISION_COLUMNS_9}),
            })
            found: list = []
            stats = bug_pattern_sweep.check_room_migrations(root, found)
            self.assertEqual(stats["schema_version"], 15)
            column_findings = [f for f in found if "missing columns" in f.message]
            self.assertEqual(len(column_findings), 1)
            self.assertIn("confidence", column_findings[0].message)
            self.assertIn("metadataJson", column_findings[0].message)
            self.assertIn("controller_decision_records", column_findings[0].message)

    def test_alter_table_add_column_closes_the_gap(self):
        with tempfile.TemporaryDirectory() as tmp:
            migrations = [(v, v + 1, "") for v in range(1, 12)]
            migrations.append((12, 13, DECISION_CREATE_7))
            migrations.append((13, 14,
                "ALTER TABLE controller_decision_records ADD COLUMN confidence REAL NOT NULL DEFAULT 1.0"))
            migrations.append((14, 15,
                "ALTER TABLE controller_decision_records ADD COLUMN metadataJson TEXT NOT NULL DEFAULT '{}'"))
            root = make_tree(tmp, {
                "app/src/main/java/com/example/data/local/AppDatabase.kt":
                    app_database_kt(migrations),
                "data-local/schemas/com.example.data.local.AppDatabase/15.json":
                    schema_json(15, {"controller_decision_records": DECISION_COLUMNS_9}),
            })
            found: list = []
            bug_pattern_sweep.check_room_migrations(root, found)
            self.assertEqual(found, [])

    def test_missing_chain_link_within_chain_is_flagged(self):
        """A gap inside the chain (2->3 missing while 1->2 and 3->4 exist)
        is a P0-3/C-D2 finding."""
        with tempfile.TemporaryDirectory() as tmp:
            root = make_tree(tmp, {
                "app/src/main/java/com/example/data/local/AppDatabase.kt":
                    app_database_kt([(1, 2, ""),
                                     (3, 4, "CREATE TABLE IF NOT EXISTS t (id TEXT NOT NULL PRIMARY KEY)")],
                                    version=4),
                "data-local/schemas/com.example.data.local.AppDatabase/4.json":
                    schema_json(4, {"t": ["id"]}),
            })
            found: list = []
            bug_pattern_sweep.check_room_migrations(root, found)
            chain = [f for f in found if "No migration from" in f.message]
            self.assertEqual(len(chain), 1)
            self.assertIn("2 to 3", chain[0].message)
            self.assertEqual(len(found), 1)

    def test_chain_start_without_justification_is_flagged(self):
        """Reproduces P0-3/C-D2 as the fix run resolved it: a chain starting
        at v3 with no recorded reason is flagged until the decision is
        written down."""
        with tempfile.TemporaryDirectory() as tmp:
            root = make_tree(tmp, {
                "app/src/main/java/com/example/data/local/AppDatabase.kt":
                    app_database_kt([(3, 4, "CREATE TABLE IF NOT EXISTS t (id TEXT NOT NULL PRIMARY KEY)")],
                                    version=4),
                "data-local/schemas/com.example.data.local.AppDatabase/4.json":
                    schema_json(4, {"t": ["id"]}),
            })
            found: list = []
            bug_pattern_sweep.check_room_migrations(root, found)
            self.assertEqual(len(found), 1)
            self.assertIn("starts at v3", found[0].message)
            self.assertIn("no recorded justification", found[0].message)

    def test_chain_start_with_recorded_justification_is_ok(self):
        with tempfile.TemporaryDirectory() as tmp:
            root = make_tree(tmp, {
                "app/src/main/java/com/example/data/local/AppDatabase.kt":
                    app_database_kt([(3, 4, "CREATE TABLE IF NOT EXISTS t (id TEXT NOT NULL PRIMARY KEY)")],
                                    version=4,
                                    extra_comment="chain starts at 3 by design; v1/v2 never shipped"),
                "data-local/schemas/com.example.data.local.AppDatabase/4.json":
                    schema_json(4, {"t": ["id"]}),
            })
            found: list = []
            bug_pattern_sweep.check_room_migrations(root, found)
            self.assertEqual(found, [])

    def test_db_version_ahead_of_latest_schema_export_is_flagged(self):
        with tempfile.TemporaryDirectory() as tmp:
            root = make_tree(tmp, {
                "app/src/main/java/com/example/data/local/AppDatabase.kt":
                    app_database_kt([(1, 2, "CREATE TABLE IF NOT EXISTS t (id TEXT NOT NULL PRIMARY KEY)")],
                                    version=3),
                "data-local/schemas/com.example.data.local.AppDatabase/2.json":
                    schema_json(2, {"t": ["id"]}),
            })
            found: list = []
            bug_pattern_sweep.check_room_migrations(root, found)
            mismatch = [f for f in found if "latest schema export" in f.message]
            self.assertEqual(len(mismatch), 1)
            self.assertIn("version 3", mismatch[0].message)
            self.assertIn("v2", mismatch[0].message)

    def test_table_without_create_table_is_flagged(self):
        with tempfile.TemporaryDirectory() as tmp:
            root = make_tree(tmp, {
                "app/src/main/java/com/example/data/local/AppDatabase.kt":
                    app_database_kt([(1, 2, "")], version=2),
                "data-local/schemas/com.example.data.local.AppDatabase/2.json":
                    schema_json(2, {"orphan_table": ["id", "name"]}),
            })
            found: list = []
            bug_pattern_sweep.check_room_migrations(root, found)
            table_findings = [f for f in found if "no CREATE TABLE" in f.message]
            self.assertEqual(len(table_findings), 1)
            self.assertIn("orphan_table", table_findings[0].message)

    def test_unregistered_migration_is_flagged(self):
        with tempfile.TemporaryDirectory() as tmp:
            db = app_database_kt([(1, 2, "")], version=2)
            # Define a second migration object but leave it out of the list.
            db = db.replace(
                "        internal val migrations",
                "        private val MIGRATION_2_3 = object : Migration(2, 3) {\n"
                "            override fun migrate(db: SupportSQLiteDatabase) {}\n"
                "        }\n"
                "        internal val migrations",
            )
            root = make_tree(tmp, {
                "app/src/main/java/com/example/data/local/AppDatabase.kt": db,
                "data-local/schemas/com.example.data.local.AppDatabase/2.json":
                    schema_json(2, {}),
            })
            found: list = []
            bug_pattern_sweep.check_room_migrations(root, found)
            self.assertTrue(any("MIGRATION_2_3" in f.message for f in found))


# ---------------------------------------------------------------------------
# Driver / exit codes
# ---------------------------------------------------------------------------

def clean_tree(tmp: str) -> Path:
    return make_tree(tmp, {
        "app/src/main/java/com/example/Clean.kt": "val x = listOf(1, 2).firstOrNull()\n",
        "app/src/main/java/com/example/data/local/AppDatabase.kt":
            app_database_kt([(1, 2, "CREATE TABLE IF NOT EXISTS t (id TEXT NOT NULL PRIMARY KEY)")],
                            version=2),
        "data-local/schemas/com.example.data.local.AppDatabase/2.json":
            schema_json(2, {"t": ["id"]}),
    })


class MainTest(unittest.TestCase):
    def test_main_exits_zero_on_clean_tree(self):
        with tempfile.TemporaryDirectory() as tmp:
            root = clean_tree(tmp)
            self.assertEqual(bug_pattern_sweep.main(["--root", str(root)]), 0)

    def test_main_exits_one_with_findings(self):
        with tempfile.TemporaryDirectory() as tmp:
            root = clean_tree(tmp)
            (root / "app/src/main/java/com/example/Bad.kt").write_text(
                "val beat = session.activeBeat!!\n", encoding="utf-8"
            )
            self.assertEqual(bug_pattern_sweep.main(["--root", str(root)]), 1)

    def test_main_exits_two_without_a_repo_root(self):
        self.assertEqual(bug_pattern_sweep.main(["--root", "/definitely/not/a/repo"]), 2)

    def test_main_exits_two_without_schemas_dir(self):
        with tempfile.TemporaryDirectory() as tmp:
            root = make_tree(tmp, {
                "app/src/main/java/com/example/Clean.kt": "val x = 1\n",
            })
            self.assertEqual(bug_pattern_sweep.main(["--root", str(root)]), 2)

    def test_json_output_is_valid_and_lists_findings(self):
        with tempfile.TemporaryDirectory() as tmp:
            root = clean_tree(tmp)
            (root / "app/src/main/java/com/example/Bad.kt").write_text(
                "val beat = session.activeBeat!!\n", encoding="utf-8"
            )
            out = Path(tmp) / "report.json"
            self.assertEqual(
                bug_pattern_sweep.main(["--root", str(root), "--json", str(out)]), 1
            )
            report = json.loads(out.read_text(encoding="utf-8"))
            self.assertFalse(report["passed"])
            self.assertEqual(report["total_findings"], 1)
            self.assertEqual(report["findings"][0]["check"], "force_unwrap")
            self.assertIn("Bad.kt", report["findings"][0]["file"])


if __name__ == "__main__":
    unittest.main()
