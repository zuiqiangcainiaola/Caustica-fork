"""Extract sampled graphics-queue intervals from a flight's diagnostic client log."""
import argparse
import csv
import json
from pathlib import Path
import re
import numpy as np

STAGES = ("pre_entity_blas", "tlas", "primary", "indirect", "rr_upscale", "exposure_display", "output_copy")


def summarize(directory):
    log = (directory / "client.log").read_text(encoding="utf-8", errors="replace")
    start, end = (int(re.search(r"PERF (\d+) " + marker + r"\b", log)[1]) for marker in ("START", "END"))
    rows = []
    for stamp, values in re.findall(r"GPUSTAGE (\d+) ([^\r\n]+)", log):
        if start <= int(stamp) <= end:
            stages = list(map(float, values.split()))
            if len(stages) != len(STAGES) or not all(0 <= v < float("inf") for v in stages):
                raise ValueError(f"Invalid GPU timing sample {stamp}")
            rows.append([int(stamp), (int(stamp) - start) / 1e9, *stages, sum(stages)])
    if not rows:
        raise ValueError("No GPU timing samples on the flight")
    fields = (*STAGES, "composite")
    with (directory / "gpu-stages.csv").open("w", newline="") as target:
        writer = csv.writer(target)
        writer.writerow(("recorded_ns", "route_s", *[f"{label}_ms" for label in fields]))
        writer.writerows(rows)
    samples = np.array(rows)[:, 2:]
    return {"samples": len(rows), "first_route_s": rows[0][1], "last_route_s": rows[-1][1],
            "timing_ms": {label: {
                "median": float(np.median(samples[:, i])),
                "p95": float(np.percentile(samples[:, i], 95, method="inverted_cdf"))
            } for i, label in enumerate(fields)}}


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("directory", type=Path)
    data = parser.parse_args()
    result = json.dumps(summarize(data.directory), indent=2)
    (data.directory / "gpu-stages.json").write_text(result)
    print(result)
