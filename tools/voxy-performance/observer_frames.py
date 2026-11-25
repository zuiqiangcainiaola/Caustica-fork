"""Collect unmodified full-resolution observer images with settled terrain at the shared viewpoint."""
import argparse
import json
from pathlib import Path
import re
import shutil

from PIL import Image
import ridge_reference
from trial import sha

POINTS = (-28675, -28438, -27896, -27320, -26472)


def observation(directory):
    config = json.loads((directory / "trial.json").read_text())
    log = (directory / "client.log").read_text(encoding="utf-8", errors="replace")
    marker = int(re.search(r"PERF (\d+) IMAGE 3\b", log)[1])
    work = [(int(t), line) for t, line in re.findall(r"PERF (\d+) WORK ([^\r\n]+)", log) if int(t) <= marker]
    before = [s for s in work if s[0] <= marker - 2_000_000_000]
    if not before:
        return None
    window = [(t, line) for t, line in work if t >= before[-1][0]]
    if marker - window[-1][0] > 1_200_000_000:
        return None
    required = POINTS[:{48: 2, 128: 4, 256: 5}[config["radius_chunks"]]]
    reference = None
    for _, line in window:
        if "pos=(-29120.0, 166.0, 36416.0)" not in line:
            return None
        selected = [re.search(rf"\bx{x}=(\S+)", line)[1] for x in required]
        built = [re.search(rf"\bbuiltX{x}=(\S+)", line) for x in required]
        if any(not re.fullmatch(r"tile/\d+/settled", value) for value in selected):
            return None
        state = (selected, [item[1] if item else None for item in built])
        if reference is not None and reference != state:
            return None
        reference = state
    image = directory / "screenshots/observer-2.png"
    with Image.open(image) as bitmap:
        if bitmap.size != (1920, 1080):
            raise ValueError(f"Unexpected observer resolution: {image}")
        ridge = ridge_reference.describe(bitmap)
    return dict(trial=directory.name, product_sha256=config["sha256"], screenshot_sha256=sha(image),
                capture_ns=marker, first_work_ns=window[0][0], last_work_ns=window[-1][0],
                samples=len(window), last_work=window[-1][1], ridge=ridge)


def collect(schedule_path, destination):
    schedule = json.loads(schedule_path.read_text())["trials"]
    for version in ("base", "new"):
        for radius in (48, 128, 256):
            for row in reversed(schedule):
                if row["version"] != version or row["radius"] != radius or row["kind"] not in ("load", "observer"):
                    continue
                source = schedule_path.parent / "trials" / row["name"]
                info = observation(source)
                if info:
                    output = destination / version / str(radius)
                    output.mkdir(parents=True, exist_ok=True)
                    shutil.copyfile(source / "screenshots/observer-2.png", output / "observer-2.png")
                    (output / "observer.json").write_text(json.dumps(info, indent=2) + "\n")
                    break
            else:
                raise ValueError(f"A settled {version} observer image is still needed at {radius} chunks")


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("schedule", type=Path)
    parser.add_argument("destination", type=Path)
    args = parser.parse_args()
    collect(args.schedule, args.destination)
