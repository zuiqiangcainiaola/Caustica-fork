package dev.comfyfluffy.caustica.rt.terrain;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class VoxyLodTileTest {
    @Test void towerWindowCellsHaveDistinctIntermediateOwnersInOnePublishedSection() {
        // Actual pane section from 1c21512 frames 1055/1056.
        int sx = -27658 >> 4, sy = 152 >> 4, sz = 36323 >> 4;
        int start = VoxyFineHandoff.startBlocks(8);
        var states = new java.util.HashSet<Integer>();
        for (int eyeZ = 36440; eyeZ <= 36530; eyeZ++) {
            int count = 0;
            for (int x = sx << 4; x < (sx + 1) << 4; x += 4) {
                for (int y = sy << 4; y < (sy + 1) << 4; y += 4) {
                    if (VoxyFineHandoff.owns(x, y, 36323, -27680.5, eyeZ, start)) count++;
                }
            }
            states.add(count);
            if (count > 0) assertTrue(VoxyFineHandoff.retain(sx, sz, -27681, eyeZ, 8));
        }
        assertTrue(states.contains(0));
        assertTrue(states.contains(16));
        assertTrue(states.size() >= 8);
        assertTrue(VoxyFineHandoff.owns(-27658, 152, 36323, -27680.5, 36530, 0));
    }

    @Test void steadyRecordedGeometryOnlyNeedsTraceableBucketsAtTheFineMacroBoundary() {
        int start = VoxyFineHandoff.startBlocks(8);
        int sx = -27658 >> 4, sz = 36323 >> 4;
        int x = (sx << 4) + 8, z = (sz << 4) + 8;
        assertFalse(VoxyFineHandoff.needsMixedLayout(sx, sz, x, z + 127, start, true));
        assertFalse(VoxyFineHandoff.needsMixedLayout(sx, sz, x, z + 131, start, false));
        assertTrue(VoxyFineHandoff.needsMixedLayout(sx, sz, x, z + 128, start, true));
        assertTrue(VoxyFineHandoff.needsMixedLayout(sx, sz, x, z + 132, start, false));
        assertTrue(VoxyFineHandoff.needsMixedLayout(sx, sz, x, z + 191, start, true));
        // The returning player can request a new fine section one block before the render eye.
        assertTrue(VoxyFineHandoff.needsMixedLayout(sx, sz, x, z + 192, start, false));
        assertTrue(VoxyFineHandoff.retain(sx, sz, x, z + 191, 8));
        assertFalse(VoxyFineHandoff.retain(sx, sz, x, z + 192, 8));
        assertFalse(VoxyFineHandoff.needsMixedLayout(sx, sz, x, z + 160, 0, true));
    }

    @Test void aCompletelyMacroOwnedFineModelIsOmittedUntilTheEyeReturnsOrTheMacroDisappears() {
        int x = -27658 & ~15, y = 152 & ~15, z = 36323 & ~15;
        int start = VoxyFineHandoff.startBlocks(8);
        var table = new RtSectionTable();
        var empty = new float[0];
        var fine = new RtSectionTable.SectionGeom(1, null, null, null,
                new int[]{VoxyFineHandoff.RECORDED, 0, 0, 0}, x, y, z, empty, true);
        var macro = new RtSectionTable.SectionGeom(Long.MIN_VALUE, null, null, null,
                new int[4], x & ~63, y & ~63, z & ~63, empty);
        fine.handoffStart = start;
        var fineInstance = new dev.comfyfluffy.caustica.rt.accel.RtAccel.Instance(new float[12], 1, 0);
        var macroInstance = new dev.comfyfluffy.caustica.rt.accel.RtAccel.Instance(new float[12], 2, 1);
        table.slots.add(fine);
        table.slots.add(macro);
        table.instanceList.add(fineInstance);
        table.instanceList.add(macroInstance);
        table.instances = table.instanceList;

        int farZ = z + 8 + start + 35 + 7;
        assertEquals(java.util.List.of(macroInstance), table.traceableInstances(x + 8, farZ));
        assertEquals(2, table.instanceList.size());
        for (int dy = 0; dy < 16; dy += 4) {
            for (int dz = 0; dz < 16; dz += 4) {
                for (int dx = 0; dx < 16; dx += 4) {
                    assertFalse(VoxyFineHandoff.owns(x + dx, y + dy, z + dz, x + 8, farZ, start));
                }
            }
        }
        assertEquals(java.util.List.of(fineInstance, macroInstance), table.traceableInstances(x + 8, farZ - 1));
        fine.handoffStart = 0;
        assertEquals(java.util.List.of(fineInstance, macroInstance), table.traceableInstances(x + 8, farZ));
    }

    @Test void recordedModelKeepsItsRealMaterialsAndRestoresRayBucketBehavior() {
        float[] material = new float[4 * 12];
        for (int i = 0; i < 4; i++) material[i * 12 + 9] = Float.intBitsToFloat(2);
        var mesh = new RtTerrainMesher.PackedSection(new float[9], new int[12], new float[24],
                material, new int[]{1, 1, 1, 1}, new int[]{0, 1, 2, 3}, new float[0]);
        var result = VoxyFineHandoff.recorded(new RtTerrainMesher.CpuSection(mesh, null)).packed();
        assertSame(mesh.positions(), result.positions());
        assertSame(mesh.indices(), result.indices());
        assertSame(mesh.uvs(), result.uvs());
        assertArrayEquals(new int[]{0, 4, 0, 0}, result.bucketTris());
        assertArrayEquals(new int[]{VoxyFineHandoff.RECORDED, 0, 0, 0}, result.triBase());
        for (int i = 0; i < 4; i++)
            assertEquals(2 | (i << VoxyFineHandoff.BUCKET_SHIFT), Float.floatToRawIntBits(result.material()[i * 12 + 9]));
    }

    @Test void onlyEmittersFromCurrentlyOwnedTowerCellsReachTheLightSampler() {
        int stride = RtLightHierarchy.SOURCE_FLOATS_PER_LIGHT;
        float[] originals = new float[2 * stride];
        originals[0] = 2;
        originals[1] = 2;
        originals[2] = 2;
        originals[stride] = 14;
        originals[stride + 1] = 14;
        originals[stride + 2] = 2;
        var lights = new VoxyFineHandoff.LightCells(originals);
        int x = -27658 & ~15, y = 152 & ~15, z = 36323 & ~15;
        boolean sawOne = false;
        for (int eyeZ = z + 100; eyeZ < z + 210; eyeZ++) {
            lights.update(x, y, z, -27681, eyeZ, 144);
            int expected = 0;
            if (VoxyFineHandoff.owns(x+2, y+2, z+2, -27681, eyeZ, 144)) expected++;
            if (VoxyFineHandoff.owns(x+14, y+14, z+2, -27681, eyeZ, 144)) expected++;
            assertEquals(expected * stride, lights.records.length);
            sawOne |= expected == 1;
        }
        assertTrue(sawOne);
        assertTrue(lights.update(x, y, z, -27681, z+210, 0));
        assertSame(originals, lights.records);
    }

    @Test void limitedDispatchCapacityServesDeparturesAndReturningFineCoverage() {
        assertEquals(1, RtTerrain.reextractShare(2, true));
        assertEquals(2, RtTerrain.reextractShare(5, false));
        assertEquals(0, RtTerrain.reextractShare(1, true));
        assertEquals(1, RtTerrain.reextractShare(1, false));
    }

    @Test void towerWindowOutranksAnEquidistantOffscreenSectionDuringDeparture() {
        var eye = new net.minecraft.world.phys.Vec3(-27680.5, 123.62, 36464.24);
        var pane = new net.minecraft.world.phys.Vec3(-27656, 152, 36328);
        var direction = pane.subtract(eye).normalize();
        var view = new RtTerrain.ViewRank(eye, direction.x, direction.y, direction.z);
        long target = RtTerrain.sectionKey(-27658 >> 4, 152 >> 4, 36323 >> 4);
        long behind = RtTerrain.sectionKey(-27658 >> 4, 152 >> 4, 36600 >> 4);
        assertTrue(view.rank(target, 8) < view.rank(behind, 8));
    }

    @Test void adjacentWindowBaysDoNotLoseTheSameSolidChildInLockstep() {
        int occupied = 0xffdddddd;
        var thresholds = new java.util.HashSet<Integer>();
        for (int parentY = 14; parentY < 22; parentY++) {
            int y = parentY * 2;
            int threshold = 1;
            while (VoxyLodTile.blendCells(occupied, 0, threshold, -6914, y, 9079) != 0) threshold++;
            thresholds.add(threshold);
            for (int step = 0; step <= 8; step++) {
                int removed = 0;
                for (int child = 0; child < 8; child++) {
                    if (VoxyLodTile.blendCells(occupied, 0, step * 32,
                            -6914 + (child & 1), y + (child >> 2), 9078 + ((child >> 1) & 1)) == 0) removed++;
                }
                assertEquals(step, removed);
            }
        }
        assertTrue(thresholds.size() >= 4);
    }

    @Test void thePublishedTowerTransitionIncludesTheSkippedWindowShape() {
        // Actual immutable plans from 19a8166 frames 730 and 731.
        var before = new VoxyLodTile(3, 10180631151120L, 0, 0, 0);
        var wanted = new VoxyLodTile(2, 9079975428624L, 0, 0, 0);
        var intermediate = wanted.nextFrom(before);
        int x = (-27656 & 63) & ~3, z = (36316 & 63) & ~3;
        assertEquals(452, before.blend(x, z));
        assertEquals(373, wanted.blend(x, z));
        assertTrue(intermediate.blend(x, z) < before.blend(x, z));
        assertTrue(intermediate.blend(x, z) > wanted.blend(x, z));
        assertTrue(wanted.nextFrom(intermediate).sameMesh(wanted));
    }

    @Test void movingTheClipCanRetainTheSampledMeshAcrossANominalLevelBoundary() {
        var original = VoxyLodTile.select(320, 0, 0, 0, 2048);
        var moved = original.moveClip(320, 0, -32, 0, 2048);
        assertNotEquals(original.lod(), moved.lod());
        assertTrue(original.sameMesh(moved));
        assertEquals(moved, VoxyLodTile.select(320, 0, -32, 0, 2048, 0, 0));
        assertFalse(moved.sameMesh(VoxyLodTile.select(320, 0, -32, 0, 2048)));

        var edge = VoxyLodTile.select(256, 192, 0, 0, 336);
        var shifted = edge.moveClip(256, 192, 16, 0, 336);
        assertFalse(edge.sameMesh(shifted));
        assertEquals(shifted, VoxyLodTile.select(256, 192, 16, 0, 336, 0, 0));
    }

    @Test void settingControlsTheCircleIncludingItsPartialEdgeTiles() {
        assertNull(VoxyLodTile.select(384,0,0,0,320));
        var edge = VoxyLodTile.select(256,192,0,0,336);
        assertNotNull(edge);
        assertTrue(edge.contains(258,194));
        assertFalse(edge.contains(318,254));
        assertNotNull(VoxyLodTile.select(32000,0,0,0,32768));
        assertNull(VoxyLodTile.select(24576,24576,0,0,32768));
    }

    @Test void distantTilesChangeLevelAndShareTheirNeighborSamplingRate() {
        assertEquals(1,VoxyLodTile.select(0,0,0,0,32768).lod());
        var inner = VoxyLodTile.select(320,0,0,0,32768);
        var outer = VoxyLodTile.select(384,0,0,0,32768);
        assertEquals(2,inner.lod());
        assertEquals(3,outer.lod());
        for (int x = -8; x <= 8; x += 2) {
            for (int z = 0; z <= 64; z += 4) {
                assertEquals(inner.blend(64+x,z), outer.blend(x,z));
            }
        }
        assertEquals(2,outer.gridLod());
        assertEquals(4,VoxyLodTile.select(-1024,0,0,0,32768).lod());
    }

    @Test void theSameFeatureHasIntermediateSamplesAcrossEveryRecordedBoundary() {
        for (int edge : new int[]{192,384,768}) {
            int previous = -1, distinct = 0;
            for (int cameraX = edge - 108; cameraX <= edge + 108; cameraX += 4) {
                var plan = VoxyLodTile.select(-64,-64,cameraX-32,-32,2048);
                int blend = plan.blend(32,32);
                assertTrue(blend >= previous);
                if (blend != previous) distinct++;
                previous = blend;
            }
            assertTrue(distinct >= 9);
        }
    }

    @Test void intermediateMaterialAndShapeUseTheSameWorldAlignedChildOnReturn() {
        assertEquals(0xff808080,VoxyLodTile.blendCells(0xff000000,0xffffffff,128,0,0,0));
        int water = VoxySurface.water(0x3f76e4,8);
        assertEquals(water,VoxyLodTile.blendCells(water,water,128,1,0,1));
        int changed = 0;
        for (int x = -2; x < 0; x++) for (int y = -2; y < 0; y++) for (int z = -2; z < 0; z++) {
            int result = VoxyLodTile.blendCells(water,0xff707070,128,x,y,z);
            assertTrue(result == water || result == 0xff707070);
            if (result != water) changed++;
        }
        assertEquals(4,changed);
    }

    @Test void macroKeysAndCoverageDistinguishAll64FineSectionsBelowZero() {
        long all = 0;
        for (int y=-4; y<0; y++)
            for (int z=-4; z<0; z++)
                for (int x=-4; x<0; x++) {
                    assertTrue(RtTerrain.sectionKey(x,y,z) >= 0);
                    assertEquals(VoxyLodTile.key(-4,-4,-4),VoxyLodTile.key(x,y,z));
                    all |= 1L << VoxyLodTile.bit(x,y,z);
                }
        assertEquals(-1L,all);
    }

    @Test void coarseFacesUseBlockSpaceAndTheCoverageAwareBucket() {
        var mesh=VoxySurface.mesh(4,16,true,0,(x,y,z)->x==3 && y==0 && z==0 ? 0xffabcdef : 0);
        assertArrayEquals(new int[]{0,12,0,0},mesh.bucketTris());
        assertArrayEquals(new int[]{0,0,12,12},mesh.triBase());
        for (int i=0;i<mesh.positions().length;i+=3)
            assertTrue(mesh.positions()[i]==48 || mesh.positions()[i]==64);
    }
}
