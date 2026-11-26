#!/usr/bin/env python3
"""Aggregate at least three normalized physical-device candidate reports into a stable baseline."""
import argparse, json, statistics, sys
from pathlib import Path

def aggregate(reports):
    if len(reports)<3:
        raise ValueError("At least 3 separate candidate reports are required.")
    device=reports[0].get("device_key")
    metrics=reports[0].get("metrics",{})
    if not device or not metrics:
        raise ValueError("Candidate reports require device_key and metrics.")
    for report in reports[1:]:
        if report.get("device_key")!=device:
            raise ValueError("Reports are from different device/build fingerprints.")
        if report.get("metrics")!=metrics and set(report.get("metrics",{}))!=set(metrics):
            raise ValueError("Metric/journey sets differ between runs.")
    journey_names=set(metrics)
    baseline_metrics={}
    for journey in sorted(journey_names):
        metric_names=set(metrics[journey])
        values={}
        for report in reports:
            if set(report["metrics"][journey])!=metric_names:
                raise ValueError("Metric names differ across reports.")
        for metric in sorted(metric_names):
            samples=[float(report["metrics"][journey][metric]) for report in reports]
            if any(value<=0 for value in samples):
                raise ValueError(f"Non-positive metric {journey}.{metric}")
            values[metric]=statistics.median(samples)
        baseline_metrics[journey]=values
    return {
        "device_key":device,
        "device":reports[0].get("device",{}),
        "app_variant":reports[0].get("app_variant","benchmark"),
        "baseline_run_count":len(reports),
        "captured_commits":[report.get("commit_sha","unknown") for report in reports],
        "metrics":baseline_metrics
    }

def main():
    p=argparse.ArgumentParser()
    p.add_argument("--candidate",type=Path,action="append",required=True,help="Normalized candidate report; repeat at least 3 times")
    p.add_argument("--output",type=Path,required=True)
    a=p.parse_args()
    reports=[json.loads(path.read_text()) for path in a.candidate]
    result=aggregate(reports)
    a.output.parent.mkdir(parents=True,exist_ok=True)
    a.output.write_text(json.dumps(result,indent=2)+"\n")
    print(json.dumps(result,indent=2))
    return 0
if __name__=="__main__":
    sys.exit(main())
