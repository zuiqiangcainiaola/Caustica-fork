"""Prepare D's independent clients without launching Minecraft or compiling a mod."""
import argparse
import hashlib
import json
import os
from pathlib import Path
import re
import shutil
import sys
import tempfile
import tomllib
import zipfile

VISUALS = Path(__file__).resolve().parents[1] / "visuals"
sys.path.insert(0, str(VISUALS))
import suite

BUILD = Path("D:/biancheng/game/Caustica-fork/build")
ARCHIVE = Path("D:/biancheng/game/Caustica-test-outputs/2026-11-26")
ROOT = ARCHIVE / "7cf3/build/voxy-rt-d"
B = BUILD / "voxy-visuals-b"
SNAPSHOT = ARCHIVE / "67a9/build/voxy-performance/OSHACRA-performance-a1.zip"
SNAPSHOT_SHA = "4c486ba996b2b891394f1c9b6f99dd162270ed2a860770bce01486ec272b76bd"
FLIGHT = B / "a1-19a8166-terrain-rr/mods/visualflight.jar"
FLIGHT_SHA = "8d0048b3b7461162441cd7e6a53e2deb38192f6ec553a9e5376e7d5e117e439e"
CELL_FLIGHT = ARCHIVE.parent / "voxy-visuals-b/a1-subcell-terrain-rr/mods/visualflight.jar"
CELL_FLIGHT_SHA = "96dabb43632a2634385a1a76891ce288777516f8f665f35418b6e3b515bc23ee"
COMMAND_SHA = "f6480f4ce48fdef0e427b89959b5315703095958b7bf1d8d7529efcefc70c920"
PACKS = {
    "d97a729": (ARCHIVE / "65ba/build/voxy-compat/reference/phase3-caustica-0.5.jar",
                "866e0b4dc0dbe3d62e4182be9e4568779d8514ccde4dfd69428de189b618ebba"),
    "19a8166": (BUILD / "voxy-integration/caustica-19a8166.jar",
                "0d94129d92532df74075080bb7f9d5d23c0225896ef19fcb998595243f8c43e5"),
}


def instance_folder(version, instance_set=None):
    if instance_set is not None and not re.fullmatch("[a-zA-Z0-9-]+", instance_set):
        raise ValueError("Use an alphanumeric instance-set label with optional hyphens")
    return ROOT / (version + "-" + instance_set if instance_set else version)


def use_local_temp():
    temp = ROOT / "tmp"
    temp.mkdir(parents=True, exist_ok=True)
    tempfile.tempdir = str(temp)
    for key in ("TEMP", "TMP", "TMPDIR"):
        os.environ[key] = str(temp)
    os.environ["PYTHONDONTWRITEBYTECODE"] = "1"


def digest(path):
    with path.open("rb") as stream:
        return hashlib.file_digest(stream, "sha256").hexdigest()


def check_hash(path, expected):
    if digest(path) != expected:
        raise ValueError(f"Unexpected SHA-256: {path}")


def make_queue(directory, profile, cell_handoff=False):
    q = suite.Queue(directory)
    suite.make_light(q, profile == "light")
    if profile == "light":
        q.shot("bank-near", ["cmd time set 6000", "distance 48",
                             "cmd tp @a -27342.5 100 36316.5 90 13", "wait 20",
                             *[f"{op} {point}" for point in (suite.WATER, suite.BANK)
                               for op in ("inspect", "owner", "surface")]])
        # Same path as the window recordings. Keep *every* moving render so a
        # publication outside the older build's boundary window is still visible.
        for site in ("coast", "sun"):
            name = f"{site}-raw"
            filename = next(f for f in q.steps if f.endswith(f"-{name}.flight"))
            route = directory / filename
            poses = route.read_text().splitlines()
            poses[3:] = [line.removesuffix(" skip").removesuffix(" raw") + " raw" for line in poses[3:]]
            route.write_text("\n".join(poses) + "\n", encoding="ascii")
        q.flight("wall-raw", "wall", "full")
        # The archived acceptance copy contains this 1 x 25 x 14 wall.
        # All 350 corresponding blocks in the frozen A1 world are air.
        wall, background = "-27753 115 36455", "-27593 90 36455"
        q.shot("wall-setup", ["cmd time set 6000", "distance 48",
                              "cmd tp @a -27760.5 115 36435.5 -90 9", "wait 4",
                              "cmd fill -27753 104 36449 -27753 128 36462 minecraft:stone_bricks",
                              "wait 18", f"owner {wall}", f"owner {background}"])
        for name in ("wall-pass", "wall-raw"):
            path = next(directory / s for s in q.steps if s.split("-", 1)[1].split(".")[0] == name)
            lines = path.read_text().splitlines()
            lines[1] += f";{wall};{background}"
            path.write_text("\n".join(lines) + "\n", encoding="ascii")
        bank_near, wall_raw, wall_setup = q.steps[-3:]
        del q.steps[-3:]
        coast_pass = next(s for s in q.steps if s.endswith("-coast-pass.video"))
        wall_pass = next(s for s in q.steps if s.endswith("-wall-pass.video"))
        q.steps.insert(q.steps.index(coast_pass), bank_near)
        q.steps.insert(q.steps.index(wall_pass), wall_setup)
        q.steps.insert(q.steps.index(wall_pass)+1, wall_raw)
        if cell_handoff:
            for filename in ("21-coast-reflection-raw.flight", "22-coast-cells-raw.flight"):
                shutil.copyfile(Path(__file__).with_name(filename), directory / filename)
                q.steps.append(filename)
    (directory / "order.json").write_text(json.dumps(q.steps, indent=2), encoding="ascii")


