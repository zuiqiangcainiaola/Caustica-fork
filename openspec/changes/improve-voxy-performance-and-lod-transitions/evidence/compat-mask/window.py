"""Offline steady-window intersection, using Voxy 0.2.19's stored child masks and actual WORK poses."""
import argparse
import csv
import gzip
import json
import math
import re
import statistics
import struct
from pathlib import Path

import numpy as np
import zstandard as zstd


def signed(value, bits):
    return value - (1 << bits) if value & (1 << (bits - 1)) else value


def parse_work(log):
    text = log.read_text(encoding="utf-8", errors="replace")
    start, end = [int(re.search(r"PERF (\d+) " + label, text)[1]) for label in ("START", "END")]
    rows = []
    for timestamp, body, pos in re.findall(r"PERF (\d+) WORK ([^\n]+?) pos=\(([^)]+)\)", text):
        xyz = tuple(map(float, pos.split(",")))
        fields = {k: int(v) for k, v in re.findall(r"(resident|planned|pendingUnique|publishedLights)=(\d+)", body)}
        rows.append((int(timestamp), xyz, fields))
    observer = [r for r in rows if r[0] < start][-1]
    return [(observer, "observer")] + [(r, "route") for r in rows if start <= r[0] <= end]


def trees(dump, near_poses):
    nodes, pages = {}, {}
    present = set()
    for_mesh = {(lod, (x + dx) >> (5 + lod), y >> (5 + lod), (z + dz) >> (5 + lod))
                for x, z in near_poses for lod in (1, 2, 3) for dx in range(-208, 209, 16)
                for dz in range(-208, 209, 16) for y in range(-64, 320, 64)}
    with dump.open("rb") as src:
        while header := src.read(12):
            key, length = struct.unpack(">QI", header)
            lod = key >> 60
            x = signed(key >> 4 & 0xffffff, 24)
            y = signed(key >> 52 & 255, 8)
            z = signed(key >> 28 & 0xffffff, 24)
            coord = (lod, x, y, z)
            present.add(coord)
            if not lod:
                src.seek(length, 1)
                continue
            encoded = src.read(length)
            with zstd.ZstdDecompressor().stream_reader(encoded) as decoder:
                h = decoder.read(16)
                stored_key, metadata = struct.unpack("<QQ", h)
                assert stored_key == key
                if lod >= 2:
                    nodes[coord] = metadata >> 16 & 255
                if coord in for_mesh:
                    data = decoder.read()
                    lut = np.frombuffer(data, "<u8", offset=65536)
                    indices = np.frombuffer(data, "<u2", 32768)
                    pages[coord] = ((lut >> 27 & 0xfffff).astype(np.int32)[indices]).reshape(32, 32, 32)
    found = set()

    def visit(lod, x, y, z):
        if lod == 1:
            found.add((x, y, z))
            return
        mask = nodes.get((lod, x, y, z), 0)
        for i in range(8):
            if mask & (1 << i):
                visit(lod - 1, 2*x + (i & 1), 2*y + (i >> 2), 2*z + ((i >> 1) & 1))

    for lod, x, y, z in nodes:
        if lod == 4 and -1 <= y <= 0:
            visit(lod, x, y, z)
    return sorted(found), pages, present


def solid_ids(mapping):
    known = {"stone", "dirt", "grass_block", "gravel", "sand", "sandstone", "deepslate", "bedrock",
             "andesite", "granite", "diorite", "terracotta", "clay"}
    ids = []
    with mapping.open("rb") as f:
        while header := f.read(8):
            key, size = struct.unpack(">II", header)
            data = f.read(size)
            if key >> 30 == 1:
                tag = gzip.decompress(data)
                i = tag.index(b"\x08\x00\x04Name") + 7
                n, = struct.unpack_from(">H", tag, i)
                name = tag[i+2:i+2+n].decode().removeprefix("minecraft:")
                if name in known or name.endswith(("_concrete", "_planks", "_wool")):
                    ids.append(key & 0x3fffffff)
    return ids


