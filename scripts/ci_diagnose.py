#!/usr/bin/env python3
"""Deterministic CI triage: parse Gradle logs and JUnit XML, emit reports and a repair prompt."""
from __future__ import annotations
import argparse, json, os, re, sys, xml.etree.ElementTree as ET
from pathlib import Path

CLASSIFIERS = [
    ("runner_or_workflow", re.compile(r"runner.*(not available|unavailable|failed to provision)|job was not picked up|no runner", re.I)),
    ("dependency_or_network", re.compile(r"could not (resolve|download)|unknownhostexception|sockettimeoutexception|connection reset|timed out|429|too many requests|mavenartifactfetcher", re.I)),
    ("android_sdk", re.compile(r"sdkmanager|android sdk|failed to find target|platforms;android|build-tools", re.I)),
    ("gradle_configuration", re.compile(r"plugin .* was not found|could not resolve plugin|gradle.*configuration", re.I)),
    ("compilation", re.compile(r"compilation error|compile.*failed|unresolved reference|cannot find symbol", re.I)),
    ("test_assertion", re.compile(r"assertion failed|expected:|but was:|comparison failure", re.I)),
    ("runtime_or_crash", re.compile(r"fatal exception|fatal signal|exception in thread|androidruntime", re.I)),
    ("resource_or_memory", re.compile(r"outofmemory|java heap space|gc overhead limit|no space left on device", re.I)),
    ("lint", re.compile(r"lint.*(error|fatal)|issue:.*(error|fatal)", re.I)),
    ("r8_or_minify", re.compile(r"missing class|minify\w*r8|\br8\b.*(error|failed|missing)|failed.*\br8\b", re.I)),
]

def classify(log_text):
    found = [name for name, pattern in CLASSIFIERS if pattern.search(log_text)]
    return found or ["unclassified"]

def parse_junit(paths):
    totals = dict(tests=0, failures=0, errors=0, skipped=0)
    failures = []
    skipped_cases = []
    for path in paths:
        try:
            root = ET.parse(path).getroot()
        except (ET.ParseError, OSError) as exc:
            failures.append(dict(file=str(path), parse_error=str(exc)))
            continue
        suites = [root] if root.tag == "testsuite" else list(root.iter("testsuite"))
        for suite in suites:
            for key in totals:
                totals[key] += int(suite.attrib.get(key, "0"))
        for case in root.iter("testcase"):
            skipped = case.find("skipped")
            if skipped is not None:
                skipped_cases.append(dict(
                    file=str(path),
                    class_name=case.attrib.get("classname", ""),
                    test=case.attrib.get("name", ""),
                    reason=skipped.attrib.get("message", "") or (skipped.text or "").strip()
                ))
            failure = case.find("failure")
            if failure is None:
                failure = case.find("error")
            if failure is not None:
                failures.append(dict(file=str(path), class_name=case.attrib.get("classname", ""),
                    test=case.attrib.get("name", ""), type=failure.attrib.get("type", ""),
                    message=failure.attrib.get("message", ""), details=(failure.text or "")[:2500]))
    return dict(totals=totals, failures=failures, skipped_cases=skipped_cases)

def build_report(log_text, junit, commit, workflow):
    categories = classify(log_text)
    evidence = [line.strip()[:500] for line in log_text.splitlines()
        if re.search(r"(?i)(error|failed|exception|timeout|timed out|could not resolve|unresolved reference|assertion)", line)][-40:]
    if junit.get("failures"):
        categories = sorted(set(categories + ["test_report_failures"]))
    durations = []
    for match in re.finditer(r"Gradle attempt (\d+) completed in (\d+)s \(exit (-?\d+)\)", log_text):
        durations.append({"attempt": int(match.group(1)), "seconds": int(match.group(2)), "exit_code": int(match.group(3))})
    return dict(workflow=workflow or "unknown", commit=commit or "unknown", categories=categories,
        junit_totals=junit.get("totals", {}), junit_failures=junit.get("failures", [])[:100],
        junit_skipped_cases=junit.get("skipped_cases", [])[:500],
        gradle_attempt_durations=durations, log_evidence=evidence,
        limits="Pattern-based triage only, not verified root-cause analysis. Inspect full logs and reproduce before changing code.")

