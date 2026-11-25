"""Aggregate the independent formal runs while retaining each run and its acquisition order."""
import argparse
import json
from pathlib import Path
from statistics import median


def results(schedule_path):
    manifest = json.loads(schedule_path.read_text())
    root = schedule_path.parent / "trials"
    report = {"hashes": manifest["hashes"], "fixture": manifest["fixture"], "fps": {}, "load": {}, "long": {}}
    fps = ("p95_ms", "p99_ms", "over_50ms_per_minute", "at_most_16_7ms_pct", "at_most_33_3ms_pct",
           "gpu_total_peak_mib_full_process")
    timings = ("first_visible_s", "all_visible_from_s", "two_seconds_confirmed_s")
    for r in manifest["trials"]:
        kind, version = r["kind"], r["version"]
        if kind == "observer":
            continue
        d = root / r["name"]
        summary = json.loads((d / "summary.json").read_text())
        if (summary["sha256"] != manifest["hashes"][version] or summary["fixture_sha256"] != manifest["fixture"]
                or summary["radius_chunks"] != r["radius"]):
            raise ValueError(f"Package or radius mismatch in {d}")
        if kind == "long":
            report[kind][version] = {"name": r["name"], "laps": json.loads((d / "laps.json").read_text())}
            continue
        group = report[kind].setdefault(str(r["radius"]), {"base": [], "new": []})
        if kind == "fps":
            if not summary["uninterrupted_presentation"] or any(summary[k] for k in ("images", "jfr", "load", "opacity")):
                raise ValueError(f"Formal flight requires inspection: {d}")
            values = {k: summary[k] for k in fps}
        else:
            load = json.loads((d / "landmark-load.json").read_text())
            values = {phase + "_" + k: stats[k] for phase, stats in load.items() for k in timings}
        group[version].append(dict(name=r["name"], **values))
    for kind in ("fps", "load"):
        for radius, group in report[kind].items():
            metrics = fps if kind == "fps" else tuple(phase + "_" + k for phase in ("cold", "hot") for k in timings)
            medians = {}
            for version in ("base", "new"):
                runs = group[version]
                if len(runs) < 3:
                    raise ValueError(f"Expected at least three {kind} flights for {version} at {radius}")
                medians[version] = {k: median(r[k] for r in runs) if all(r[k] is not None for r in runs) else None
                                    for k in metrics}
            group["medians"] = medians
            a, b = medians["base"], medians["new"]
            if kind == "fps":
                group["within_limits"] = {"p95": b["p95_ms"] <= a["p95_ms"] * (1.05 if radius == "48" else .9),
                                          "p99": b["p99_ms"] <= a["p99_ms"] * 1.05,
                                          "over_50ms_per_minute": b["over_50ms_per_minute"] <= a["over_50ms_per_minute"] + 1}
            else:
                group["within_limits"] = {k: (b[k] <= a[k] * 1.10 if a[k] is not None and b[k] is not None else None)
                                          for k in ("cold_first_visible_s", "cold_all_visible_from_s")}
    return report


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("schedule", type=Path)
    parser.add_argument("output", type=Path)
    args = parser.parse_args()
    args.output.write_text(json.dumps(results(args.schedule), indent=2) + "\n")