def has_surface_witness(tile, pages, solids):
    # Points 8 blocks apart coincide with both two- and four-block geometry grids, including L3.
    # If L1, L2 and L3 all contain an opaque cube here and all contain air at another point,
    # the connected tile grid has a solid/air or solid/water boundary somewhere inside it.
    # This only tests the interior. False also includes drawable water, caves and tile-edge surfaces.
    values = []
    tx, ty, tz = tile
    for lod in (1, 2, 3):
        page = pages.get((lod, tx >> (lod-1), ty >> (lod-1), tz >> (lod-1)))
        if page is None:
            return False
        i = np.arange(0, 64, 8)
        axes = [((64 * q + i) >> lod) & 31 for q in (ty, tz, tx)]
        values.append(page[np.ix_(*axes)])
    v = np.array(values)
    return bool(np.any((v == 0).all(axis=0)) and np.any(np.isin(v, solids).all(axis=0)))


def observer_planes(tile, pages, solids, x, z):
    """Lower bound from confirmed solid-to-air pairs inside each tile and across its bottom face."""
    tx, ty, tz = tile
    offsets = np.arange(-1, 2) * 64
    d = np.hypot((64*tx+32+offsets-(math.floor(x) & ~3))[None,:],
                 (64*tz+32+offsets-(math.floor(z) & ~3))[:,None])
    anchors = np.where(d <= 160, 0,
                       np.where(d < 224, np.floor((d-160)/8+.5),
                                np.where(d <= 336, 8, 8+np.floor((d-336)/12+.5)))).astype(int)
    assert d.max() < 432
    step = 2 << (int(anchors.min()) >> 3)
    local = np.arange(0,64,step)
    dx,dz = np.meshgrid(local,local)
    def blend(x,z):
        u,v = x+32,z+32
        i,j = u>>6,v>>6
        fx,fz = u&63,v&63
        north = (64-fx)*anchors[j,i] + fx*anchors[j,i+1]
        south = (64-fx)*anchors[j+1,i] + fx*anchors[j+1,i+1]
        return ((64-fz)*north + fz*south + 64) >> 7
    w = 2 << (blend(dx,dz) >> 8)
    b = blend(dx & -w,dz & -w)
    l1,fract = 1+(b>>8),b&255
    shapes = (len(local),)*3
    known_solid = np.zeros(shapes,bool)
    known_air = np.zeros(shapes,bool)
    below_air = np.zeros(shapes[1:],bool)
    def sample(lod):
        page = pages.get((lod,tx>>(lod-1),ty>>(lod-1),tz>>(lod-1)))
        if page is None:
            return np.full(shapes, -1)
        return page[np.ix_(*[((64*q+local)>>lod)&31 for q in (ty,tz,tx)])]
    for lod in np.unique(l1):
        finer,coarser = sample(int(lod)),sample(int(lod)+1)
        mask = l1==lod
        fa,ca = finer==0,coarser==0
        fs,cs = np.isin(finer,solids),np.isin(coarser,solids)
        known_air |= mask & fa & ((fract==0) | ca)
        known_solid |= mask & fs & ((fract==0) | cs)
        def below(l):
            wy = 64*ty-step
            page = pages.get((l,tx>>(l-1),wy>>(5+l),tz>>(l-1)))
            if page is None:
                return np.zeros(shapes[1:],bool)
            iz = ((tz*64 + local)>>l)&31
            ix = ((tx*64 + local)>>l)&31
            return page[(wy>>l)&31][np.ix_(iz,ix)] == 0
        below_air |= mask & below(int(lod)) & ((fract==0) | below(int(lod)+1))
    planes = 0
    for axis in (0,1,2):
        a, s = np.moveaxis(known_air,axis,0),np.moveaxis(known_solid,axis,0)
        planes += (s[:-1] & a[1:]).any(axis=(1,2)).sum() + (a[:-1] & s[1:]).any(axis=(1,2)).sum()
    return int(planes) + int(np.any(known_solid[0] & below_air))


def csv_out(path, rows):
    with path.open("w", newline="", encoding="utf-8") as f:
        writer = csv.DictWriter(f, fieldnames=rows[0])
        writer.writeheader()
        writer.writerows(rows)


