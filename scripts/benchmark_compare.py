#!/usr/bin/env python3
"""Compare normalized physical-device Macrobenchmark reports with same-device baselines."""
import argparse, json, sys
from pathlib import Path

def compare(baseline, candidate, threshold=0.15):
    if threshold < 0:
        raise ValueError("Threshold must be non-negative.")
    if int(baseline.get("baseline_run_count", 0)) < 3:
        raise ValueError("Require at least three stable baseline runs before comparison.")
    if baseline.get("device_key") != candidate.get("device_key"):
        raise ValueError("Device keys differ; cross-device comparison is invalid.")
    bmetrics=baseline.get("metrics", {})
    cmetrics=candidate.get("metrics", {})
    if not bmetrics or not cmetrics:
        raise ValueError("Both reports need normalized metrics.")
    regressions=[]
    comparisons=[]
    for journey, bvalues in bmetrics.items():
        if journey not in cmetrics:
            raise ValueError(f"Candidate missing journey: {journey}")
        if set(cmetrics[journey]) != set(bvalues):
            raise ValueError(f"Metric keys differ for journey: {journey}")
        for metric, bvalue in bvalues.items():
            cvalue=cmetrics[journey].get(metric)
            if not isinstance(bvalue, (int,float)) or not isinstance(cvalue, (int,float)):
                raise ValueError(f"Metric {journey}.{metric} must have numeric baseline and candidate values.")
            if bvalue <= 0 or cvalue <= 0:
                raise ValueError(f"Metrics {journey}.{metric} must be positive.")
            delta=(cvalue-bvalue)/bvalue
            item={"journey":journey,"metric":metric,"baseline":bvalue,"candidate":cvalue,"delta_percent":round(delta*100,2)}
            comparisons.append(item)
            if delta>threshold: regressions.append(item)
    if set(cmetrics)-set(bmetrics):
        raise ValueError("Candidate contains metrics not present in baseline: "+", ".join(sorted(set(cmetrics)-set(bmetrics))))
    return {"device_key":baseline["device_key"],"threshold_percent":round(threshold*100,2),"comparisons":comparisons,"regressions":regressions,"verdict":"REGRESSION" if regressions else "PASS"}

def main():
    p=argparse.ArgumentParser()
    p.add_argument("--baseline", type=Path, required=True)
    p.add_argument("--candidate", type=Path, required=True)
    p.add_argument("--threshold", type=float, default=0.15, help="Fractional slowdown allowed; default 0.15 (15 percent)")
    a=p.parse_args()
    b=json.loads(a.baseline.read_text()); c=json.loads(a.candidate.read_text())
    report=compare(b,c,a.threshold)
    print(json.dumps(report,indent=2))
    return 1 if report["regressions"] else 0
if __name__=="__main__":
    sys.exit(main())
