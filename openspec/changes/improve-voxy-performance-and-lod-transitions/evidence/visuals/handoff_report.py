"""Locate actual near/fine/macro handoffs in an original flight and extract adjacent raw crops."""
import argparse
import csv
import itertools
import math
from pathlib import Path
import re

from PIL import Image, ImageDraw


def label(value):
    lod = re.search(r'\blod=(\d+)',value)
    return 'macro L'+lod[1] if lod else value


def detail(value):
    weight = re.search(r'\bblend=(\d+)',value)
    return label(value)+(f' {weight[1]}' if weight else '')


def strip(instance,name,rows,index,point,box,out):
    chosen = rows[max(0,index-2):index+2]
    if len(chosen)!=4 or any(r['raw']!='true' for r in chosen):
        return
    w,h = box[2]-box[0],box[3]-box[1]
    plate = Image.new('RGB',(w*4,h+24),'#17232f')
    draw = ImageDraw.Draw(plate)
    for i,row in enumerate(chosen):
        source = instance/'screenshots'/f"{name}-{int(row['index']):06}.png"
        with Image.open(source) as frame:
            if frame.size!=(1920,1080):
                raise ValueError(source)
            plate.paste(frame.crop(box),(i*w,24))
        draw.text((i*w+3,3),f"F{row['index']} | {detail(row[point])}",fill='white')
    plate.save(out/f"{point.replace(' ','_')}-f{rows[index]['index']}.png")


def main():
    p=argparse.ArgumentParser(description=__doc__)
    p.add_argument('instance',type=Path)
    p.add_argument('route')
    p.add_argument('--point',action='append',help='Track a named x y z column in the TSV; repeat for different sections.')
    p.add_argument('--crops',type=Path)
    a=p.parse_args()
    with (a.instance/(a.route+'.tsv')).open() as src:
        rows=list(csv.DictReader(src,delimiter='\t'))
    points=a.point or [k for k in rows[0] if re.fullmatch(r'-?\d+ -?\d+ -?\d+',k)]
    if a.crops:
        a.crops.mkdir(parents=True,exist_ok=True)
    box = (814,450,1106,650) if 'bridge-pass' in a.route else (900,350,1230,790)
    for point in points:
        x,_,z=map(int,point.split())
        print(point)
        for owner,group in itertools.groupby(enumerate(rows),key=lambda pair:label(pair[1][point])):
            segment=list(group)
            i,row=segment[0]
            distance=math.hypot(float(row['x'])-(x+.5),float(row['z'])-(z+.5))
            extra=''
            if row.get('handoff_point')==point:
                extra=' | desired/native_pref/reextract/inflight '+'/'.join(row[k] for k in (
                    'section_wanted','native_wanted','section_reextract','section_in_flight'))
            print(f"  F{row['index']}..{segment[-1][1]['index']} | {owner} | "
                  f"X {float(row['x']):.2f} Z {float(row['z']):.2f} | h {distance:.1f}{extra}")
            if i and a.crops:
                strip(a.instance,a.route,rows,i,point,box,a.crops)


if __name__=='__main__':
    main()
