package visual;
import java.io.*;
import java.nio.file.*;
import java.lang.reflect.Field;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;

// Test-only companion to the archived command/inspection probe.
public class Flight implements ClientModInitializer {
    public static final ThreadLocal<Object> workerPlan=new ThreadLocal<>();
    private static final Map<Object,Object> sources=Collections.synchronizedMap(new WeakHashMap<>());
    private static final Map<Class<?>,Optional<java.lang.reflect.Method>> blendMethods=new ConcurrentHashMap<>();
    private static final Map<Class<?>,Map<String,Field>> fields=new ConcurrentHashMap<>();
    private static Object read(Object target,Class<?> type,String name) {
        try {
            Field field=fields.computeIfAbsent(type,k->new ConcurrentHashMap<>()).computeIfAbsent(name,k->{
                try { var f=type.getDeclaredField(k); f.setAccessible(true); return f; }
                catch(ReflectiveOperationException ex){throw new IllegalStateException(ex);}
            });
            return field.get(target);
        } catch(IllegalAccessException ex){throw new IllegalStateException(ex);}
    }
    private static Object read(Object target,String name){return read(target,target.getClass(),name);}
    private static final ThreadLocal<int[]> workerBuckets = new ThreadLocal<>();
    private static final Map<Object,int[]> originalByBuffer = Collections.synchronizedMap(new WeakHashMap<>());
    public static void originalBuckets(Object cpu) {
        Object mesh = read(cpu,"packed");
        if (mesh == null) workerBuckets.remove();
        else workerBuckets.set((int[])read(mesh,"bucketTris"));
    }
    public static void upload(Object task,Object prepared){
        long key=(long)read(task,"key");
        Object source=key<0?workerPlan.get():(boolean)read(task,"voxy")?"voxy-fine":"native";
        Object buffer = read(prepared,"material");
        if(source!=null)sources.put(buffer,source);
        int[] buckets = workerBuckets.get();
        if(buckets != null && ((int[])read(prepared,"triBase"))[0] == -1) originalByBuffer.put(buffer,buckets);
        workerBuckets.remove();
        workerPlan.remove();
    }
    private static long key(int x,int y,int z) {
        return (x&0x3ffffffL)|((z&0x3ffffffL)<<26)|((y&0x7ffL)<<52);
    }
    private static java.lang.reflect.Method ownsCell;

    private static boolean owns(int[] p, double eyeX, double eyeZ, Object geom) {
        try {
            return (boolean)ownsCell.invoke(null, p[0], p[1], p[2], eyeX, eyeZ, (int)read(geom,"handoffStart"));
        } catch (ReflectiveOperationException ex) {
            throw new IllegalStateException(ex);
        }
    }

