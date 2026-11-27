package dev.comfyfluffy.caustica.rt.terrain;

import org.junit.jupiter.api.Test;
import java.util.HashSet;
import java.util.Set;
import static org.junit.jupiter.api.Assertions.*;

class VoxyMacroShapeTest {
    private static final int SOLID = 0xff789abc;
    private static final String[][] ROOF = {
            {"....", "....", ".II.", ".II."},
            {"....", "....", ".WWW", ".WWW"},
            {"..C.", "..C.", ".BBR", "CBBB"},
            {"....", "....", "....", "...."}
    };

    private static int roof(int x, int y, int z) {
        if ((x | y | z) < 0 || x >= 4 || y >= 4 || z >= 4) return 0;
        int c = ROOF[y][z].charAt(x);
        return c == '.' ? 0 : c;
    }

    private static VoxyLodTile stable(int lod) {
        long phases = 0;
        for (int i = 0; i < 9; i++) phases |= (long)((lod - 1) * 8) << (5 * i);
        return new VoxyLodTile(lod, phases, 0, 0, 0);
    }

    private record Face(int axis, int sign, int plane, int u, int v, int material) {}

    @Test void windowSectionBitsFollowVoxyPageOrderAcrossNegativeWorldCoordinates() {
        long mask = 0;
        for (int y = 0; y < 32; y += 8) for (int z = 0; z < 32; z += 8) for (int x = 0; x < 32; x += 8) {
            int i = x | z << 5 | y << 10;
            long bit = VoxyWorldTerrain.paneSectionBit(i, i >> 10, i >> 5);
            assertEquals(bit, VoxyWorldTerrain.paneSectionBit(x - 32 + 7, y + 32 + 7, z - 64 + 7));
            assertEquals(0, mask & bit);
            mask |= bit;
        }
        assertEquals(-1L, mask);
    }

    @Test void recordedPanePreservesAnOpeningOneParentBehindTheBalcony() {
        var plan = stable(2);
        // x=4..7 is a surrounded L2 parent, x=8..11 borders exterior air. One
        // L1 child in the recess is recorded air. The L0 row still has a jamb at x=4.
        VoxyMacroShape.Cells cells = (l, x, y, z) -> x >= 12 || (l == 1 && x >= 4 && x < 6) ? 0 : SOLID;
        VoxyMacroFaces.Voxels raw = (l, x, y, z) -> l == 1 ? (x == 8 ? 7L : 1L)
                : x == 5 ? 0L : 1L;
        var windows = new VoxyMacroShape(0, 0, 0, 4, 1, plan, cells, raw, v -> v == 0, (x, y, z) -> true);
        long bits = windows.occupied(1, 0, 0, -1L);
        assertFalse(windows.canSkipInterior(1, 0, 0));
        assertEquals(0xddddddddddddddddL, bits);
        var plain = new VoxyMacroShape(0, 0, 0, 4, 1, plan, cells, raw, v -> v == 0, (x, y, z) -> false);
        assertEquals(-1L, plain.occupied(1, 0, 0, -1L));
        var missing = new VoxyMacroShape(0, 0, 0, 4, 1, plan, cells,
                (l, x, y, z) -> l == 0 ? -1L : raw.get(l, x, y, z), v -> v == 0, (x, y, z) -> true);
        assertEquals(-1L, missing.occupied(1, 0, 0, -1L));
    }

