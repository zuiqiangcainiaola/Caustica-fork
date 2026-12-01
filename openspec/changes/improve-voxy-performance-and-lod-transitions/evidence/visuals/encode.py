"""Encode the game's main target from its monotonic render times; verify decoded movement."""
import argparse
import csv
import itertools
import json
import math
import re
import struct
import subprocess
from pathlib import Path

import numpy as np
from PIL import Image


def timestamp(row):
    return int(row['mono_ns'])


def display_end(rows, index):
    if index+1 < len(rows):
        return timestamp(rows[index+1])
    interval = timestamp(rows[-1])-timestamp(rows[-2]) if len(rows)>1 else 1_000_000
    return timestamp(rows[-1])+interval


def source_path(base, name, row):
    return base/'screenshots'/f"{name}-{int(row['index']):06}.png"


def encode(base, name, samples, end, prefix, ffmpeg):
    entries = ['ffconcat version 1.0']
    for i,row in enumerate(samples):
        source = source_path(base,name,row)
        if not source.is_file():
            raise FileNotFoundError(source)
        next_time = timestamp(samples[i+1]) if i+1<len(samples) else end
        duration = (next_time-timestamp(row))/1e9
        entries.extend([f"file 'screenshots/{source.name}'", 'option framerate 1000',
                        f'duration {duration:.9f}'])
    # Make the last display interval part of the MP4's timeline.
    entries.extend([f"file 'screenshots/{source.name}'", 'option framerate 1000'])
    playlist = prefix.with_suffix('.ffconcat')
    playlist.write_text('\n'.join(entries)+'\n',encoding='ascii')
    subprocess.run([ffmpeg,'-nostdin','-hide_banner','-loglevel','error','-y',
                    '-f','concat','-safe','0','-threads','2','-i',str(playlist),'-vsync','vfr',
                    '-c:v','mpeg4','-q:v','3','-pix_fmt','yuv420p','-threads','2',
                    str(prefix.with_suffix('.mp4'))],check=True)


def movie_duration(path):
    # MP4 mvhd is in presentation time and includes the final held image.
    with path.open('rb') as src:
        limit = path.stat().st_size
        while src.tell()+8 <= limit:
            start = src.tell()
            size, kind = struct.unpack('>I4s',src.read(8))
            if size == 1:
                size, = struct.unpack('>Q',src.read(8))
            if size == 0:
                size = limit-start
            end = start+size
            if end < src.tell() or end > limit:
                raise ValueError(f'Invalid MP4 box at {start}')
            if kind == b'moov':
                limit = end
            elif kind == b'mvhd':
                version = src.read(4)[0]
                src.read(16 if version==1 else 8)
                scale, = struct.unpack('>I',src.read(4))
                ticks, = struct.unpack('>Q',src.read(8)) if version==1 else struct.unpack('>I',src.read(4))
                return ticks/scale
            else:
                src.seek(end)
    raise ValueError(f'Missing movie header in {path}')


def motion_samples(rows):
    positions = [[float(row[f]) for f in 'xyz'] for row in rows]
    distances = [math.dist(positions[0],p) for p in positions]
    turn = max(range(len(rows)), key=distances.__getitem__)
    indices = {0,turn,len(rows)-1}
    if distances[turn] > 1:
        for a,b in [(0,turn),(turn,len(rows)-1)]:
            for fraction in (.25,.5,.75):
                target = distances[a]+fraction*(distances[b]-distances[a])
                indices.add(min(range(a,b+1),key=lambda i:abs(distances[i]-target)))
    else:
        indices.update(round((len(rows)-1)*f) for f in (.25,.5,.75))
    return sorted(indices), max(distances)