    private static String owner(Object terrain,int[] p,double eyeX,double eyeZ){
        int x=p[0]>>4,y=p[1]>>4,z=p[2]>>4;
        var map=(Map<?,?>)read(terrain,"resident");
        Object geom=map.get(key(x,y,z));
        if(geom!=null && ownsCell!=null && ((int[])read(geom,"triBase"))[0]==-1 && !owns(p,eyeX,eyeZ,geom)) geom=null;
        if(geom==null){
            geom=map.get(Long.MIN_VALUE|key(x&~3,y&~3,z&~3));
            if(geom==null)return "missing";
            long bit=1L<<((x&3)+4*(z&3)+16*(y&3));
            if(((long)read(geom,"fineMask")&bit)!=0)return "masked";
            if(ownsCell!=null && ((long)read(geom,"mixedMask")&bit)!=0 && owns(p,eyeX,eyeZ,geom))return "masked";
        }
        return describe(sources.getOrDefault(read(geom,"material"),"unknown"),p);
    }
    private static String describe(Object source,int[] p){
        if(source==null)return "missing";
        if(source instanceof String text)return text;
        var fn=blendMethods.computeIfAbsent(source.getClass(),type->{
            try {var f=type.getDeclaredMethod("blend",int.class,int.class); f.setAccessible(true);return Optional.of(f);}
            catch(NoSuchMethodException ex){return Optional.empty();}
        });
        if(fn.isEmpty())return source.toString();
        try{
            // The two selection passes mirror meshTile for the occupied cell containing this point.
            var grid=source.getClass().getDeclaredMethod("gridLod");grid.setAccessible(true);
            int spacing=1<<(int)grid.invoke(source);
            int dx=(p[0]&63)&-spacing,dz=(p[2]&63)&-spacing;
            int weighted=(int)fn.get().invoke(source,dx,dz);
            int width=1<<(1+(weighted>>8));
            return source+" blend="+fn.get().invoke(source,dx&-width,dz&-width);
        }catch(ReflectiveOperationException ex){throw new IllegalStateException(ex);}
    }
    private enum Capture { SKIP, RAW, VIDEO }
    private record Pose(int ticks,double x,double y,double z,float yaw,float pitch,Capture capture){}
    private static List<Pose> poses;
    private static int[][] points;
    private static int leg,tick,number;
    private static String name;
    private static BufferedWriter log;
    private static Object terrain;
    private static Capture capture;
    private static final long VIDEO_SAMPLE_NS = 50_000_000L;
    private static final int VIDEO_PNG_LIMIT = Integer.getInteger("visualflight.maxVideoPng", 0);
    private static final long VIDEO_BYTE_LIMIT = Long.getLong("visualflight.maxVideoBytes", 0L);
    private static final long NUMBERED_PNG_BYTE_LIMIT = Long.getLong("visualflight.maxNumberedPngBytes", 0L);
    private static final long PNG_RESERVE_BYTES = 9_000_000L;
    private static final PngQuota NUMBERED_PNG_QUOTA =
            NUMBERED_PNG_BYTE_LIMIT > 0 ? new PngQuota(NUMBERED_PNG_BYTE_LIMIT) : null;
    private static VideoBudget videoBudget;
    private static long nextVideo;
    private static int lastLayoutLeg;
    private static List<?> terrainTlas;
    // A numbered-PNG batch shares one quota. The legacy video limit has a quota per route.
    private static final class PngQuota {
        private final long limit;
        private long accountedBytes;
        private boolean writeFailed;

        PngQuota(long limit) {
            this.limit = limit;
        }
    }

    // The render thread reserves each readback. Screenshots settle on Minecraft's I/O pool.
    private static final class VideoBudget {
        private final Path receipt;
        private final PngQuota quota;
        private int requested;
        private int written;
        private int failed;
        private long writtenBytes;
        private long peakAccountedBytes;
        private boolean finished;

        VideoBudget(Path receipt) {
            this.receipt = receipt;
            this.quota = NUMBERED_PNG_QUOTA != null ? NUMBERED_PNG_QUOTA : new PngQuota(VIDEO_BYTE_LIMIT);
        }

        String reserve() {
            synchronized (quota) {
                if (quota.writeFailed) return "video_png_write_failed";
                if (NUMBERED_PNG_QUOTA == null && requested == VIDEO_PNG_LIMIT) return "video_png_limit";
                if (quota.limit > 0 && quota.limit - quota.accountedBytes < PNG_RESERVE_BYTES) {
                    return "video_byte_limit";
                }
                requested++;
                quota.accountedBytes += PNG_RESERVE_BYTES;
                peakAccountedBytes = Math.max(peakAccountedBytes, quota.accountedBytes);
                return null;
            }
        }

        void complete(Path png, Component message) {
            long bytes = 0;
            if (message.getContents() instanceof TranslatableContents contents
                    && "screenshot.success".equals(contents.getKey())) {
                try {
                    bytes = Files.size(png);
                } catch (IOException ex) {
                    System.err.println("Could not read completed visual-flight PNG size: " + ex.getMessage());
                }
            }
            settle(bytes);
        }

        private void settle(long bytes) {
            synchronized (quota) {
                if (bytes > 0 && bytes <= PNG_RESERVE_BYTES) {
                    written++;
                    writtenBytes += bytes;
                    quota.accountedBytes -= PNG_RESERVE_BYTES - bytes;
                } else {
                    failed++; // Failed or unverifiable writes keep their original reservation.
                    quota.writeFailed = true;
                }
                writeReceiptIfSettled();
            }
        }

