"""Replay D's queues serially. Run only during D's assigned GPU slot."""
import argparse
import csv
import json
import math
import re
import subprocess
import tempfile
from pathlib import Path

from prepare import instance_folder, suite, use_local_temp, validate_client


def stationary_frames(client, step, profile, process, log, suffix, png_limit):
    commands = step.read_text(encoding="ascii").splitlines()
    scene = commands[-1].removeprefix("shot ")
    name = scene + suffix
    suite.take_shot(client, name, commands[:-1], process)
    if profile == "off":
        return
    # The older command probe reports the target *plan*. Flight resolves the
    # material actually uploaded for the occupied section at each rendered frame.
    targets = [line.removeprefix("owner ") for line in commands if line.startswith("owner ")]
    if "reflection-" in scene:
        targets.append("-27824 62 36494" if scene.startswith("inner-") else "-27706 62 36722")
    elif "sun-" in scene:
        ground = next((s.removeprefix("ray sun ") for s in commands if s.startswith("ray sun ")), None)
        if ground:
            x, y, z = map(float, ground.split())
            targets.append(f"{math.floor(x)} {math.floor(y)-1} {math.floor(z)}")
    camera = next(line.removeprefix("cmd tp @a ") for line in commands if line.startswith("cmd tp @a "))
    flight = name + "-resident"
    plan = f"{flight}\n{';'.join(targets)}\n20 {camera} skip\n20 {camera} raw\n"
    (client / (flight + ".replay.txt")).write_text(plan, encoding="ascii")
    suite.send(client, "flight.txt", plan)
    suite.logged(log, "FLIGHT DONE " + flight, process, 90)
    with (client / (flight + ".tsv")).open() as f:
        telemetry = list(csv.DictReader(f, delimiter="\t"))
    frames, _, incomplete = suite.captured_pngs(client, flight, telemetry, process,
                                                bounded=bool(png_limit), batch_limit=png_limit)
    if incomplete:
        raise suite.IncompleteCapture(flight, incomplete, len(frames))
    if not frames:
        raise RuntimeError(f"No stationary render sample: {flight}")
    for frame in frames:
        suite.wait_for(lambda: suite.png_done(frame), process, 30, str(frame))


def run(version, profile, mode, take, first, last, instance_set=None, *, png_limit=0):
    use_local_temp()
    folder = instance_folder(version, instance_set)
    receipt = json.loads((folder / "inputs.json").read_text())
    client = folder / f"{profile}-{mode}"
    validate_client(client, client, profile, mode, receipt["sha256"], receipt["flight_probe_sha256"],
                    receipt["command_probe_sha256"])
    if any((client / name).exists() for name in ("queue.txt", "flight.txt")):
        raise RuntimeError(f"Pending command from an earlier session: {client}")
    queue = folder / "queue" / profile
    paths = [queue / s for s in json.loads((queue / "order.json").read_text())]
    if profile == "light" and not any(p.name == "21-coast-reflection-raw.flight" for p in paths):
        paths.append(Path(__file__).with_name("21-coast-reflection-raw.flight"))
    names = [p.stem.split("-", 1)[1] for p in paths]
    steps = paths[names.index(first) if first else 0:names.index(last)+1 if last else None]
    if not steps:
        raise ValueError("Empty queue selection")
    if profile == "light":
        setup = paths[names.index("wall-setup")]
        if setup not in steps and any("-wall-" in step.name for step in steps):
            steps.insert(0, setup)
    suffix = "-" + take
    logpath = client / f"session{suffix}.log"
    capture_args = [f"-Dvisualflight.maxNumberedPngBytes={png_limit}"] if png_limit else []
    incomplete = None
    with logpath.open("xb") as output:
        print(f"{version} {client.name} {take}: {logpath}", flush=True)
        proc = subprocess.Popen([str(suite.JAVA), *capture_args, "@launch.args"], cwd=client, stdout=output,
                                stderr=subprocess.STDOUT, creationflags=subprocess.CREATE_NO_WINDOW)
        try:
            with logpath.open(encoding="utf8", errors="replace") as log:
                suite.logged(log, "P2 ready", proc, 180)
                if png_limit:
                    suite.require_numbered_png_budget(log, proc, png_limit)
                for index, step in enumerate(steps):
                    print(step.name, flush=True)
                    if step.suffix == ".commands":
                        stationary_frames(client, step, profile, proc, log, suffix, png_limit)
                    elif step.suffix == ".video":
                        # GDI can return the previous Vulkan frame for a whole recording.
                        # Use this pass for unobstructed wall-clock speed. Its paired
                        # raw replay provides the video frames and their actual timestamps.
                        with tempfile.TemporaryDirectory() as tmp:
                            replay = Path(tmp) / (step.stem + ".flight")
                            replay.write_bytes(step.read_bytes())
                            suite.execute_step(client, profile, replay, proc, log, suffix, 48,
                                               max_numbered_png_bytes=png_limit)
                    else:
                        suite.execute_step(client, profile, step, proc, log, suffix, 48,
                                           max_numbered_png_bytes=png_limit)
        except suite.IncompleteCapture as stop:
            incomplete = dict(status="pending_verification", flight=stop.name, reason=stop.reason,
                              max_numbered_png_bytes=png_limit, pending_steps=[path.name for path in steps[index:]])
            print(f"Pending verification: {stop}", flush=True)
        finally:
            if proc.poll() is None:
                suite.wait_for(lambda: not (client / "queue.txt").exists(), proc, 30, "command consumption")
                suite.send(client, "queue.txt", "exit\n")
                proc.wait(timeout=120)
    if incomplete is not None:
        incomplete["client_exit_code"] = proc.returncode
        with (client / f"session{suffix}.incomplete.json").open("x", encoding="ascii") as receipt:
            json.dump(incomplete, receipt, indent=2)
    if proc.returncode:
        raise RuntimeError(f"Client exited {proc.returncode}: {logpath}")
    return incomplete is None


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("versions", nargs="+")
    parser.add_argument("--take", required=True, help="New local evidence label, e.g. pair1")
    parser.add_argument("--mode", choices=("both", "rr", "native"), default="both")
    parser.add_argument("--profile", choices=("both", "light", "off"), default="both")
    parser.add_argument("--first", help="Optional first step in a single profile")
    parser.add_argument("--last", help="Optional last step in a single profile")
    parser.add_argument("--instance-set", help="Use a separately prepared instance set")
    parser.add_argument("--max-numbered-png-bytes", type=int,
                        help="Shared byte budget for numbered PNGs in one light client")
    args = parser.parse_args()
    if not all(re.fullmatch("[0-9a-f]{7,40}", v) for v in args.versions):
        parser.error("Specify prepared revisions")
    if not re.fullmatch("[a-zA-Z0-9-]+", args.take):
        parser.error("Use an alphanumeric evidence label with optional hyphens")
    if args.profile == "both" and (args.first or args.last):
        parser.error("Select the profile for a partial queue")
    budget = args.max_numbered_png_bytes
    if budget is not None and (not 0 < budget < 2**63 or len(args.versions) != 1
                               or args.mode == "both" or args.profile != "light"):
        parser.error("--max-numbered-png-bytes requires a positive byte count and one light client")
    modes = ("rr", "native") if args.mode == "both" else (args.mode,)
    profiles = ("light", "off") if args.profile == "both" else (args.profile,)
    for mode in modes:
        for version in args.versions:
            for profile in profiles:
                if not run(version, profile, mode, args.take, args.first, args.last, args.instance_set,
                           png_limit=budget or 0):
                    raise SystemExit(2)
