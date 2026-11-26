package dev.comfyfluffy.caustica.rt.terrain;

import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import org.junit.jupiter.api.Test;

import java.util.TreeMap;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

final class RtTerrainLightChangeTest {
    @Test
    void evictedLightLeavesTheHierarchyWhenItsPublishedSlotIsFreed() {
        var table = new RtSectionTable();
        var lights = new TreeMap<Integer, RtLightHierarchy.SectionInput>();
        var resident = new Long2ObjectOpenHashMap<RtSectionTable.SectionGeom>();
        var published = new LongOpenHashSet();
        var section = new RtSectionTable.SectionGeom(17L, null, null, null, new int[4],
                0, 0, 0, new float[]{1f});
        section.slot = table.allocateSlot();
        table.slots.set(section.slot, section);
        published.add(section.key);
        lights.put(section.slot, new RtLightHierarchy.SectionInput(section.slot, 0, 0, 0, section.lights));

        // removeDesiredSection has already removed this key from resident.
        assertTrue(table.removePublished(resident, published, lights, section));
        assertTrue(lights.isEmpty());
        assertFalse(published.contains(section.key));
        assertFalse(table.removePublished(resident, published, lights, section));
    }

    @Test
    void treatsMissingAndEmptyLightListsAsEquivalent() {
        assertTrue(RtTerrain.sameLightRecords(null, null));
        assertTrue(RtTerrain.sameLightRecords(null, new float[0]));
        assertTrue(RtTerrain.sameLightRecords(new float[0], null));
    }

    @Test
    void acceptsBitIdenticalReextractionAndRejectsActualChanges() {
        float[] original = {1f, 2f, 3f, 4f};
        assertTrue(RtTerrain.sameLightRecords(original, original.clone()));
        assertFalse(RtTerrain.sameLightRecords(original, new float[]{1f, 2f, 3f, 5f}));
        assertFalse(RtTerrain.sameLightRecords(original, null));
        assertFalse(RtTerrain.sameLightRecords(null, original));
    }
}