def validate_client(directory, destination, profile, mode, product_hash, flight_sha=FLIGHT_SHA,
                    command_sha=COMMAND_SHA):
    mods = directory / "mods"
    check_hash(mods / "caustica-0.5.jar", product_hash)
    check_hash(mods / "probe.jar", command_sha)
    installed = profile == "light"
    for pattern in ("voxy-*.jar", "sodium-*.jar", "visualflight.jar"):
        if len(list(mods.glob(pattern))) != int(installed):
            raise ValueError(f"Unexpected {pattern} in {mods}")
    if installed:
        check_hash(mods / "visualflight.jar", flight_sha)
    config = tomllib.loads((directory / "config/caustica.toml").read_text())
    voxy = json.loads((directory / "config/voxy-config.json").read_bytes())
    options = dict(s.split(":", 1) for s in (directory / "options.txt").read_text().splitlines() if ":" in s)
    if not (config["enabled"] and config["dlss-rr"]["enabled"] == (mode == "rr")
            and config["dlss-rr"]["quality"] == 0 and config["composite"]["spp"] == 1
            and config["composite"]["max-bounces"] == 4 and not config["composite"]["water-waves"]
            and not config["composite"]["depth-of-field"] and not config["composite"]["planar-clouds"]
            and not config["frame-generation"]["enabled"] and config["exposure"]["mode"] == "manual"
            and config["exposure"]["manual-ev"] == 0 and not voxy["ingest_enabled"]
            and voxy["section_render_distance"] == 1.5 and options["renderDistance"] == "3"
            and options["enableVsync"] == "false" and float(options["fov"]) == 0):
        raise ValueError(f"Unexpected camera or renderer configuration in {directory}")
    args = [s.strip('"') for s in (directory / "launch.args").read_text().splitlines()]
    def value(flag):
        return args[args.index(flag) + 1]
    if not (Path(value("--gameDir")) == destination and f"-Dcapture.dir={destination.as_posix()}" in args
            and f"-Djava.io.tmpdir={destination.as_posix()}/tmp" in args
            and f"-Dorg.lwjgl.system.SharedLibraryExtractPath={destination.as_posix()}/natives" in args
            and value("--quickPlaySingleplayer") == "island" and value("--graphicsBackend") == "VULKAN"
            and (value("--width"), value("--height")) == ("1920", "1080")):
        raise ValueError(f"Unexpected launch target in {directory}")
    for path in [suite.JAVA, *(Path(i) for i in value("-cp").split(";")),
                 Path(value("--assetsDir")) / "indexes" / (value("--assetIndex") + ".json")]:
        if not path.is_file():
            raise FileNotFoundError(path)


