"""Prepare a separate B instance from the agreed OSHACRA snapshot."""
from pathlib import Path
import argparse, re, shutil, json, zipfile
parser=argparse.ArgumentParser()
parser.add_argument('label')
parser.add_argument('mode',choices=['rr','native'])
parser.add_argument('--jar',type=Path)
parser.add_argument('--view',type=int,default=8)
parser.add_argument('--radius',type=int,default=128)
parser.add_argument('--original',action='store_true',help='Use the phase-4 coast snapshot for historical diagnostics.')
parser.add_argument('--without-voxy',action='store_true',help='Omit Voxy and Sodium for the near-ray controls')
parser.add_argument('--root',type=Path,default=Path('D:/biancheng/game/Caustica-test-outputs/voxy-visuals-b'))
args=parser.parse_args()
archive=Path('D:/biancheng/game/Caustica-fork/build')
base=archive/'voxy-phase4/coast-p3'
out=args.root.resolve()/args.label
out.mkdir(parents=True,exist_ok=True)
save=out/'saves/island'
if save.exists():raise SystemExit(f'Use a fresh instance label. A save already exists at {save}')
if args.original:
 shutil.copytree(base/'saves/island',save)
else:
 with zipfile.ZipFile(archive/'voxy-integration/OSHACRA-performance-a1.zip') as frozen:
  for member in frozen.infolist():
   if member.filename == 'config/voxy-config.json':continue
   dest=(out/member.filename).resolve()
   if not dest.is_relative_to(save):raise ValueError(member.filename)
   frozen.extract(member,out)
for sub in ('mods','config'):
 ignore=shutil.ignore_patterns('voxy-*.jar','sodium-*.jar','visualflight.jar') if args.without_voxy and sub=='mods' else None
 shutil.copytree(base/sub,out/sub,dirs_exist_ok=True,ignore=ignore)
shutil.copy2(args.jar or archive/'voxy-phase4/phase3-caustica-0.5.jar',out/'mods/caustica-0.5.jar')
shutil.copy2(archive/'voxy-phase3/probe.jar',out/'mods/probe.jar')
opts=(base/'options.txt').read_text(encoding='utf8')
for key,value in dict(enableVsync='false',maxFps='260',renderDistance=str(args.view),bobView='false',fov='0.0',fovEffectScale='0.0').items():
 opts,n=re.subn('(?m)^'+key+':.*$',key+':'+value,opts)
 assert n==1,key
(out/'options.txt').write_text(opts,encoding='utf8')
config=out/'config/caustica.toml'
data=config.read_text().replace('spp = 4','spp = 1')
data=re.sub(r'(\[dlss-rr\]\s+enabled = )true',lambda m:m[1]+str(args.mode=='rr').lower(),data)
config.write_text(data)
v=out/'config/voxy-config.json'
d=json.loads(v.read_bytes());d.update(ingest_enabled=False,section_render_distance=args.radius/32);v.write_text(json.dumps(d,indent=2))
launch=(base/'launch.args').read_text().replace(base.as_posix(),out.as_posix()).replace('"854"','"1920"').replace('"480"','"1080"')
assert base.as_posix() not in launch
(out/'launch.args').write_text(launch,encoding='utf8')
print(out)
