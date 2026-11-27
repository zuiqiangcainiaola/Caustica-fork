package dev.comfyfluffy.caustica.rt.terrain;

import dev.comfyfluffy.caustica.CausticaMod;
import me.cortex.voxy.client.VoxyClientInstance;
import me.cortex.voxy.client.config.VoxyConfig;
import me.cortex.voxy.common.world.WorldEngine;
import me.cortex.voxy.common.world.WorldSection;
import me.cortex.voxy.common.world.other.Mapper;
import me.cortex.voxy.commonImpl.VoxyCommon;
import me.cortex.voxy.commonImpl.VoxyInstance;
import me.cortex.voxy.commonImpl.WorldIdentifier;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.block.BlockAndTintGetter;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.EmptyBlockGetter;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.StainedGlassPaneBlock;

import java.io.IOException;
import java.nio.channels.FileChannel;
import java.nio.channels.FileLock;
import java.nio.file.Files;
import java.nio.file.StandardOpenOption;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.atomic.AtomicReferenceArray;
import java.util.function.Function;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import it.unimi.dsi.fastutil.longs.LongSet;

final class VoxyWorldTerrain extends VoxyTerrain {
    private static FileLock exclusiveLock;
    private static final int[] AIR = {0};
    private record Tile(int lod, int x, int y, int z) {}
    private record Snapshot(int[] colors, long paneSections, long timestamp) {}

    private final WorldIdentifier id;
    private final VoxyInstance instance;
    private final LinkedHashMap<Tile, Snapshot> cache = new LinkedHashMap<>(128, 0.75f, true);
    // Accessed under read()'s monitor. Voxy assigns dense block IDs; ID zero is air.
    private static final int UNKNOWN_COLOR = 0x10000;
    private int[] palette = {0};
    private byte[] paneTypes = {0};
    private final long[] pageData = new long[WorldSection.SECTION_VOLUME];

    private final ClientLevel level;
    private final Registry<Biome> biomes;
    private final AtomicReferenceArray<Holder<Biome>> recordedBiomes = new AtomicReferenceArray<>(512);
    private final int[] waterTints = new int[512]; // Mapper.getBiomeId is a nine-bit field.
    private Mapper.BiomeEntry[] biomeEntries = {};

    private VoxyWorldTerrain(WorldIdentifier id, VoxyInstance instance, ClientLevel level) {
        Arrays.fill(waterTints, -1);
        this.level = level;
        this.biomes = level.registryAccess().lookupOrThrow(Registries.BIOME);
        this.id = id;
        this.instance = instance;
    }

    static void initialize() {
        // Honour the same optional process-wide database lock as VoxyClient.initVoxyClient.
        if (Boolean.getBoolean("voxy.exclusiveLock")) {
            try {
                var dir = Minecraft.getInstance().gameDirectory.toPath().resolve(".voxy");
                Files.createDirectories(dir);
                var channel = FileChannel.open(dir.resolve("voxy.lock"), StandardOpenOption.CREATE, StandardOpenOption.WRITE);
                try {
                    exclusiveLock = channel.lock();
                } catch (IOException | RuntimeException e) {
                    channel.close();
                    throw e;
                }
            } catch (IOException | RuntimeException e) {
                CausticaMod.LOGGER.error("Could not lock Voxy storage", e);
                return;
            }
        }
        VoxyCommon.setInstanceFactory(VoxyClientInstance::new);
        CausticaMod.LOGGER.info("Voxy 0.2.19-beta storage enabled for Vulkan terrain");
    }

    static VoxyTerrain currentWorld(ClientLevel level, VoxyTerrain previous) {
        var config = VoxyConfig.CONFIG;
        var instance = VoxyCommon.getInstance();
        if (!config.enabled || !config.enableRendering || instance == null || !instance.isRunning()) return null;
        var id = WorldIdentifier.of(level);
        if (id == null) return null;
        if (previous instanceof VoxyWorldTerrain old && old.level == level && old.instance == instance && old.id.equals(id)) return old;
        return new VoxyWorldTerrain(id, instance, level);
    }

