"""Locate the same recorded ridge in the full-resolution, stationary OSHACRA photograph."""
from itertools import product
from math import cos, radians, sin, tan

EYE = (-29120.0, 167.62, 36416.0)
CENTRE = (-26472, 136, 36536)
SUMMIT = (-26472, 130, 36540)
CELL = (-26480, 128, 36528)


def projection(point):
    dx, dy, dz = (coordinate - eye for coordinate, eye in zip(point, EYE))
    pitch = radians(4)
    forward = dx * cos(pitch) - dy * sin(pitch)
    up = dy * cos(pitch) + dx * sin(pitch)
    focal = 540 / tan(radians(35))
    return 960 + focal * dz / forward, 540 - focal * up / forward


def pixel(point):
    return tuple(round(v) for v in projection(point))


def cell_bounds():
    # The same 16-block cell contains the fine peak and both versions' reconstructed surfaces.
    corners = [pixel(tuple(c + d for c, d in zip(CELL, offset))) for offset in product((0, 16), repeat=3)]
    xs, ys = zip(*corners)
    return min(xs), min(ys), max(xs), max(ys)


def describe(image):
    points = {}
    for name, point in (("old_l4_centre", CENTRE), ("fine_snow_surface", SUMMIT),
                        ("old_l4_height_at_peak_xz", (SUMMIT[0], 144, SUMMIT[2])),
                        ("refined_height_at_peak_xz", (SUMMIT[0], 132, SUMMIT[2]))):
        uv = pixel(point)
        points[name] = dict(world=point, projected=projection(point), pixel=uv, rgb=image.getpixel(uv)[:3])
    x, y = pixel(CENTRE)
    section = tuple(value >> 4 for value in SUMMIT)
    assert section == tuple(value >> 4 for value in CENTRE)
    sx, sy, sz = section
    return dict(eye=EYE, yaw_degrees=-90, pitch_degrees=4, vertical_fov_degrees=70,
                resolution=image.size, aperture_inclusive=(x - 9, y - 9, x + 9, y + 9),
                cell_bounds_inclusive=cell_bounds(), l4_cell_origin=CELL, resident_section=section,
                fine_mask_bit=(sx & 3) + 4 * (sz & 3) + 16 * (sy & 3), points=points)
