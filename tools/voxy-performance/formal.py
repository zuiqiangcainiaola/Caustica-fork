"""Prepare and run the fixed OSHACRA acceptance schedule against an identified integration JAR."""
import argparse
from collections import Counter
import json
from pathlib import Path
import subprocess
import sys

from trial import BASELINE, HERE, PROBE, WORK, sha


def rows(tag):
    def row(kind, radius, version, repetition, *flags):
        return dict(name=f"{tag}-{kind}-{radius}-{version}-{repetition}", kind=kind,
                    radius=radius, version=version, repetition=repetition, flags=list(flags))

    for repetition, radii in enumerate(((128, 256, 48), (256, 48, 128), (48, 128, 256)), 1):
        for radius in radii:
            for version in (("new", "base") if radius == 256 else ("base", "new")):
                yield row("fps", radius, version, repetition)
    for version in ("base", "new"):
        yield row("observer", 48, version, 1, "--images")
    for repetition in range(1, 4):
        for radius in (128, 256):
            for version in (("new", "base") if radius == 256 else ("base", "new")):
                yield row("load", radius, version, repetition, "--images", "--load")
    for version in ("base", "new"):
        yield row("long", 256, version, 1, "--laps", "7")


def invoke(name, *args):
    subprocess.run([sys.executable, "-B", HERE / name, *map(str, args)], check=True)


def main(args):
    jars = {"base": BASELINE, "new": args.jar.resolve()}
    hashes = {"base": "866e0b4dc0dbe3d62e4182be9e4568779d8514ccde4dfd69428de189b618ebba",
              "new": args.sha256.lower()}
    for version, path in jars.items():
        if sha(path) != hashes[version]:
            raise ValueError(f"Unexpected {version} JAR: {path}")
    tag = "formal-" + hashes["new"][:12]
    schedule = list(rows(tag))
    if args.action == "preview":
        print(json.dumps(schedule, indent=2))
        return
    target = WORK / (tag + "-schedule.json")
    trials = WORK / "trials"
    fixture = sha(PROBE / "fixture.jar")
    print(f"{target}, fixture {fixture}, {dict(Counter(r['kind'] for r in schedule))}", flush=True)
    if args.action == "prepare":
        for r in schedule:
            d = trials / r["name"]
            if not d.exists():
                invoke("trial.py", "prepare", r["name"], "--radius", r["radius"],
                       "--jar", jars[r["version"]], *r["flags"])
            plan = json.loads((d / "trial.json").read_text())
            if (plan["sha256"] != hashes[r["version"]] or plan["fixture_sha256"] != fixture
                    or plan["radius_chunks"] != r["radius"] or plan["jfr"] or plan["opacity"]
                    or plan["images"] != ("--images" in r["flags"]) or plan["load"] != (r["kind"] == "load")
                    or plan["laps"] != (7 if r["kind"] == "long" else 1) or plan["warmup_s"] != 60):
                raise ValueError(f"Unexpected instance configuration: {d}")
        target.write_text(json.dumps(dict(jars={k: str(v) for k,v in jars.items()}, hashes=hashes,
                                          fixture=fixture, trials=schedule), indent=2) + "\n")
        return
    manifest = json.loads(target.read_text())
    if manifest["hashes"] != hashes or manifest["trials"] != schedule:
        raise ValueError(f"Prepared schedule differs: {target}")
    first, last = args.range or (1, len(schedule))
    if not 1 <= first <= last <= len(schedule):
        raise ValueError("Trial numbers are one-based, inclusive, and must be on the schedule")
    for number, r in enumerate(schedule[first-1:last], first):
        print(f"Running {number}/{len(schedule)} {r['name']}", flush=True)
        d = trials / r["name"]
        if sha(d / "mods/caustica-0.5.jar") != hashes[r["version"]] or sha(d / "mods/fixture.jar") != manifest["fixture"]:
            raise ValueError(f"Installed package mismatch: {d}")
        invoke("trial.py", "run", r["name"])
        invoke("summarize.py", d)
        if r["kind"] == "long":
            invoke("laps.py", d)
        if r["kind"] == "load":
            absent48 = trials / f"{tag}-observer-48-{r['version']}-1/screenshots/observer-2.png"
            absent128 = trials / f"{tag}-load-128-{r['version']}-{r['repetition']}/screenshots/observer-2.png"
            invoke("landmark_load.py", d, absent48, absent128)


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("action", choices=("preview", "prepare", "run"))
    parser.add_argument("jar", type=Path)
    parser.add_argument("sha256", help="Full expected SHA-256 from the integrating build")
    parser.add_argument("--range", type=int, nargs=2, metavar=("FIRST", "LAST"))
    main(parser.parse_args())