    private record Roots(int minX, int maxX, int minY, int maxY, int minZ, int maxZ) {}
    private Roots requested;
    private CompletableFuture<LongSet> discovery;
    private LongSet recorded = LongSet.of();
    private long lastDiscovery;

    @Override LongSet recorded(int cx, int cz, int radius, int loY, int hiY) {
        var roots = new Roots((cx - radius) >> 5, (cx + radius) >> 5, loY >> 5, hiY >> 5,
                (cz - radius) >> 5, (cz + radius) >> 5);
        if (discovery != null && discovery.isDone()) {
            recorded = discovery.join();
            discovery = null;
        }
        if (discovery == null && (!roots.equals(requested) || System.nanoTime() - lastDiscovery > 30_000_000_000L)) {
            requested = roots;
            lastDiscovery = System.nanoTime();
            discovery = CompletableFuture.supplyAsync(() -> discover(roots), RtWorkerPool.INSTANCE::submit);
        }
        return recorded;
    }

    private LongSet discover(Roots roots) {
        var keys = new LongOpenHashSet();
        var engine = instance.getOrCreate(id, true);
        if (engine == null) return keys;
        try {
            for (int x = roots.minX; x <= roots.maxX && instance.isRunning(); x++) {
                for (int z = roots.minZ; z <= roots.maxZ; z++) {
                    for (int y = roots.minY; y <= roots.maxY; y++) {
                        collect(engine, WorldEngine.MAX_LOD_LAYER, x, y, z, keys);
                    }
                }
            }
        } finally {
            engine.releaseRef();
        }
        return keys;
    }

    private static void collect(WorldEngine engine, int lod, int x, int y, int z, LongSet keys) {
        if (lod == 1) {
            keys.add(VoxyLodTile.key(x << 2, y << 2, z << 2));
            return;
        }
        var section = engine.acquireIfExists(lod, x, y, z);
        if (section == null) return;
        int children;
        try {
            children = Byte.toUnsignedInt(section.getNonEmptyChildren());
        } finally {
            section.release();
        }
        for (int i = 0; i < 8; i++) {
            if ((children & (1 << i)) != 0) {
                collect(engine, lod - 1, x * 2 + (i & 1), y * 2 + (i >> 2), z * 2 + ((i >> 1) & 1), keys);
            }
        }
    }

    @Override RtTerrainMesher.CpuSection meshTile(int sx, int sy, int sz, VoxyLodTile plan, VoxyFaceMaterials materials) {
        int waterMaterial = materials.waterId();
        var engine = instance.getOrCreate(id, true);
        if (engine == null) return MISSING;
        try (var records = records(engine, materials)) {
            int grid = 1 << plan.gridLod();
            var pages = new TilePages(engine);
            var solids = new VoxyMacroFaces(sx << 4, sy << 4, sz << 4, grid, WorldEngine.MAX_LOD_LAYER,
                    plan, records::voxel, records::face);
            var shape = new VoxyMacroShape(sx << 4, sy << 4, sz << 4, grid, solids.pitch(), plan,
                    pages::cell, records::voxel, Mapper::isAir, pages::containsPanes);
            var panes = solids.pitch() == 1
                    ? new VoxyMacroPanes(sx << 4, sy << 4, sz << 4, records, pages::loadedPanes) : null;
            var packed = VoxySurface.mesh(64 / grid, grid, true, waterMaterial, (x, y, z) -> {
                int dx = x * grid, dz = z * grid;
                int bx = (sx << 4) + dx, by = (sy << 4) + y * grid, bz = (sz << 4) + dz;
                int blend = shape.phase(x, z);
                if (blend < 0) return 0;
                int fine = 1 + (blend >> 8);
                int a = pages.surface(fine, bx, by, bz, grid);
                int fraction = blend & 255;
                if (fraction == 0) return a;
                int b = pages.surface(fine + 1, bx, by, bz, grid);
                return VoxyLodTile.blendCells(a, b, fraction, bx >> fine, by >> fine, bz >> fine);
            }, solids, shape, panes);
            return new RtTerrainMesher.CpuSection(packed, null);
        } finally {
            engine.releaseRef();
        }
    }

