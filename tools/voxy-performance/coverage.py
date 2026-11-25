"""Decode the Voxy 0.2.19-beta SaveLoadSystem3 layout, then count occupied XZ columns."""
import argparse
from collections import Counter
import json
from pathlib import Path
import struct

import numpy as np
import zstandard


def signed(number, bits):
    return (number ^ (1 << (bits - 1))) - (1 << (bits - 1))


def read_surfaces(path):
    pages = Counter()
    tiles = {}
    decoder = zstandard.ZstdDecompressor()
    with path.open("rb") as f:
        while header := f.read(12):
            key, size = struct.unpack(">QI", header)
            data = decoder.decompress(f.read(size))
            internal_key, metadata = struct.unpack_from("<QQ", data)
            if internal_key != key or len(data) != 65552 + 8 * (metadata & 65535):
                raise ValueError(f"Invalid section {key:x}")
            lod = key >> 60
            pages[lod] += 1
            if lod not in (0, 4):
                continue
            x = signed((key >> 4) & 0xffffff, 24)
            y = signed((key >> 52) & 255, 8)
            z = signed((key >> 28) & 0xffffff, 24)
            palette = (np.frombuffer(data, "<u8", offset=65552) >> 27) & 0xfffff
            filled = palette[np.frombuffer(data, "<u2", 32768, 16)].reshape(32, 32, 32) != 0
            surface = np.where(filled.any(axis=0), y * 32 + 31 - filled[::-1].argmax(axis=0), -32768)
            address = (lod, x, z)
            tiles[address] = np.maximum(surface, tiles.get(address, -32768))
    return pages, tiles


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("export", type=Path)
    parser.add_argument("--observer", type=int, nargs=2, required=True)
    parser.add_argument("--surfaces", type=Path)
    args = parser.parse_args()
    pages, tiles = read_surfaces(args.export)
    result = {"observer_xz": args.observer, "stored_pages": dict(pages)}
    for level in (0, 4):
        arrays = []
        scale = 1 << level
        for (lod, x, z), surface in tiles.items():
            if lod != level:
                continue
            zs, xs = np.where(surface != -32768)
            arrays.append(np.column_stack(((x*32 + xs)*scale, surface[zs, xs]*scale,
                                           (z*32 + zs)*scale)))
        points = np.concatenate(arrays)
        if args.surfaces:
            np.save(args.surfaces.with_name(f"{args.surfaces.name}-L{level}.npy"), points)
        distances = np.hypot(points[:, 0] - args.observer[0], points[:, 2] - args.observer[1])
        rings = []
        for low, high in ((-1, 768), (768, 2048), (2048, 4096)):
            selected = points[(distances > low) & (distances <= high)]
            rings.append({"radius": high, "occupied_xz_samples": len(selected),
                          "highest_sample_xyz": selected[selected[:, 1].argmax()].tolist()
                          if len(selected) else None})
        result[f"L{level}"] = {"columns": len(points), "min_xyz": points.min(axis=0).tolist(),
                               "max_xyz": points.max(axis=0).tolist(), "rings": rings}
    print(json.dumps(result, indent=2))


if __name__ == "__main__":
    main()