        void finish() {
            synchronized (quota) {
                finished = true;
                writeReceiptIfSettled();
            }
        }

        private void writeReceiptIfSettled() {
            if (!finished || written + failed != requested) return;
            String record = String.format(Locale.ROOT,
                    "{\"requested\":%d,\"written\":%d,\"failed\":%d,\"written_bytes\":%d,\"peak_accounted_bytes\":%d}\n",
                    requested, written, failed, writtenBytes, peakAccountedBytes);
            Path temporary = receipt.resolveSibling(receipt.getFileName() + ".next");
            try {
                Files.writeString(temporary, record, StandardOpenOption.CREATE_NEW);
                Files.move(temporary, receipt, StandardCopyOption.ATOMIC_MOVE);
            } catch (IOException ex) {
                System.err.println("Could not publish visual-flight write receipt: " + ex.getMessage());
            }
        }
    }

    public static void rememberTerrainTlas(List<?> base) {
        if (poses != null && name.startsWith("mosaic-near-cell-settle")) terrainTlas = base;
    }

    // Non-timed route only. Real published records at the end of each stationary hold.
    private static void snapshotLayouts(Path dir, double eyeX, double eyeZ) throws IOException {
        if (ownsCell == null || !name.startsWith("mosaic-near-cell-settle") || leg >= poses.size()
                || lastLayoutLeg == leg || poses.get(leg).ticks < 60 || tick < poses.get(leg).ticks - 10) return;
        lastLayoutLeg = leg;
        var map = (Map<?,?>)read(terrain, "resident");
        record Totals(long[] values) {
            Totals() { this(new long[]{0, 0, Long.MAX_VALUE, Long.MIN_VALUE}); }
            void add(long triangles, int distance) {
                values[0]++;
                values[1] += triangles;
                values[2] = Math.min(values[2], distance);
                values[3] = Math.max(values[3], distance);
            }
        }
        var totals = new TreeMap<String, Totals>();
        int start = (int)read(terrain, "handoffStart");
        var late = new StringBuilder();
        BitSet tracedSlots = null;
        if (terrainTlas != null) {
            tracedSlots = new BitSet();
            for (Object instance : terrainTlas) {
                if ((int)read(instance,"mask") != 0) tracedSlots.set((int)read(instance,"customIndex"));
            }
        }

        Set<?> queued = (Set<?>)read(terrain,"queuedReextract");
        Map<?,?> flying = (Map<?,?>)read(terrain,"inFlight");
        Set<?> loaded = (Set<?>)read(terrain,"loadedColumns");
        Set<?> desiredNow = (Set<?>)read(terrain,"desired");
        Set<?> emptyNow = (Set<?>)read(terrain,"empty");
        Map<?,?> retries = (Map<?,?>)read(terrain,"retryVoxyCoverage");
        for (var e : map.entrySet()) {
            Object g = e.getValue(), material = read(g, "material");
            boolean macro = (long)e.getKey() < 0;
            int half = macro ? 32 : 8;
            int distance = Math.max(Math.abs((int)read(g, "sx") + half - (int)Math.floor(eyeX)),
                    Math.abs((int)read(g, "sz") + half - (int)Math.floor(eyeZ)));
            String group;
            if (macro) {
                group = (long)read(g,"fineMask") == -1L ? "macro_fully_covered"
                        : (long)read(g,"mixedMask") != 0 ? "macro_partial_cells" : "macro_other";
            } else if ((boolean)read(g,"recordedModel")) {
                if (((int[])read(g,"triBase"))[0] != -1) group = "l0_original_buckets";
                else if ((int)read(g,"handoffStart") == 0) group = "l0_mixed_waiting_partner";
                else if (distance < start-16 || distance > start+47) group = "l0_mixed_outside_apron";
                else group = "l0_mixed_in_apron";
            } else {
                group = "voxy-fine".equals(sources.get(material)) ? "coarse_fallback" : "native";
            }
            if (group.equals("l0_mixed_outside_apron") || group.equals("l0_mixed_waiting_partner")) {
                int sx = (int)read(g,"sx")>>4, sy = (int)read(g,"sy")>>4, sz = (int)read(g,"sz")>>4;
                long tile = Long.MIN_VALUE | key(sx&~3,sy&~3,sz&~3);
                Object partner = map.get(tile);
                boolean ready = partner != null && (int)read(partner,"handoffStart") != 0;
                String partnerState = ready ? "published" : partner != null ? "clipped"
                        : emptyNow.contains(tile) && !retries.containsKey(tile) ? "known_empty" : "missing";
                int[] buckets = originalByBuffer.get(material);
                long triangles = (long)read(material,"size") / 48;
                if (buckets != null && Arrays.stream(buckets).asLongStream().sum() != triangles)
                    throw new IllegalStateException("Original buckets disagree with published triangle count");
                String coverage = !ready || (int)read(g,"handoffStart") == 0 ? "no_partner"
                        : distance < start-16 ? "all_fine" : "all_macro";
                late.append(leg).append('\t').append(number).append('\t').append(eyeX).append('\t').append(eyeZ)
                        .append('\t').append(sx).append('\t').append(sy).append('\t').append(sz)
                        .append('\t').append(distance).append('\t').append(coverage).append('\t').append(partnerState).append('\t').append(triangles);
                for (int i=0;i<4;i++) late.append('\t').append(buckets == null ? -1 : buckets[i]);
                long column=((long)sx<<32)^(sz&0xffffffffL);
                late.append('\t').append(desiredNow.contains(e.getKey())).append('\t').append(loaded.contains(column))
                        .append('\t').append(queued.contains(e.getKey())).append('\t').append(flying.containsKey(e.getKey()))
                        .append('\t').append(tracedSlots == null ? "unknown" : tracedSlots.get((int)read(g,"slot")))
                        .append('\n');
            }
            totals.computeIfAbsent(group, k -> new Totals()).add((long)read(material,"size") / 48, distance);
        }
        Path detail = dir.resolve(name+"-outside-sections.tsv");
        if (!Files.exists(detail)) Files.writeString(detail,
                "leg\tframe\teye_x\teye_z\tsx\tsy\tsz\tdistance\tcoverage\tpartner\ttriangles\tsolid\tcutout\tglass\twater\tdesired\tnative_column\tqueued_reextract\tin_flight\ttlas_traceable\n",
                StandardOpenOption.CREATE_NEW);
        Files.writeString(detail, late, StandardOpenOption.APPEND);
        Path path = dir.resolve(name+"-layouts.tsv");
        var rows = new StringBuilder();
        if (!Files.exists(path)) rows.append("leg\tframe\teye_x\teye_z\tstart\tgroup\tsections\ttriangles\tmin_distance\tmax_distance\n");
        for (var e : totals.entrySet()) {
            rows.append(leg).append('\t').append(number).append('\t').append(eyeX).append('\t').append(eyeZ)
                    .append('\t').append(start).append('\t').append(e.getKey());
            for (long v : e.getValue().values()) rows.append('\t').append(v);
            rows.append('\n');
        }
        Files.writeString(path, rows, StandardOpenOption.CREATE, StandardOpenOption.APPEND);
    }
    private static long start;
    private static long observedTile;
    private static boolean observeScheduling;
    private static boolean observeFine;
    private static long trackedSection,trackedColumn;
    private static String trackedPoint;
    private static Set<?> lodRefresh = Set.of();
    public void onInitializeClient(){
        if (VIDEO_PNG_LIMIT > 0) {
            System.out.println("FLIGHT VIDEO PNG LIMIT " + VIDEO_PNG_LIMIT + " BYTES " + VIDEO_BYTE_LIMIT);
        }
        if (NUMBERED_PNG_QUOTA != null) {
            System.out.println("FLIGHT NUMBERED PNG BYTES " + NUMBERED_PNG_BYTE_LIMIT);
        }
        ClientTickEvents.END_CLIENT_TICK.register(mc->{
            if(mc.level==null||mc.player==null)return;
            try {step(mc);} catch(Exception ex){throw new IllegalStateException("visual route",ex);}
        });
    }
    private static void finish(Path dir, String incomplete) throws IOException {
        long end = System.nanoTime();
        log.close();
        if (incomplete != null) {
            Files.writeString(dir.resolve(name + ".video-incomplete"), incomplete + "\n", StandardOpenOption.CREATE_NEW);
        }
        Files.writeString(dir.resolve(name + ".end-ns"), end + "\n", StandardOpenOption.CREATE_NEW);
        poses = null;
        if (videoBudget != null) {
            videoBudget.finish();
            videoBudget = null;
        }
        System.out.println("FLIGHT DONE " + name);
    }
    private static void step(Minecraft mc)throws Exception {
        if(poses==null){
            Path dir=mc.gameDirectory.toPath(),job=dir.resolve("flight.txt");
            if(!Files.exists(job))return;
            var rows=Files.readAllLines(job);
            name=rows.get(0);
            String[] xyz=rows.get(1).split(";");
            points=new int[xyz.length][];
            for(int i=0;i<xyz.length;i++)points[i]=Arrays.stream(xyz[i].split(" ")).mapToInt(Integer::parseInt).toArray();
            observeScheduling=name.startsWith("tower-traverse");
            observeFine=name.startsWith("mosaic-near") || name.startsWith("mosaic-bridge-pass");
            if(observeFine){
                int i=Math.min(points.length-1,name.startsWith("mosaic-near")?2:3);
                int sx=points[i][0]>>4,sy=points[i][1]>>4,sz=points[i][2]>>4;
                trackedPoint=xyz[i];
                trackedSection=key(sx,sy,sz);
                trackedColumn=((long)sx<<32)^(sz&0xffffffffL);
            }
            int[] p=points[0];
            observedTile=Long.MIN_VALUE|key((p[0]>>4)&~3,(p[1]>>4)&~3,(p[2]>>4)&~3);
            var path=new ArrayList<Pose>();
            for(String row:rows.subList(2,rows.size())){
                if(row.isBlank())continue;
                var v=row.split(" ");
                path.add(new Pose(Integer.parseInt(v[0]),Double.parseDouble(v[1]),Double.parseDouble(v[2]),Double.parseDouble(v[3]),Float.parseFloat(v[4]),Float.parseFloat(v[5]),Capture.valueOf(v[6].toUpperCase(Locale.ROOT))));
            }
            var rt=Class.forName("dev.comfyfluffy.caustica.rt.terrain.RtTerrain");
            terrain=read(null,rt,"INSTANCE");
            try {
                var handoff=Class.forName("dev.comfyfluffy.caustica.rt.terrain.VoxyFineHandoff");
                ownsCell=handoff.getDeclaredMethod("owns",int.class,int.class,int.class,double.class,double.class,int.class);
                ownsCell.setAccessible(true);
            } catch(ClassNotFoundException oldPackage){ownsCell=null;}
            if(observeScheduling){
                try { var field=rt.getDeclaredField("lodRefresh"); field.setAccessible(true);lodRefresh=(Set<?>)field.get(terrain); }
                catch(NoSuchFieldException beforeSeparateQueue){lodRefresh=Set.of();}
            }
            log=Files.newBufferedWriter(dir.resolve(name+".tsv"),StandardOpenOption.CREATE_NEW);
            String scheduling=observeScheduling?"\twanted\tqueued\ttoken\tactive\tin_flight_count\tqueued_count\tcenter_z":"";
            if(observeFine)scheduling+="\thandoff_point\tsection_wanted\tnative_wanted\tsection_missing\tsection_reextract\tsection_in_flight";
            log.write("index\tmono_ns\telapsed_ns\tleg\ttick\tx\ty\tz\tyaw\tpitch\traw\t"+String.join("\t",xyz)+scheduling+"\n");
            Files.delete(job);
            videoBudget = VIDEO_PNG_LIMIT > 0 || NUMBERED_PNG_QUOTA != null
                    ? new VideoBudget(dir.resolve(name + ".video-writes.json")) : null;
            poses=path;leg=tick=number=0;lastLayoutLeg=-1;start=System.nanoTime();nextVideo=start;
        }
        if(leg>=poses.size()){
            finish(mc.gameDirectory.toPath(), null);
            return;
        }
        Pose dest=poses.get(leg),src=poses.get(Math.max(0,leg-1));
        double t=Math.min(1,(++tick)/(double)dest.ticks);
        capture=dest.capture;
        mc.player.setPos(src.x+(dest.x-src.x)*t,src.y+(dest.y-src.y)*t,src.z+(dest.z-src.z)*t);
        mc.player.setYRot((float)(src.yaw+Math.IEEEremainder(dest.yaw-src.yaw,360)*t));
        mc.player.setXRot((float)(src.pitch+(dest.pitch-src.pitch)*t));
        if(tick>=dest.ticks){leg++;tick=0;}
    }
    public static void frame(){
        if(poses==null)return;
        var mc=Minecraft.getInstance();
        var cam=mc.gameRenderer.mainCamera();
        var pos=cam.position();long now=System.nanoTime();
        boolean raw=capture==Capture.RAW;
        if(capture==Capture.VIDEO && (now>=nextVideo || leg==poses.size())){
            raw=true;
            nextVideo=start+((now-start)/VIDEO_SAMPLE_NS+1)*VIDEO_SAMPLE_NS;
        }
        Path dir = mc.gameDirectory.toPath();
        VideoBudget budget = raw && (capture == Capture.VIDEO || NUMBERED_PNG_QUOTA != null) ? videoBudget : null;
        var target = mc.gameRenderer.mainRenderTarget();
        try{
            if (budget != null) {
                String stop = target.width == 1920 && target.height == 1080
                        ? budget.reserve() : "unexpected_render_target_size";
                if (stop != null) {
                    finish(dir, stop);
                    return;
                }
            }
            snapshotLayouts(dir,pos.x,pos.z);
            StringBuilder line=new StringBuilder().append(number).append('\t').append(now).append('\t').append(now-start)
                .append('\t').append(leg).append('\t').append(tick).append('\t').append(pos.x).append('\t').append(pos.y).append('\t').append(pos.z)
                .append('\t').append(cam.yRot()).append('\t').append(cam.xRot()).append('\t').append(raw);
            for(int[] p:points)line.append('\t').append(owner(terrain,p,pos.x,pos.z));
            if(observeScheduling){
                var plans=(Map<?,?>)read(terrain,"lodTiles");
                var queued=(Set<?>)read(terrain,"queuedReextract");
                var flying=(Map<?,?>)read(terrain,"inFlight");
                line.append('\t').append(describe(plans.get(observedTile),points[0])).append('\t').append(queued.contains(observedTile)||lodRefresh.contains(observedTile))
                    .append('\t').append(flying.get(observedTile)).append('\t').append(read(terrain,"activeTasks"))
                    .append('\t').append(flying.size()).append('\t').append(queued.size()+lodRefresh.size())
                    .append('\t').append(read(terrain,"lodCenterZ"));
            }
            if(observeFine){
                line.append('\t').append(trackedPoint)
                    .append('\t').append(((Set<?>)read(terrain,"desired")).contains(trackedSection))
                    .append('\t').append(((Set<?>)read(terrain,"loadedColumns")).contains(trackedColumn))
                    .append('\t').append(((Map<?,?>)read(terrain,"missingIndex")).containsKey(trackedSection))
                    .append('\t').append(((Set<?>)read(terrain,"queuedReextract")).contains(trackedSection))
                    .append('\t').append(((Map<?,?>)read(terrain,"inFlight")).get(trackedSection));
            }
            log.write(line+"\n");
            if (raw) {
                String filename = String.format(Locale.ROOT, "%s-%06d.png", name, number);
                Screenshot.grab(mc.gameDirectory, filename, target, 1,
                        budget == null ? message -> {} : message -> budget.complete(dir.resolve("screenshots").resolve(filename), message));
            }
            number++;
        }catch(IOException ex){throw new UncheckedIOException(ex);}finally{terrainTlas=null;}
    }
}