def verify(base, name, samples, end, prefix, ffmpeg):
    movie = prefix.with_suffix('.mp4')
    expected = (end-timestamp(samples[0]))/1e9
    actual = movie_duration(movie)
    if abs(actual-expected) > .003:
        raise ValueError(f'{movie.name} duration {actual:.6f}s, source {expected:.6f}s')
    selected, excursion = motion_samples(samples)
    select = '+'.join(f'eq(n\\,{i})' for i in selected)
    check = subprocess.run([ffmpeg,'-nostdin','-hide_banner','-loglevel','info','-threads','2',
                            '-i',str(movie),'-vf',f'select={select},scale=96:54:flags=area,showinfo',
                            '-vsync','0','-an','-pix_fmt','rgb24','-threads','1','-f','rawvideo','pipe:1'],
                           capture_output=True,check=True)
    scale = re.search(rb'config in time_base:\s*(\d+)/(\d+)',check.stderr)
    if not scale:
        raise ValueError('FFmpeg did not report the decoded time base')
    pts = [int(value)*int(scale[1])/int(scale[2]) for value in re.findall(rb'\bn:\s*\d+ pts:\s*(-?\d+)',check.stderr)]
    decoded = np.frombuffer(check.stdout,dtype=np.uint8).reshape(-1,54,96,3).astype(float)
    if len(pts)!=len(selected) or len(decoded)!=len(selected):
        raise ValueError(f'{movie.name} decoded {len(pts)} timestamps and {len(decoded)} samples for {selected}')
    measurements = []
    for idx,frame,time_s in zip(selected,decoded,pts):
        row = samples[idx]
        with Image.open(source_path(base,name,row)) as img:
            reference = np.asarray(img.convert('RGB').resize((96,54),Image.Resampling.BOX),dtype=float)
        if idx==0:
            first_reference = reference
        source_time = (timestamp(row)-timestamp(samples[0]))/1e9
        mae = np.abs(reference-frame).mean()
        reference_change = np.abs(reference-first_reference).mean()
        video_change = np.abs(frame-decoded[0]).mean()
        if abs(source_time-time_s)>.002 or mae>8 or reference_change>4 and video_change<reference_change*.65:
            raise ValueError(f"{movie.name} frame {row['index']} at {time_s:.4f}s; expected {source_time:.4f}s, "
                             f"RGB error {mae:.2f}, original change {reference_change:.2f}, movie change {video_change:.2f}")
        measurements.append({'source_frame':int(row['index']),'source_s':round(source_time,6),'video_pts_s':time_s,
                             'camera':[round(float(row[k]),3) for k in 'xyz'],'rgb_mae':round(mae,3),
                             'source_change_from_start':round(reference_change,3),
                             'movie_change_from_start':round(video_change,3)})
    if excursion>5 and max(m['source_change_from_start'] for m in measurements)<1:
        raise ValueError(f'{movie.name} source images stayed constant over {excursion:.2f} blocks')
    report = {'source':'Minecraft gameRenderer.mainRenderTarget()', 'captured_frames':len(samples),
              'first_render_index':int(samples[0]['index']), 'last_render_index':int(samples[-1]['index']),
              'average_source_frames_per_second':round(len(samples)/expected,4),
              'source_seconds':round(expected,6),'movie_seconds':actual,'excursion_blocks':round(excursion,3),
              'samples':measurements}
    prefix.with_suffix('.video-check.json').write_text(json.dumps(report,indent=2)+'\n',encoding='ascii')
    print(f'{movie} | {actual:.3f}s, {len(selected)} decoded positions, {excursion:.2f} blocks',flush=True)


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('instance',type=Path)
    parser.add_argument('name')
    parser.add_argument('--ffmpeg',default='E:/软件/剪映/JianyingPro/11.0.0.14274/ffmpeg.exe')
    parser.add_argument('--verify-only',action='store_true',help='Read an existing movie and verify it against its source.')
    args = parser.parse_args()
    base = args.instance.resolve()
    stop_marker = base/f'{args.name}.video-incomplete'
    if stop_marker.exists():
        raise ValueError(f'{args.name} video incomplete: {stop_marker.read_text(encoding="ascii").strip()}')
    receipt = base/f'{args.name}.capture.json'
    if receipt.is_file():
        status = json.loads(receipt.read_text(encoding='ascii'))
        if not status.get('complete', True):
            raise ValueError(f'{args.name} video incomplete: {status["incomplete_reason"]}')
    with (base/f'{args.name}.tsv').open() as source:
        rows = list(csv.DictReader(source,delimiter='\t'))
    if not rows or any(int(r['index'])!=i or i and timestamp(r)<=timestamp(rows[i-1]) for i,r in enumerate(rows)):
        raise ValueError('Expected contiguous render indices and strictly increasing times')
    replay = base/f'{args.name}.replay.txt'
    continuous = replay.exists() and any(line.endswith(' video') for line in replay.read_text().splitlines()[2:])
    end_marker = base/f'{args.name}.end-ns'
    if continuous:
        kept = [r for r in rows if r['raw']=='true']
        if not kept or kept[0]!=rows[0] or timestamp(rows[-1])-timestamp(kept[-1])>100_000_000:
            raise ValueError('Normal-speed route has missing endpoint samples')
        end = int(end_marker.read_text())
        if end<=timestamp(rows[-1]):
            raise ValueError('Route completion precedes final render')
        groups = [(base/f'{args.name}-wallclock',kept,end)]
    else:
        groups = []
        for i,(raw,group) in enumerate(itertools.groupby(rows,key=lambda r:r['raw']=='true')):
            if raw:
                kept = list(group)
                last = int(kept[-1]['index'])
                end = int(end_marker.read_text()) if last == len(rows)-1 and end_marker.is_file() else display_end(rows,last)
                if end <= timestamp(kept[-1]):
                    raise ValueError('Capture end precedes its last saved render')
                groups.append((base/f'{args.name}-part{i}',kept,end))
    for prefix,samples,end in groups:
        if not args.verify_only:
            encode(base,args.name,samples,end,prefix,args.ffmpeg)
        verify(base,args.name,samples,end,prefix,args.ffmpeg)


if __name__=='__main__':
    main()
