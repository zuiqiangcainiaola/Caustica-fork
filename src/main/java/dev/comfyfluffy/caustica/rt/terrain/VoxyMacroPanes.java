package dev.comfyfluffy.caustica.rt.terrain;

import it.unimi.dsi.fastutil.ints.Int2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.ints.IntOpenHashSet;
import me.cortex.voxy.common.world.other.Mapper;

import java.util.ArrayList;
import java.util.Comparator;

/** Unit-pitch roof glass and the strips its actual thickness exposes on adjoining solids. */
final class VoxyMacroPanes {
    record Strip(int axis, int sign, int plane, int across, int low, int high, long face, boolean glass, int start) {
        private static final Comparator<Strip> ORDER = Comparator.comparingInt(Strip::axis)
                .thenComparingInt(Strip::sign).thenComparingInt(Strip::plane)
                .thenComparingInt(Strip::across).thenComparingInt(Strip::low).thenComparingInt(Strip::high)
                .thenComparingLong(Strip::face).thenComparing(Strip::glass).thenComparingInt(Strip::start);

        boolean samePlane(Strip other) {
            return axis == other.axis && sign == other.sign && plane == other.plane
                    && across == other.across && low == other.low && high == other.high
                    && face == other.face && glass == other.glass;
        }
    }

    interface Records extends VoxyMacroFaces.Voxels, VoxyMacroFaces.Materials {
        VoxyFaceMaterials.Pane roofPane(long voxel);
        boolean dry(long voxel);
        boolean thinRoofCap(long voxel);
    }

    interface Occupancy {
        boolean solid(int x, int y, int z);
        int color(int x, int y, int z);
    }

    private static final int[] POSITIVE_NEIGHBORS = {1, 64, 4096};

    private final int ox, oy, oz;
    private final Records records;
    private final VoxyMacroShape.WindowSections sections;

    VoxyMacroPanes(int ox, int oy, int oz, Records records, VoxyMacroShape.WindowSections sections) {
        this.ox = ox;
        this.oy = oy;
        this.oz = oz;
        this.records = records;
        this.sections = sections;
    }

    private static int key(int x, int y, int z) { return x | (z << 6) | (y << 12); }

    Int2ObjectOpenHashMap<VoxyFaceMaterials.Pane> select(Occupancy occupancy, VoxyMacroFaces faces) {
        var panes = new Int2ObjectOpenHashMap<VoxyFaceMaterials.Pane>();
        for (int sy = 0; sy < 64; sy += 16)
            for (int sz = 0; sz < 64; sz += 16)
                for (int sx = 0; sx < 64; sx += 16) {
                    if (!sections.contains(ox + sx, oy + sy, oz + sz)) continue;
                    for (int y = Math.max(1, sy); y < Math.min(63, sy + 16); y++)
                        for (int z = Math.max(1, sz); z < Math.min(63, sz + 16); z++)
                            for (int x = Math.max(1, sx); x < Math.min(63, sx + 16); x++) {
                                if (!occupancy.solid(x, y, z)) continue;
                                var pane = records.roofPane(voxel(x, y, z));
                                if (pane != null && exposed(occupancy, faces, pane, x, y, z)) panes.put(key(x, y, z), pane);
                            }
                }
        // An orthogonal pair would need a partial-width cross joint. Both keep their current macro geometry.
        var orthogonal = new IntOpenHashSet();
        for (var entry : panes.int2ObjectEntrySet()) {
            int cell = entry.getIntKey();
            for (int step : POSITIVE_NEIGHBORS) {
                var next = panes.get(cell + step);
                if (next != null && next.axis() != entry.getValue().axis()) {
                    orthogonal.add(cell);
                    orthogonal.add(cell + step);
                }
            }
        }
        for (var i = orthogonal.iterator(); i.hasNext();) panes.remove(i.nextInt());
        return panes;
    }

