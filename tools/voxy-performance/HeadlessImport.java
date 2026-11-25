package survey;

import java.nio.file.*;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import me.cortex.voxy.common.config.compressors.ZSTDCompressor;
import me.cortex.voxy.common.config.section.*;
import me.cortex.voxy.common.config.storage.other.CompressionStorageAdaptor;
import me.cortex.voxy.common.config.storage.rocksdb.RocksDBStorageBackend;
import me.cortex.voxy.commonImpl.*;
import me.cortex.voxy.commonImpl.importers.WorldImporter;
import net.minecraft.SharedConstants;
import net.minecraft.gametest.framework.GameTestServer;
import net.minecraft.nbt.*;
import net.minecraft.server.Bootstrap;
import net.minecraft.server.packs.repository.ServerPacksSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.BiomeManager;
import net.minecraft.world.level.dimension.BuiltinDimensionTypes;
import net.minecraft.world.level.storage.LevelStorageSource;

public class HeadlessImport {
    public static void run(String[] args) throws Exception {
        var world = Path.of(args[0]).toRealPath();
        var regions = Path.of(args[1]).toRealPath();
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
        // Fabric defers this part of bootstrap to the Minecraft application entry point.
        net.minecraft.core.registries.BuiltInRegistries.bootStrap();
        net.fabricmc.fabric.impl.registry.sync.trackers.vanilla.BlockInitTracker.postFreeze();
        var settings = NbtIo.readCompressed(world.resolve("data/minecraft/world_gen_settings.dat"),
                NbtAccounter.unlimitedHeap()).getCompoundOrEmpty("data");
        long seed = settings.getLong("seed").orElseThrow();
        var id = new WorldIdentifier(Level.OVERWORLD, BiomeManager.obfuscateSeed(seed), BuiltinDimensionTypes.OVERWORLD);
        var db = world.resolve("voxy").resolve(id.getWorldId()).resolve("storage");
        if (!Files.exists(db.resolve("CURRENT"))) throw new IllegalStateException("Missing source DB " + db);
        // A local game-test level supplies the vanilla block/biome registries. The game-test
        // world's chunks are never read. Every imported voxel comes from the supplied regions.
        var access = LevelStorageSource.createDefault(Path.of("registry-world")).createAccess("registry");
        try (var server = GameTestServer.create(Thread.currentThread(), access,
                ServerPacksSource.createPackRepository(access), Optional.empty(), false, 1)) {
            var init = GameTestServer.class.getDeclaredMethod("initServer");
            init.setAccessible(true);
            init.invoke(server);
            var instance = new VoxyInstance() {
                protected SectionStorage createStorage(WorldIdentifier identifier) {
                    return new SectionSerializationStorage(new CompressionStorageAdaptor(
                            new ZSTDCompressor(1), new RocksDBStorageBackend(db.toString())));
                }
            };
            instance.updateDedicatedThreads();
            var engine = instance.getOrCreate(id, true);
            try {
                if (args.length == 3 && args[2].equals("audit-pages")) {
                    PageAudit.run(engine, instance, id, server.overworld());
                } else {
                    var importer = new WorldImporter(engine, server.overworld(), instance.getServiceManager(),
                        instance.savingServiceRateLimiter);
                    var done = new CompletableFuture<Integer>();
                    importer.importRegionDirectoryAsync(regions.toFile());
                    importer.runImport((finished, total) -> {
                        if (finished % 500 == 0) System.out.println("imported=" + finished + "/" + total);
                    }, done::complete);
                    System.out.println("IMPORT COMPLETE chunks=" + done.join());
                }
            } finally {
                engine.releaseRef();
                instance.shutdown();
            }
        }
        System.out.println("CLOSED " + db);
    }
}
