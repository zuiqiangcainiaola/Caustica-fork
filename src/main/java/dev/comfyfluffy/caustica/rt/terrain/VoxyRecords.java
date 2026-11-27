package dev.comfyfluffy.caustica.rt.terrain;

import it.unimi.dsi.fastutil.longs.Long2IntOpenHashMap;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import me.cortex.voxy.common.world.WorldEngine;
import me.cortex.voxy.common.world.WorldSection;
import me.cortex.voxy.common.world.other.Mapper;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.world.level.CardinalLighting;
import net.minecraft.world.level.ColorResolver;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.lighting.LevelLightEngine;
import net.minecraft.world.level.material.FluidState;

import java.util.IdentityHashMap;
import java.util.function.IntFunction;

/** A mesh job's recorded blocks, including their actual state, biome and packed light. */
final class VoxyRecords implements RtRainView, VoxyMacroPanes.Records, AutoCloseable {
    static final long ABSENT = -1L;
    private static final int WIDTH = 18; // a 16³ section and its face-culling/fluid neighbours

    private final WorldEngine engine;
    private final Mapper mapper;
    private final ClientLevel level;
    private final IntFunction<Holder<Biome>> biomes;
    private final VoxyFaceMaterials materials;
    private final Long2ObjectOpenHashMap<WorldSection> pages = new Long2ObjectOpenHashMap<>();
    private final IdentityHashMap<ColorResolver, Long2IntOpenHashMap> tints = new IdentityHashMap<>();
    private final BlockPos.MutableBlockPos facePos = new BlockPos.MutableBlockPos();
    private long faceVoxel;
    private int minX, minY, minZ;
    private long[] neighborhood;
    private final int blendRadius;

    VoxyRecords(WorldEngine engine, ClientLevel level, IntFunction<Holder<Biome>> biomes, VoxyFaceMaterials materials) {
        this.engine = engine;
        this.mapper = engine.getMapper();
        this.level = level;
        this.biomes = biomes;
        this.materials = materials;
        this.blendRadius = Minecraft.getInstance().options.biomeBlendRadius().get();
    }

    private WorldSection page(int lod, int px, int py, int pz) {
        long key = WorldEngine.getWorldSectionId(lod, px, py, pz);
        var section = pages.get(key);
        if (section == null && !pages.containsKey(key)) {
            section = engine.acquireIfExists(lod, px, py, pz);
            pages.put(key, section);
        }
        return section;
    }

    /** Coordinates are in world blocks at every LOD. A stored air voxel is distinct from a missing page. */
    long voxel(int lod, int x, int y, int z) {
        int cx = x >> lod, cy = y >> lod, cz = z >> lod;
        var section = page(lod, cx >> 5, cy >> 5, cz >> 5);
        return section == null ? ABSENT
                : section._unsafeGetRawDataArray()[WorldSection.getIndex(cx & 31, cy & 31, cz & 31)];
    }

    @Override public long get(int lod, int x, int y, int z) {
        return voxel(lod, x, y, z);
    }

    @Override public VoxyFaceMaterials.Pane roofPane(long voxel) {
        return voxel == ABSENT || Mapper.isAir(voxel) ? null
                : materials.pane(mapper.getBlockStateFromBlockId(Mapper.getBlockId(voxel)));
    }

    @Override public boolean isAir(long voxel) {
        return Mapper.isAir(voxel);
    }

    @Override public boolean dry(long voxel) {
        return voxel != ABSENT && (Mapper.isAir(voxel)
                || mapper.getBlockStateFromBlockId(Mapper.getBlockId(voxel)).getFluidState().isEmpty());
    }

    @Override public boolean thinRoofCap(long voxel) {
        return voxel != ABSENT && !Mapper.isAir(voxel)
                && materials.thinCap(mapper.getBlockStateFromBlockId(Mapper.getBlockId(voxel)));
    }

    /** Material ID in bits 32..63 and the model's 24-bit RGB tint below it, or -1 if unresolved. */
    @Override public long face(long voxel, int x, int y, int z, int axis, int sign) {
        if (voxel == ABSENT || Mapper.isAir(voxel)) return -1L;
        var state = mapper.getBlockStateFromBlockId(Mapper.getBlockId(voxel));
        if (state.getRenderShape() != RenderShape.MODEL) return -1L;
        faceVoxel = voxel;
        facePos.set(x, y, z);
        return materials.face(state, this, facePos, axis, sign);
    }

