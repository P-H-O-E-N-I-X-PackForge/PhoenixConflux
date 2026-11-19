package net.phoenix.conflux.common.structure;

import net.minecraft.core.BlockPos;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.BoundingBox;

/**
 * Where a structure's flat pad meets the land, the land is eased into the pad: each column's top is moved part of the
 * way from where it is to the height of the pad, more the closer it is to the pad, so the land rises or falls into it
 * in one smooth slope whichever side is higher. The cut or built-up ground keeps what the column wore on top.
 *
 * Each column is handled on its own, from what is in it, so it comes out the same whichever chunk is built first.
 */
public final class TerrainBlend {

    /** How far past the pad the ground is eased, in blocks. */
    public static final int MARGIN = 9;

    /** The most the ground is built up or cut down in one column. */
    private static final int REACH = 14;

    private TerrainBlend() {}

    /**
     * Eases the ground around a pad. {@code x1..x2} and {@code z1..z2} are the pad, as offsets from {@code origin}
     * (the first free block above the pad's ground, so the pad's own surface is at -1). Only columns inside
     * {@code box} are touched.
     */
    public static void ring(WorldGenLevel level, BoundingBox box, BlockPos origin, int x1, int z1, int x2, int z2,
                            int top) {
        for (int x = x1 - MARGIN; x <= x2 + MARGIN; x++) {
            for (int z = z1 - MARGIN; z <= z2 + MARGIN; z++) {
                int outX = Math.max(Math.max(x1 - x, 0), x - x2);
                int outZ = Math.max(Math.max(z1 - z, 0), z - z2);
                if (outX == 0 && outZ == 0) continue;
                double d = Math.sqrt(outX * outX + outZ * outZ);
                if (d > MARGIN) continue;
                int wx = origin.getX() + x;
                int wz = origin.getZ() + z;
                if (wx < box.minX() || wx > box.maxX() || wz < box.minZ() || wz > box.maxZ()) continue;
                ease(level, box, origin, x, z, d, top);
            }
        }
    }

    private static boolean loose(BlockState state) {
        return state.canBeReplaced() || state.is(BlockTags.LEAVES) || state.is(BlockTags.LOGS);
    }

    private static void ease(WorldGenLevel level, BoundingBox box, BlockPos origin, int x, int z, double d, int top) {
        int highest = Math.min(top + REACH, box.maxY() - origin.getY());
        int lowest = Math.max(-REACH - 2, box.minY() - origin.getY());
        int ground = Integer.MIN_VALUE;
        BlockState topState = null;
        BlockState under = null;
        for (int y = highest; y >= lowest; y--) {
            BlockPos pos = origin.offset(x, y, z);
            BlockState state = level.getBlockState(pos);
            if (state.isAir() || loose(state)) continue;
            if (!state.getFluidState().isEmpty()) return;
            ground = y;
            topState = state;
            BlockState next = level.getBlockState(pos.below());
            under = next.isAir() || !next.getFluidState().isEmpty() ? state : next;
            break;
        }
        if (topState == null) return;

        double t = d / (MARGIN + 1.0);
        t = t * t * (3.0 - 2.0 * t);
        int target = (int) Math.round(-1 + (ground + 1) * t);
        if (target == ground) return;

        if (target < ground) {
            for (int y = ground; y > target; y--) set(level, box, origin, x, y, z, Blocks.AIR.defaultBlockState());
            set(level, box, origin, x, target, z, topState);
            // plants and the like that stood on the old top
            for (int y = ground + 1; y <= ground + 3; y++) {
                BlockPos pos = origin.offset(x, y, z);
                if (box.isInside(pos) && !level.getBlockState(pos).isAir() && loose(level.getBlockState(pos))) {
                    level.setBlock(pos, Blocks.AIR.defaultBlockState(), 2);
                }
            }
        } else {
            for (int y = ground; y < target; y++) set(level, box, origin, x, y, z, under);
            set(level, box, origin, x, target, z, topState);
        }
    }

    private static void set(WorldGenLevel level, BoundingBox box, BlockPos origin, int x, int y, int z,
                            BlockState state) {
        BlockPos pos = origin.offset(x, y, z);
        if (box.isInside(pos)) level.setBlock(pos, state, 2);
    }
}
