"""Read the fixed-camera block IDs directly from ExportSections' OSHACRA dump."""
import gzip
from pathlib import Path
import struct
import sys

import zstandard


POINTS = {
    "balcony leaves": (-27657, 164, 36328),
    "balcony pane": (-27656, 162, 36328),
    "window frame": (-27652, 167, 36329),
    "control owner cell": (-27656, 152, 36316),
    "foreground canopy": (-27681, 115, 36288),
    "shelf in replay": (-27672, 126, 36402),
    "coast water": (-27413, 62, 36316),
}


def string_tag(data, name):
    marker = b"\x08" + struct.pack(">H", len(name)) + name.encode()
    offset = data.index(marker) + len(marker)
    length = struct.unpack_from(">H", data, offset)[0]
    return data[offset + 2:offset + 2 + length].decode()


def audit(pages, mappings):
    blocks = {0: "minecraft:air"}
    biomes = {}
    with mappings.open("rb") as src:
        while header := src.read(8):
            key, length = struct.unpack(">II", header)
            raw = gzip.decompress(src.read(length))
            if key >> 30 == 1:
                blocks[key & 0x3fffffff] = string_tag(raw, "Name")
            elif key >> 30 == 2:
                biomes[key & 0x3fffffff] = string_tag(raw, "biome_id")

    wanted = {}
    for name, (x, y, z) in POINTS.items():
        for lod in range(5):
            cx, cy, cz = x >> lod, y >> lod, z >> lod
            key = ((lod << 60) | ((cy >> 5 & 255) << 52) | ((cz >> 5 & 0xffffff) << 28)
                   | ((cx >> 5 & 0xffffff) << 4))
            index = ((cy & 31) << 10) | ((cz & 31) << 5) | (cx & 31)
            wanted.setdefault(key, []).append((name, lod, index))

    result = {}
    with pages.open("rb") as src:
        while header := src.read(12):
            key, length = struct.unpack(">QI", header)
            if key not in wanted:
                src.seek(length, 1)
                continue
            data = zstandard.ZstdDecompressor().decompress(src.read(length))
            assert struct.unpack_from("<Q", data)[0] == key
            for name, lod, index in wanted[key]:
                slot = struct.unpack_from("<H", data, 16 + 2 * index)[0]
                voxel = struct.unpack_from("<Q", data, 16 + 2 * 32768 + 8 * slot)[0]
                result[name, lod] = (voxel >> 27 & 0xfffff, voxel >> 47 & 511, voxel >> 56)

    for name, pos in POINTS.items():
        print(f"{name} {pos}")
        for lod in range(5):
            if (name, lod) not in result:
                print(f"  L{lod} absent")
                continue
            block, biome, light = result[name, lod]
            print(f"  L{lod} {blocks[block]} (id={block}, biome={biomes.get(biome, biome)},"
                  f" sky={light & 15}, block={light >> 4})")


if __name__ == "__main__":
    audit(*map(Path, sys.argv[1:]))
