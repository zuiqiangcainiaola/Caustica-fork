package test.maskedtiles;

import dev.comfyfluffy.caustica.rt.RtComposite;
import dev.comfyfluffy.caustica.rt.accel.RtAccel;
import dev.comfyfluffy.caustica.rt.terrain.RtTerrain;
import net.minecraft.client.Minecraft;

import java.lang.reflect.Field;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.List;
import java.util.Locale;

/** Non-timing diagnostic. Run on the render thread when the terrain instance list is handed to RT. */
public final class MaskedTiles {
    private static long nextPoll;
    private static String previous = "";

    private static final boolean DIRECT = Boolean.getBoolean("maskedtiles.directRequests");
    private static String requested;

    /** Called on the client thread by the non-timing stages of the flight fixture. */
    public static void request(String label) {
        requested = label;
    }

    public static void poll(RtTerrain terrain, List<RtAccel.Instance> instances) {
        if (DIRECT && requested == null) return;
        long now = System.nanoTime();
        if (!DIRECT && now < nextPoll) return;
        nextPoll = now + 250_000_000L;
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || instances == null || instances.isEmpty()) return;
        Path dir = mc.gameDirectory.toPath();
        Path request = dir.resolve("mask-audit.request");
        if (!DIRECT && !Files.isRegularFile(request)) return;
        try {
            String label = DIRECT ? requested : Files.readString(request).trim();
            requested = null;
            if (label.isEmpty() || label.equals(previous)) return;
            previous = label;
            capture(terrain, instances, dir, now, label, mc.player.getX(), mc.player.getY(), mc.player.getZ());
        } catch (Exception exception) {
            System.err.println("MASK_AUDIT_ERROR " + exception);
        }
    }

    private static Field field(Class<?> type, String name) throws ReflectiveOperationException {
        Field field = type.getDeclaredField(name);
        field.setAccessible(true);
        return field;
    }

    private static void capture(RtTerrain terrain, List<RtAccel.Instance> instances, Path dir, long now,
                                String label, double px, double py, double pz) throws Exception {
        Object table = field(RtTerrain.class, "table").get(terrain);
        List<?> slots = (List<?>) field(table.getClass(), "slots").get(table);
        Class<?> type = slots.get(instances.getFirst().customIndex()).getClass();
        Field key = field(type, "key"), fineMask = field(type, "fineMask"), triBase = field(type, "triBase");
        Field sx = field(type, "sx"), sy = field(type, "sy"), sz = field(type, "sz");
        Field index = field(type, "instanceIndex"), slotField = field(type, "slot");
        int count = 0, full = 0, partial = 0, disabled = 0, disabledOutsideFull = 0;
        long tris = 0, fullTris = 0;
        StringBuilder rows = new StringBuilder("slot,origin_x,origin_y,origin_z,center_distance_xz,mask_hex,bits,triangles,instance_mask\n");
        for (int i = 0; i < instances.size(); i++) {
            var instance = instances.get(i);
            int slot = instance.customIndex();
            Object geom = slots.get(slot);
            if (index.getInt(geom) != i || slotField.getInt(geom) != slot)
                throw new IllegalStateException("Terrain slot/list mismatch at " + i);
            boolean hidden = instance.mask() == 0;
            if (key.getLong(geom) >= 0) {
                if (hidden) disabledOutsideFull++;
                continue;
            }
            int[] starts = (int[]) triBase.get(geom);
            if (starts[0] != 0 || starts[1] != 0 || starts[2] != starts[3] || starts[3] <= 0)
                throw new IllegalStateException("Unexpected macro geometry bucket layout at " + slot);
            int triangles = starts[3];
            long mask = fineMask.getLong(geom);
            int x = sx.getInt(geom), y = sy.getInt(geom), z = sz.getInt(geom);
            double distance = Math.hypot(x + 32.0 - px, z + 32.0 - pz);
            rows.append(slot).append(',').append(x).append(',').append(y).append(',').append(z)
                    .append(',').append(distance).append(',').append(Long.toUnsignedString(mask, 16))
                    .append(',').append(Long.bitCount(mask)).append(',').append(triangles).append(',').append(instance.mask()).append('\n');
            if (hidden) {
                disabled++;
                if (mask != -1L) disabledOutsideFull++;
            }
            count++;
            tris += triangles;
            if (mask == -1L) { full++; fullTris += triangles; }
            else if (mask != 0) partial++;
        }
        long serial = RtComposite.frameCounter();
        Path file = dir.resolve("mask-tiles-" + now + ".csv");
        Files.writeString(file, rows, StandardOpenOption.CREATE_NEW);
        System.out.printf(Locale.ROOT,
                "MASK_AUDIT label=%s ns=%d rtSerial=%d player=(%.3f,%.3f,%.3f) terrainInstances=%d macro=%d"
                + " full=%d partial=%d unmasked=%d macroTris=%d fullTris=%d disabledMacro=%d disabledOutsideFull=%d file=%s%n",
                label, now, serial, px, py, pz, instances.size(), count, full, partial,
                count - full - partial, tris, fullTris, disabled, disabledOutsideFull, file);
    }
}
