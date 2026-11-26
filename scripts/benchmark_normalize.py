#!/usr/bin/env python3
"""Normalize AndroidX Macrobenchmark JSON into device-keyed, comparable metric reports."""
import argparse, json, math, statistics, sys
from pathlib import Path

TIME_METRIC_SUFFIXES=("ms","Ms")

def percentile(values, fraction):
    values=sorted(float(v) for v in values)
    if not values: return None
    index=max(0, math.ceil(fraction*len(values))-1)
    return values[min(index,len(values)-1)]

def normalize(raw_files, device_metadata, commit, variant="benchmark"):
    if not device_metadata.get("is_physical"):
        raise ValueError("Physical device required. Emulator or unverified adb metadata cannot establish a baseline.")
    normalized={}
    context=None
    source_files=[]
    for file in raw_files:
        data=json.loads(file.read_text())
        ctx=data.get("context",{})
        build=ctx.get("build",{})
        fingerprint=build.get("fingerprint")
        model=build.get("model")
        sdk=build.get("version",{}).get("sdk")
        if not fingerprint or not model or not sdk:
            raise ValueError(f"Missing device identity in benchmark JSON: {file}")
        this_context=(model,str(sdk),fingerprint)
        if context is not None and context != this_context:
            raise ValueError("Benchmark JSON files contain mixed device fingerprints.")
        context=this_context
        source_files.append(str(file))
        for benchmark in data.get("benchmarks",[]):
            journey=benchmark.get("name")
            if not journey: continue
            target=normalized.setdefault(journey,{})
            for metric,stats in benchmark.get("metrics",{}).items():
                if not metric.endswith(TIME_METRIC_SUFFIXES) or "overrun" in metric.lower(): continue
                values=stats.get("runs") or []
                median=float(stats["median"]) if stats.get("median") is not None else statistics.median(values) if values else None
                p95=percentile(values,0.95) if values else float(stats.get("maximum",median))
                if median is None or p95 is None: continue
                target[f"{metric}_median_ms"]=median
                target[f"{metric}_p95_ms"]=p95
    if not normalized:
        raise ValueError("No timing metrics found in Macrobenchmark JSON files.")
    model,sdk,fingerprint=context
    expected=device_metadata.get("build_fingerprint")
    if expected and expected != fingerprint:
        raise ValueError("Benchmark JSON fingerprint differs from captured adb metadata.")
    return {
        "device_key":f"{model}|api{sdk}|{fingerprint}|{variant}",
        "device":{"manufacturer":device_metadata.get("manufacturer"),"model":model,"android_release":device_metadata.get("android_release"),"api_level":sdk,"build_fingerprint":fingerprint,"cpu_abi":device_metadata.get("cpu_abi")},
        "app_variant":variant,"commit_sha":commit,"benchmark_files":source_files,"metrics":normalized
    }

def main():
    p=argparse.ArgumentParser()
    p.add_argument("--search-root",type=Path,default=Path("macrobenchmark/build/outputs"))
    p.add_argument("--device-metadata",type=Path,default=Path("benchmark-evidence/device.json"))
    p.add_argument("--output",type=Path,default=Path("benchmark-evidence/candidate.json"))
    p.add_argument("--variant",default="benchmark")
    p.add_argument("--commit",default=None)
    args=p.parse_args()
    files=sorted(args.search_root.rglob("*-benchmarkData.json"))
    if not files: raise SystemExit("No *-benchmarkData.json files found.")
    metadata=json.loads(args.device_metadata.read_text())
    result=normalize(files,metadata,args.commit or metadata.get("commit_sha","unknown"),args.variant)
    args.output.parent.mkdir(parents=True,exist_ok=True)
    args.output.write_text(json.dumps(result,indent=2)+"\n")
    print(json.dumps(result,indent=2))
    return 0
if __name__=="__main__":
    sys.exit(main())
