"""Patch the archived command probe and verify the old and current terrain ABI offline."""
import argparse
import json
import os
from pathlib import Path
import subprocess
import sys
import zipfile

HERE = Path(__file__).resolve().parent
sys.path.insert(0, str(HERE.parent))
from prepare import BUILD, PACKS, ROOT, check_hash, digest, use_local_temp

LEGACY = BUILD / "voxy-phase3/probe.jar"
LEGACY_SHA = "f6480f4ce48fdef0e427b89959b5315703095958b7bf1d8d7529efcefc70c920"
OUT = ROOT / "surface-probe"
OWNER = "test/Owner.class"
INTEGRATION = ROOT.parents[3] / "integration"
CONTROLS = {
    "d97a729": (*PACKS["d97a729"], "water-id"),
    "1c73570": (INTEGRATION / "caustica-1c73570.jar",
                "cc324f3acbda3461ba8edc27fa87d6083c90668a65284a898a2697604d708737", "face-materials"),
    "6dabc1b": (INTEGRATION / "caustica-6dabc1b.jar",
                "bc764bd38da45be6496750282b9ef726bde521931e73fc430fa579842e10c7a2", "face-materials"),
}
JAVA = Path("C:/Program Files/Java/jdk-25.0.2/bin")


def run(tool, label, args):
    argfile = OUT / (label + ".args")
    argfile.write_text("\n".join('"' + str(a).replace("\\", "/") + '"' for a in args), encoding="utf8")
    return subprocess.check_output([str(JAVA / (tool + ".exe")), "@" + str(argfile)],
                                   cwd=OUT, text=True, stderr=subprocess.STDOUT)


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--product", type=Path, help="Also exercise a subsequent candidate's ABI")
    args = parser.parse_args()
    use_local_temp()
    os.environ["JAVA_TOOL_OPTIONS"] = "-Djava.io.tmpdir=" + (ROOT / "tmp").as_posix() + " -XX:-UsePerfData"
    OUT.mkdir(exist_ok=True)
    check_hash(LEGACY, LEGACY_SHA)
    client = ROOT / "1c73570/light-rr"
    launch = (client / "launch.args").read_text(encoding="utf8").splitlines()
    libraries = launch[launch.index('"-cp"') + 1].strip('"').split(";")
    voxy, = (client / "mods").glob("voxy-*.jar")
    common = [str(LEGACY), *libraries, str(voxy)]
    classes = OUT / "classes"
    classes.mkdir(exist_ok=True)
    run("javac", "compile", ["-proc:none", "-encoding", "UTF-8", "-cp", ";".join(common), "-d", classes,
                            HERE / "Owner.java", HERE / "AbiCheck.java"])
    patch = (classes / OWNER).read_bytes()

    testing = OUT / "abi-classes/test"
    testing.mkdir(parents=True, exist_ok=True)
    for klass in (classes / "test").glob("AbiCheck*.class"):
        (testing / klass.name).write_bytes(klass.read_bytes())
    probe = OUT / "probe.jar"
    stage = probe.with_suffix(".staging")
    with zipfile.ZipFile(LEGACY) as base, zipfile.ZipFile(stage, "w") as target:
        for entry in base.infolist():
            target.writestr(entry, patch if entry.filename == OWNER else base.read(entry))
    with zipfile.ZipFile(LEGACY) as base, zipfile.ZipFile(stage) as target:
        changed = [n for n in base.namelist() if base.read(n) != target.read(n)]
        if target.testzip() or base.namelist() != target.namelist() or changed != [OWNER]:
            raise ValueError(f"Unexpected probe changes: {changed}")
    products = dict(CONTROLS)
    if args.product:
        products[args.product.stem] = (args.product.resolve(), digest(args.product), "face-materials")
    results = {}
    for rev, (product, sha, mode) in products.items():
        check_hash(product, sha)
        cp = ";".join([str(OUT / "abi-classes"), str(stage), str(product), *libraries, str(voxy)])
        try:
            result = run("java", "abi-" + rev, ["-cp", cp, "test.AbiCheck", mode])
        except subprocess.CalledProcessError as error:
            print(error.output, end="")
            raise
        results[rev] = {"abi": mode, "sha256": sha, "check": next(l for l in result.splitlines() if l.startswith("PASS "))}
        print(rev, results[rev]["check"])
    stage.replace(probe)
    receipt = {"archived_sha256": LEGACY_SHA, "command_probe": probe.as_posix(), "sha256": digest(probe),
               "changed": changed, "products": results}
    (OUT / "verification.json").write_text(json.dumps(receipt, indent=2) + "\n", encoding="utf8")
    print(probe, receipt["sha256"])


if __name__ == "__main__":
    main()