def prepare(version, jar, sha, cell_handoff=False, command_probe=None, flight_probe=None, instance_set=None):
    check_hash(jar, sha)
    check_hash(SNAPSHOT, SNAPSHOT_SHA)
    probe, flight_sha = (CELL_FLIGHT, CELL_FLIGHT_SHA) if cell_handoff else (FLIGHT, FLIGHT_SHA)
    if flight_probe is not None:
        if not cell_handoff:
            raise ValueError("An overridden Flight probe requires --cell-handoff")
        probe = flight_probe.resolve()
        flight_sha = digest(probe)
    check_hash(probe, flight_sha)
    command_sha = COMMAND_SHA
    if command_probe is not None:
        command_probe = command_probe.resolve()
        command_sha = digest(command_probe)
    destination = instance_folder(version, instance_set)
    staging = destination.with_name(destination.name + ".preparing")
    if destination.exists():
        raise FileExistsError(destination)
    use_local_temp()
    staging.mkdir(parents=True)
    with zipfile.ZipFile(SNAPSHOT) as archive:
        members = sorted((m for m in archive.infolist() if not m.is_dir()
                          and m.filename.startswith("saves/island/")), key=lambda m: m.filename)
        if len(members) != 814:
            raise ValueError(f"Expected 814 world files, found {len(members)}")
        tree = hashlib.sha256()
        for m in members:
            tree.update(m.filename.removeprefix("saves/island/").encode() + b"\0"
                        + hashlib.sha256(archive.read(m)).digest())
        for profile in ("light", "off"):
            make_queue(staging / "queue" / profile, profile, cell_handoff)
            template = B / f"a1-d97a729-{profile}-rr"
            for mode in ("rr", "native"):
                name = f"{profile}-{mode}"
                client = staging / name
                final = destination / name
                for sub in ("config", "mods"):
                    shutil.copytree(template / sub, client / sub)
                shutil.copyfile(jar, client / "mods/caustica-0.5.jar")
                if command_probe is not None:
                    shutil.copyfile(command_probe, client / "mods/probe.jar")
                if profile == "light":
                    shutil.copyfile(probe, client / "mods/visualflight.jar")
                shutil.copyfile(template / "options.txt", client / "options.txt")
                args = (template / "launch.args").read_text().replace(template.as_posix(), final.as_posix())
                (client / "tmp").mkdir()
                args = f'"-Djava.io.tmpdir={final.as_posix()}/tmp"\n' + args
                (client / "launch.args").write_text(args, encoding="utf8")
                if mode == "native":
                    path = client / "config/caustica.toml"
                    data = re.sub(r"(\[dlss-rr\]\s+enabled = )true", r"\g<1>false", path.read_text())
                    path.write_text(data, encoding="utf8")
                for m in members:
                    archive.extract(m, client)
                actual = hashlib.sha256()
                for m in members:
                    actual.update(m.filename.removeprefix("saves/island/").encode() + b"\0"
                                  + bytes.fromhex(digest(client / m.filename)))
                if actual.digest() != tree.digest():
                    raise ValueError(f"World copy differs: {client}")
                validate_client(client, final, profile, mode, sha, flight_sha, command_sha)
                print(f"{version} {name}: {len(members)} files {tree.hexdigest()}", flush=True)
    receipt = dict(version=version, instance_set=instance_set, jar=str(jar.resolve()), sha256=sha, snapshot=str(SNAPSHOT),
                   snapshot_sha256=SNAPSHOT_SHA, world_files=len(members), world_sha256=tree.hexdigest(),
                   command_probe=str(command_probe) if command_probe else None, command_probe_sha256=command_sha,
                   flight_probe=str(probe), flight_probe_sha256=flight_sha, cell_handoff=cell_handoff)
    (staging / "inputs.json").write_text(json.dumps(receipt, indent=2), encoding="utf8")
    staging.rename(destination)
    print(destination)


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("version")
    parser.add_argument("--jar", type=Path)
    parser.add_argument("--sha256")
    parser.add_argument("--cell-handoff", action="store_true", help="Use the occupied-cell owner probe and add its coast replay")
    parser.add_argument("--command-probe", type=Path, help="Use a locally validated command-probe JAR")
    parser.add_argument("--flight-probe", type=Path, help="Use a matched occupied-cell Flight probe JAR")
    parser.add_argument("--instance-set", help="Prepare a separate frozen-world copy for this revision")
    args = parser.parse_args()
    if not re.fullmatch("[0-9a-f]{7,40}", args.version):
        parser.error("Use the locked Git revision")
    if args.version in PACKS and args.jar is None and args.sha256 is None and not args.cell_handoff:
        prepare(args.version, *PACKS[args.version], command_probe=args.command_probe,
                flight_probe=args.flight_probe, instance_set=args.instance_set)
    elif args.version not in PACKS and args.jar and re.fullmatch("[0-9a-fA-F]{64}", args.sha256 or ""):
        prepare(args.version, args.jar, args.sha256.lower(), args.cell_handoff, args.command_probe,
                args.flight_probe, args.instance_set)
    else:
        parser.error("Use a known revision or supply the final JAR and its locked SHA-256")