    private boolean exposed(Occupancy occupancy, VoxyMacroFaces faces, VoxyFaceMaterials.Pane pane,
                            int x, int y, int z) {
        int axis = pane.axis();
        int d = axis == 0 ? x : z, u = axis == 0 ? y : x, v = axis == 0 ? z : y;
        for (int sign = -1; sign <= 1; sign += 2) {
            int nx = x + (axis == 0 ? sign : 0), nz = z + (axis == 2 ? sign : 0);
            long adjacent = voxel(nx, y, nz);
            if (adjacent == VoxyRecords.ABSENT || !Mapper.isAir(adjacent) || occupancy.solid(nx, y, nz))
                return false;
            long face = faces.sampleAt(axis, sign, d, 1, u, v, occupancy.color(x, y, z));
            if ((face >>> 32) != pane.projected(axis, sign) + 1L) return false;
        }
        if (!openAbove(x, y, z, axis)) return false;
        for (int a = 0; a < 3; a++)
            for (int s = -1; s <= 1; s += 2) {
                int nx = x + (a == 0 ? s : 0), ny = y + (a == 1 ? s : 0), nz = z + (a == 2 ? s : 0);
                long next = voxel(nx, ny, nz);
                if (!records.dry(next) || VoxySurface.isWater(occupancy.color(nx, ny, nz))) return false;
                if (occupancy.solid(nx, ny, nz) && records.face(next, ox + nx, oy + ny, oz + nz, a, -s) == -1L)
                    return false;
            }
        return true;
    }

    private boolean openAbove(int x, int y, int z, int axis) {
        for (int dy = 1; dy <= 4; dy++) {
            long above = voxel(x, y + dy, z);
            if (above == VoxyRecords.ABSENT) return false;
            var pane = records.roofPane(above);
            if (pane != null && pane.axis() == axis) continue;
            int gap = y + dy + (records.dry(above) && records.thinRoofCap(above) ? 1 : 0);
            long first = voxel(x, gap, z), second = voxel(x, gap + 1, z);
            return first != VoxyRecords.ABSENT && second != VoxyRecords.ABSENT
                    && Mapper.isAir(first) && Mapper.isAir(second);
        }
        return false;
    }

    static VoxyFaceMaterials.Pane get(Int2ObjectOpenHashMap<VoxyFaceMaterials.Pane> panes, int x, int y, int z) {
        return panes.get(key(x, y, z));
    }

    private long voxel(int x, int y, int z) {
        return records.get(0, ox + x, oy + y, oz + z);
    }

    static long face(int material, int tint) {
        return (material + 1L) << 32 | 0xff000000L | (tint & 0xffffffL);
    }

    ArrayList<Strip> strips(Int2ObjectOpenHashMap<VoxyFaceMaterials.Pane> panes, Occupancy occupancy) {
        var strips = new ArrayList<Strip>();
        for (var entry : panes.int2ObjectEntrySet()) {
            int cell = entry.getIntKey(), x = cell & 63, y = cell >> 12, z = (cell >> 6) & 63;
            var pane = entry.getValue();
            int across = pane.axis();
            for (int a = 0; a < 3; a++) {
                if (a == across) continue;
                int along = 3 - a - across;
                int narrow = (across == 0 ? x : z) * 16;
                int start = along == 0 ? x : along == 1 ? y : z;
                for (int s = -1; s <= 1; s += 2) {
                    int nx = x + (a == 0 ? s : 0), ny = y + (a == 1 ? s : 0), nz = z + (a == 2 ? s : 0);
                    int plane = (a == 0 ? x : a == 1 ? y : z) + (s > 0 ? 1 : 0);
                    if (!occupancy.solid(nx, ny, nz)) {
                        strips.add(new Strip(a, s, plane, across, narrow + 7, narrow + 9,
                                face(pane.material(a, s), 0xffffff), true, start));
                    } else if (!panes.containsKey(key(nx, ny, nz))) {
                        long join = records.face(voxel(nx, ny, nz), ox + nx, oy + ny, oz + nz, a, -s);
                        long face = face((int)(join >>> 32), (int)join);
                        strips.add(new Strip(a, -s, plane, across, narrow, narrow + 7, face, false, start));
                        strips.add(new Strip(a, -s, plane, across, narrow + 9, narrow + 16, face, false, start));
                    }
                }
            }
        }
        strips.sort(Strip.ORDER);
        return strips;
    }
}
