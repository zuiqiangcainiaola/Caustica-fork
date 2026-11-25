"""Measure stationary landmark visibility against ready and shorter-radius reference frames."""
import argparse
from bisect import bisect_left
import csv
import json
from pathlib import Path
import re

import numpy as np
from PIL import Image
import ridge_reference


def pixels(image, xy, offset=(0, 0)):
    x, y = (v - d for v, d in zip(xy, offset))
    return np.asarray(image.crop((x-9, y-9, x+10, y+10)).convert("RGB"), dtype=np.int16)


def agreement(patch, ready, absent, mask):
    if not mask.any():
        return None, None, False
    error = np.mean(np.abs(patch[mask] - ready[mask]), axis=1)
    fraction = np.mean(error < np.mean(np.abs(patch[mask] - absent[mask]), axis=1))
    median = np.median(error)
    return fraction, median, bool(fraction >= .75 and median <= 16)


def measure(directory, absent48, absent128, output_dir=None):
    output_dir = directory if output_dir is None else output_dir
    plan = json.loads((directory / "trial.json").read_text())
    landmarks = [("roof", -27896, (904, 476), absent48), ("spruce", -27320, (1066, 513), absent48)]
    if plan["radius_chunks"] == 256:
        landmarks.append(("ridge", ridge_reference.SUMMIT[0], ridge_reference.pixel(ridge_reference.CENTRE), absent128))
    raw = (directory / "client.log").read_text(encoding="utf-8", errors="replace")
    work = [(int(stamp), line) for stamp, line in re.findall(r"PERF (\d+) WORK ([^\r\n]+)", raw)]
    work_times = [stamp for stamp, _ in work]
    presents = np.loadtxt(directory / "present.csv", delimiter=",", skiprows=1, dtype=np.int64)
    times = presents[np.isin(presents[:, 1], [0, 1000001003]), 0]
    references = {}
    with Image.open(directory / "screenshots/observer-2.png") as ready_image:
        for name, block_x, xy, path in landmarks:
            with Image.open(path) as absent_image:
                ready, absent = pixels(ready_image, xy), pixels(absent_image, xy)
            mask = np.max(np.abs(ready-absent), axis=2) > 25
            if not mask.any():
                raise ValueError(f"No distinguishing pixels for {name}")
            cell_mask = None
            if name == "ridge":
                left, top, right, bottom = ridge_reference.cell_bounds()
                yy, xx = np.ogrid[xy[1]-9:xy[1]+10, xy[0]-9:xy[0]+10]
                cell_mask = mask & (xx >= left) & (xx <= right) & (yy >= top) & (yy <= bottom)
            references[name] = block_x, xy, ready, absent, mask, cell_mask
    results = {}
    with (output_dir / "landmark-samples.csv").open("w", newline="") as output:
        writer = csv.writer(output)
        writer.writerow(["phase", "seconds", "request_ns", "callback_ns", "landmark",
                         "contrast_pixels", "fraction_closer_to_ready", "median_error", "visible",
                         "resident_state", "built_lod", "work_ns", "aperture_match", "summit_cell_contrast_pixels",
                         "summit_cell_fraction_closer_to_ready", "summit_cell_median_error", "summit_cell_match"])
        for phase, marker in [("cold", "CONTROL"), ("hot", "END")]:
            event = int(re.search(r"PERF (\d+) " + marker + r"\b", raw)[1])
            origin = int(times[np.searchsorted(times, event)])
            first = group_start = confirmed = previous = None
            for path in sorted((directory / "skyline").glob(phase + "-*.png"),
                               key=lambda p: int(p.stem.split("-")[1])):
                request, callback = map(int, path.stem.split("-")[1:])
                t = max(0, (callback-origin)*1e-9)
                visible = []
                # Flight samples the tile masks inside the same tick before requesting each image.
                # The filename stores the tick's start, so the matching WORK mark can be slightly later.
                i = bisect_left(work_times, request)
                if i == len(work) or work_times[i] > callback:
                    raise ValueError(f"No terrain sample for {path}")
                work_ns, state = work[i]
                with Image.open(path) as frame:
                    for name, (block_x, xy, ready, absent, mask, cell_mask) in references.items():
                        patch = pixels(frame, xy, (490, 300))
                        fraction, median, aperture_match = agreement(patch, ready, absent, mask)
                        matched = aperture_match
                        cell = ()
                        if cell_mask is not None:
                            cell_fraction, cell_median, cell_match = agreement(patch, ready, absent, cell_mask)
                            cell = (int(cell_mask.sum()), cell_fraction, cell_median, cell_match)
                            matched = matched and cell_match
                        resident = re.search(rf"\bx{block_x}=(\S+)", state)[1]
                        built = re.search(rf"\bbuiltX{block_x}=(\S+)", state)
                        visible.append(matched and resident.startswith("tile/"))
                        writer.writerow([phase, t, request, callback, name, int(mask.sum()), fraction,
                                         median, visible[-1], resident, built[1] if built else "", work_ns,
                                         aperture_match, *(cell or ("", "", "", ""))])
                if first is None and any(visible):
                    first = t
                if confirmed is None:
                    if previous is not None and t - previous > .4:
                        group_start = None
                    if not all(visible):
                        group_start = None
                    elif group_start is None:
                        group_start = t
                    elif t - group_start >= 2:
                        confirmed = t
                previous = t
            results[phase] = dict(origin_present_ns=origin, first_visible_s=first,
                                  all_visible_from_s=group_start if confirmed is not None else None,
                                  two_seconds_confirmed_s=confirmed)
    return results


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("directory", type=Path)
    parser.add_argument("absent48", type=Path)
    parser.add_argument("absent128", type=Path)
    parser.add_argument("--output", type=Path)
    args = parser.parse_args()
    output = args.output or args.directory
    output.mkdir(exist_ok=True, parents=True)
    result = json.dumps(measure(args.directory, args.absent48, args.absent128, output), indent=2)
    (output / "landmark-load.json").write_text(result)
    print(result)
