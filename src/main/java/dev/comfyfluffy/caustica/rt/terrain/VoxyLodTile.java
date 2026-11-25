package dev.comfyfluffy.caustica.rt.terrain;

/** A stable 64³ block tile. Distances are horizontal and expressed in world blocks. */
record VoxyLodTile(int lod, long phases, int clipX, int clipZ, int radius) {
    static final long MARKER = Long.MIN_VALUE;
    static long key(int sx, int sy, int sz) {
        return MARKER | RtTerrain.sectionKey(sx & ~3, sy & ~3, sz & ~3);
    }
    static int bit(int sx, int sy, int sz) {
        return (sx & 3) | ((sz & 3) << 2) | ((sy & 3) << 4);
    }
    static VoxyLodTile select(int x, int z, int cx, int cz, int radius) {
        return select(x, z, cx, cz, radius, cx, cz);
    }

    static boolean intersects(int x, int z, int cx, int cz, int radius) {
        int dx = Math.max(Math.max(x - cx, cx - (x + 64)), 0);
        int dz = Math.max(Math.max(z - cz, cz - (z + 64)), 0);
        return (long)dx*dx + (long)dz*dz < (long)radius*radius;
    }

    static VoxyLodTile select(int x, int z, int cx, int cz, int radius, int blendX, int blendZ) {
        if (!intersects(x, z, cx, cz, radius)) return null;
        // Adjacent tiles use the very same lattice at the seam and on their neighbour planes.
        long phases = 0;
        for (int j = -1; j <= 1; j++) {
            for (int i = -1; i <= 1; i++) {
                int phase = phase(x + 32 - blendX + 64*i, z + 32 - blendZ + 64*j);
                phases |= (long)phase << (5 * (i + 1 + 3 * (j + 1)));
            }
        }
        return clipped(x, z, cx, cz, radius, phases, null);
    }

    VoxyLodTile moveClip(int x, int z, int cx, int cz, int radius) {
        return clipped(x, z, cx, cz, radius, phases, this);
    }

    private static VoxyLodTile clipped(int x, int z, int cx, int cz, int radius, long phases, VoxyLodTile previous) {
        int mx = x + 32 - cx, mz = z + 32 - cz;
        long farX = Math.abs(mx) + 32L, farZ = Math.abs(mz) + 32L;
        boolean edge = farX*farX + farZ*farZ > (long)radius*radius;
        long d2 = (long)mx * mx + (long)mz * mz;
        int lod = d2 < 192L*192 ? 1 : d2 < 384L*384 ? 2 : d2 < 768L*768 ? 3 : 4;
        if (!edge && previous != null && previous.radius == 0 && previous.lod == lod) return previous;
        return new VoxyLodTile(lod,phases,edge ? cx : 0,edge ? cz : 0,edge ? radius : 0);
    }

    boolean sameMesh(VoxyLodTile other) {
        // The nominal centre LOD is diagnostic. Only the phase field and clip affect meshTile.
        return other != null && phases == other.phases && clipX == other.clipX
                && clipZ == other.clipZ && radius == other.radius;
    }

    VoxyLodTile nextFrom(VoxyLodTile published) {
        if (published == null) return this;
        int largest = 0;
        for (int i = 0; i < 9; i++) largest = Math.max(largest, Math.abs(anchor(i) - published.anchor(i)));
        // One ordinary 16-block camera update can move a node two eighths. A longer backlog
        // within one LOD crossing needs an intermediate shape. A teleport across levels does not.
        if (largest <= 2 || largest > 8) return this;
        long next = 0;
        for (int i = 0; i < 9; i++) {
            int before = published.anchor(i);
            int delta = anchor(i) - before;
            int step = Integer.signum(delta) * Math.min(2, (Math.abs(delta) + 1) / 2);
            next |= (long)(before + step) << (i * 5);
        }
        return new VoxyLodTile(lod, next, clipX, clipZ, radius);
    }

    // Eight intermediate distance steps per level bound how often a moving camera dirties a mesh.
    private static int phase(int dx, int dz) {
        long d2 = (long)dx*dx + (long)dz*dz;
        if (d2 <= 160L*160) return 0;
        if (d2 < 224L*224) return ramp(d2,160,224);
        if (d2 <= 336L*336) return 8;
        if (d2 < 432L*432) return 8 + ramp(d2,336,432);
        if (d2 <= 704L*704) return 16;
        if (d2 < 832L*832) return 16 + ramp(d2,704,832);
        return 24;
    }

    private static int ramp(long squared, int start, int end) {
        return (int)Math.round((Math.sqrt(squared) - start) * 8 / (end - start));
    }

    private int anchor(int index) {
        return (int)(phases >>> (5 * index)) & 31;
    }

    // 0, 256, 512, 768 denote pure L1, L2, L3, L4. Interpolate across tile edges as well.
    int blend(int x, int z) {
        int u = x + 32, v = z + 32;
        int corner = (u >> 6) + 3 * (v >> 6);
        int fx = u & 63, fz = v & 63;
        int north = (64-fx)*anchor(corner) + fx*anchor(corner+1);
        int south = (64-fx)*anchor(corner+3) + fx*anchor(corner+4);
        return ((64-fz)*north + fz*south + 64) >> 7;
    }

    /** One medium per child cell, shared by primary, shadow and reflected rays. */
    static int blendCells(int finer, int coarser, int fraction, int x, int y, int z) {
        if (finer == coarser || fraction == 0) return finer;
        if (finer == 0 || coarser == 0 || VoxySurface.isWater(finer) != VoxySurface.isWater(coarser)) {
            int threshold = VoxySurface.isWater(finer) || VoxySurface.isWater(coarser)
                    ? childRank(x, y, z) * 32 + 16 : solidThreshold(x, y, z);
            return fraction >= threshold ? coarser : finer;
        }
        int result = 0;
        for (int shift = 0; shift <= 24; shift += 8) {
            int a = (finer >>> shift) & 255;
            int b = (coarser >>> shift) & 255;
            result |= ((a * (256 - fraction) + b * fraction + 128) >> 8) << shift;
        }
        return result;
    }

    private static int childRank(int x, int y, int z) {
        return (x & 1) | ((z & 1) << 1) | ((y & 1) << 2);
    }

    // Coordinates are world-space cells at the finer LOD. Independent parent permutations keep
    // repeated facade bays from changing in lockstep in either occupancy or surface material.
    static int solidThreshold(int x, int y, int z) {
        int hash = (x >> 1) * 0x1f1f1f1f ^ (y >> 1) * 0x6c8e9cf5 ^ (z >> 1) * 0x9e3779b9;
        hash ^= hash >>> 16;
        hash *= 0x85ebca6b;
        hash ^= hash >>> 13;
        return (childRank(x, y, z) ^ (hash & 7)) * 32 + 1 + ((hash >>> 3) & 30);
    }

    boolean contains(int x, int z) {
        return radius == 0 || withinRadius(x, z, clipX, clipZ, radius);
    }
    static boolean withinRadius(int x, int z, int cx, int cz, int radius) {
        long dx = (long)x - cx, dz = (long)z - cz;
        return dx * dx + dz * dz <= (long)radius * radius;
    }

    int gridLod() {
        int min = 24;
        for (int i = 0; i < 9; i++) min = Math.min(min,anchor(i));
        return 1 + (min >> 3);
    }
}