    @Test void roofPaneUsesItsThinFacesAndPreservesTheAdjoiningSolid() {
        long glass = 1L << 27, post = 2L << 27, cap = 3L << 27;
        int[] projected = {10, 10, 10, 10, 10, 10};
        int[] dielectric = {20, 20, 20, 20, 20, 20};
        var pane = new VoxyFaceMaterials.Pane(2, projected, dielectric);
        var records = new VoxyMacroPanes.Records() {
            public long get(int lod, int x, int y, int z) {
                if (z != 10) return 0;
                if (x == 10 && y == 10) return glass;
                if (x == 11 && y == 10) return post;
                return x == 10 && y == 11 ? cap : 0;
            }

            public long face(long voxel, int x, int y, int z, int axis, int sign) {
                return voxel == 0 ? -1L : ((9L + (voxel >> 27)) << 32) | 0xffffffL;
            }

            public VoxyFaceMaterials.Pane roofPane(long voxel) { return voxel == glass ? pane : null; }
            public boolean isAir(long voxel) { return voxel == 0; }
            public boolean dry(long voxel) { return true; }
            public boolean thinRoofCap(long voxel) { return voxel == cap; }
        };
        var plan = stable(1);
        VoxyMacroShape.Cells cells = (level, x, y, z) -> (x >> 1) == 5 && (y >> 1) == 5 && (z >> 1) == 5 ? SOLID : 0;
        var faces = new VoxyMacroFaces(0, 0, 0, 2, 4, plan, records, records);
        var shape = new VoxyMacroShape(0, 0, 0, 2, 1, plan, cells, records, v -> v == 0);
        var panes = new VoxyMacroPanes(0, 0, 0, records, (x, y, z) -> x == 0 && y == 0 && z == 0);
        var mesh = VoxySurface.mesh(32, 2, true, 0, (x, y, z) -> cells.get(1, x * 2, y * 2, z * 2),
                faces, shape, panes);
        int broadFaces = 0, postStrips = 0;
        for (int t = 0; t < mesh.indices().length / 3; t++) {
            int material = Float.floatToRawIntBits(mesh.material()[12 * t + 8]);
            int flags = Float.floatToRawIntBits(mesh.material()[12 * t + 9]);
            float signZ = mesh.material()[12 * t + 2], signX = mesh.material()[12 * t];
            if ((flags & 256) != 0 && signZ != 0) {
                broadFaces++;
                assertEquals(20, material);
                for (int vertex = 0; vertex < 3; vertex++) {
                    int p = 3 * mesh.indices()[3 * t + vertex];
                    assertEquals(10.5f + signZ / 16, mesh.positions()[p + 2]);
                }
            }
            if (material == 11 && signX < 0) {
                postStrips++;
                assertEquals(0, flags & 256);
                float min = Float.POSITIVE_INFINITY, max = Float.NEGATIVE_INFINITY;
                for (int vertex = 0; vertex < 3; vertex++) {
                    int p = 3 * mesh.indices()[3 * t + vertex];
                    assertEquals(11f, mesh.positions()[p]);
                    min = Math.min(min, mesh.positions()[p + 2]);
                    max = Math.max(max, mesh.positions()[p + 2]);
                }
                assertTrue(max <= 10 + 7f / 16 || min >= 10 + 9f / 16);
            }
        }
        assertEquals(4, broadFaces);
        assertEquals(4, postStrips);
    }

    @Test void frozenL4RoofEmitsItsRecordedL2BoundaryInAllSixDirections() {
        // Cropped cell (-27888,176,36320). I/W/C/B/R are trapdoor, white concrete,
        // white carpet, light blue concrete and redstone wall torch. Each entry is 4³ blocks.
        var plan = stable(4);
        VoxyMacroFaces.Voxels raw = (l, x, y, z) -> roof((x + 27888) >> 2, (y - 176) >> 2, (z - 36320) >> 2);
        var materials = new VoxyMacroFaces(-27888, 176, 36320, 16, 4, plan, raw,
                (r, x, y, z, axis, sign) -> r == 0 ? -1L : (r << 32) | 0xffffff);
        var shape = new VoxyMacroShape(-27888, 176, 36320, 16, 4, plan,
                (l, x, y, z) -> (x & -16) == -27888 && (y & -16) == 176 && (z & -16) == 36320 ? SOLID : 0,
                raw, v -> v == 0);
        var mesh = VoxySurface.mesh(1, 16, true, 0,
                (x, y, z) -> (x | y | z) == 0 ? SOLID : 0, materials, shape);
        Set<Face> expected = new HashSet<>(), actual = new HashSet<>();
        for (int axis = 0; axis < 3; axis++)
            for (int sign : new int[]{-1, 1})
                for (int y = 0; y < 4; y++)
                    for (int z = 0; z < 4; z++)
                        for (int x = 0; x < 4; x++) {
                            int c = roof(x, y, z);
                            if (c == 0 || roof(axis == 0 ? x + sign : x, axis == 1 ? y + sign : y, axis == 2 ? z + sign : z) != 0) continue;
                            int[] pos = {x, y, z};
                            expected.add(new Face(axis, sign, pos[axis] + (sign > 0 ? 1 : 0),
                                    pos[(axis + 1) % 3], pos[(axis + 2) % 3], c));
                        }
        for (int tri = 0; tri < mesh.indices().length / 3; tri += 2) {
            int f = 12 * tri, lo = 3 * mesh.indices()[3 * tri], hi = 3 * mesh.indices()[3 * tri + 2];
            var pos = mesh.positions();
            int axis = mesh.material()[f] != 0 ? 0 : mesh.material()[f + 1] != 0 ? 1 : 2;
            int sign = (int)mesh.material()[f + axis], u = (axis + 1) % 3, v = (axis + 2) % 3;
            assertEquals(4 | 16 | 32, Float.floatToRawIntBits(mesh.material()[f + 9]));
            for (int sv = (int)pos[lo + v] / 4; sv < pos[hi + v] / 4; sv++)
                for (int su = (int)pos[lo + u] / 4; su < pos[hi + u] / 4; su++)
                    assertTrue(actual.add(new Face(axis, sign, (int)pos[lo + axis] / 4, su, sv,
                            Float.floatToRawIntBits(mesh.material()[f + 8]))));
        }
        assertEquals(expected, actual);
    }

