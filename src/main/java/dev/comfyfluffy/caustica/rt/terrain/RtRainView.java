package dev.comfyfluffy.caustica.rt.terrain;

import net.minecraft.client.renderer.block.BlockAndTintGetter;
import net.minecraft.core.BlockPos;

/** Shared wet-surface sampling with the light and biome supplied by the section's own source. */
interface RtRainView extends BlockAndTintGetter {
    boolean rainBiomeAt(BlockPos pos);

    default void rainExposureCorners(BlockPos pos, int[] sky, float[] out) {
        BlockPos.MutableBlockPos sample = new BlockPos.MutableBlockPos();
        for (int z = 0; z < 3; z++) {
            for (int x = 0; x < 3; x++) {
                sample.set(pos.getX() + x - 1, pos.getY() + 1, pos.getZ() + z - 1);
                sky[x + z * 3] = canSeeSky(sample) ? 1 : 0;
            }
        }
        RtRainExposure.corners(sky, out);
    }

    default float rainExposureBeyondBlock(BlockPos pos, float localX, float localZ, int[] sky, float[] corners) {
        int dx = (int) Math.floor(localX);
        int dz = (int) Math.floor(localZ);
        BlockPos.MutableBlockPos tile = new BlockPos.MutableBlockPos(
                pos.getX() + dx, pos.getY(), pos.getZ() + dz);
        rainExposureCorners(tile, sky, corners);
        return RtRainExposure.at(corners, localX - dx, localZ - dz);
    }

    default void rainSideSamples(BlockPos pos, float nx, float nz, int[] sky) {
        BlockPos.MutableBlockPos sample = new BlockPos.MutableBlockPos();
        if (Math.abs(nx) >= Math.abs(nz)) {
            int outsideX = pos.getX() + (nx > 0.0f ? 1 : -1);
            for (int i = 0; i < 3; i++) {
                sample.set(outsideX, pos.getY(), pos.getZ() + i - 1);
                sky[i] = canSeeSky(sample) ? 1 : 0;
            }
        } else {
            int outsideZ = pos.getZ() + (nz > 0.0f ? 1 : -1);
            for (int i = 0; i < 3; i++) {
                sample.set(pos.getX() + i - 1, pos.getY(), outsideZ);
                sky[i] = canSeeSky(sample) ? 1 : 0;
            }
        }
    }
}
