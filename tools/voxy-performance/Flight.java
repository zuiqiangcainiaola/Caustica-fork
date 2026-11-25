package survey;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;
import java.util.Map;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import com.mojang.blaze3d.platform.NativeImage;
import me.cortex.voxy.client.config.VoxyConfig;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;

/** Isolated game fixture. Times and the agent's successful Vk presents share System.nanoTime. */
public class Flight implements ClientModInitializer {
    private final int laps = Integer.getInteger("survey.laps", 1);
    private final int warmup = Integer.getInteger("survey.warmup", 60);
    private final boolean images = Boolean.getBoolean("survey.images");
    private final boolean loadStudy = Boolean.getBoolean("survey.load");
    private final boolean checkOpacity = Boolean.getBoolean("survey.opacity");
    private static final int X = -29120, Y = 166, Z = 36416;
    private static final double R = 40 / Math.PI;
    private static final int[][] POINTS = {{-28675,70,36560},{-28438,66,36440},
            {-27896,184,36328},{-27320,104,36664},{-26472,136,36536}};
    private long control, start, lastSample, finish;
    private boolean done;
    private QueueWork queues;
    private Method lightCount;
    private Map<?,?> builtPlans;
    private long observerSettledSince;
    private int shot, recordedLaps;
    private volatile boolean imagePending;
    private volatile Exception imageError;

