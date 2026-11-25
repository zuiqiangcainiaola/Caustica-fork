"""Summarize one full flight; keep the adjacent successful present bracketing both endpoints."""
import argparse
from collections import Counter
import csv
from datetime import datetime
import json
from pathlib import Path
import re
from statistics import median
import numpy as np


def route_gpu_samples(samples, epoch_ms, sync_ns, start, end):
    begin, finish = (epoch_ms / 1000 + (t - sync_ns) * 1e-9 for t in (start, end))
    rows = [row for row in samples if begin <= datetime.strptime(
        row["timestamp"], "%Y/%m/%d %H:%M:%S.%f").timestamp() <= finish]
    if not rows:
        return None
    fields = ("utilization.gpu [%]", "power.draw [W]", "clocks.current.graphics [MHz]",
              "clocks.current.sm [MHz]", "clocks.current.memory [MHz]", "temperature.gpu")
    metrics = {}
    for name in fields:
        values = [float(row[name]) for row in rows if row.get(name, "").replace(".", "", 1).isdigit()]
        if values:
            metrics[name] = {"samples": len(values), "min": min(values), "median": median(values),
                             "mean": sum(values) / len(values), "max": max(values)}
    return {"samples": len(rows), "pstates": dict(Counter(r["pstate"] for r in rows)), "metrics": metrics}


def route_cpu_samples(path, epoch_ms, sync_ns, start, end):
    first, last = (epoch_ms * 1_000_000 + t - sync_ns for t in (start, end))
    with path.open() as source:
        rows = [row for row in csv.DictReader(source) if first <= int(row["unix_ns"]) <= last]
    if len(rows) < 2:
        return None
    wall_seconds = (int(rows[-1]["unix_ns"]) - int(rows[0]["unix_ns"])) * 1e-9
    java_seconds = sum(float(rows[-1][k]) - float(rows[0][k]) for k in ("java_user_s", "java_kernel_s"))
    return {"samples": len(rows), "java_cpu_seconds": java_seconds,
            "java_mean_logical_cores": java_seconds / wall_seconds,
            "system_cpu_percent_median": median(float(r["system_cpu_pct"]) for r in rows)}


def route_work(raw_log, start, end):
    samples = []
    for stamp, work in re.findall(r"PERF (\d+) WORK ([^\r\n]+)", raw_log):
        if start <= int(stamp) <= end:
            samples.append({k: int(v) for k, v in re.findall(r"\b(\w+)=(\d+)(?= |$)", work)})
    if not samples or "pendingUnique" not in samples[0]:
        return None
    keys = ("missing", "queuedReextract", "lodRefresh", "inFlight", "queuedUnique", "pendingUnique")
    counts = {}
    for key in keys:
        values = [sample[key] for sample in samples]
        counts[key] = {"median": median(values), "max": max(values)}
    return {"samples": len(samples), "lodRefreshSupported": bool(samples[0]["lodRefreshSupported"]),
            "counts": counts}

def summarize(directory):
    raw_log = (directory/"client.log").read_text(encoding="utf-8", errors="replace")
    def marker(name):
        matches = re.findall(r"PERF (\d+) " + name + r"\b",raw_log)
        if len(matches) != 1: raise ValueError(f"Expected exactly one {name} in {directory}")
        return int(matches[0])
    start, end = marker("START"), marker("END")
    data = np.loadtxt(directory/"present.csv", delimiter=",", skiprows=1, dtype=np.int64, ndmin=2)
    times = data[np.isin(data[:,1],[0,1000001003]),0]  # VK_SUCCESS / VK_SUBOPTIMAL_KHR
    if (np.diff(times)<=0).any(): raise ValueError("Present timestamps out of order")
    lo, hi = np.searchsorted(times,[start,end])
    if lo==0 or hi==len(times): raise ValueError("Missing capture at a route boundary")
    sequence = times[lo-1:hi+1]
    intervals=np.diff(sequence)*1e-6
    duration=(sequence[-1]-sequence[0])*1e-9
    plan=json.loads((directory/"trial.json").read_text())
    if end-start < plan["route_s"]*plan["laps"]*1e9: raise ValueError("Route too short")
    with (directory/"gpu.csv").open(encoding="utf-8") as f:
        gpu = list(csv.DictReader(f, skipinitialspace=True))
    vram = [int(row["memory.used [MiB]"]) for row in gpu if row.get("memory.used [MiB]", "").isdigit()]
    failures = int((~np.isin(data[:,1],[0,1000001003]) &
                    (data[:,0]>=sequence[0]) & (data[:,0]<=sequence[-1])).sum())
    restored = []
    window_log = directory/"window.csv"
    if window_log.exists():
        epoch, sync = map(int,re.search(r"CONTROL epochMs=(\d+) syncNs=(\d+)",raw_log).groups())
        with window_log.open() as f:
            restored = [int(r["unix_ns"]) for r in csv.DictReader(f)]
        restored = [v for v in restored if sequence[0] <= v - epoch*1_000_000 + sync <= sequence[-1]]
    result = dict(plan, interval_source="successful real vkQueuePresentKHR return; FG off",
                  frame_intervals=len(intervals),seconds=duration,
                  p95_ms=float(np.percentile(intervals,95,method="inverted_cdf")),
                  p99_ms=float(np.percentile(intervals,99,method="inverted_cdf")),
                  at_most_16_7ms_pct=float(100*(intervals<=16.7).mean()),
                  at_most_33_3ms_pct=float(100*(intervals<=33.3).mean()),
                  over_50ms_count=int((intervals>50).sum()),
                  over_50ms_per_minute=float((intervals>50).sum()*60/duration),
                  max_ms=float(intervals.max()),
                  gpu_total_peak_mib_full_process=max(vram) if vram else None,
                  non_successful_presents_on_route=failures, window_restores_on_route=len(restored),
                  uninterrupted_presentation=(failures==0 and not restored))
    work = route_work(raw_log, start, end)
    if work is not None:
        result["route_work"] = work
    control_sync = re.search(r"CONTROL epochMs=(\d+) syncNs=(\d+)", raw_log)
    if control_sync:
        epoch, sync = map(int, control_sync.groups())
        result["route_gpu"] = route_gpu_samples(gpu, epoch, sync, start, end)
        if (directory / "cpu.csv").exists():
            result["route_cpu"] = route_cpu_samples(directory / "cpu.csv", epoch, sync, start, end)
    with (directory/"route-intervals.csv").open("w",newline="") as f:
        writer=csv.writer(f)
        writer.writerow(["previous_ns","present_ns","interval_ms"])
        writer.writerows(zip(sequence[:-1],sequence[1:],intervals))
    return result

if __name__=="__main__":
    parser=argparse.ArgumentParser(description=__doc__)
    parser.add_argument("directory",type=Path)
    args=parser.parse_args()
    result=json.dumps(summarize(args.directory),indent=2)
    print(result)
    (args.directory/"summary.json").write_text(result)