def render(report):
    lines = ["# CI Failure Diagnostics", "", "- Workflow: " + report["workflow"],
        "- Commit: " + report["commit"], "- Classification: " + ", ".join(report["categories"]),
        "", "## Test totals", "", json.dumps(report["junit_totals"], indent=2), "", "## Gradle attempt timing", "", json.dumps(report.get("gradle_attempt_durations", []), indent=2), "", "## Failed test cases", ""]
    if report["junit_failures"]:
        for item in report["junit_failures"]:
            lines.append("- " + item.get("class_name", "") + "." + item.get("test", "") + ": " + item.get("message", ""))
            if item.get("details"): lines.append("  Details: " + item["details"])
    else:
        lines.append("No failing JUnit cases found in supplied XML.")
    lines += ["", "## Skipped test cases (not counted as passed)", ""]
    skipped_cases = report.get("junit_skipped_cases", [])
    if skipped_cases:
        for item in skipped_cases:
            reason = item.get("reason") or "No skip reason recorded in JUnit XML"
            lines.append("- " + item.get("class_name", "") + "." + item.get("test", "") +
                ": " + reason + " [" + item.get("file", "") + "]")
        if report.get("junit_totals", {}).get("skipped", 0) > len(skipped_cases):
            lines.append("- Note: JUnit reported more skipped tests than the enumerated cases; inspect all XML files.")
    else:
        lines.append("No skipped test cases found in supplied XML.")

    lines += ["", "## Log evidence", ""]
    lines += ["- " + line for line in report["log_evidence"]] if report["log_evidence"] else ["No matching log evidence."]
    lines += ["", "## Investigation protocol", "",
        "1. Inspect full logs and the first causal error, not just the final Gradle failure.",
        "2. Reproduce on the exact commit. Separate code, test, dependency/network, SDK, and runner issues.",
        "3. Confirm a code defect before editing. Make the smallest fix and add a regression test that fails before the fix.",
        "4. Never delete, skip, weaken, or suppress tests; do not hardcode expected outputs to make CI green.",
        "5. Re-run the failed task, related tests, lint/build gates, and inspect the diff for collateral changes.",
        "6. Stop after three unsuccessful repair attempts and report evidence and blockers.",
        "", "Caution: " + report["limits"], ""]
    return "\n".join(lines)

def main():
    p = argparse.ArgumentParser()
    p.add_argument("--log", type=Path, default=Path(os.environ.get("CI_DIAGNOSTIC_LOG", "build/ci-diagnostics/gradle.log")))
    p.add_argument("--results", type=Path, default=Path("app/build/test-results/testDebugUnitTest"))
    p.add_argument("--output", type=Path, default=Path("build/ci-diagnostics"))
    p.add_argument("--workflow", default=os.environ.get("GITHUB_WORKFLOW", ""))
    p.add_argument("--commit", default=os.environ.get("GITHUB_SHA", ""))
    args = p.parse_args()
    log = args.log.read_text(errors="replace") if args.log.exists() else ""
    report = build_report(log, parse_junit(sorted(args.results.glob("*.xml")) if args.results.exists() else []), args.commit, args.workflow)
    args.output.mkdir(parents=True, exist_ok=True)
    (args.output / "diagnostics.json").write_text(json.dumps(report, indent=2) + "\n")
    md = render(report)
    (args.output / "diagnostics.md").write_text(md)
    prompt = ("# AI CI investigation request\n\nInvestigate attached diagnostics and full logs. Treat classification as a hint only. "
        "Follow AGENTS.md, reproduce before editing, fix only confirmed root causes, add regression tests, run relevant verification. "
        "Never weaken/delete tests, suppress errors, or auto-commit/push. Stop after three failed repair attempts.\n\n" + md)
    (args.output / "ai-investigation-prompt.md").write_text(prompt)
    print(md)
    summary = os.environ.get("GITHUB_STEP_SUMMARY")
    if summary:
        with open(summary, "a", encoding="utf-8") as f: f.write(md)
    return 0

if __name__ == "__main__":
    sys.exit(main())
