package test;

import java.lang.reflect.Method;
import java.util.Locale;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;

public final class Owner {
    private static final String TERRAIN = "dev.comfyfluffy.caustica.rt.terrain.";
    private static final String MATERIALS = "dev.comfyfluffy.caustica.rt.material.RtMaterialRegistry";

    static Object invoke(Object target, String name, Class<?>[] types, Object... args)
            throws ReflectiveOperationException {
        Method method = target.getClass().getDeclaredMethod(name, types);
        method.setAccessible(true);
        return method.invoke(target, args);
    }

    // Select the ABI using the product's class signature. Invocation errors must propagate.
    static Object meshTile(Object terrain, int sx, int sy, int sz, Object plan,
                           Object materialRegistry, Object faceMaterials)
            throws ReflectiveOperationException {
        Class<?> adapter = terrain.getClass();
        Method legacy;
        try {
            legacy = adapter.getDeclaredMethod("meshTile", int.class, int.class, int.class,
                    plan.getClass(), int.class);
        } catch (NoSuchMethodException currentAbi) {
            Class<?> faceType = Class.forName(TERRAIN + "VoxyFaceMaterials", false, adapter.getClassLoader());
            if (faceMaterials == null) {
                throw new IllegalStateException("Published macro tile has no material snapshot");
            }
            return invoke(terrain, "meshTile", new Class<?>[]{int.class, int.class, int.class,
                    plan.getClass(), faceType}, sx, sy, sz, plan, faceMaterials);
        }
        Object snapshot = invoke(materialRegistry, "requireSnapshot", new Class<?>[0]);
        int waterMaterial = (int) invoke(snapshot, "waterId", new Class<?>[0]);
        legacy.setAccessible(true);
        return legacy.invoke(terrain, sx, sy, sz, plan, waterMaterial);
    }

    static void surface(Minecraft ignored, String coordinates) throws Exception {
        String[] xyz = coordinates.split(" ");
        int x = Integer.parseInt(xyz[0]);
        int y = Integer.parseInt(xyz[1]);
        int z = Integer.parseInt(xyz[2]);
        Class<?> rt = Class.forName(TERRAIN + "RtTerrain");
        Object manager = Survey.field(null, rt, "INSTANCE");
        int sx = (x >> 4) & ~3;
        int sy = (y >> 4) & ~3;
        int sz = (z >> 4) & ~3;
        Method sectionKey = rt.getDeclaredMethod("sectionKey", int.class, int.class, int.class);
        sectionKey.setAccessible(true);
        long key = Long.MIN_VALUE | (long) sectionKey.invoke(null, sx, sy, sz);
        Map<?, ?> resident = (Map<?, ?>) Survey.field(manager, rt, "resident");
        Object terrain = Survey.field(manager, rt, "voxy");
        if (terrain == null || !resident.containsKey(key)) {
            System.out.println("P3 SURFACE " + coordinates + " unavailable=macro-not-resident");
            return;
        }
        Map<?, ?> plans;
        Object faceMaterials;
        String source;
        try {
            plans = (Map<?, ?>) Survey.field(manager, rt, "builtLodPlans");
            faceMaterials = Survey.field(manager, rt, "macroMaterials");
            source = "published-plan";
        } catch (NoSuchFieldException oldTerrain) {
            // The legacy renderer keeps the plan in lodTiles and has no baked face snapshot.
            plans = (Map<?, ?>) Survey.field(manager, rt, "lodTiles");
            faceMaterials = null;
            source = "legacy-plan";
        }
        Object plan = plans.get(key);
        if (plan == null) {
            System.out.println("P3 SURFACE " + coordinates + " unavailable=no-macro-plan");
            return;
        }
        Class<?> registryType = Class.forName(MATERIALS);
        Object registry = Survey.field(null, registryType, "INSTANCE");
        Object cpu = meshTile(terrain, sx, sy, sz, plan, registry, faceMaterials);
        Object packed = invoke(cpu, "packed", new Class<?>[0]);
        if (packed == null) {
            System.out.println("P3 SURFACE " + coordinates + " unavailable=no-macro-mesh");
            return;
        }
        float[] positions = (float[]) invoke(packed, "positions", new Class<?>[0]);
        float[] material = (float[]) invoke(packed, "material", new Class<?>[0]);
        int[] indices = (int[]) invoke(packed, "indices", new Class<?>[0]);
        int best = top(positions, indices, material, x + 0.5 - sx * 16, z + 0.5 - sz * 16);
        if (best < 0) {
            System.out.println("P3 SURFACE " + coordinates + " unavailable=no-upward-hit");
            return;
        }
        int lane = best * 12;
        int flags = Float.floatToRawIntBits(material[lane + 9]);
        int rgb = (Math.round(material[lane + 4] * 255) << 16)
                | (Math.round(material[lane + 5] * 255) << 8) | Math.round(material[lane + 6] * 255);
        System.out.printf(Locale.ROOT, "P3 SURFACE %s topY=%.4f flags=%d rgb=%06x %s source=%s mesh=macro%n",
                coordinates, height(positions, indices, best, x + 0.5 - sx * 16, z + 0.5 - sz * 16) + sy * 16,
                flags, rgb, plan, source);
    }

