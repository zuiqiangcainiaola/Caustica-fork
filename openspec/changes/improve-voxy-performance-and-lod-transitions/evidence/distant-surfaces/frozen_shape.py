"""Verify the sparse L4 roof and ridge fixtures against ExportSections' frozen inputs."""
from pathlib import Path
import sys

from frozen_face import names_at, pages_at


def main(export, mappings):
    names = names_at(mappings)
    for title, x, y, z, corner, expected in (
        ("roof", -27880, 187, 36323, (-27888, 176, 36320), (188, 188, 192)),
        ("peak", -26472, 129, 36540, (-26480, 128, 36528), (130, 132, 144)),
    ):
        pages = pages_at(export, x, y, z)
        bx, by, bz = corner

        def block(lod, wx, wy, wz):
            return names[pages[lod][(wy >> lod) & 31, (wz >> lod) & 31, (wx >> lod) & 31]]

        heights = tuple(max(wy + 1 for wy in range(by, by + 16) if block(lod, x, wy, z) != "air")
                        for lod in (0, 2, 4))
        print(f"{title} ({x},{z}) L0/L2/L4 top: {heights}; L0 top record: {block(0, x, heights[0]-1, z)}")
        assert heights == expected
        if title == "roof":
            letters = {"air": ".", "iron_trapdoor": "I", "white_concrete": "W", "white_carpet": "C",
                       "light_blue_concrete": "B", "redstone_wall_torch": "R"}
            for wy in range(by, by + 16, 4):
                rows = ["".join(letters[block(2, wx, wy, wz)] for wx in range(bx, bx + 16, 4))
                        for wz in range(bz, bz + 16, 4)]
                print(wy, *rows)


if __name__ == "__main__":
    main(*map(Path, sys.argv[1:]))
