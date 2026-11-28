#!/usr/bin/env python3
"""Compare rendered Compose screenshots against reviewed PNG baselines."""
from __future__ import annotations

import argparse
import json
import shutil
import sys
from pathlib import Path

from PIL import Image, ImageChops


def _pixel_channels(image: Image.Image) -> list[tuple[int, int, int, int]]:
    """Per-pixel RGBA tuples, on any Pillow version.

    Pillow >= 12.1 introduced Image.get_flattened_data() as the replacement
    for the deprecated Image.getdata(); older Pillow (e.g. 10.2, as shipped
    in this workspace) has no get_flattened_data and crashed here with
    AttributeError. Prefer the new API when present, fall back otherwise,
    so the comparator works wherever CI or a dev machine installs Pillow.
    """
    flattened = getattr(image, "get_flattened_data", None)
    if flattened is not None:
        return list(flattened())
    return list(image.getdata())


def png_map(root: Path) -> dict[str, Path]:
    if not root.is_dir():
        return {}
    return {
        path.relative_to(root).as_posix(): path
        for path in sorted(root.rglob("*"))
        if path.is_file() and path.suffix.lower() == ".png"
    }


def compare_pair(
    baseline: Path,
    actual: Path,
    pixel_threshold: int = 8,
    max_changed_ratio: float = 0.005,
    max_mean_error: float = 0.75,
) -> dict:
    with Image.open(baseline) as base_image, Image.open(actual) as actual_image:
        base = base_image.convert("RGBA")
        candidate = actual_image.convert("RGBA")

    if base.size != candidate.size:
        return {
            "status": "dimension_mismatch",
            "baseline_size": list(base.size),
            "actual_size": list(candidate.size),
            "changed_ratio": 1.0,
            "mean_absolute_error": None,
        }

    diff = ImageChops.difference(base, candidate)
    channels = _pixel_channels(diff)
    pixel_count = len(channels)
    changed = sum(1 for rgba in channels if max(rgba) > pixel_threshold)
    changed_ratio = changed / max(pixel_count, 1)
    mean_error = sum(sum(rgba) for rgba in channels) / max(pixel_count * 4, 1)
    passed = changed_ratio <= max_changed_ratio and mean_error <= max_mean_error

    return {
        "status": "pass" if passed else "pixel_drift",
        "baseline_size": list(base.size),
        "actual_size": list(candidate.size),
        "changed_pixels": changed,
        "total_pixels": pixel_count,
        "changed_ratio": changed_ratio,
        "mean_absolute_error": mean_error,
        "pixel_threshold": pixel_threshold,
        "max_changed_ratio": max_changed_ratio,
        "max_mean_error": max_mean_error,
    }


def compare_directories(
    baseline_dir: Path,
    actual_dir: Path,
    pixel_threshold: int = 8,
    max_changed_ratio: float = 0.005,
    max_mean_error: float = 0.75,
) -> dict:
    baselines = png_map(baseline_dir)
    actuals = png_map(actual_dir)
    if not baselines:
        raise ValueError(
            f"No reviewed PNG baselines found in {baseline_dir}. "
            "Capture screenshots, inspect them, then explicitly approve baseline updates."
        )
    if not actuals:
        raise ValueError(f"No actual PNG screenshots found in {actual_dir}.")

    missing = sorted(set(baselines) - set(actuals))
    unexpected = sorted(set(actuals) - set(baselines))
    results = {}
    for name in sorted(set(baselines) & set(actuals)):
        results[name] = compare_pair(
            baselines[name],
            actuals[name],
            pixel_threshold=pixel_threshold,
            max_changed_ratio=max_changed_ratio,
            max_mean_error=max_mean_error,
        )

    failures = [name for name, result in results.items() if result["status"] != "pass"]
    return {
        "baseline_dir": str(baseline_dir),
        "actual_dir": str(actual_dir),
        "baseline_count": len(baselines),
        "actual_count": len(actuals),
        "missing_actual": missing,
        "unexpected_actual": unexpected,
        "comparison_failures": failures,
        "comparisons": results,
        "passed": not missing and not unexpected and not failures,
    }


def update_baselines(actual_dir: Path, baseline_dir: Path) -> int:
    actuals = png_map(actual_dir)
    if not actuals:
        raise ValueError(f"No actual PNG screenshots found in {actual_dir}.")
    baseline_dir.mkdir(parents=True, exist_ok=True)
    for relative, source in actuals.items():
        target = baseline_dir / relative
        target.parent.mkdir(parents=True, exist_ok=True)
        shutil.copy2(source, target)
    stale = set(png_map(baseline_dir)) - set(actuals)
    for relative in stale:
        (baseline_dir / relative).unlink()
    return len(actuals)


def main() -> int:
    parser = argparse.ArgumentParser()
    parser.add_argument("--baseline-dir", type=Path, default=Path("docs/qa/visual-baselines"))
    parser.add_argument("--actual-dir", type=Path, default=Path("app/build/screenshots"))
    parser.add_argument("--output", type=Path, default=Path("build/visual-regression/report.json"))
    parser.add_argument("--pixel-threshold", type=int, default=8)
    parser.add_argument("--max-changed-ratio", type=float, default=0.005)
    parser.add_argument("--max-mean-error", type=float, default=0.75)
    parser.add_argument("--update-baselines", action="store_true")
    parser.add_argument("--confirm-baseline-update", action="store_true")
    args = parser.parse_args()

    if args.update_baselines:
        if not args.confirm_baseline_update:
            parser.error("--update-baselines also requires --confirm-baseline-update")
        count = update_baselines(args.actual_dir, args.baseline_dir)
        print(f"Copied {count} candidate screenshots into {args.baseline_dir}.")
        print("Inspect the image diff and commit approved PNGs explicitly.")
        return 0

    try:
        report = compare_directories(
            args.baseline_dir,
            args.actual_dir,
            pixel_threshold=args.pixel_threshold,
            max_changed_ratio=args.max_changed_ratio,
            max_mean_error=args.max_mean_error,
        )
    except (OSError, ValueError) as error:
        report = {"passed": False, "error": str(error)}
    args.output.parent.mkdir(parents=True, exist_ok=True)
    args.output.write_text(json.dumps(report, indent=2) + "\n", encoding="utf-8")
    print(json.dumps(report, indent=2))
    return 0 if report.get("passed") else 1


if __name__ == "__main__":
    sys.exit(main())
