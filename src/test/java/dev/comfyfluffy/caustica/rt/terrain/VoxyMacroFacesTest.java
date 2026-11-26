package dev.comfyfluffy.caustica.rt.terrain;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class VoxyMacroFacesTest {
    private static final int MAP_COLOR = 0xff678456;
    private static final int TINT = 0x4f7448;

    private static VoxyLodTile plan(int x, int z, int distance) {
        return VoxyLodTile.select(x, z, x + 32, z + 32 + distance, 4096);
    }

    private static long face(long state, int x, int y, int z, int axis, int sign) {
        return state == 0 ? -1L : (state << 32) | TINT;
    }

    @Test void frozenTowerFrontPicksTheFirstRecordedMaterialInEachProjectedColumn() {
        // Frozen OSHACRA, +Z face of the L3 gray concrete cell at (-27640,160,36328).
        // Four L1 rows of depth at y=166, front to back. W/G = white/gray concrete,
        // P = black stained glass pane, '.' = recorded air. At y=162 the rear layer also
        // records black wool (w), blue glazed terracotta (T) and black concrete (B).
        String[] depthRows = {"W...", "W.G.", "WPG.", "..GG"};
        String[] lowerRows = {"W...", "W.G.", "WBG.", "wTGB"};
        var plan = plan(-27648, 36288, 550);
        var faces = new VoxyMacroFaces(-27648, 128, 36288, 8, 4, plan, (lod, x, y, z) -> {
            assertEquals(1, lod);
            var rows = y == 166 ? depthRows : lowerRows;
            char state = rows[(36335 - z) / 2].charAt((x + 27640) / 2);
            return state == '.' ? 0 : state;
        }, VoxyMacroFacesTest::face);
        assertEquals(2, faces.pitch());
        for (int column = 0; column < 4; column++) {
            long sample = faces.sample(2, 1, 5, 8 + column * 2, 38, MAP_COLOR);
            assertEquals("WPGG".charAt(column), (sample >>> 32) - 1);
            assertEquals(0xff000000 | TINT, (int)sample);
        }
        // Opposite side of the same cell has a different first occupied row.
        assertEquals('B', (faces.sample(2, 1, 5, 10, 34, MAP_COLOR) >>> 32) - 1);
        assertEquals('T', (faces.sample(2, -1, 5, 10, 34, MAP_COLOR) >>> 32) - 1);
    }

    @Test void usesAvailableRecordsWithoutProjectingUnrelatedCoarserSolidsOverKnownAir() {
        var lodFour = plan(0, 0, 1400);
        for (int onlyLevel = 0; onlyLevel <= 4; onlyLevel++) {
            int level = onlyLevel;
            var faces = new VoxyMacroFaces(0, 0, 0, 16, 4, lodFour,
                    (lod, x, y, z) -> lod == level ? 47L : -1L, VoxyMacroFacesTest::face);
            assertEquals(47, (faces.sample(1, 1, 0, 0, 0, MAP_COLOR) >>> 32) - 1);
        }
        var knownAir = new VoxyMacroFaces(0, 0, 0, 2, 4, plan(0, 0, 0),
                (lod, x, y, z) -> lod > 1 ? 47 : 0, VoxyMacroFacesTest::face);
        assertEquals(Integer.toUnsignedLong(MAP_COLOR), knownAir.sample(1, 1, 0, 0, 0, MAP_COLOR));
    }

    @Test void surfaceDetailUsesTheLocalPhaseAsTheTileGridChanges() {
        // The L2/L3 boundary is inside the tile. The same world face may be tessellated
        // at a different grid spacing when another part of the tile changes ownership.
        var plan = plan(0, 0, 384);
        int[] samples = new int[2];
        for (int grid : new int[]{4, 8}) {
            var faces = new VoxyMacroFaces(0, 0, 0, grid, 4, plan,
                    (lod, x, y, z) -> 10 + lod, VoxyMacroFacesTest::face);
            int coarse = 0;
            for (int y = 24; y < 40; y += 2) {
                for (int z = 24; z < 40; z += 2) {
                    int id = (int)(faces.sample(0, 1, 32 / grid - 1, y, z, MAP_COLOR) >>> 32) - 1;
                    assertTrue(id == 10 || id == 11);
                    if (id == 11) coarse++;
                }
            }
            samples[grid / 4 - 1] = coarse;
        }
        assertTrue(samples[0] > 0 && samples[0] < 64);
        assertEquals(samples[0], samples[1]);
    }

    @Test void packsTheRecordedWindowAndWallOnTheSameCoarsePlane() {
        // Same frozen tower face, ordered in increasing y and x, after looking through
        // exterior air. The four symbols stand for the four distinct recorded materials.
        String[] rows = {"WBGW", "WBGB", "WPGW", "WPGG"};
        var faces = new VoxyMacroFaces(-27640, 160, 36328, 8, 4, plan(-27640, 36328, 550),
                (lod, x, y, z) -> rows[(y - 160) / 2].charAt((x + 27640) / 2),
                VoxyMacroFacesTest::face);
        // Only the +Z face is exposed.
        var mesh = VoxySurface.mesh(1, 8, true, 57, (x, y, z) -> z > 0 ? 0 : MAP_COLOR, faces);
        assertEquals(16, mesh.indices().length / 3);
        int[][] coverage = new int[4][4];
        for (int tri = 0; tri < mesh.indices().length / 3; tri += 2) {
            int lo = 3 * mesh.indices()[tri * 3], hi = 3 * mesh.indices()[tri * 3 + 2];
            float[] pos = mesh.positions();
            assertEquals(8f, pos[lo + 2]);
            assertEquals(8f, pos[hi + 2]);
            int id = Float.floatToRawIntBits(mesh.material()[12 * tri + 8]);
            for (int y = (int)pos[lo + 1] / 2; y < pos[hi + 1] / 2; y++)
                for (int x = (int)pos[lo] / 2; x < pos[hi] / 2; x++) {
                    assertEquals(rows[y].charAt(x), id);
                    coverage[y][x]++;
                }
        }
        for (int[] row : coverage) assertArrayEquals(new int[]{1, 1, 1, 1}, row);
    }

    @Test void preservesWaterAndMergesUniformFaceMaterialsAcrossGeometryCells() {
        int water = VoxySurface.water(0x3f76e4, 17);
        var faces = new VoxyMacroFaces(0, 0, 0, 4, 4, plan(0, 0, 275),
                (lod, x, y, z) -> 1, (voxel, x, y, z, axis, sign) ->
                ((long)(2 * axis + (sign > 0 ? 1 : 0)) << 32) | TINT);
        var packed = VoxySurface.mesh(2, 4, true, 57, (x, y, z) -> {
            if (x < 0 || x >= 2 || z != 0) return 0;
            return y == 0 ? MAP_COLOR + x : y == 1 ? water : 0;
        }, faces);
        int[] solidTris = new int[6];
        int waterTops = 0;
        assertEquals(1, packed.uvs().length);
        record Position(float x, float y, float z) {}
        var positions = packed.positions();
        var unique = new java.util.HashSet<Position>();
        for (int i = 0; i < positions.length; i += 3)
            assertTrue(unique.add(new Position(positions[i], positions[i + 1], positions[i + 2])));
        assertTrue(positions.length / 3 < packed.indices().length / 6 * 4);

        var mat = packed.material();
        for (int tri = 0; tri < packed.indices().length / 3; tri++) {
            int i = 12 * tri;
            int flags = Float.floatToRawIntBits(mat[i + 9]);
            int id = Float.floatToRawIntBits(mat[i + 8]);
            if (flags == (4 | 8 | 16)) {
                assertEquals(57, id);
                if (mat[i + 1] == 1) {
                    waterTops++;
                    assertEquals(4 + 17 / 9f, packed.positions()[3 * packed.indices()[tri * 3] + 1], 1e-5);
                }
            } else {
                assertEquals(4 | 16 | 32, flags);
                assertEquals(0x4f / 255f, mat[i + 4]);
                assertEquals((id % 2 == 0 ? -1 : 1), mat[i + id / 2]);
                solidTris[id]++;
            }
        }
        assertArrayEquals(new int[]{2, 2, 2, 2, 2, 2}, solidTris);
        assertEquals(2, waterTops);
    }
}