    /** Per-mesh page cache, including misses. Refine only the elevation of recorded water. */
    private final class TilePages {
        // Solid colors always have alpha FF, water heights use 01..90, and air is zero.
        static final int ABSENT = 0x010000;
        private final WorldEngine engine;
        private static final int[] NO_PAGE = {ABSENT};
        private final int[][][] pages = new int[WorldEngine.MAX_LOD_LAYER + 1][][];
        private final long[] paneSections = new long[64];

        TilePages(WorldEngine engine) {
            this.engine = engine;
        }

        int cell(int lod, int x, int y, int z) {
            int shift = 5 + lod;
            int px = x >> shift, py = y >> shift, pz = z >> shift;
            // A 64-block aligned tile, its one-cell halo and the adjacent parent cells
            // span at most four consecutive 32-block pages on each axis, even at L0.
            int slot = (px & 3) | ((pz & 3) << 2) | ((py & 3) << 4);
            int[][] layer = pages[lod];
            if (layer == null) pages[lod] = layer = new int[64][];
            int[] page = layer[slot];
            if (page == null) {
                Snapshot snapshot = readSnapshot(engine, new Tile(lod, px, py, pz));
                if (lod == 1) paneSections[slot] = snapshot.paneSections;
                int[] colors = snapshot.colors;
                page = colors == null ? NO_PAGE : colors;
                layer[slot] = page;
            }
            return sample(page, x >> lod, y >> lod, z >> lod);
        }

        boolean containsPanes(int x, int y, int z) {
            cell(1, x, y, z);
            return loadedPanes(x, y, z);
        }

        // Roof refinement only uses pane indexes from color pages the existing mesh already needed.
        boolean loadedPanes(int x, int y, int z) {
            int slot = ((x >> 6) & 3) | (((z >> 6) & 3) << 2) | (((y >> 6) & 3) << 4);
            return (paneSections[slot] & paneSectionBit(x >> 1, y >> 1, z >> 1)) != 0;
        }

        int surface(int preferred, int x, int y, int z, int grid) {
            for (int n = 0; n <= WorldEngine.MAX_LOD_LAYER; n++) {
                int lod = preferred + n <= WorldEngine.MAX_LOD_LAYER ? preferred + n : WorldEngine.MAX_LOD_LAYER - n;
                int cell = cell(lod, x, y, z);
                if (cell != ABSENT) return VoxySurface.isWater(cell) ? waterCell(lod, x, y, z, grid, cell) : cell;
            }
            return 0;
        }

        int waterCell(int lod, int x, int y, int z, int grid, int cell) {
            int width = 1 << lod;
            int bottom = y & -width;
            int surface = (bottom + width - 1) * 9 + (cell >>> 24);
            int above = cell(lod, x, bottom + width, z);
            if (above != ABSENT && above != 0) return VoxySurface.water(cell, grid * 9);

            // Horizontal shape stays at the selected LOD. At a free surface the representative
            // coarse cell can span both air and water. Recover its recorded level at the column centre.
            int cx = (x & -width) + width / 2, cz = (z & -width) + width / 2;
            for (int dy = width - 1; dy >= 0 && lod > 0; dy--) {
                int fine = cell(0, cx, bottom + dy, cz);
                if (fine == ABSENT) break;
                if (VoxySurface.isWater(fine)) {
                    surface = (bottom + dy) * 9 + (fine >>> 24);
                    break;
                }
            }
            int height = Math.min(grid * 9, surface - y * 9);
            return height <= 0 ? 0 : VoxySurface.water(cell, height);
        }
    }

