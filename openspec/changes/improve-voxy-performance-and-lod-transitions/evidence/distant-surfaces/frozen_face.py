"""Re-read the tower front used by VoxyMacroFacesTest from ExportSections' frozen outputs."""
import gzip
from pathlib import Path
import re
import struct
import sys

import numpy as np
import zstandard


def pages_at(path, x, y, z):
    pages = {}
    with path.open("rb") as src:
        while header := src.read(12):
            key, length = struct.unpack(">QI", header)
            lod = key >> 60
            shift = 5 + lod
            if ((key >> 4 & 0xffffff, key >> 52 & 255, key >> 28 & 0xffffff)
                    != (x >> shift & 0xffffff, y >> shift & 255, z >> shift & 0xffffff)):
                src.seek(length, 1)
                continue
            data = zstandard.ZstdDecompressor().decompress(src.read(length))
            assert struct.unpack_from("<Q", data)[0] == key
            ids = (np.frombuffer(data, "<u8", offset=65552) >> 27) & 0xfffff
            pages[lod] = ids[np.frombuffer(data, "<u2", 32768, 16)].reshape(32, 32, 32)
    return pages


def names_at(path):
    names = {0: "air"}
    with path.open("rb") as src:
        while header := src.read(8):
            key, length = struct.unpack(">II", header)
            value = src.read(length)
            if key >> 30 == 1:
                # String tag "Name" in the stored block_state NBT.
                data = gzip.decompress(value)
                match = re.search(b"\x08\x00\x04Name", data)
                start = match.end()
                size = struct.unpack_from(">H", data, start)[0]
                names[key & 0x3fffffff] = data[start+2:start+2+size].decode().removeprefix("minecraft:")
    return names


def main(export, mappings):
    x, y, z = -27640, 160, 36328
    pages = pages_at(export, x, y, z)
    names = names_at(mappings)

    def block(lod, bx, by, bz):
        return names[pages[lod][(by >> lod) & 31, (bz >> lod) & 31, (bx >> lod) & 31]]

    print(f"L3 ({x},{y},{z}): {block(3,x,y,z)}, +Z neighbour: {block(3,x,y,z+8)}")
    for by in range(y + 6, y - 1, -2):
        row = []
        for bx in range(x, x + 8, 2):
            column = [block(1, bx, by, bz) for bz in range(z + 7, z - 1, -2)]
            row.append(next((state for state in column if state != "air"), "air"))
        print(by, *row)


if __name__ == "__main__":
    main(*map(Path, sys.argv[1:]))
