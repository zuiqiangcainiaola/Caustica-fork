"""Replay the 96-second performance route against its frozen RocksDB page export."""
import argparse
import math
import struct
from pathlib import Path

import numpy as np
import zstandard


def tiles(path):
    positions = []
    decoder = zstandard.ZstdDecompressor()
    with path.open('rb') as stream:
        while header := stream.read(12):
            key, size = struct.unpack('>QI', header)
            if key >> 60 != 2:
                stream.seek(size, 1)
                continue
            stored, mask = struct.unpack_from('<QQ', decoder.decompress(stream.read(size)))
            assert stored == key
            x, z = [(((key >> shift) & 0xffffff) ^ 0x800000) - 0x800000 for shift in (4, 28)]
            for child in range(8):
                if mask & (1 << (16 + child)):
                    positions.append(((2*x + (child & 1))*64, (2*z + ((child >> 1) & 1))*64))
    return np.asarray(positions).T


def route():
    previous = None
    for tick in range(1921):
        t = tick / 20
        if t < 44:
            x, z = 10*t, 0
        elif t < 48:
            a = math.pi*(t-44)/4
            x, z = 440 + 40/math.pi*math.sin(a), 40/math.pi*(1-math.cos(a))
        elif t < 92:
            x, z = 440-10*(t-48), 80/math.pi
        else:
            a = math.pi + math.pi*(t-92)/4
            x, z = 40/math.pi*math.sin(a), 40/math.pi*(1-math.cos(a))
        current = math.floor(-29120+x) & ~3, math.floor(36416+z) & ~3
        if current != previous:
            yield current
            previous = current


def phases(x, z):
    result = np.zeros_like(x)
    for j in (-1, 0, 1):
        for i in (-1, 0, 1):
            distance = np.hypot(x+64*i, z+64*j)
            value = np.zeros_like(x)
            for initial, low, high in ((0,160,224),(8,336,432),(16,704,832)):
                weight = np.floor((distance-low)*8/(high-low)+0.5).astype(int)
                value = np.where(distance > low, initial + np.clip(weight,0,8), value)
            result = (result << 5) | value
    return result


def replay(x, z, radius):
    previous = blend = None
    counts = np.zeros(4, dtype=int)
    for cx, cz in route():
        dx, dz = x+32-cx, z+32-cz
        dist2 = dx*dx + dz*dz
        inside = np.maximum(0,abs(dx)-32)**2 + np.maximum(0,abs(dz)-32)**2 < radius**2
        edge = (abs(dx)+32)**2 + (abs(dz)+32)**2 > radius**2
        nominal = np.searchsorted((192**2,384**2,768**2), dist2, side='right')
        baseline = nominal.copy()
        for i,j in ((-1,0),(1,0),(0,-1),(0,1)):
            neighbor = (dx+64*i)**2 + (dz+64*j)**2
            baseline = (baseline << 2) | np.searchsorted((192**2,384**2,768**2), neighbor, side='right')
        current = phases(dx, dz)
        if blend is None or max(abs(cx-blend[0]),abs(cz-blend[1])) >= 16:
            blend = cx, cz
            sampled = current
        signatures = (baseline, (nominal << 45) | current, current, sampled)
        if previous is not None:
            prev_inside, prev_edge, prev_signatures = previous
            for i, (now, old) in enumerate(zip(signatures, prev_signatures)):
                counts[i] += (inside & prev_inside & ((now != old) | edge | prev_edge)).sum()
        previous = inside, edge, signatures
    return counts.tolist()


if __name__ == '__main__':
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('export', type=Path)
    x, z = tiles(parser.parse_args().export)
    print('camera positions', len(list(route())))
    print('chunks, baseline, 96eb28e, ignore nominal only, 815aeb9')
    for chunks in (128,256):
        print(chunks, *replay(x,z,chunks*16))