    public void onInitializeClient() {
        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            try {
                tick(mc);
            } catch (Exception error) {
                error.printStackTrace();
                done = true;
                mc.stop();
            }
        });
    }
    private static void mark(String s) {
        System.out.println("PERF " + System.nanoTime() + " " + s);
    }
    private void skyline(Minecraft mc, long requested, String phase) {
        if (imagePending) return;
        imagePending = true;
        Screenshot.takeScreenshot(mc.gameRenderer.mainRenderTarget(), frame -> {
            long received = System.nanoTime();
            CompletableFuture.runAsync(() -> {
                try (frame; var crop = new NativeImage(960,380,false)) {
                    if (frame.getWidth() != 1920 || frame.getHeight() != 1080)
                        throw new IllegalStateException("Unexpected cold capture size");
                    frame.copyRect(crop,490,300,0,0,960,380,false,false);
                    crop.writeToFile(Path.of("skyline",phase+"-"+requested+"-"+received+".png"));
                } catch (Exception e) {
                    imageError = e;
                } finally {
                    imagePending = false;
                }
            });
        });
    }
    private static Object field(Object o, String name) throws ReflectiveOperationException {
        Field f = o.getClass().getDeclaredField(name);
        f.setAccessible(true);
        return f.get(o);
    }
    private static void opacity(Object manager, Map<?,?> resident) throws ReflectiveOperationException {
        var instances = (List<?>)field(field(manager, "table"), "instanceList");
        int dryUncovered = 0, dryCovered = 0, wet = 0, mismatches = 0;
        for (var entry : resident.entrySet()) {
            if ((Long)entry.getKey() >= 0) continue;
            var geom = entry.getValue();
            boolean dry = (boolean)field(geom, "solidMacroTile");
            boolean covered = (long)field(geom, "fineMask") != 0;
            int index = (int)field(geom, "instanceIndex");
            boolean opaque = (boolean)field(instances.get(index), "forceOpaque");
            if (opaque != (dry && !covered)) mismatches++;
            if (!dry) wet++;
            else if (covered) dryCovered++;
            else dryUncovered++;
        }
        mark("OPACITY dryUncovered="+dryUncovered+" dryCovered="+dryCovered+" wet="+wet+" mismatches="+mismatches);
        if (mismatches != 0) throw new IllegalStateException("Voxy opacity flags differ from published geometry");
    }
    private void sample(Minecraft mc) throws ReflectiveOperationException {
        var rt = Class.forName("dev.comfyfluffy.caustica.rt.terrain.RtTerrain");
        var f = rt.getDeclaredField("INSTANCE");
        f.setAccessible(true);
        var manager = f.get(null);
        var resident = (Map<?,?>)field(manager, "resident");
        var plans = (Map<?,?>)field(manager, "lodTiles");
        var line = new StringBuilder("WORK resident=").append(resident.size()).append(" planned=").append(plans.size());
        if (queues == null) {
            queues = new QueueWork(manager);
            lightCount = rt.getMethod("lightCount");
            try {
                builtPlans = (Map<?,?>)field(manager, "builtLodPlans");
            } catch (NoSuchFieldException oldScheduler) {
                builtPlans = null;
            }
        }
        queues.appendTo(line);
        line.append(" active=").append(field(manager, "activeTasks"))
                .append(" publishedLights=").append(lightCount.invoke(manager));
        double radiusBlocks = VoxyConfig.CONFIG.sectionRenderDistance * 512.0;
        boolean observerReady = true;
        for (int[] p : POINTS) {
            int sx = p[0] >> 4, sy = p[1] >> 4, sz = p[2] >> 4;
            long key = Long.MIN_VALUE | ((sx & ~3) & 0x3ffffffL)
                    | (((sz & ~3) & 0x3ffffffL) << 26) | (((sy & ~3) & 0x7ffL) << 52);
            Object g = resident.get(key), plan = plans.get(key);
            boolean tile = g != null && ((long)field(g,"fineMask") &
                    (1L << ((sx&3) + 4*(sz&3) + 16*(sy&3)))) == 0;
            boolean updating = queues.pending(key);
            int dx = p[0] - X, dz = p[2] - Z;
            if (dx * dx + dz * dz <= radiusBlocks * radiusBlocks && (!tile || updating)) {
                observerReady = false;
            }
            line.append(" x").append(p[0]).append("=").append(tile ? "tile" : "absentOrFine")
                    .append("/").append(plan == null ? "-" : field(plan,"lod"))
                    .append(updating ? "/pending" : "/settled");
            if (builtPlans != null) {
                Object built = builtPlans.get(key);
                line.append(" builtX").append(p[0]).append("=").append(built == null ? "-" : field(built, "lod"));
            }
        }
        mark(line + " pos=" + mc.player.position());
        if (images && start == 0) {
            if (!observerReady) observerSettledSince = 0;
            else if (observerSettledSince == 0) observerSettledSince = System.nanoTime();
        }
        if (checkOpacity) opacity(manager, resident);
    }
    private void tick(Minecraft mc) throws Exception {
        if (done || mc.level == null || mc.player == null) return;
        if (imageError != null) throw imageError;
        long n = System.nanoTime();
        if (control == 0) {
            if (mc.gui.screen() != null || mc.gui.overlay() != null) return;
            var player = mc.player;
            if (Math.abs(player.getX()-X) > 1 || Math.abs(player.getY()-Y) > 1 ||
                    Math.abs(player.getZ()-Z) > 1) throw new IllegalStateException("Wrong spawn " + player.position());
            control = n;
            if (loadStudy) Files.createDirectory(Path.of("skyline"));
            long syncNs = System.nanoTime(), epochMs = System.currentTimeMillis();
            System.out.println("PERF " + n + " CONTROL epochMs=" + epochMs + " syncNs=" + syncNs + " pos=" + player.position() + " view=" + mc.options.getEffectiveRenderDistance()
                    + " voxy=" + VoxyConfig.CONFIG.sectionRenderDistance * 32
                    + " cap=" + mc.options.framerateLimit().get() + " vsync=" + mc.options.enableVsync().get());
            var server = mc.getSingleplayerServer();
            server.execute(() -> {
                for (String command : new String[]{"gamerule minecraft:advance_time false",
                        "gamerule minecraft:advance_weather false","weather clear","time set 6000"}) {
                    server.getCommands().performPrefixedCommand(server.createCommandSourceStack(),command);
                }
            });
        }
        boolean captureLoad = loadStudy && (start == 0 || finish != 0);
        if (n - lastSample >= (captureLoad ? 100_000_000L : 1_000_000_000L)) {
            lastSample = n;
            sample(mc);
            if (captureLoad) skyline(mc,n,start == 0 ? "cold" : "hot");
        }
        boolean stableObserver = observerSettledSince != 0 && n-observerSettledSince >= 2_000_000_000L;
        if (images && (shot == 0 || (start == 0 && shot == 1 && n-control > 10_000_000_000L)
                || (start == 0 && shot == 2 && n-control > 30_000_000_000L
                    && (stableObserver || n-control >= warmup*1_000_000_000L))
                || (finish != 0 && shot==3))) {
            Screenshot.grab(mc.gameDirectory,"observer-" + shot++ + ".png",mc.gameRenderer.mainRenderTarget(),1,m -> {});
            mark("IMAGE " + shot);
        }
        if (finish != 0) {
            if (n - finish > (loadStudy ? 10 : 3)*1_000_000_000L) {
                done = true;
                mc.stop();
            }
            return;
        }
        if (n-control < warmup*1_000_000_000L) return;
        if (start == 0) { start=n; mark("START"); }
        double elapsed = (n-start)*1e-9;
        double t = elapsed % 96.0;
        double dx, dz, angle;
        if (t < 44) { dx=10*t; dz=0; angle=0; }
        else if (t < 48) { angle=Math.PI*(t-44)/4; dx=440+R*Math.sin(angle); dz=R*(1-Math.cos(angle)); }
        else if (t < 92) { dx=440-10*(t-48); dz=2*R; angle=Math.PI; }
        else { angle=Math.PI+Math.PI*(t-92)/4; dx=R*Math.sin(angle); dz=R*(1-Math.cos(angle)); }
        int completed = (int)(elapsed / 96);
        boolean sampleLap = laps > 1 && completed > recordedLaps;
        if (sampleLap || completed >= laps) { dx=0; dz=0; angle=0; }
        if (completed >= laps) finish=n;
        var p = mc.player;
        p.setDeltaMovement(0,0,0);
        p.setPos(X+dx,Y,Z+dz);
        p.setYRot((float)(Math.toDegrees(angle)-90));
        p.setXRot(4);
        if (sampleLap) {
            recordedLaps = completed;
            mark("LAP " + completed);
            sample(mc);
        }
        if (finish != 0) mark(String.format(Locale.ROOT,"END elapsed=%.6f",elapsed));
    }
}
