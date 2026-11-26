"""Build a separate graphics-timing JAR for the 19a8166 diagnostic flight."""
import hashlib
from pathlib import Path
import subprocess
import zipfile

from trial import HERE, JDK, WORK

ROOT = HERE.parents[1]
PRIMARY = Path("D:/biancheng/game/Caustica-fork")
JAR = PRIMARY / "build/voxy-integration/caustica-19a8166.jar"
OWNER = "dev/comfyfluffy/caustica/rt/RtComposite"
OUT = WORK / "gpu-stages-19a8166"


def inject(text, anchor, call):
    if text.count(anchor) != 1:
        raise ValueError(f"Unexpected injection site: {anchor}")
    return text.replace(anchor, call + "\n            " + anchor)


def build():
    if hashlib.sha256(JAR.read_bytes()).hexdigest() != "0d94129d92532df74075080bb7f9d5d23c0225896ef19fcb998595243f8c43e5":
        raise ValueError("Unexpected integrated JAR")
    OUT.mkdir(exist_ok=True)
    original = subprocess.check_output(["git", "show", f"19a8166:src/main/java/{OWNER}.java"],
                                       cwd=ROOT, text=True, encoding="utf-8")
    text = inject(original, "selectedPushSlot.graphicsUse.mark(graphicsUse);",
                  "GpuStageProbe.begin(ctx, cmd, pushSlot);")
    for index, anchor in enumerate((
        "RtAccel.PreparedTlas frameTlas;",
        "VulkanCommandEncoder.memoryBarrier(cmd, stack); // TLAS build visible to the trace",
        "VulkanCommandEncoder.memoryBarrier(cmd, stack); // continuation/guide writes visible to pass B",
        "VulkanCommandEncoder.memoryBarrier(cmd, stack); // RT writes visible to DLSS reads",
        "VulkanCommandEncoder.memoryBarrier(cmd, stack); // rrOutput visible to exposure histogram",
        'try (RtDebugLabels.Scope ignored = RtDebugLabels.scope(ctx, cmd, "copy composite to main target");',
        'if (VK10.vkEndCommandBuffer(cmd) != VK10.VK_SUCCESS) {\n'
        '            throw new IllegalStateException("vkEndCommandBuffer(rt composite) failed");'
    ), 1):
        text = inject(text, anchor, f"GpuStageProbe.mark(cmd, {index});")
    text = inject(text, "RtEntities.INSTANCE.markGraphicsUse(frameEntities, graphicsUse);",
                  "GpuStageProbe.submitted();")
    text = inject(text, "tlasRing.destroy();", "GpuStageProbe.destroy();")
    src = OUT / "RtComposite.java"
    src.write_text(text, encoding="utf-8")
    cache = PRIMARY / ".gradle-user-home/.tmp"
    worker_args = max(cache.glob("gradle-worker-classpath*"), key=lambda p: p.stat().st_mtime)
    cp = worker_args.read_text().splitlines()[1].replace("\\\\", "/").strip('"')
    classes = OUT / "classes"
    classes.mkdir(exist_ok=True)
    args = OUT / "compiler.args"
    inputs = ["-proc:none", "-cp", JAR.as_posix() + ";" + cp, "-d", classes, src, HERE / "GpuStageProbe.java"]
    args.write_text("\n".join('"'+str(arg).replace("\\","/")+'"' for arg in inputs))
    subprocess.run([JDK / "javac.exe", "@" + str(args)], check=True)
    diagnostic = OUT / "caustica-19a8166-gpu-stages.jar"
    helper = OWNER.rsplit("/", 1)[0] + "/GpuStageProbe.class"
    with zipfile.ZipFile(JAR) as release, zipfile.ZipFile(diagnostic, "w") as dest:
        for entry in release.infolist():
            content = (classes / entry.filename).read_bytes() if entry.filename == OWNER + ".class" else release.read(entry)
            dest.writestr(entry, content)
        dest.write(classes / helper, helper, compress_type=zipfile.ZIP_DEFLATED)
    with zipfile.ZipFile(JAR) as release, zipfile.ZipFile(diagnostic) as dest:
        assert dest.testzip() is None and set(dest.namelist()) - set(release.namelist()) == {helper}
        assert [n for n in release.namelist() if dest.read(n) != release.read(n)] == [OWNER + ".class"]
    print(diagnostic, hashlib.sha256(diagnostic.read_bytes()).hexdigest())


if __name__ == "__main__":
    build()
