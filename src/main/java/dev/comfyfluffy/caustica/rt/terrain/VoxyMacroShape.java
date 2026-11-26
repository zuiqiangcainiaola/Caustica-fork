package dev.comfyfluffy.caustica.rt.terrain;

import it.unimi.dsi.fastutil.ints.Int2ByteOpenHashMap;
import java.util.function.LongPredicate;

/** Recorded occupancy inside the exposed solid cells of a macro tile. */
final class VoxyMacroShape {
    interface Cells { int get(int lod, int x, int y, int z); }
    private static final byte NO_SOLID = -1, FULL = 1, EXPOSED = 2, WET = 3;
    private final int ox, oy, oz, scale, pitch;
    private final short[] phases;
    private final int columns;
    private final Cells cells;
    private final VoxyMacroFaces.Voxels voxels;
    private final LongPredicate isAir;
    private final LongPredicate isPane;
    private final byte[] paneSections;
    private final Int2ByteOpenHashMap parents = new Int2ByteOpenHashMap();
    private final long[] stamps = new long[3];
    final boolean uniformGrid;

    VoxyMacroShape(int ox, int oy, int oz, int scale, int pitch, VoxyLodTile plan,
                   Cells cells, VoxyMacroFaces.Voxels voxels, LongPredicate isAir) {
        this(ox, oy, oz, scale, pitch, plan, cells, voxels, isAir, null);
    }

    VoxyMacroShape(int ox, int oy, int oz, int scale, int pitch, VoxyLodTile plan,
                   Cells cells, VoxyMacroFaces.Voxels voxels, LongPredicate isAir, LongPredicate isPane) {
        this.isPane = isPane;
        // A 64-block tile and its halo span at most six aligned 16-block sections per axis.
        paneSections = pitch == 1 && isPane != null ? new byte[512] : null;
        this.ox = ox;
        this.oy = oy;
        this.oz = oz;
        this.scale = scale;
        this.pitch = pitch;
        // The medium and the exposed solid shape use the same aligned phase at
        // every height in this column, including the tile's culling halo.
        columns = 64 / scale + 2;
        phases = new short[columns * columns];
        for (int z = -1; z < columns - 1; z++) {
            for (int x = -1; x < columns - 1; x++) {
                int dx = x * scale, dz = z * scale;
                int align = 1 << (1 + (plan.blend(dx, dz) >> 8));
                phases[(z + 1) * columns + x + 1] = (short)(plan.contains(ox + dx + scale / 2, oz + dz + scale / 2)
                        ? plan.blend(dx & -align, dz & -align) : -1);
            }
        }
        this.cells = cells;
        this.voxels = voxels;
        this.isAir = isAir;
        int n = scale / pitch;
        for (int size = 1; size <= n; size *= 2)
            for (int y = 0; y < size; y++)
                for (int z = 0; z < size; z++)
                    for (int x = 0; x < size; x++)
                        stamps[Integer.numberOfTrailingZeros(size)] |= 1L << (x + n * (z + n * y));
        int first = (int)(plan.phases() & 31);
        long repeated = 0;
        for (int i = 0; i < 9; i++) repeated |= (long)first << (5 * i);
        uniformGrid = first % 8 == 0 && repeated == plan.phases();
    }

    int phase(int x, int z) {
        return phases[(z + 1) * columns + x + 1];
    }

    long occupied(int x, int y, int z, long full) {
        int dx = x * scale, dz = z * scale;
        int phase = phase(x, z);
        if (phase < 0) return 0L;
        int fine = 1 + (phase >> 8), fraction = phase & 255;
        int bx = ox + dx, by = oy + y * scale, bz = oz + dz;
        byte a = parent(fine, bx, by, bz);
        byte b = fraction == 0 ? a : parent(fine + 1, bx, by, bz);

        // One spatial subdivision in the L1..L3 shells; L4 can retain a 4-block
        // roof or island ridge without imposing 1-block facade geometry on nearby tiles.
        int detail = Math.min(2, fine - 1);
        boolean window = paneSections != null && (fine == 2 || (fine == 1 && fraction != 0))
                && paneSection(bx, by, bz);
        // Recessed glass can sit behind a balcony. An L2 parent just inside the shell
        // can be fully surrounded even where its L1 children open onto that balcony.
        byte l2 = fine == 2 ? a : b;
        boolean recessed = window && l2 == FULL && nearExposedParent(bx, by, bz);
        if (!recessed && a != EXPOSED && b != EXPOSED) return full;
        int width = window ? pitch : Math.min(scale, Math.max(pitch, 1 << detail));
        int n = scale / pitch;
        long stamp = stamps[Integer.numberOfTrailingZeros(width / pitch)], bits = full;
        for (int cy = 0; cy < scale; cy += width) {
            for (int cz = 0; cz < scale; cz += width) {
                for (int cx = 0; cx < scale; cx += width) {
                    // The selected medium is already solid. When both endpoints are solid,
                    // transition their recorded shapes at world-aligned detail coordinates.
                    int lod = fine;
                    if (fraction != 0 && b != NO_SOLID) {
                        if (a == NO_SOLID || fraction >= VoxyLodTile.solidThreshold((bx + cx) >> detail, (by + cy) >> detail, (bz + cz) >> detail))
                            lod++;
                    }
                    byte selected = lod == fine ? a : b;
                    byte child = recessed && lod == 2 && selected == FULL ? parent(1, bx + cx, by + cy, bz + cz) : FULL;
                    boolean coveredWindow = child == EXPOSED || child == NO_SOLID;
                    if (selected != EXPOSED && !coveredWindow) continue;
                    long block = window && lod == 2 ? voxels.get(0, bx + cx, by + cy, bz + cz) : -1L;
                    if (block == -1L && coveredWindow) continue;
                    if (block != -1L ? isAir.test(block) : empty(lod, bx + cx, by + cy, bz + cz))
                        bits &= ~(stamp << ((cx + n * (cz + n * cy)) / pitch));
                }
            }
        }
        return bits;
    }

