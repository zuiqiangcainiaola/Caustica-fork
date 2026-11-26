"""Join exact observer-point workload records to the nearest device-memory sample."""
import argparse
import csv
from datetime import datetime
import json
from pathlib import Path
import re


def summarize_laps(directory):
    raw = (directory / "client.log").read_text(encoding="utf-8", errors="replace")
    epoch_ms, sync_ns = map(int, re.search(r"CONTROL epochMs=(\d+) syncNs=(\d+)", raw).groups())
    with (directory / "gpu.csv").open() as source:
        gpu = [(datetime.strptime(row["timestamp"], "%Y/%m/%d %H:%M:%S.%f").timestamp(),
                int(row["memory.used [MiB]"]))
               for row in csv.DictReader(source, skipinitialspace=True)]
    results = []
    for match in re.finditer(r"PERF (\d+) LAP (\d+)", raw):
        lap_ns, lap = map(int, match.groups())
        position = re.search(r"PERF (\d+) WORK ([^\r\n]+)", raw[match.end():])
        sample_ns = int(position[1])
        if sample_ns - lap_ns > 100_000_000 or "pos=(-29120.0, 166.0, 36416.0)" not in position[2]:
            raise ValueError(f"Missing exact observer sample at lap {lap}")
        instant = epoch_ms / 1000 + (sample_ns - sync_ns)*1e-9
        at, memory = min(gpu, key=lambda entry: abs(entry[0] - instant))
        if abs(at - instant) > 1:
            raise ValueError(f"Missing GPU sample at lap {lap}")
        work = {k: int(v) for k, v in re.findall(r"(\w+)=(\d+)(?= |$)", position[2])}
        results.append(dict(lap=lap, gpu_mib=memory, gpu_time_error_ms=round((at-instant)*1000),
                            work=work, landmarks=re.findall(r"(x-\d+=\S+)", position[2])))
    expected = json.loads((directory / "trial.json").read_text())["laps"]
    if [r["lap"] for r in results] != list(range(1, expected+1)):
        raise ValueError("Missing completed lap records")
    return results


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("directory", type=Path)
    args = parser.parse_args()
    result = json.dumps(summarize_laps(args.directory), indent=2)
    (args.directory / "laps.json").write_text(result)
    print(result)
