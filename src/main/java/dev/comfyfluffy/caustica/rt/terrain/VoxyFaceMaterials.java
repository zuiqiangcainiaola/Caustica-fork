package dev.comfyfluffy.caustica.rt.terrain;

import dev.comfyfluffy.caustica.rt.material.RtMaterialRegistry;
import net.minecraft.client.color.block.BlockColors;
import net.minecraft.client.color.block.BlockTintSource;
import net.minecraft.client.renderer.block.BlockAndTintGetter;
import net.minecraft.client.renderer.block.BlockStateModelSet;
import net.minecraft.client.renderer.block.dispatch.BlockStateModelPart;
import net.minecraft.client.renderer.chunk.ChunkSectionLayer;
import net.minecraft.client.resources.model.geometry.BakedQuad;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.StainedGlassPaneBlock;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayList;
import java.util.concurrent.ConcurrentHashMap;

/** Resource-epoch-local baked face materials for the solid faces of coarse Voxy geometry. */
final class VoxyFaceMaterials {
    private static final Direction[] NORMALS = {
            Direction.WEST, Direction.EAST, Direction.DOWN, Direction.UP, Direction.NORTH, Direction.SOUTH
    };
    private record Face(int materialId, BlockTintSource tint) {}

    private record RoofShape(Pane pane, boolean thinCap) {}

    record Pane(int axis, int[] projected, int[] glass) {
        int projected(int axis, int sign) {
            return projected[axis * 2 + (sign > 0 ? 1 : 0)];
        }

        int material(int axis, int sign) {
            return glass[axis * 2 + (sign > 0 ? 1 : 0)];
        }
    }

    private final BlockStateModelSet models;
    private final BlockColors colors;
    private final RtMaterialRegistry.Snapshot materials;
    private final ConcurrentHashMap<BlockState, Face[]> byState = new ConcurrentHashMap<>();

    private final ConcurrentHashMap<BlockState, RoofShape> roofShapes = new ConcurrentHashMap<>();

    VoxyFaceMaterials(BlockStateModelSet models, BlockColors colors, RtMaterialRegistry.Snapshot materials) {
        this.models = models;
        this.colors = colors;
        this.materials = materials;
    }

    boolean matches(BlockStateModelSet models, RtMaterialRegistry.Snapshot materials) {
        return this.models == models && this.materials == materials;
    }

    int waterId() {
        return materials.waterId();
    }

    long face(BlockState state, BlockAndTintGetter view, BlockPos pos, int axis, int sign) {
        Face face = byState.computeIfAbsent(state, this::bake)[axis * 2 + (sign > 0 ? 1 : 0)];
        if (face == null) return -1L;
        int tint = face.tint == null ? 0xffffff : face.tint.colorInWorld(state, view, pos);
        return ((long) face.materialId << 32) | (tint & 0xffffffL);
    }

    Pane pane(BlockState state) {
        if (state.getBlock() != Blocks.GLASS_PANE && !(state.getBlock() instanceof StainedGlassPaneBlock)) return null;
        return roofShapes.computeIfAbsent(state, this::bakeRoofShape).pane;
    }

    boolean thinCap(BlockState state) {
        return roofShapes.computeIfAbsent(state, this::bakeRoofShape).thinCap;
    }

