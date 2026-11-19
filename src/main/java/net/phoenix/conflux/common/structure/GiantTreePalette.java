package net.phoenix.conflux.common.structure;

import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LadderBlock;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;

import java.util.EnumMap;
import java.util.Map;

/** The blocks a giant tree of each theme is built from. */
public final class GiantTreePalette {

    private static final Map<GiantTreeShape.Theme, GiantTreePalette> PALETTES = new EnumMap<>(
            GiantTreeShape.Theme.class);

    private final BlockState log;
    private final BlockState leaves;
    private final BlockState accent;
    private final BlockState rootAccent;
    private final BlockState plank;
    private final Block stair;
    private final BlockState fence;

    private GiantTreePalette(BlockState log, BlockState leaves, BlockState accent, BlockState rootAccent,
                             Block plank, Block stair, Block fence) {
        this.plank = plank.defaultBlockState();
        this.stair = stair;
        this.fence = fence.defaultBlockState();
        this.log = log;
        this.leaves = leaves.getBlock() instanceof LeavesBlock ? leaves.setValue(LeavesBlock.PERSISTENT, true) :
                leaves;
        this.accent = accent;
        this.rootAccent = rootAccent;
    }

    private static Block resolve(String id, Block fallback) {
        Block block = BuiltInRegistries.BLOCK.get(ResourceLocation.parse(id));
        return block == Blocks.AIR ? fallback : block;
    }

    public static synchronized GiantTreePalette of(GiantTreeShape.Theme theme) {
        return PALETTES.computeIfAbsent(theme, t -> switch (t) {
            case VOID -> new GiantTreePalette(
                    resolve("phoenixconflux:void_log", Blocks.DARK_OAK_LOG).defaultBlockState(),
                    resolve("phoenixconflux:void_leaves", Blocks.AZALEA_LEAVES).defaultBlockState(),
                    resolve("phoenixconflux:blue_bioshroom_block_glowing", Blocks.SEA_LANTERN).defaultBlockState(),
                    Blocks.CRYING_OBSIDIAN.defaultBlockState(), Blocks.WARPED_PLANKS, Blocks.WARPED_STAIRS,
                    Blocks.WARPED_FENCE);
            case SCULK -> new GiantTreePalette(
                    resolve("phoenixconflux:sculk_log", Blocks.DARK_OAK_LOG).defaultBlockState(),
                    resolve("phoenixconflux:sculk_leaves", Blocks.DARK_OAK_LEAVES).defaultBlockState(),
                    resolve("phoenixconflux:green_bioshroom_block_glowing", Blocks.VERDANT_FROGLIGHT)
                            .defaultBlockState(),
                    Blocks.SCULK.defaultBlockState(), Blocks.DARK_OAK_PLANKS, Blocks.DARK_OAK_STAIRS,
                    Blocks.DARK_OAK_FENCE);
            case PHOENIX -> new GiantTreePalette(
                    resolve("phoenixconflux:phoenix_log", Blocks.CRIMSON_STEM).defaultBlockState(),
                    resolve("phoenixconflux:phoenix_leaves", Blocks.ACACIA_LEAVES).defaultBlockState(),
                    resolve("phoenixconflux:yellow_bioshroom_block_glowing", Blocks.SHROOMLIGHT).defaultBlockState(),
                    Blocks.MAGMA_BLOCK.defaultBlockState(), Blocks.CRIMSON_PLANKS, Blocks.CRIMSON_STAIRS,
                    Blocks.CRIMSON_FENCE);
        });
    }

    /** The block for a voxel. Limbs get a mix of log directions so they do not read as a stack of upright logs. */
    public BlockState stateFor(GiantTreeShape.Role role, int hash) {
        return switch (role) {
            case TRUNK -> withAxis(log, Direction.Axis.Y);
            case ROOT -> hash % 100 < 8 ? rootAccent : withAxis(log, Direction.Axis.Y);
            case BRANCH -> withAxis(log, hash % 3 == 0 ? Direction.Axis.X : hash % 3 == 1 ? Direction.Axis.Z :
                    Direction.Axis.Y);
            case ACCENT, LIGHT -> accent;
            case LEAF, HANGING -> leaves;
            case AIR -> Blocks.AIR.defaultBlockState();
            case PLANK -> plank;
            case FENCE -> fence;
            case CHEST -> Blocks.CHEST.defaultBlockState();
            case STAIR_N -> stair.defaultBlockState().setValue(StairBlock.FACING, Direction.NORTH);
            case STAIR_E -> stair.defaultBlockState().setValue(StairBlock.FACING, Direction.EAST);
            case STAIR_S -> stair.defaultBlockState().setValue(StairBlock.FACING, Direction.SOUTH);
            case STAIR_W -> stair.defaultBlockState().setValue(StairBlock.FACING, Direction.WEST);
            case LADDER_N -> Blocks.LADDER.defaultBlockState().setValue(LadderBlock.FACING, Direction.NORTH);
            case LADDER_E -> Blocks.LADDER.defaultBlockState().setValue(LadderBlock.FACING, Direction.EAST);
            case LADDER_S -> Blocks.LADDER.defaultBlockState().setValue(LadderBlock.FACING, Direction.SOUTH);
            case LADDER_W -> Blocks.LADDER.defaultBlockState().setValue(LadderBlock.FACING, Direction.WEST);
        };
    }

    private static BlockState withAxis(BlockState state, Direction.Axis axis) {
        return state.hasProperty(RotatedPillarBlock.AXIS) ? state.setValue(RotatedPillarBlock.AXIS, axis) : state;
    }
}
