"""Encode each uninterrupted set of raw frames at its observed wall-clock speed."""
import argparse,csv,itertools,subprocess
from pathlib import Path
p=argparse.ArgumentParser()
p.add_argument('instance',type=Path);p.add_argument('name')
p.add_argument('--ffmpeg',default='E:/软件/剪映/JianyingPro/11.0.0.14274/ffmpeg.exe')
args=p.parse_args()
base=args.instance.resolve()
rows=list(csv.DictReader((base/(args.name+'.tsv')).open(),delimiter='\t'))
for i,(_,group) in enumerate(itertools.groupby(rows,key=lambda r:r['raw']=='true')):
 run=list(group)
 if run[0]['raw']!='true':continue
 entries=['ffconcat version 1.0']
 for j,row in enumerate(run):
  index=int(row['index'])
  f=base/'screenshots'/f'{args.name}-{index:06}.png'
  if not f.exists():raise SystemExit(f'Missing {f}')
  following=rows[min(index+1,len(rows)-1)]
  ns=int(following['mono_ns'])-int(row['mono_ns'])
  if ns==0 and index:ns=int(row['mono_ns'])-int(rows[index-1]['mono_ns'])
  entries.extend([f"file 'screenshots/{f.name}'",'option framerate 1000',f'duration {ns/1e9:.9f}'])
 # Repeat the last image to preserve the end timestamp of its display interval.
 entries.extend([f"file 'screenshots/{f.name}'",'option framerate 1000'])
 prefix=base/f'{args.name}-part{i}'
 playlist=prefix.with_suffix('.ffconcat')
 playlist.write_text('\n'.join(entries)+'\n',encoding='ascii')
 subprocess.run([args.ffmpeg,'-hide_banner','-loglevel','error','-y','-f','concat','-safe','0','-i',str(playlist),'-vsync','vfr','-c:v','mpeg4','-q:v','3','-pix_fmt','yuv420p','-threads','2',str(prefix.with_suffix('.mp4'))],check=True)
 print(prefix.with_suffix('.mp4'))
