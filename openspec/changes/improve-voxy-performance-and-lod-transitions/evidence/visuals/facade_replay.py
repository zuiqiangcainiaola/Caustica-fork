"""Replay the recorded two plans against the actual, opaque high-rise facade in a Voxy dump."""
import argparse
import csv
import json
import re
import struct
from pathlib import Path

import numpy as np
import zstandard


def pages_for_facade(path):
    result = {}
    xyz_bounds = [(-27664,-27649),(128,187),(36288,36351)]
    decode = zstandard.ZstdDecompressor()
    with path.open('rb') as src:
        while header := src.read(12):
            key,size = struct.unpack('>QI',header)
            level = key >> 60
            def signed(field):
                return (field ^ 0x800000)-0x800000
            pos = [signed(key>>4 & 0xffffff), key>>52 & 255, signed(key>>28 & 0xffffff)]
            if level not in (2,3,4) or not all(low>>(level+5)<=p<=high>>(level+5)
                                                for (low,high),p in zip(xyz_bounds,pos)):
                src.seek(size,1)
                continue
            page = decode.decompress(src.read(size))
            palette = np.frombuffer(page[65552:],dtype='<u8')
            indices = np.frombuffer(page[16:65552],dtype='<u2')
            result[level,*pos] = (palette[indices]>>27)&0xfffff
    return result


def blend(plan,x,z):
    u,v = x+32,z+32
    i = u//64+3*(v//64)
    fx,fz = u&63,v&63
    north = (64-fx)*plan[i]+fx*plan[i+1]
    south = (64-fx)*plan[i+3]+fx*plan[i+4]
    return ((64-fz)*north+fz*south+64)>>7


def solid(pages,plan,x,y,z,shuffle):
    grid = 1 << (1+(min(plan)>>3))
    coarse = blend(plan,(x&63)&-grid,(z&63)&-grid)
    width = 1 << (1+(coarse>>8))
    weighted = blend(plan,(x&63)&-width,(z&63)&-width)
    level = 1+(weighted>>8)
    cx,cy,cz = x>>level,y>>level,z>>level
    rank = (cx&1)+2*(cz&1)+4*(cy&1)
    offset = 16
    if shuffle:
        h = ((cx>>1)*0x1f1f1f1f ^ (cy>>1)*0x6c8e9cf5 ^ (cz>>1)*0x9e3779b9) & 0xffffffff
        h ^= h>>16
        h = h*0x85ebca6b & 0xffffffff
        h ^= h>>13
        rank ^= h&7
        offset = 1+((h>>3)&30)
    if weighted&255 >= rank*32+offset:
        level += 1
    page = pages[level,x>>(level+5),y>>(level+5),z>>(level+5)]
    return bool(page[(x>>level&31)+32*(z>>level&31)+1024*(y>>level&31)])


def project(pages,plan,shuffle):
    depths = {}
    for x in range(-27664,-27648,4):
        for y in range(128,188,4):
            depths[x,y] = max((z for z in range(36288,36352,4) if solid(pages,plan,x,y,z,shuffle)),default=0)
    return depths


def main():
    p = argparse.ArgumentParser(description=__doc__)
    p.add_argument('dump',type=Path)
    p.add_argument('trace',type=Path)
    a = p.parse_args()
    pages = pages_for_facade(a.dump)
    with a.trace.open() as src:
        rows = list(csv.DictReader(src,delimiter='\t'))
    phase = [int(re.search(r'phases=(\d+)',rows[i]['-27656 152 36316'])[1]) for i in (730,731)]
    plans = [[(packed >> (i*5)) & 31 for i in range(9)] for packed in phase]
    before,after = plans
    middle = [u+((v>u)-(v<u))*min(2,(abs(v-u)+1)//2) for u,v in zip(before,after)]
    results = {}
    for name,shuffle,path in [('19a8166',False,plans),('shuffle-only',True,plans),
                              ('444f1c5',True,[before,middle,after])]:
        depths = [project(pages,plan,shuffle) for plan in path]
        results[name] = []
        for first,second in zip(depths,depths[1:]):
            changed = [[x,y,first[x,y],z] for (x,y),z in second.items() if z!=first[x,y]]
            results[name].append({'occupied_rays':sum(bool(first[k] or second[k]) for k in first),
                                  'count':len(changed),'changes_x_y_old_z_new_z':changed})
    print(json.dumps({'phase':phase,'cases':results},indent=2))


if __name__=='__main__':
    main()