    private boolean nearExposedParent(int x, int y, int z) {
        return parent(2, x - 4, y, z) == EXPOSED || parent(2, x + 4, y, z) == EXPOSED
                || parent(2, x, y, z - 4) == EXPOSED || parent(2, x, y, z + 4) == EXPOSED
                || parent(2, x, y - 4, z) == EXPOSED || parent(2, x, y + 4, z) == EXPOSED;
    }

    boolean canSkipInterior(int x, int y, int z) {
        return paneSections == null || phase(x, z) != 256
                || !paneSection(ox + x * scale, oy + y * scale, oz + z * scale);
    }

    private boolean paneSection(int x, int y, int z) {
        int slot = ((x >> 4) & 7) | (((z >> 4) & 7) << 3) | (((y >> 4) & 7) << 6);
        if (paneSections[slot] == 0) {
            paneSections[slot] = (byte)(containsPane(x & -16, y & -16, z & -16) ? 1 : -1);
        }
        return paneSections[slot] > 0;
    }

    private boolean containsPane(int x, int y, int z) {
        for (int dy = 0; dy < 16; dy += 2) {
            for (int dz = 0; dz < 16; dz += 2) {
                for (int dx = 0; dx < 16; dx += 2) {
                    long v = voxels.get(1, x + dx, y + dy, z + dz);
                    // The aligned section lies entirely within a single L1 record page.
                    if (v == -1L) return false;
                    if (!isAir.test(v) && isPane.test(v)) return true;
                }
            }
        }
        return false;
    }

    private boolean empty(int parentLod, int x, int y, int z) {
        int detail = Math.min(2, parentLod - 1);
        for (int child = detail; child < parentLod; child++) {
            long value = voxels.get(child, x, y, z);
            if (value != -1L) return isAir.test(value);
        }
        int width = 1 << detail;
        return allChildrenAir(detail, x & -width, y & -width, z & -width);
    }

    private boolean allChildrenAir(int lod, int x, int y, int z) {
        if (lod == 0) return false;
        int step = 1 << (lod - 1);
        for (int i = 0; i < 8; i++) {
            int cx = x + (i & 1) * step, cy = y + (i >> 2) * step, cz = z + ((i >> 1) & 1) * step;
            long child = voxels.get(lod - 1, cx, cy, cz);
            if (child == -1L ? !allChildrenAir(lod - 1, cx, cy, cz) : !isAir.test(child)) return false;
        }
        return true;
    }

    private byte parent(int lod, int x, int y, int z) {
        // Each tile and its halo span fewer than 64 parent cells on every axis at L1+.
        int key = (lod << 18) | ((x >> lod) & 63) | (((z >> lod) & 63) << 6) | (((y >> lod) & 63) << 12);
        byte state = parents.get(key);
        if (state == 0) {
            state = classify(lod, x, y, z);
            parents.put(key, state);
        }
        return state;
    }

    private byte classify(int lod, int x, int y, int z) {
        if ((cells.get(lod, x, y, z) >>> 24) != 255) return NO_SOLID;
        int step = 1 << lod;
        boolean exposed = false;
        for (int axis = 0; axis < 3; axis++) {
            for (int sign = -step; sign <= step; sign += 2 * step) {
                int neighbor = cells.get(lod, axis == 0 ? x + sign : x,
                        axis == 1 ? y + sign : y, axis == 2 ? z + sign : z);
                // Preserve the selected shore/bed and the water geometry it seals.
                if ((neighbor >>> 24) != 0 && VoxySurface.isWater(neighbor)) return WET;
                exposed |= neighbor == 0;
            }
        }
        return exposed ? EXPOSED : FULL;
    }
}