    boolean captureSection(int sx, int sy, int sz) {
        int x = sx << 4, y = sy << 4, z = sz << 4;
        var center = page(0, x >> 5, y >> 5, z >> 5);
        if (center.getNonEmptyBlockCount() == 0 || !hasBlocks(center, x, y, z)) return false;
        minX = x - 1;
        minY = y - 1;
        minZ = z - 1;
        neighborhood = new long[WIDTH * WIDTH * WIDTH];
        for (int dy = 0; dy < WIDTH; dy++) {
            for (int dz = 0; dz < WIDTH; dz++) {
                int wy = minY + dy, wz = minZ + dz;
                for (int dx = 0; dx < WIDTH;) {
                    int wx = minX + dx;
                    int length = Math.min(WIDTH - dx, 32 - (wx & 31));
                    var neighbor = page(0, wx >> 5, wy >> 5, wz >> 5);
                    int row = (dy * WIDTH + dz) * WIDTH + dx;
                    if (neighbor == null) {
                        for (int i = 0; i < length; i++) neighborhood[row + i] = voxel(1, wx + i, wy, wz);
                    } else {
                        int index = WorldSection.getIndex(wx & 31, wy & 31, wz & 31);
                        System.arraycopy(neighbor._unsafeGetRawDataArray(), index, neighborhood, row, length);
                    }
                    dx += length;
                }
            }
        }
        return true;
    }

    private static boolean hasBlocks(WorldSection page, int x, int y, int z) {
        long[] data = page._unsafeGetRawDataArray();
        for (int dy = 0; dy < 16; dy++) {
            for (int dz = 0; dz < 16; dz++) {
                int row = WorldSection.getIndex(x & 31, (y + dy) & 31, (z + dz) & 31);
                for (int dx = 0; dx < 16; dx++) if (!Mapper.isAir(data[row + dx])) return true;
            }
        }
        return false;
    }

    private long sample(int x, int y, int z) {
        if (neighborhood != null) {
            int dx = x - minX, dy = y - minY, dz = z - minZ;
            if ((dx | dy | dz) >= 0 && dx < WIDTH && dy < WIDTH && dz < WIDTH)
                return neighborhood[(dy * WIDTH + dz) * WIDTH + dx];
        } else if (x == facePos.getX() && y == facePos.getY() && z == facePos.getZ()) {
            return faceVoxel;
        }
        long value = voxel(0, x, y, z);
        return value == ABSENT ? voxel(1, x, y, z) : value;
    }

    private long sample(BlockPos pos) {
        return sample(pos.getX(), pos.getY(), pos.getZ());
    }

    @Override public BlockState getBlockState(BlockPos pos) {
        long value = sample(pos);
        return value == ABSENT || Mapper.isAir(value) ? Blocks.AIR.defaultBlockState()
                : mapper.getBlockStateFromBlockId(Mapper.getBlockId(value));
    }

    @Override public FluidState getFluidState(BlockPos pos) { return getBlockState(pos).getFluidState(); }
    @Override public BlockEntity getBlockEntity(BlockPos pos) { return null; }
    @Override public CardinalLighting cardinalLighting() { return level.cardinalLighting(); }
    @Override public LevelLightEngine getLightEngine() { return level.getLightEngine(); }
    @Override public int getMinY() { return level.getMinY(); }
    @Override public int getHeight() { return level.getHeight(); }
    @Override public boolean hasBiomes() { return true; }

    @Override public int getBrightness(LightLayer layer, BlockPos pos) {
        long value = sample(pos);
        if (value == ABSENT) return 0;
        int light = Mapper.getLightId(value);
        return layer == LightLayer.SKY ? light & 15 : light >> 4;
    }

    @Override public int getRawBrightness(BlockPos pos, int skyDarken) {
        return Math.max(getBrightness(LightLayer.BLOCK, pos), getBrightness(LightLayer.SKY, pos) - skyDarken);
    }

    @Override public Holder<Biome> getBiomeFabric(BlockPos pos) {
        long value = sample(pos);
        return biomes.apply(value == ABSENT ? 0 : Mapper.getBiomeId(value));
    }

    @Override public boolean rainBiomeAt(BlockPos pos) {
        return getBiomeFabric(pos).value().getPrecipitationAt(pos, level.getSeaLevel()) == Biome.Precipitation.RAIN;
    }

    @Override public int getBlockTint(BlockPos pos, ColorResolver resolver) {
        var biome = getBiomeFabric(pos).value();
        if (materials != null || blendRadius == 0) return resolver.getColor(biome, pos.getX(), pos.getZ());
        var cache = tints.computeIfAbsent(resolver, ignored -> new Long2IntOpenHashMap());
        long key = pos.asLong();
        int cached = cache.getOrDefault(key, -1);
        if (cached >= 0) return cached;
        int r = 0, g = 0, b = 0;
        for (int z = pos.getZ() - blendRadius; z <= pos.getZ() + blendRadius; z++) {
            for (int x = pos.getX() - blendRadius; x <= pos.getX() + blendRadius; x++) {
                long neighbor = sample(x, pos.getY(), z);
                // Voxy does not store biome identity on air. Keep this surface's biome in those gaps.
                var sampleBiome = neighbor == ABSENT || Mapper.isAir(neighbor) ? biome
                        : biomes.apply(Mapper.getBiomeId(neighbor)).value();
                int color = resolver.getColor(sampleBiome, x, z);
                r += (color >> 16) & 255;
                g += (color >> 8) & 255;
                b += color & 255;
            }
        }
        int width = blendRadius * 2 + 1;
        int count = width * width;
        int color = (r / count << 16) | (g / count << 8) | b / count;
        cache.put(key, color);
        return color;
    }

    @Override public void close() {
        for (var section : pages.values()) if (section != null) section.release();
    }
}