    @Test void knownAirCarvesButMissingChildrenAndTheSelectedWaterContactStaySolid() {
        VoxyMacroShape.Cells dry = (l, x, y, z) -> (x | y | z) >> 4 == 0 ? SOLID : 0;
        var partial = new VoxyMacroShape(0, 0, 0, 16, 4, stable(4), dry,
                (l, x, y, z) -> l == 0 && x < 4 && y < 4 && z < 4 ? 0L : -1L, v -> v == 0);
        assertEquals(~1L, partial.occupied(0, 0, 0, -1L));
        var wet = new VoxyMacroShape(0, 0, 0, 16, 4, stable(4),
                (l, x, y, z) -> x == 16 ? VoxySurface.water(0x3f76e4, 8) : dry.get(l, x, y, z),
                (l, x, y, z) -> { throw new AssertionError("wet parent sampled"); }, v -> v == 0);
        assertEquals(-1L, wet.occupied(0, 0, 0, -1L));
    }

    @Test void cachedColumnsUseTheAlignedPhaseAndClipAcrossTheWholeHalo() {
        int ox = -28928, oz = 36416;
        for (int distance : new int[]{160, 225, 380, 765, 1040}) {
            var plan = VoxyLodTile.select(ox, oz, ox + distance, oz + 32, distance + 8);
            int grid = 1 << plan.gridLod();
            var shape = new VoxyMacroShape(ox, 0, oz, grid, Math.max(1, grid / 4), plan,
                    (l, x, y, z) -> 0, (l, x, y, z) -> 0L, v -> true);
            for (int z = -1; z <= 64 / grid; z++) {
                for (int x = -1; x <= 64 / grid; x++) {
                    int dx = x * grid, dz = z * grid;
                    int align = 1 << (1 + (plan.blend(dx, dz) >> 8));
                    int expected = plan.contains(ox + dx + grid / 2, oz + dz + grid / 2)
                            ? plan.blend(dx & -align, dz & -align) : -1;
                    assertEquals(expected, shape.phase(x, z));
                }
            }
        }
    }

    @Test void differentGridPitchesCullTheSharedRefinedSolidAtTheTileSeam() {
        VoxyMacroShape.Cells parents = (l, x, y, z) -> x >= 56 && x < 72 && y >= 0 && y < 8 && z >= 0 && z < 8 ? SOLID : 0;
        VoxyMacroFaces.Voxels raw = (l, x, y, z) -> y >= 0 && y < 4 && z >= 0 && z < 4 ? 7 : 0;
        for (int ox : new int[]{0, 64}) {
            var stable = stable(3);
            var plan = ox == 0 ? new VoxyLodTile(3, (stable.phases() & ~31L) | 8L, 0, 0, 0) : stable;
            int grid = 1 << plan.gridLod();
            assertEquals(ox == 0 ? 4 : 8, grid);
            var faces = new VoxyMacroFaces(ox, 0, 0, grid, 4, plan, raw, (r, x, y, z, a, s) -> r << 32);
            var shape = new VoxyMacroShape(ox, 0, 0, grid, faces.pitch(), plan, parents, raw, v -> v == 0);
            var mesh = VoxySurface.mesh(64 / grid, grid, true, 0,
                    (x, y, z) -> parents.get(3, ox + x * grid, y * grid, z * grid), faces, shape);
            int ends = 0;
            for (int tri = 0; tri < mesh.indices().length / 3; tri++) {
                if (mesh.material()[tri * 12] == 0) continue;
                int pos = 3 * mesh.indices()[tri * 3];
                assertEquals(ox == 0 ? 56f : 72f, mesh.positions()[pos] + ox);
                ends++;
            }
            assertEquals(2, ends);
        }
    }
}
