"""Read a finished take on CPU. Report published geometry and encode timed frame sequences."""
import argparse
import csv
import itertools
import json
import re
import subprocess
import sys

from PIL import Image, ImageStat

from prepare import BUILD, VISUALS, instance_folder, use_local_temp


def representative_shadow(path):
    with Image.open(path) as image:
        # Archived 854x480 rectangles, right/bottom exclusive. Scale to the actual framebuffer.
        w, h = image.size
        def median(box):
            x0, y0, x1, y1 = box
            crop = (round(x0*w/854), round(y0*h/480), round(x1*w/854), round(y1*h/480))
            return ImageStat.Stat(image.convert("RGB").crop(crop)).median
        return dict(center=median((385, 205, 465, 275)), right=median((665, 225, 694, 260)))


def describe(source):
    lod = re.search(r"\blod=(\d+)", source)
    return "L"+lod[1] if lod else source


def review(folder, mode, take, motion_takes, encode):
    light, off = (folder / f"{p}-{mode}" for p in ("light", "off"))
    for site in ("inner", "outer"):
        for setting in (("off", "48") if site == "inner" else ("off", "20", "48")):
            shot = (off if setting == "off" else light) / "screenshots" / f"{site}-sun-{setting}-{take}.png"
            print(shot.name, representative_shadow(shot))
    sites = ["coast", "sun", "wall", "coast-reflection"]
    if json.loads((folder / "inputs.json").read_text()).get("cell_handoff"):
        sites.append("coast-cells")
    for site in sites:
        for kind in (("raw",) if site in ("coast-reflection", "coast-cells") else ("pass", "raw")):
            name = f"{site}-{kind}-{motion_takes.get(site, take)}"
            capture = json.loads((light / f"{name}.capture.json").read_text())
            print(name, capture)
            with (light / f"{name}.tsv").open() as stream:
                rows = list(csv.DictReader(stream, delimiter="\t"))
            targets = [k for k in rows[0] if re.fullmatch(r"-?\d+ -?\d+ -?\d+", k)]
            for target in targets:
                for label, group in itertools.groupby(rows, key=lambda r: describe(r[target])):
                    segment = list(group)
                    weights = [int(m[1]) for r in segment if (m := re.search(r"\bblend=(\d+)", r[target]))]
                    first, last = segment[0], segment[-1]
                    print(f"  {target} {label} frames {first['index']}..{last['index']}, "
                          f"entry X/Z {first['x']}/{first['z']}, raw={first['raw']}, "
                          f"blend={str((min(weights), max(weights))) if weights else '-'}")
            if kind == "raw" and encode:
                if list(light.glob(f"{name}-part*.mp4")) or list(light.glob(f"{name}-part*.ffconcat")):
                    raise FileExistsError(f"Already encoded or partially encoded: {name}")
                subprocess.run([sys.executable, "-B", str(VISUALS / "encode.py"), str(light), name], check=True)


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("version")
    parser.add_argument("--mode", choices=("rr", "native"), required=True)
    parser.add_argument("--take", required=True)
    parser.add_argument("--motion-take", action="append", default=[], metavar="SITE=TAKE",
                        help="Use the separate capture suffix of a resumed motion route")
    parser.add_argument("--encode", action="store_true", help="Encode raw PNGs at their actual frame timestamps")
    parser.add_argument("--instance-set", help="Read a separately prepared instance set")
    args = parser.parse_args()
    if not re.fullmatch("[0-9a-f]{7,40}", args.version) or not re.fullmatch("[a-zA-Z0-9-]+", args.take):
        parser.error("Use the prepared revision and recorded take label")
    if not all(re.fullmatch(r"(coast|sun|wall|coast-reflection|coast-cells)=[A-Za-z0-9-]+", pair) for pair in args.motion_take):
        parser.error("Use SITE=TAKE for each resumed route")
    folder = instance_folder(args.version, args.instance_set)
    if args.encode:
        use_local_temp()
    elif not folder.exists() and args.version == "d97a729" and not args.instance_set:
        folder = BUILD / "voxy-rt-d" / args.version
    review(folder, args.mode, args.take, dict(pair.split("=") for pair in args.motion_take), args.encode)
