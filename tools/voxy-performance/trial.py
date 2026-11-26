"""Prepare a fresh game instance or run it during A's exclusive GPU slot."""
import argparse
import ctypes
import gzip
import hashlib
import json
import os
from pathlib import Path
import re
import shutil
import struct
import subprocess
import time
import zipfile

HERE = Path(__file__).resolve().parent
WORK = Path(os.environ.get("CAUSTICA_PERF_WORK", "D:/biancheng/game/Caustica-test-outputs/2026-11-26/67a9/build/voxy-performance"))
HISTORY = Path("D:/biancheng/game/Caustica-fork/build/voxy-phase4")
TEMPLATE = HISTORY / "coast-p3"
JDK = Path("C:/Program Files/Java/jdk-25.0.2/bin")
PROBE = WORK / "flight-probe"
SNAPSHOT = WORK / "OSHACRA-performance-a1.zip"
BASELINE = HISTORY / "phase3-caustica-0.5.jar"
PRESENTMON = Path("C:/Program Files/NVIDIA Corporation/FrameViewSDK/bin/PresentMon_x64.exe")


def sha(path):
    with path.open("rb") as f:
        return hashlib.file_digest(f, "sha256").hexdigest()


def build():
    PROBE.mkdir(exist_ok=True)
    classes = PROBE / "classes"
    classes.mkdir(exist_ok=True)
    runtime = next(l.strip('"') for l in (TEMPLATE / "launch.args").read_text().splitlines() if ";" in l)
    deps = list((TEMPLATE / ".fabric/processedMods").glob("*.jar")) + list((TEMPLATE / "mods").glob("voxy*.jar"))
    cp = runtime + ";" + ";".join(p.as_posix() for p in deps)
    subprocess.run([JDK/"javac.exe", "-proc:none", "-cp", cp, "-d", classes,
                    *(HERE/f"{name}.java" for name in ("Flight","QueueWork","PresentAgent","Recorder"))], check=True)
    (PROBE/"fabric.mod.json").write_text(json.dumps({"schemaVersion":1, "id":"caustica_flight_fixture",
        "version":"1", "name":"Voxy flight fixture", "environment":"client","entrypoints":{"client":["survey.Flight"]}}))
    def make_jar(name, entries, manifest=None):
        with zipfile.ZipFile(PROBE/name, "w", zipfile.ZIP_DEFLATED) as archive:
            if manifest:
                archive.writestr("META-INF/MANIFEST.MF", manifest)
            for path, arcname in entries:
                archive.write(path, arcname)
    make_jar("fixture.jar", [(classes/"survey/Flight.class","survey/Flight.class"),
                            (classes/"survey/QueueWork.class","survey/QueueWork.class"),
                            (PROBE/"fabric.mod.json","fabric.mod.json")])
    make_jar("recorder.jar", [(classes/"perf/Recorder.class","perf/Recorder.class")])
    make_jar("agent.jar", [(p,p.relative_to(classes).as_posix()) for p in (classes/"perf").glob("PresentAgent*.class")],
             "Manifest-Version: 1.0\r\nPremain-Class: perf.PresentAgent\r\nBoot-Class-Path: recorder.jar\r\n\r\n")


def set_spawn(file):
    # UUID belongs to the offline test profile. The original NBT and save remain in the frozen zip.
    nbt = gzip.decompress(file.read_bytes())
    def replace_list(data, name, tag, fmt, values):
        key = name.encode()
        prefix = bytes([9])+struct.pack(">H",len(key))+key+bytes([tag])+struct.pack(">I",len(values))
        if data.count(prefix) != 1:
            raise ValueError(f"Unexpected player tag {name}")
        i = data.index(prefix)+len(prefix)
        value = struct.pack(fmt,*values)
        return data[:i]+value+data[i+len(value):]
    nbt=replace_list(nbt,"Pos",6,">ddd",(-29120,166,36416))
    nbt=replace_list(nbt,"Motion",6,">ddd",(0,0,0))
    nbt=replace_list(nbt,"Rotation",5,">ff",(-90,4))
    marker=b"\x01\x00\x06flying"
    if nbt.count(marker)!=1:
        raise ValueError("Missing creative flight flag")
    i=nbt.index(marker)+len(marker)
    file.write_bytes(gzip.compress(nbt[:i]+b"\x01"+nbt[i+1:],mtime=0))