    @Override int radiusChunks() {
        return Math.max(0, Math.round(VoxyConfig.CONFIG.sectionRenderDistance * 32));
    }

    VoxyRecords records(WorldEngine engine, VoxyFaceMaterials materials) {
        var mapper = engine.getMapper();
        return new VoxyRecords(engine, level, biome -> recordedBiome(mapper, biome), materials);
    }

    @Override RtTerrainMesher.CpuSection mesh(int sx, int sy, int sz, int waterMaterial,
            Function<BlockAndTintGetter, RtTerrainMesher.CpuSection> modelMesh) {
        var engine = instance.getOrCreate(id, true);
        if (engine == null) return MISSING;
        int[][] coarse;
        try (var records = records(engine, null)) {
            long center = records.voxel(0, sx << 4, sy << 4, sz << 4);
            if (center != VoxyRecords.ABSENT) {
                if (!records.captureSection(sx, sy, sz)) return new RtTerrainMesher.CpuSection(null, null);
                return modelMesh.apply(records);
            }
            var coarseCenter = read(engine, new Tile(1, sx >> 2, sy >> 2, sz >> 2));
            if (coarseCenter == null) return MISSING;
            if (coarseCenter == AIR) return new RtTerrainMesher.CpuSection(null, null);
            coarse = neighborhood(engine, 1, sx, sy, sz);
        } finally {
            engine.releaseRef();
        }
        var packed = VoxySurface.mesh(16, 1, false, waterMaterial, (x,y,z) -> {
            int bx = (sx << 4) + x, by = (sy << 4) + y, bz = (sz << 4) + z;
            int[] lod = coarse[slot(bx >> 6, by >> 6, bz >> 6)];
            return sample(lod, bx >> 1, by >> 1, bz >> 1);
        });
        return new RtTerrainMesher.CpuSection(packed, null);
    }

    private static int sample(int[] colors, int x, int y, int z) {
        if (colors == null) return 0;
        return colors.length == 1 ? colors[0] : colors[(x & 31) | ((z & 31) << 5) | ((y & 31) << 10)];
    }

    private static int slot(int x, int y, int z) {
        return (x & 1) | ((z & 1) << 1) | ((y & 1) << 2);
    }

    private int[][] neighborhood(WorldEngine engine, int lod, int sx, int sy, int sz) {
        int shift = 5 + lod;
        int ox = sx << 4, oy = sy << 4, oz = sz << 4;
        int[][] result = new int[8][];
        for (int y = (oy - 1) >> shift; y <= (oy + 16) >> shift; y++)
            for (int z = (oz - 1) >> shift; z <= (oz + 16) >> shift; z++)
                for (int x = (ox - 1) >> shift; x <= (ox + 16) >> shift; x++)
                    result[slot(x,y,z)] = read(engine, new Tile(lod, x, y, z));
        return result;
    }

    private int[] read(WorldEngine engine, Tile key) {
        return readSnapshot(engine, key).colors;
    }

    private synchronized Snapshot readSnapshot(WorldEngine engine, Tile key) {
        long now = System.nanoTime();
        var cached = cache.get(key);
        if (cached != null && now - cached.timestamp < 10_000_000_000L) return cached;
        var section = engine.acquireIfExists(key.lod, key.x, key.y, key.z);
        int[] colors = null;
        if (section != null) {
            try {
                section.copyDataTo(pageData);
            } finally {
                section.release();
            }
            colors = decodePage(engine.getMapper());
        }
        long panes = key.lod == 1 && colors != null && colors != AIR ? findPaneSections(engine.getMapper()) : 0L;
        var snapshot = new Snapshot(colors, panes, now);
        cache.put(key, snapshot);
        if (cache.size() > 192) cache.pollFirstEntry();
        return snapshot;
    }

