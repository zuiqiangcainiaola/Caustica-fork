package survey;

import java.lang.management.ManagementFactory;
import java.nio.ByteBuffer;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.HexFormat;
import me.cortex.voxy.common.world.WorldEngine;
import me.cortex.voxy.common.world.WorldSection;
import me.cortex.voxy.commonImpl.VoxyInstance;
import me.cortex.voxy.commonImpl.WorldIdentifier;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.Level;

/** Read every live storage key through the installed Caustica release's actual page decoder. */
class PageAudit {
    static void run(WorldEngine engine, VoxyInstance instance, WorldIdentifier id, Level level) throws Exception {
        var terrain = Class.forName("dev.comfyfluffy.caustica.rt.terrain.VoxyWorldTerrain");
        var tile = Class.forName(terrain.getName() + "$Tile");
        var makeTile = tile.getDeclaredConstructor(int.class,int.class,int.class,int.class);
        var makeReader = terrain.getDeclaredConstructor(WorldIdentifier.class,VoxyInstance.class,Registry.class);
        var read = terrain.getDeclaredMethod("read", WorldEngine.class, tile);
        makeTile.setAccessible(true);
        makeReader.setAccessible(true);
        read.setAccessible(true);
        var reader = makeReader.newInstance(id,instance,level.registryAccess().lookupOrThrow(Registries.BIOME));
        var keys = new ArrayList<Long>();
        engine.storage.iteratePositions(-1,keys::add);
        keys.sort(Long::compareUnsigned);
        var digest = MessageDigest.getInstance("SHA-256");
        var buffer = ByteBuffer.allocate(12 + 4 * WorldSection.SECTION_VOLUME);
        var memory = (com.sun.management.ThreadMXBean)ManagementFactory.getThreadMXBean();
        long decodeBytes = 0;
        long decodeNanos = 0;
        for (long key : keys) {
            var address = makeTile.newInstance(WorldEngine.getLevel(key),WorldEngine.getX(key),
                    WorldEngine.getY(key),WorldEngine.getZ(key));
            long bytes = memory.getCurrentThreadAllocatedBytes(), start = System.nanoTime();
            int[] colors = (int[])read.invoke(reader,engine,address);
            decodeNanos += System.nanoTime() - start;
            decodeBytes += memory.getCurrentThreadAllocatedBytes() - bytes;
            if (colors == null) throw new IllegalStateException("Missing recorded key " + key);
            buffer.clear().putLong(key).putInt(colors.length);
            buffer.asIntBuffer().put(colors);
            digest.update(buffer.array(),0,12+4*colors.length);
        }
        System.out.printf("PAGE_AUDIT pages=%d hash=%s decoderBytes=%d decoderMs=%.3f%n", keys.size(),
                HexFormat.of().formatHex(digest.digest()),decodeBytes,decodeNanos/1e6);
    }
}