def main():
    ap = argparse.ArgumentParser(description=__doc__)
    ap.add_argument("trial", type=Path)
    ap.add_argument("frozen", type=Path, help="folder containing expanded.bin and idmap.bin")
    ap.add_argument("out", type=Path)
    args = ap.parse_args()
    args.out.mkdir(exist_ok=True, parents=True)
    samples = parse_work(args.trial / "client.log")
    poses = {(math.floor(x), math.floor(z)) for (_, (x, _, z), _), _ in samples}
    tiles, pages, present = trees(args.frozen/"expanded.bin", poses)
    solids = solid_ids(args.frozen/"idmap.bin")
    witness = {}
    cases, coords = [], []
    observer_proof = []
    for idx, ((time_ns, (x, y, z), fields), stage) in enumerate(samples):
        cx, cz = math.floor(x) >> 4, math.floor(z) >> 4
        selected = []
        native_count = 0
        for tile in tiles:
            tx, ty, tz = tile
            if not (-4 <= 4*ty and 4*ty+3 <= 19):
                continue
            radius = max(abs(s-c) for t,c in ((tx,cx),(tz,cz)) for s in (4*t,4*t+3))
            if radius > 12:
                continue
            native = radius <= 8
            native_count += native
            if tile not in witness:
                witness[tile] = has_surface_witness(tile, pages, solids)
            supported = witness[tile]
            selected.append((tile, supported))
            if stage == "observer":
                planes = observer_planes(tile, pages, solids, x, z)
                observer_proof.append(dict(tile_x=64*tx, tile_y=64*ty, tile_z=64*tz,
                                           distance_xz=round(math.hypot(64*tx+32-x,64*tz+32-z), 3),
                                           l1_page=int((1,tx,ty,tz) in present),
                                           l0_pages=sum((0,2*tx+i,2*ty+j,2*tz+k) in present
                                                        for i in range(2) for j in range(2) for k in range(2)),
                                           signed_planes=planes,
                                           min_triangles=2*planes, fully_inside_native_radius=int(native)))
            coords.append(dict(sample=idx, stage=stage, tile_x=64*tx, tile_y=64*ty, tile_z=64*tz,
                               fully_inside_native_radius=int(native), interior_surface_witness=int(supported),
                               horizontal_center_dist=round(math.hypot(64*tx+32-x,64*tz+32-z),3)))
        # Verify that the discovered roots plus the 256-chunk circle reproduce the log's plan count.
        bx, bz = math.floor(x) & ~3, math.floor(z) & ~3
        planned = sum(max(0,tx*64-bx,bx-64*(tx+1))**2 +
                      max(0,tz*64-bz,bz-64*(tz+1))**2 < 4096**2 for tx,_,tz in tiles)
        cases.append(dict(sample=idx, stage=stage, perf_ns=time_ns, x=x,y=y,z=z, section_x=cx,section_z=cz,
                          requested_fully_in_window=len(selected), fully_in_native_radius=native_count,
                          with_surface_witness=sum(s for _,s in selected), computed_all_plans=planned, **fields))
    csv_out(args.out/"window-samples.csv", cases)
    csv_out(args.out/"window-tiles.csv", coords)
    csv_out(args.out/"observer-surface-planes.csv", observer_proof)
    route = cases[1:]
    metrics = ("requested_fully_in_window","fully_in_native_radius","with_surface_witness")
    result = dict(observer=cases[0], observer_static_plane_witness_tiles=sum(row["signed_planes"]>0 for row in observer_proof),
                  observer_l1_pages=sum(row["l1_page"] for row in observer_proof),
                  observer_l0_pages=sum(row["l0_pages"] for row in observer_proof),
                  observer_min_triangles=sum(row["min_triangles"] for row in observer_proof),
                  route_samples=len(route), full_window_unique=len(witness),
                  matching_plan_counts=sum(r["planned"]==r["computed_all_plans"] for r in cases),
                  route={k: dict(min=min(v:= [r[k] for r in route]), median=statistics.median(v), max=max(v))
                         for k in metrics})
    (args.out/"window-summary.json").write_text(json.dumps(result,indent=2)+"\n")
    print(json.dumps(result,indent=2))


if __name__ == "__main__":
    main()