    private RoofShape bakeRoofShape(BlockState state) {
        var parts = new ArrayList<BlockStateModelPart>();
        models.get(state).collectParts(RandomSource.create(42L), parts);
        var quads = new ArrayList<BakedQuad>();
        for (var part : parts) {
            for (var quad : part.getQuads(null)) quads.add(quad);
            for (var normal : NORMALS) {
                for (var quad : part.getQuads(normal)) quads.add(quad);
            }
        }
        if (quads.isEmpty()) return new RoofShape(null, false);
        float[] lo = {1, 1, 1}, hi = {0, 0, 0};
        for (var quad : quads) {
            for (int d = 0; d < 3; d++) {
                lo[d] = Math.min(lo[d], Math.min(Math.min(quad.position0().get(d), quad.position1().get(d)),
                        Math.min(quad.position2().get(d), quad.position3().get(d))));
                hi[d] = Math.max(hi[d], Math.max(Math.max(quad.position0().get(d), quad.position1().get(d)),
                        Math.max(quad.position2().get(d), quad.position3().get(d))));
            }
        }
        boolean cap = lo[1] >= 0 && hi[1] <= 1 && hi[1] - lo[1] <= 2f / 16;
        if (!state.getFluidState().isEmpty() || lo[1] != 0 || hi[1] != 1)
            return new RoofShape(null, cap);
        int axis = lo[0] == 7f / 16 && hi[0] == 9f / 16 && lo[2] == 0 && hi[2] == 1 ? 0
                : lo[2] == 7f / 16 && hi[2] == 9f / 16 && lo[0] == 0 && hi[0] == 1 ? 2 : -1;
        if (axis < 0) return new RoofShape(null, cap);

        int[] glass = new int[6], projected = new int[6];
        for (int i = 0; i < NORMALS.length; i++) {
            var direction = NORMALS[i];
            float plane = (i & 1) == 0 ? lo[i / 2] : hi[i / 2];
            BakedQuad chosen = null;
            float faceArea = 0;
            for (var quad : quads) {
                if (quad.direction() != direction) continue;
                var info = quad.materialInfo();
                int d = i / 2;
                if (info.layer() != ChunkSectionLayer.TRANSLUCENT || info.isTinted()
                        || quad.position0().get(d) != plane || quad.position1().get(d) != plane
                        || quad.position2().get(d) != plane || quad.position3().get(d) != plane)
                    return new RoofShape(null, cap);
                if (chosen != null && info.sprite() != chosen.materialInfo().sprite())
                    return new RoofShape(null, cap);
                chosen = quad;
                faceArea += area(quad, direction) * 0.5f;
            }
            if (chosen == null || faceArea != (i / 2 == axis ? 1f : 2f / 16))
                return new RoofShape(null, cap);
            var sprite = chosen.materialInfo().sprite();
            projected[i] = materials.resolveProjectedFace(sprite, state);
            glass[i] = materials.resolveProjectedFace(sprite, state, true);
            if (projected[i] < 0 || glass[i] < 0
                    || materials.material(glass[i]).model() != RtMaterialRegistry.MODEL_DIELECTRIC)
                return new RoofShape(null, cap);
        }
        return new RoofShape(new Pane(axis, projected, glass), cap);
    }

    private Face[] bake(BlockState state) {
        var parts = new ArrayList<BlockStateModelPart>();
        models.get(state).collectParts(RandomSource.create(42L), parts);
        Face[] faces = new Face[NORMALS.length];
        for (int i = 0; i < NORMALS.length; i++) {
            Direction direction = NORMALS[i];
            BakedQuad chosen = null;
            for (var part : parts) {
                for (var quad : part.getQuads(direction)) chosen = choose(chosen, quad, direction);
                for (var quad : part.getQuads(null)) chosen = choose(chosen, quad, direction);
            }
            if (chosen == null) continue;
            var info = chosen.materialInfo();
            int materialId = materials.resolveProjectedFace(info.sprite(), state);
            if (materialId >= 0) {
                faces[i] = new Face(materialId, info.isTinted() ? colors.getTintSource(state, info.tintIndex()) : null);
            }
        }
        return faces;
    }

    private static BakedQuad choose(BakedQuad chosen, BakedQuad quad, Direction direction) {
        if (quad.direction() != direction) return chosen;
        if (chosen == null) return quad;
        // A window pane can expose both its broad glass surface and a thin frame on this axis.
        float delta = area(quad, direction) - area(chosen, direction);
        if (delta != 0f) return delta > 0f ? quad : chosen;
        // Keep the opaque base when a cutout overlay covers the same area.
        return chosen.materialInfo().layer() != ChunkSectionLayer.SOLID
                && quad.materialInfo().layer() == ChunkSectionLayer.SOLID ? quad : chosen;
    }

    private static float area(BakedQuad quad, Direction normal) {
        var a = quad.position0();
        var b = quad.position1();
        var c = quad.position2();
        var d = quad.position3();
        float x = c.x() - a.x(), y = c.y() - a.y(), z = c.z() - a.z();
        float dx = d.x() - b.x(), dy = d.y() - b.y(), dz = d.z() - b.z();
        return Math.abs(switch (normal.getAxis()) {
            case X -> y * dz - z * dy;
            case Y -> z * dx - x * dz;
            case Z -> x * dy - y * dx;
        });
    }
}
