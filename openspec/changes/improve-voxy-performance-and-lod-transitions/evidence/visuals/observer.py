"""Rephotograph A's archived panoramas with the same creative-flight fixture and camera."""
import argparse
import hashlib
import importlib.util
import json
import os
from pathlib import Path
import subprocess
from types import SimpleNamespace

from pair import comparison

ARCHIVE = Path('D:/biancheng/game/Caustica-fork')
A_WORK = Path('D:/biancheng/game/Caustica-test-outputs/2026-11-26/67a9/build/voxy-performance')
FROZEN = ARCHIVE/'build/voxy-integration/OSHACRA-performance-a1.zip'
ROOT = Path('D:/biancheng/game/Caustica-test-outputs/voxy-visuals-b')
JAVA = Path('C:/Program Files/Java/jdk-25.0.2/bin/java.exe')
BASELINE = ARCHIVE/'openspec/changes/improve-voxy-performance-and-lod-transitions/evidence/performance'


def sha(path):
    with path.open('rb') as f:
        return hashlib.file_digest(f,'sha256').hexdigest()


def prepare(folder,jar,radius):
    spec = importlib.util.spec_from_file_location('trial',ARCHIVE/'tools/voxy-performance/trial.py')
    trial = importlib.util.module_from_spec(spec)
    spec.loader.exec_module(trial)
    trial.PROBE = A_WORK/'flight-probe'
    trial.SNAPSHOT = FROZEN
    trial.prepare(SimpleNamespace(jar=jar,radius=radius,laps=0,warmup=34,images=True,
                                  load=False,opacity=False,profile=False),folder)


def main():
    p = argparse.ArgumentParser(description=__doc__)
    p.add_argument('action',choices=('prepare','capture'))
    p.add_argument('revision')
    p.add_argument('radius',type=int,choices=(48,128,256),nargs='+')
    p.add_argument('--jar',type=Path)
    p.add_argument('--output',type=Path,default=Path('D:/biancheng/game/Caustica-test-outputs/2026-11-26/bd81/build/voxy-visuals/pairs'))
    a = p.parse_args()
    jar = a.jar or ARCHIVE/f'build/voxy-integration/caustica-{a.revision}.jar'
    for radius in a.radius:
        instance = ROOT/f'a1-{a.revision}-observer-{radius}'
        if a.action=='prepare' and not instance.exists():
            prepare(instance,jar,radius)
        trial = json.loads((instance/'trial.json').read_text())
        if trial['sha256']!=sha(jar) or trial['sha256']!=sha(instance/'mods/caustica-0.5.jar'):
            raise ValueError(f'JAR differs in {instance}')
        if a.action=='prepare':
            continue
        log = instance/'visual-capture.log'
        with log.open('xb') as stream:
            subprocess.run([JAVA,f'-Djava.io.tmpdir={instance}', '@launch.args'],cwd=instance,stdout=stream,stderr=subprocess.STDOUT,
                           creationflags=subprocess.CREATE_NO_WINDOW,check=True,
                           env={**os.environ,'TMP':str(instance),'TEMP':str(instance)})
        text = log.read_text(errors='replace')
        if not all(s in text for s in ('IMAGE 3',' END elapsed=', 'pos=(-29120.0, 166.0, 36416.0)')):
            raise ValueError(f'Check the camera and the 30 s capture in {log}')
        comparison('observer',[BASELINE/f'observer-{radius}.png',instance/'screenshots/observer-2.png'],
                   ['d97a729',a.revision],a.output/f'observer-{radius}-{a.revision}')
        print(a.output/f'observer-{radius}-{a.revision}',flush=True)


if __name__=='__main__':
    main()
