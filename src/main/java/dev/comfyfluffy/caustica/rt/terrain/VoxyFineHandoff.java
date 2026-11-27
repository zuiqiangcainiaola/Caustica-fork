package dev.comfyfluffy.caustica.rt.terrain;

import dev.comfyfluffy.caustica.rt.material.RtMaterialAbi;

/** Coverage for published recorded models inside the fine/macro transition. */
final class VoxyFineHandoff {
    // Every triangle uses the cutout SBT entry so all rays can apply the same ownership test.
    // The original bucket survives in the primitive flags for its normal alpha/water/glass rules.
    static final int RECORDED = -1;
    static final int BUCKET_SHIFT = 6;

    static RtTerrainMesher.CpuSection recorded(RtTerrainMesher.CpuSection cpu) {
        var mesh = cpu.packed();
        if (mesh == null) return cpu;
        int triangles = mesh.indices().length / 3;
        for (int bucket = 1; bucket < 4; bucket++) {
            int end = mesh.triBase()[bucket] + mesh.bucketTris()[bucket];
            for (int t = mesh.triBase()[bucket]; t < end; t++) {
                int lane = t * RtMaterialAbi.TERRAIN_PRIM_FLOATS + 9;
                int flags = Float.floatToRawIntBits(mesh.material()[lane]);
                mesh.material()[lane] = Float.intBitsToFloat(flags | (bucket << BUCKET_SHIFT));
            }
        }
        var traceable = new RtTerrainMesher.PackedSection(mesh.positions(), mesh.indices(), mesh.uvs(),
                mesh.material(), new int[]{0, triangles, 0, 0}, new int[]{RECORDED, 0, 0, 0}, mesh.lights());
        // Opaque micromap entries would bypass ownership, including on a secondary ray.
        return new RtTerrainMesher.CpuSection(traceable, null);
    }

    static int tileSeed(int x, int y, int z) {
        return VoxyLodTile.solidThreshold(x >> 6, y >> 6, z >> 6);
    }

    // CPU counterpart of keepRecordedCell for tracing the published owner at an occupied block.
    static boolean owns(int x, int y, int z, double eyeX, double eyeZ, int start) {
        if (start == 0) return true;
        int index = ((x & 63) >> 2) | (((z & 63) >> 2) << 4) | (((y & 63) >> 2) << 8);
        int hash = index ^ tileSeed(x, y, z) * 0x9e3779b9;
        hash ^= hash >>> 16;
        hash *= 0x85ebca6b;
        hash ^= hash >>> 13;
        double distance = Math.max(Math.abs((x & ~3) + 2 - Math.floor(eyeX)), Math.abs((z & ~3) + 2 - Math.floor(eyeZ)));
        return distance <= start + (hash >>> 1) % 36;
    }

    // The shader takes the subcell centre and adds a stable 0..35-block offset to this start.
    static int startBlocks(int nearChunks) {
        return (nearChunks + 1) * 16;
    }

    static boolean needsMixedLayout(int sx, int sz, int eyeX, int eyeZ, int start, boolean alreadyMixed) {
        if (start == 0) return false;
        int distance = Math.max(Math.abs((sx << 4) + 8 - eyeX), Math.abs((sz << 4) + 8 - eyeZ));
        // A returning section can be requested at the retention edge before the render eye reaches
        // that edge. Prepare it with ownership checks so its publication cannot mask the macro
        // prematurely. The residency window separately decides when to remove the section.
        return distance >= start - (alreadyMixed ? 16 : 12);
    }

    static boolean allCellsOwnedByMacro(int x, int z, int eyeX, int eyeZ, int start) {
        if (start == 0) return false;
        int distance = Math.max(Math.abs(x + 8 - eyeX), Math.abs(z + 8 - eyeZ));
        // Each 4-block cell centre is at most six blocks from its section centre. The
        // shader's largest cell threshold is start + 35, inclusive.
        return distance > start + 35 + 6;
    }

    static boolean retain(int sx, int sz, int bx, int bz, int nearChunks) {
        int distance = Math.max(Math.abs((sx << 4) + 8 - bx), Math.abs((sz << 4) + 8 - bz));
        // Eight blocks for the section's half extent plus four to prefetch on the return leg.
        return distance <= startBlocks(nearChunks) + 35 + 12;
    }

    /** Source rectangles in the transient model's real emitter sampler, grouped by the same cells. */
    static final class LightCells {
        private static final int STRIDE = RtLightHierarchy.SOURCE_FLOATS_PER_LIGHT;
        private final float[] all;
        private final byte[] cells;
        private final long occupied;
        private long visible;
        float[] records;

        LightCells(float[] lights) {
            all = records = lights;
            cells = new byte[lights.length / STRIDE];
            long found = 0;
            for (int i = 0; i < cells.length; i++) {
                int at = i * STRIDE;
                int x = occupiedCell(lights[at], lights[at + 4]);
                int y = occupiedCell(lights[at + 1], lights[at + 5]);
                int z = occupiedCell(lights[at + 2], lights[at + 6]);
                cells[i] = (byte)(x + 4 * z + 16 * y);
                found |= 1L << cells[i];
            }
            occupied = visible = found;
        }

        private static int occupiedCell(float local, float normal) {
            return Math.clamp((int)Math.floor((local - 0.01f * normal) * 0.25f), 0, 3);
        }

        boolean update(int x, int y, int z, int eyeX, int eyeZ, int start) {
            long mask = occupied;
            int distance = Math.max(Math.abs(x + 8 - eyeX), Math.abs(z + 8 - eyeZ));
            if (allCellsOwnedByMacro(x, z, eyeX, eyeZ, start)) mask = 0;
            else if (start != 0 && distance > start - 8) {
                for (long bits = occupied; bits != 0; bits &= bits - 1) {
                    int i = Long.numberOfTrailingZeros(bits);
                    if (!owns(x + 4 * (i & 3), y + 4 * (i >>> 4), z + 4 * ((i >>> 2) & 3), eyeX, eyeZ, start))
                        mask &= ~(1L << i);
                }
            }
            if (mask == visible) return false;
            visible = mask;
            if (mask == occupied) records = all;
            else {
                int count = 0;
                for (byte cell : cells) if ((mask & (1L << cell)) != 0) count++;
                records = new float[count * STRIDE];
                int dest = 0;
                for (int i = 0; i < cells.length; i++) {
                    if ((mask & (1L << cells[i])) != 0) {
                        System.arraycopy(all, i * STRIDE, records, dest, STRIDE);
                        dest += STRIDE;
                    }
                }
            }
            return true;
        }
    }

    private VoxyFineHandoff() {}
}