    // Each L1 page spans 4x4x4 vanilla sections. Classify a state's pane type once;
    // builds that reuse this color snapshot also reuse its 64 section bits.
    private long findPaneSections(Mapper mapper) {
        if (paneTypes.length < palette.length) paneTypes = Arrays.copyOf(paneTypes, palette.length);
        long sections = 0L;
        for (int i = 0; i < pageData.length; i++) {
            int id = Mapper.getBlockId(pageData[i]);
            if (id == 0) continue;
            byte type = paneTypes[id];
            if (type == 0) {
                var block = mapper.getBlockStateFromBlockId(id).getBlock();
                paneTypes[id] = type = (byte)((block == Blocks.GLASS_PANE || block instanceof StainedGlassPaneBlock) ? 1 : -1);
            }
            if (type > 0) sections |= paneSectionBit(i, i >> 10, i >> 5);
        }
        return sections;
    }

    static long paneSectionBit(int x, int y, int z) {
        // Input is in L1 voxel coordinates, packed in x/z/y order by WorldSection.
        return 1L << (((x >> 3) & 3) | (((z >> 3) & 3) << 2) | (((y >> 3) & 3) << 4));
    }

    private int[] decodePage(Mapper mapper) {
        int first = voxelColor(mapper, pageData[0]);
        for (int i = 1; i < pageData.length; i++) {
            int value = voxelColor(mapper, pageData[i]);
            if (value == first) continue;
            int[] colors = new int[pageData.length];
            Arrays.fill(colors, 0, i, first);
            colors[i] = value;
            for (int j = i + 1; j < colors.length; j++) colors[j] = voxelColor(mapper, pageData[j]);
            return colors;
        }
        return first == 0 ? AIR : new int[]{first};
    }

    private int voxelColor(Mapper mapper, long voxel) {
        int block = Mapper.getBlockId(voxel);
        if (block >= palette.length) {
            int oldSize = palette.length;
            palette = Arrays.copyOf(palette, Math.max(block + 1, oldSize * 2));
            Arrays.fill(palette, oldSize, palette.length, UNKNOWN_COLOR);
        }
        int value = palette[block];
        if (value == UNKNOWN_COLOR) palette[block] = value = color(mapper, block);
        if (!VoxySurface.isWater(value)) return value;
        int biome = Mapper.getBiomeId(voxel);
        int tint = waterTints[biome];
        if (tint == -1) waterTints[biome] = tint = waterTint(mapper, biome);
        return VoxySurface.water(tint, value >>> 24);
    }

    private Holder<Biome> recordedBiome(Mapper mapper, int id) {
        var cached = recordedBiomes.get(id);
        return cached != null ? cached : resolveBiome(mapper, id);
    }

    private synchronized Holder<Biome> resolveBiome(Mapper mapper, int id) {
        if (id >= biomeEntries.length) biomeEntries = mapper.getBiomeEntries();
        if (id < biomeEntries.length && biomeEntries[id] != null) {
            var key = Identifier.tryParse(biomeEntries[id].biome);
            var biome = key == null ? null : biomes.get(key).orElse(null);
            if (biome != null) {
                recordedBiomes.set(id, biome);
                return biome;
            }
        }
        return biomes.getOrThrow(Biomes.PLAINS);
    }

    private int waterTint(Mapper mapper, int id) {
        return recordedBiome(mapper, id).value().getWaterColor();
    }

    private static int color(Mapper mapper, int block) {
        var state = mapper.getBlockStateFromBlockId(block);
        if (state.isAir() || (state.getRenderShape() == net.minecraft.world.level.block.RenderShape.INVISIBLE
                && state.getFluidState().isEmpty())) return 0;
        var fluid = state.getFluidState();
        if (fluid.is(FluidTags.WATER) && state.getCollisionShape(EmptyBlockGetter.INSTANCE, BlockPos.ZERO).isEmpty())
            return VoxySurface.water(0, Math.round(fluid.getOwnHeight() * 9));
        var color = state.getMapColor(EmptyBlockGetter.INSTANCE, BlockPos.ZERO);
        return 0xff000000 | (color == MapColor.NONE ? 0xa5a7a4 : color.col);
    }
}
