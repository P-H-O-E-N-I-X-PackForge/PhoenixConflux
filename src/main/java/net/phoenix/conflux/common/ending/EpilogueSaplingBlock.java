package net.phoenix.conflux.common.ending;

import com.mojang.serialization.MapCodec;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.BonemealableBlock;
import net.minecraft.world.level.block.BushBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraft.world.level.block.Block;

/** A sapling that grows into one of the epilogue trees, by time or by bone meal. */
public class EpilogueSaplingBlock extends BushBlock implements BonemealableBlock {

    public static final MapCodec<EpilogueSaplingBlock> CODEC = simpleCodec(
            props -> new EpilogueSaplingBlock(props, "void"));

    private static final VoxelShape SHAPE = Block.box(2, 0, 2, 14, 12, 14);

    private final String discipline;

    public EpilogueSaplingBlock(Properties properties, String discipline) {
        super(properties);
        this.discipline = discipline;
    }

    @Override
    protected MapCodec<? extends BushBlock> codec() {
        return CODEC;
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Override
    protected void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (level.getMaxLocalRawBrightness(pos.above()) >= 9 && random.nextInt(7) == 0) grow(level, pos);
    }

    private void grow(ServerLevel level, BlockPos pos) {
        level.removeBlock(pos, false);
        EpilogueTrees.grow(level, pos, discipline, pos.asLong());
    }

    @Override
    public boolean isValidBonemealTarget(LevelReader level, BlockPos pos, BlockState state) {
        return true;
    }

    @Override
    public boolean isBonemealSuccess(net.minecraft.world.level.Level level, RandomSource random, BlockPos pos,
                                     BlockState state) {
        return random.nextFloat() < 0.45f;
    }

    @Override
    public void performBonemeal(ServerLevel level, RandomSource random, BlockPos pos, BlockState state) {
        grow(level, pos);
    }
}
