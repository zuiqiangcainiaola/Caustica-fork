package dev.comfyfluffy.caustica.rt.terrain;

/** Project recorded block faces onto the selected tile's existing solid boundary. */
final class VoxyMacroFaces {
    private static final long NO_PAGE = -2L;
    interface Voxels { long get(int lod, int x, int y, int z); }
    interface Materials { long face(long voxel, int x, int y, int z, int axis, int sign); }

    private final int originX, originY, originZ;
    private final int scale, detailLod, maxLod;
    private final VoxyLodTile plan;
    private final Voxels voxels;
    private final Materials materials;

    VoxyMacroFaces(int originX, int originY, int originZ, int scale, int maxLod,
                   VoxyLodTile plan, Voxels voxels, Materials materials) {
        this.originX = originX;
        this.originY = originY;
        this.originZ = originZ;
        this.scale = scale;
        this.maxLod = maxLod;
        // At most 4x4 samples per exposed geometry cell: L0/L0/L1/L2 on stable L1..L4.
        this.detailLod = Math.max(0, Integer.numberOfTrailingZeros(scale) - 2);
        this.plan = plan;
        this.voxels = voxels;
        this.materials = materials;
    }

    int pitch() { return 1 << detailLod; }

    /** u,v are tile-local block coordinates on the two cyclic tangent axes. */
    long sample(int axis, int sign, int slice, int u, int v, int fallback) {
        return sampleAt(axis, sign, slice * scale, scale, u, v, fallback);
    }

    long sampleAt(int axis, int sign, int start, int depth, int u, int v, int fallback) {
        int d = start + (sign > 0 ? depth - 1 : 0);
        int x = originX + (axis == 0 ? d : axis == 1 ? v : u);
        int y = originY + (axis == 0 ? u : axis == 1 ? d : v);
        int z = originZ + (axis == 0 ? v : axis == 1 ? u : d);
        // First recorded solid looking inward along this very column. A coarse face can
        // enclose both air and a facade. Never borrow material from a neighbouring column.
        int phase = plan.blend(x - originX, z - originZ);
        int firstLod = surfaceLod(phase, x, y, z);
        int geometryLod = 1 + ((phase + 255) >> 8);
        boolean anyPage = false;
        for (int lod = firstLod; lod <= maxLod; lod++) {
            long face = column(lod, x, y, z, axis, sign, depth);
            if (face == NO_PAGE) continue;
            anyPage = true;
            if (face != -1L) return face;
            if (lod >= geometryLod) break;
        }
        // Geometry can itself fall back to a finer page when *only* fine records exist.
        for (int lod = firstLod - 1; !anyPage && lod >= 0; lod--) {
            long face = column(lod, x, y, z, axis, sign, depth);
            if (face == NO_PAGE) continue;
            if (face != -1L) return face;
            break;
        }
        return Integer.toUnsignedLong(fallback);
    }

    private long column(int lod, int x, int y, int z, int axis, int sign, int width) {
        for (int depth = 0; depth < width; depth += 1 << lod) {
            int bx = axis == 0 ? x - sign * depth : x;
            int by = axis == 1 ? y - sign * depth : y;
            int bz = axis == 2 ? z - sign * depth : z;
            long voxel = voxels.get(lod, bx, by, bz);
            // An aligned geometry cell lies in a single page at every sampled level.
            if (voxel == -1L) return NO_PAGE;
            long face = materials.face(voxel, bx, by, bz, axis, sign);
            if (face != -1L) {
                // High word zero is reserved for untextured faces. The low word remains an opaque tint.
                return ((face >>> 32) + 1L) << 32 | 0xff000000L | (face & 0xffffffL);
            }
        }
        return -1L;
    }

    private static int surfaceLod(int phase, int x, int y, int z) {
        if (phase < 256) return 0; // L1 and L2 both use one-block face detail.
        int lod = (phase >> 8) - 1;
        int fraction = phase & 255;
        if (fraction == 0) return lod;
        // The shared tile grid may get coarser when its last neighbouring tile crosses a
        // distance threshold. Select material detail by the local continuous phase, so
        // that change does not replace the painted surface of the whole tile at once.
        int threshold = VoxyLodTile.solidThreshold(x >> lod, y >> lod, z >> lod);
        return fraction >= threshold ? lod + 1 : lod;
    }
}