def prepare(a, directory):
    if sha(SNAPSHOT)!="4c486ba996b2b891394f1c9b6f99dd162270ed2a860770bce01486ec272b76bd":
        raise ValueError("Unexpected frozen world")
    directory.mkdir(parents=True)
    with zipfile.ZipFile(SNAPSHOT) as archive:
        archive.extractall(directory)
    mods=directory/"mods"
    mods.mkdir()
    for p in (TEMPLATE/"mods").glob("*.jar"):
        if p.name not in ("probe.jar", "caustica-0.5.jar"):
            shutil.copy2(p,mods)
    shutil.copy2(a.jar,mods/"caustica-0.5.jar")
    shutil.copy2(PROBE/"fixture.jar",mods)
    for name in ("agent.jar","recorder.jar"):
        shutil.copy2(PROBE/name,directory)
    set_spawn(directory/"saves/island/players/data/0c085905-1fc1-44ad-b197-cb11978296cc.dat")
    shutil.copytree(TEMPLATE/"config",directory/"config",dirs_exist_ok=True)
    config=directory/"config/voxy-config.json"
    settings=json.loads(config.read_text())
    settings.update(ingest_enabled=False, section_render_distance=a.radius/32)
    config.write_text(json.dumps(settings,indent=2))
    toml=directory/"config/caustica.toml"
    toml.write_text(re.sub(r"(?m)^(\s*spp = )4$",r"\g<1>1",toml.read_text()))
    options=(TEMPLATE/"options.txt").read_text()
    for key,value in dict(renderDistance=8,maxFps=260,enableVsync="false",pauseOnLostFocus="false",
                          inactivityFpsLimit='"minimized"',fovEffectScale=0.0).items():
        options,n=re.subn(rf"(?m)^{key}:.*$",f"{key}:{value}",options)
        if n!=1: raise ValueError(key)
    (directory/"options.txt").write_text(options)
    original=(TEMPLATE/"launch.args").read_text().replace(TEMPLATE.as_posix(), directory.as_posix())
    original=original.replace('"854"','"1920"').replace('"480"','"1080"')
    temp = directory / "tmp"
    temp.mkdir(exist_ok=True)
    jvm=[f'"-Djava.io.tmpdir={temp.as_posix()}"', "-javaagent:agent.jar",f"-Dsurvey.laps={a.laps}",f"-Dsurvey.warmup={a.warmup}",
         f"-Dsurvey.images={str(a.images).lower()}",f"-Dsurvey.load={str(a.load).lower()}",
         f"-Dsurvey.opacity={str(a.opacity).lower()}"]
    if a.profile:
        jvm.append("-XX:StartFlightRecording=settings=profile,filename=flight.jfr,dumponexit=true")
    (directory/"launch.args").write_text("\n".join(jvm)+"\n"+original)
    (directory/"trial.json").write_text(json.dumps({
        "sha256":sha(a.jar),"fixture_sha256":sha(mods/"fixture.jar"),
        "radius_chunks":a.radius,"warmup_s":a.warmup,"laps":a.laps,
        "images":a.images,"load":a.load,"jfr":a.profile,"opacity":a.opacity,
        "route_s":96,"speed_blocks_s":10,"snapshot":sha(SNAPSHOT)
    },indent=2))
    print(directory)


