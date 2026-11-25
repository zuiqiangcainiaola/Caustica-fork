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
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayList;
import java.util.concurrent.ConcurrentHashMap;

/** Resource-epoch-local baked face materials for the solid faces of coarse Voxy geometry. */
final class VoxyFaceMaterials {
    private static final Direction[] NORMALS = {
            Direction.WEST, Direction.EAST, Direction.DOWN, Direction.UP, Direction.NORTH, Direction.SOUTH
    };
    private record Face(int materialId, BlockTintSource tint) {}

    private final BlockStateModelSet models;
    private final BlockColors colors;
    private final RtMaterialRegistry.Snapshot materials;
    private final ConcurrentHashMap<BlockState, Face[]> byState = new ConcurrentHashMap<>();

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
