package test;

import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.List;
import java.util.Map;
import me.cortex.voxy.common.config.section.SectionStorage;
import me.cortex.voxy.common.world.WorldEngine;
import me.cortex.voxy.commonImpl.VoxyInstance;
import me.cortex.voxy.commonImpl.WorldIdentifier;
import sun.misc.Unsafe;

public final class AbiCheck {
    private static final String RT = "dev.comfyfluffy.caustica.rt.terrain.";

    // The actual VoxyWorldTerrain method must reach this dependency without a game,
    // Minecraft world, or Voxy worker pool. Its null result represents absent storage.
    private static final class NoStorage extends VoxyInstance {
        private boolean called;
        @Override protected SectionStorage createStorage(WorldIdentifier id) {
            throw new AssertionError("unexpected storage creation");
        }
        @Override public WorldEngine getOrCreate(WorldIdentifier id, boolean acquire) {
            if (!acquire) throw new AssertionError("unexpected acquire flag");
            called = true;
            return null;
        }
    }

    public static void main(String[] args) throws Exception {
        Field unsafeField = Unsafe.class.getDeclaredField("theUnsafe");
        unsafeField.setAccessible(true);
        Unsafe unsafe = (Unsafe) unsafeField.get(null);
        Class<?> adapter = Class.forName(RT + "VoxyWorldTerrain");
        Class<?> planType = Class.forName(RT + "VoxyLodTile");
        Class<?> registryType = Class.forName("dev.comfyfluffy.caustica.rt.material.RtMaterialRegistry");
        Class<?> snapshotType = Class.forName(registryType.getName() + "$Snapshot");
        Object terrain = unsafe.allocateInstance(adapter);
        Object plan = unsafe.allocateInstance(planType);
        NoStorage storage = (NoStorage) unsafe.allocateInstance(NoStorage.class);
        set(adapter, terrain, "instance", storage);
        Field instance = registryType.getDeclaredField("INSTANCE");
        instance.setAccessible(true);
        Object registry = instance.get(null);
        Constructor<?> snapshotCtor = snapshotType.getDeclaredConstructors()[0];
        snapshotCtor.setAccessible(true);
        Object snapshot = snapshotCtor.newInstance(1L, Map.of(), new int[0], 73, 74, List.of(), List.of(), List.of());
        set(registryType, registry, "snapshot", snapshot);
        Object faces = null;
        if (args[0].equals("face-materials")) {
            Class<?> type = Class.forName(RT + "VoxyFaceMaterials");
            Constructor<?> ctor = type.getDeclaredConstructors()[0];
            ctor.setAccessible(true);
            faces = ctor.newInstance(null, null, snapshot);
        }
        Object cpu = Owner.meshTile(terrain, -1716, 0, 2268, plan, registry, faces);
        if (!storage.called || Owner.invoke(cpu, "packed", new Class<?>[0]) != null) {
            throw new AssertionError("product meshTile did not return the expected empty-storage record");
        }

        // The taller triangle's bounding box covers the point but the triangle does not.
        float[] p = {0, 63, 0, 1, 63, 0, 0, 63, 1, 0, 62.8889f, 0, 1, 62.8889f, 1, 0, 62.8889f, 1};
        int[] triangles = {0, 1, 2, 3, 4, 5};
        float[] material = new float[24];
        material[1] = material[13] = 1;
        if (Owner.top(p, triangles, material, .25, .875) != 1
                || Owner.top(p, triangles, material, .25, .25) != 0
                || Owner.top(p, triangles, material, .5, .5) != 0
                || Owner.top(p, triangles, material, 1.5, .5) != -1) {
            throw new AssertionError("surface triangle selection differs");
        }
        System.out.println("PASS " + args[0] + " ABI actual meshTile reached the storage boundary; triangle tests passed");
    }

    private static void set(Class<?> type, Object target, String field, Object value) throws Exception {
        Field f = type.getDeclaredField(field);
        f.setAccessible(true);
        f.set(target, value);
    }
}
