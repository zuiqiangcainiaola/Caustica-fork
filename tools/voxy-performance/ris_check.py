"""Compare the two independent RIS variants with the 60d5d78 production shader on the CPU."""
import argparse
import ctypes
import hashlib
import json
import os
from pathlib import Path
import re
import subprocess
from tempfile import TemporaryDirectory

import numpy as np

from trial import WORK

HERE = Path(__file__).resolve().parent
ROOT = HERE.parents[1]
OUT = WORK / "ris-replay"
CONTROL = "60d5d78"
PATCHES = ROOT / "openspec/changes/improve-voxy-performance-and-lod-transitions/evidence/performance/ris-60d5d78"
CASES = 16384


def original(filename):
    return subprocess.check_output(["git", "show", f"{CONTROL}:shaders/world/{filename}"],
                                   cwd=ROOT, encoding="utf-8")


def patched_light(variant, control):
    with TemporaryDirectory(dir=OUT) as directory:
        path = Path(directory) / "shaders/world/lighting.slang"
        path.parent.mkdir(parents=True)
        path.write_bytes(control.encode("utf-8"))
        subprocess.run(["git", "-c", "core.autocrlf=false", "apply", "--no-index",
                        "--include=shaders/world/lighting.slang", PATCHES / f"{variant}.patch"],
                       cwd=directory, check=True)
        candidate = path.read_text(encoding="utf-8")
        if candidate == control:
            raise ValueError(f"{variant} did not change the control lighting shader")
        return candidate


def definition(source, name):
    match = re.search(r"public (?:[a-zA-Z0-9]+ )?" + name + r"\s*[({]", source)
    start = source.index("{", match.start())
    depth = 0
    for i in range(start, len(source)):
        depth += (source[i] == "{") - (source[i] == "}")
        if not depth:
            return source[match.start():i+1] + (";" if source[i+1:i+2] == ";" else "")
    raise ValueError(f"Unclosed definition {name}")


def make_source(light):
    math = original("math.slang")
    constants = original("world_core.slang") + math
    header = [re.search(r"public static const float " + name + r"\s*=.*?;", constants)[0]
              for name in ("PI", "INV_PI", "SURF_BIAS", "SSS_G", "SSS_STRENGTH")]
    header.extend(definition(math, name) for name in ("luminance", "ggxD", "ggxG1", "fresnelSchlick", "hg", "pcg", "rndf"))
    header.append(definition(original("world_common.slang"), "unpackHalf2"))
    functions = ["Reservoir", "resEmpty", "evalSampleContrib"]
    if "public float unpackUnsignedFloat(" in light:
        functions.append("unpackUnsignedFloat")
    functions += ["lightRadiance", "risInitial", "shadeReservoir"]
    product = "\n".join(definition(light, name) for name in functions)
    # Replace the device-buffer access with the equivalent immutable fixture light.
    assert product.count("ConstPtr<Light>(pc.lightBufAddr)[li]") == 1
    product = product.replace("ConstPtr<Light>(pc.lightBufAddr)[li]", "fixtureLight(li)")
    shade = ("shadeReservoir(r, hitPos, n)" if "public float3 contribution;" in product
             else "shadeReservoir(r, hitPos, n, v, rd, albedo, f0, rough, twoSided, sss)")
    fixture = (HERE / "ris_fixture.slang").read_text(encoding="utf-8")
    return "\n".join(header) + "\n" + fixture.replace("// PRODUCTION_RESERVOIR", product).replace("SHADE_SELECTED", shade)


class Dispatch(ctypes.Structure):
    _fields_ = [("start", ctypes.c_uint32 * 3), ("end", ctypes.c_uint32 * 3)]


class Globals(ctypes.Structure):
    _fields_ = [("data", ctypes.POINTER(ctypes.c_uint32)), ("count", ctypes.c_size_t)]


def replay(stem, source, compile_code):
    shader, cpp, dll = [OUT / (stem + suffix) for suffix in (".slang", ".cpp", ".dll")]
    shader.write_text(source, encoding="utf-8")
    if not compile_code:
        return None
    sdk = Path(os.environ["VULKAN_SDK"])
    subprocess.run([sdk / "Bin/slangc.exe", shader, "-target", "cpp", "-o", cpp], check=True)
    subprocess.run([os.environ.get("CXX", "g++"), "-std=c++17", "-O2", "-shared", "-static-libgcc",
                    "-static-libstdc++", cpp, "-o", dll], check=True)
    library = ctypes.CDLL(str(dll))
    arrays = []
    for name, count, width in (("risReplay", CASES, 19), ("lightDecode", 1984, 3)):
        data = np.zeros((count, width), dtype=np.uint32)
        args = Globals(data.ctypes.data_as(ctypes.POINTER(ctypes.c_uint32)), data.size)
        launch = Dispatch((0, 0, 0), (count, 1, 1))
        entry = getattr(library, name)
        entry.argtypes = [ctypes.POINTER(Dispatch), ctypes.c_void_p, ctypes.POINTER(Globals)]
        entry.restype = None
        entry(ctypes.byref(launch), None, ctypes.byref(args))
        arrays.append(data)
    np.savez_compressed(OUT / (stem + ".npz"), reservoir=arrays[0], decoded=arrays[1])
    return arrays


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("variant", choices=("reuse", "decode"))
    parser.add_argument("--prepare-only", action="store_true")
    args = parser.parse_args()
    OUT.mkdir(parents=True, exist_ok=True)
    old = original("lighting.slang")
    base = replay("control", make_source(old), not args.prepare_only)
    current = replay(args.variant, make_source(patched_light(args.variant, old)), not args.prepare_only)
    if not args.prepare_only:
        base, base_channels = base
        current, channels = current
        indices = np.arange(1984, dtype=np.uint16)
        reference = np.column_stack((indices << 4, ((indices + 127) % 1984) << 4, (indices % 992) << 5))
        expected = reference.view(np.float16).astype(np.float32).view(np.uint32)
        channel_errors = int(np.count_nonzero(base_channels != expected) + np.count_nonzero(channels != expected))
        fields = {"selected_position": slice(0, 3), "M_W_weight_sum_p_hat": slice(3, 7), "RNG_states": slice(7, 9),
                  "final_RGB": slice(9, 12), "shadow_origin_direction_limit": slice(12, 19)}
        mismatches = {k: int(np.count_nonzero((base[:, s] != current[:, s]).any(axis=1))) for k, s in fields.items()}
        rgb = current[:, 9:12].view(np.float32)
        report = dict(cases=CASES, candidate_counts=[1, 2, 4, 8, 13, 32], bitwise_different_cases=mismatches,
                      selected=int((current[:, 6] != 0).sum()), nonzero_rgb=int((rgb != 0).any(axis=1).sum()),
                      all_rgb_finite=bool(np.isfinite(rgb).all()), distinct_finite_R_G_B=[1984, 1984, 992],
                      scalar_decode_errors=channel_errors, output_sha256=hashlib.sha256(current.tobytes()).hexdigest())
        (OUT / (args.variant + ".json")).write_text(json.dumps(report, indent=2) + "\n")
        print(json.dumps(report))
        if channel_errors or any(mismatches.values()) or not report["all_rgb_finite"] or not 0 < report["nonzero_rgb"] < report["selected"] < CASES:
            raise SystemExit(1)