def run(directory):
    import psutil
    import win32con
    import win32gui
    import win32process
    with (directory/"client.log").open("x") as game_log, (directory/"gpu.csv").open("x") as gpu_log, (
            directory/"presentmon.log").open("x") as etw_log:
        client=subprocess.Popen([JDK/"java.exe","@launch.args"],cwd=directory,stdout=game_log,stderr=subprocess.STDOUT)
        gpu_fields = ("timestamp,memory.used,utilization.gpu,pstate,power.draw,"
                      "clocks.current.graphics,clocks.current.sm,clocks.current.memory,temperature.gpu")
        gpu_cmd=["nvidia-smi.exe","-i","0","--query-gpu=" + gpu_fields,
                 "--format=csv,nounits","--loop-ms=500"]
        gpu=subprocess.Popen(gpu_cmd,cwd=directory,stdout=gpu_log,stderr=subprocess.STDOUT,creationflags=subprocess.CREATE_NO_WINDOW)
        etw=subprocess.Popen([PRESENTMON,"--process_id",str(client.pid),"--session_name","CausticaA",
                "--v1_metrics","--qpc_time","--terminate_on_proc_exit","--no_console_stats",
                "--output_file","presentmon.csv"],cwd=directory,stdout=etw_log,stderr=subprocess.STDOUT,
                creationflags=subprocess.CREATE_NO_WINDOW)
        print(f"Java PID {client.pid} in {directory}",flush=True)
        try:
            ctypes.windll.kernel32.SetThreadExecutionState(0x80000003)
            hwnd = None
            java = psutil.Process(client.pid)
            next_cpu = 0.0
            psutil.cpu_percent()
            with (directory/"window.csv").open("x") as windows, (directory/"cpu.csv").open("x") as cpu:
                windows.write("unix_ns,event\n")
                cpu.write("unix_ns,java_user_s,java_kernel_s,system_cpu_pct\n")
                while client.poll() is None:
                    now = time.monotonic()
                    if now >= next_cpu:
                        try:
                            timing = java.cpu_times()
                        except psutil.NoSuchProcess:
                            break
                        cpu.write(f"{time.time_ns()},{timing.user},{timing.system},{psutil.cpu_percent()}\n")
                        next_cpu = now + 0.5
                    if hwnd is None:
                        found = []
                        def find_game(window, _):
                            if (win32process.GetWindowThreadProcessId(window)[1] == client.pid and
                                    win32gui.GetWindowText(window).startswith("Minecraft")):
                                found.append(window)
                        win32gui.EnumWindows(find_game, None)
                        hwnd = next(iter(found), None)
                        if hwnd is not None:
                            win32gui.SetWindowPos(hwnd,win32con.HWND_BOTTOM,0,0,0,0,
                                win32con.SWP_NOACTIVATE | win32con.SWP_NOMOVE | win32con.SWP_NOSIZE)
                    elif win32gui.IsWindow(hwnd) and win32gui.IsIconic(hwnd):
                        windows.write(f"{time.time_ns()},restored\n")
                        windows.flush()
                        win32gui.ShowWindow(hwnd, win32con.SW_SHOWNOACTIVATE)
                        win32gui.SetWindowPos(hwnd,win32con.HWND_BOTTOM,0,0,0,0,
                            win32con.SWP_NOACTIVATE | win32con.SWP_NOMOVE | win32con.SWP_NOSIZE)
                    time.sleep(0.25)
            rc=client.wait()
        finally:
            ctypes.windll.kernel32.SetThreadExecutionState(0x80000000)
            gpu.terminate()
            gpu.wait()
            try: etw.wait(timeout=4)
            except subprocess.TimeoutExpired:
                etw.terminate()
                etw.wait()
            print(f"PresentMon exit={etw.returncode}",flush=True)
        if rc: raise SystemExit(rc)


if __name__=="__main__":
    parser=argparse.ArgumentParser(description=__doc__)
    parser.add_argument("action",choices=["build","prepare","run"])
    parser.add_argument("name",nargs="?",default="diagnostic")
    parser.add_argument("--jar",type=Path,default=BASELINE)
    parser.add_argument("--radius",type=int,choices=[48,128,256],default=256)
    parser.add_argument("--warmup",type=int,default=60)
    parser.add_argument("--laps",type=int,default=1)
    parser.add_argument("--images",action="store_true")
    parser.add_argument("--load",action="store_true")
    parser.add_argument("--profile",action="store_true")
    parser.add_argument("--opacity",action="store_true",help="check published instance flags in the diagnostic variant")
    args=parser.parse_args()
    dest=WORK/"trials"/args.name
    if args.action=="build": build()
    elif args.action=="prepare": prepare(args,dest)
    else: run(dest)