    static int top(float[] positions, int[] indices, float[] material, double x, double z) {
        int best = -1;
        double highest = Double.NEGATIVE_INFINITY;
        for (int triangle = 0; triangle < indices.length / 3; triangle++) {
            if (material[triangle * 12 + 1] <= 0) continue;
            double y = height(positions, indices, triangle, x, z);
            if (y > highest) {
                best = triangle;
                highest = y;
            }
        }
        return best;
    }

    private static double height(float[] p, int[] indices, int triangle, double x, double z) {
        int a = indices[3 * triangle] * 3;
        int b = indices[3 * triangle + 1] * 3;
        int c = indices[3 * triangle + 2] * 3;
        double bx = p[b] - p[a], bz = p[b + 2] - p[a + 2];
        double cx = p[c] - p[a], cz = p[c + 2] - p[a + 2];
        double det = bx * cz - bz * cx;
        if (det == 0) return Double.NEGATIVE_INFINITY;
        double dx = x - p[a], dz = z - p[a + 2];
        double u = (dx * cz - dz * cx) / det, v = (bx * dz - bz * dx) / det;
        if (u < 0 || v < 0 || u + v > 1) return Double.NEGATIVE_INFINITY;
        return p[a + 1] + u * (p[b + 1] - p[a + 1]) + v * (p[c + 1] - p[a + 1]);
    }

    static void log(Minecraft mc, String coordinates) throws Exception {
        String[] xyz = coordinates.split(" ");
        int x = Integer.parseInt(xyz[0]), y = Integer.parseInt(xyz[1]), z = Integer.parseInt(xyz[2]);
        int sx = x >> 4, sy = y >> 4, sz = z >> 4;
        Class<?> rt = Class.forName(TERRAIN + "RtTerrain");
        Object manager = Survey.field(null, rt, "INSTANCE");
        Method key = rt.getDeclaredMethod("sectionKey", int.class, int.class, int.class);
        key.setAccessible(true);
        long fine = (long) key.invoke(null, sx, sy, sz);
        long macro = Long.MIN_VALUE | (long) key.invoke(null, sx & ~3, sy & ~3, sz & ~3);
        Map<?, ?> resident = (Map<?, ?>) Survey.field(manager, rt, "resident");
        Map<?, ?> plans = (Map<?, ?>) Survey.field(manager, rt, "lodTiles");
        Object geom = resident.get(macro);
        long mask = geom == null ? 0 : (long) Survey.field(geom, geom.getClass(), "fineMask");
        Method usesVoxy = rt.getDeclaredMethod("usesVoxy", int.class, int.class);
        usesVoxy.setAccessible(true);
        boolean recorded = (boolean) usesVoxy.invoke(manager, sx, sz);
        long bit = 1L << ((sx & 3) + 4 * (sz & 3) + 16 * (sy & 3));
        String owner = resident.containsKey(fine) ? (recorded ? "voxy-fine" : "native")
                : geom != null && (mask & bit) == 0 ? "voxy-tile" : "missing";
        System.out.println("P3 OWNER " + coordinates + " camera=" + mc.gameRenderer.mainCamera().position()
                + " owner=" + owner + " plan=" + plans.get(macro) + " view=" + mc.options.getEffectiveRenderDistance()
                + " nativeState=" + mc.level.getBlockState(new BlockPos(x, y, z)));
    }
}
