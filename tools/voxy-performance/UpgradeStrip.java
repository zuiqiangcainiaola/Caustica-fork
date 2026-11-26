import java.nio.file.*;
import java.util.Optional;
import java.util.TreeMap;
import net.minecraft.SharedConstants;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.resources.Identifier;
import net.minecraft.server.Bootstrap;
import net.minecraft.server.level.ChunkMap;
import net.minecraft.util.datafix.*;
import net.minecraft.world.level.*;
import net.minecraft.world.level.chunk.storage.*;

/** Convert existing Anvil chunks with vanilla DFU for the stock Voxy importer. */
class UpgradeStrip {
    public static void main(String[] args) throws Exception {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
        var info = new RegionStorageInfo("OSHACRA ISLAND", Level.OVERWORLD, "chunk");
        // Source world_gen_settings.dat identifies the Overworld generator as minecraft:noise.
        var context = ChunkMap.getChunkDataFixContextTag(Level.OVERWORLD,
                Optional.of(Identifier.parse("minecraft:noise")));
        var version = SharedConstants.getCurrentVersion().dataVersion().version();
        Path output = Path.of(args[1]);
        Files.createDirectory(output);
        int written = 0;
        var statuses = new TreeMap<String, Integer>();
        try (var input = new RegionFileStorage(info, Path.of(args[0]), false);
             var destination = new RegionFileStorage(info, output, false)) {
            for (int x = Integer.parseInt(args[2]) >> 4; x <= Integer.parseInt(args[3]) >> 4; x++) {
                for (int z = Integer.parseInt(args[4]) >> 4; z <= Integer.parseInt(args[5]) >> 4; z++) {
                    var pos = new ChunkPos(x, z);
                    var chunk = input.read(pos);
                    if (chunk == null) continue;
                    int from = NbtUtils.getDataVersion(chunk, -1);
                    SimpleRegionStorage.injectDatafixingContext(chunk, context);
                    chunk = DataFixTypes.CHUNK.update(DataFixers.getDataFixer(), chunk, from, version);
                    chunk.remove("__context");
                    NbtUtils.addDataVersion(chunk, version);
                    String status = chunk.getStringOr("Status", "");
                    statuses.merge(status, 1, Integer::sum);
                    if (!(status.equals("minecraft:full") || status.equals("minecraft:empty"))) continue;
                    if (chunk.getIntOr("xPos", Integer.MIN_VALUE) != x ||
                            chunk.getIntOr("zPos", Integer.MIN_VALUE) != z) {
                        throw new IllegalStateException("Mismatched chunk " + pos);
                    }
                    destination.write(pos, chunk);
                    if (++written % 250 == 0) System.out.println("exported=" + written + " x=" + (x << 4));
                }
            }
        }
        System.out.println("COMPLETE export=" + written + " statuses=" + statuses);
    }
}
