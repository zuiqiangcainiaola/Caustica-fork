"""Preserve a paired diagnostic and compare GPU timestamps in the same route segments."""
import argparse
import gzip
import json
from pathlib import Path
import shutil

import numpy as np


def compare(control, variant, output):
    plans = [json.loads((d / "trial.json").read_text()) for d in (control, variant)]
    if {k for k in plans[0] if plans[0][k] != plans[1][k]} != {"sha256"}:
        raise ValueError("The trials must differ only in their diagnostic package")
    stages = ("primary", "indirect", "rr_upscale", "composite")
    pair = {}
    for d in (control, variant):
        target = output / d.name
        target.mkdir(parents=True, exist_ok=True)
        for name in ("present.csv", "route-intervals.csv", "gpu-stages.csv", "gpu.csv", "window.csv", "client.log"):
            (target / (name + ".gz")).write_bytes(gzip.compress((d / name).read_bytes(), mtime=0))
        if (d / "cpu.csv").exists():
            (target / "cpu.csv.gz").write_bytes(gzip.compress((d / "cpu.csv").read_bytes(), mtime=0))
        for name in ("summary.json", "gpu-stages.json", "trial.json"):
            shutil.copyfile(d / name, target / name)
        samples = np.genfromtxt(d / "gpu-stages.csv", delimiter=",", names=True)
        bins = []
        for start in range(0, plans[0]["route_s"], 8):
            rows = samples[(samples["route_s"] >= start) & (samples["route_s"] < start + 8)]
            if not len(rows):
                raise ValueError(f"No GPU sample at {start}s in {d}")
            bins.append({s: float(np.median(rows[s + "_ms"])) for s in stages})
        pair[d.name] = dict(gpu=json.loads((d / "gpu-stages.json").read_text()),
                            frame=json.loads((d / "summary.json").read_text()), bins_8s=bins)
    a, b = pair.values()
    lower = {s: sum(y[s] < x[s] for x, y in zip(a["bins_8s"], b["bins_8s"])) for s in stages}
    report = dict(trials=pair, lower_in_eight_second_bins=lower)
    (output / "comparison.json").write_text(json.dumps(report, indent=2) + "\n")
    return report


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__)
    for name in ("control", "variant", "output"):
        parser.add_argument(name, type=Path)
    args = parser.parse_args()
    print(compare(args.control, args.variant, args.output)["lower_in_eight_second_bins"])
