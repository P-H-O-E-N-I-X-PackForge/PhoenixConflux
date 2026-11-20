package net.phoenix.conflux.common.structure;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.npc.WanderingTrader;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.storage.loot.LootTable;
import net.phoenix.conflux.PhoenixConflux;

import java.util.Random;

/**
 * What a structure is built with: places blocks relative to the structure's origin, only where they fall inside the box
 * being written. A structure is built again for every chunk it covers, so everything here is the same each time: the
 * random numbers come from {@link #rnd}, which a builder uses in a fixed order, and {@link #hash}, which depends only
 * on a position.
 */
public final class DecorPen {

    public final WorldGenLevel level;
    public final BoundingBox box;
    public final BlockPos origin;
    public final long seed;
    public final DecorPalette pal;
    public final String theme;
    public final Random rnd;
    /** When set, blocks are written straight into this chunk (no lighting or neighbour updates), as terrain is. */
    private final net.minecraft.world.level.chunk.ChunkAccess chunk;
    /** Where the ground is at a world column, when the generator can say (it is cached, and it needs no neighbour). */
    public java.util.function.IntBinaryOperator ground;
    private final ResourceKey<LootTable> loot;

    public DecorPen(WorldGenLevel level, BoundingBox box, BlockPos origin, long seed, String theme) {
        this(level, box, origin, seed, theme, null);
    }

    public DecorPen(WorldGenLevel level, BoundingBox box, BlockPos origin, long seed, String theme,
                    net.minecraft.world.level.chunk.ChunkAccess chunk) {
        this.chunk = chunk;
        this.level = level;
        this.box = box;
        this.origin = origin;
        this.seed = seed;
        this.theme = theme;
        this.pal = DecorPalette.of(theme);
        this.rnd = new Random(seed);
        this.loot = ResourceKey.create(Registries.LOOT_TABLE, PhoenixConflux.id("chests/conflux/ruin/" + theme));
    }

    /** The first and last column (as offsets from the origin) that the chunk being written covers. */
    public int bx1() { return box.minX() - origin.getX(); }

    public int bx2() { return box.maxX() - origin.getX(); }

    public int bz1() { return box.minZ() - origin.getZ(); }

    public int bz2() { return box.maxZ() - origin.getZ(); }

    // *** Placing ***

    public boolean inside(int x, int y, int z) {
        return box.isInside(origin.getX() + x, origin.getY() + y, origin.getZ() + z);
    }

    public void set(int x, int y, int z, BlockState state) {
        BlockPos pos = origin.offset(x, y, z);
        if (!box.isInside(pos)) return;
        if (chunk != null) {
            if (pos.getY() >= level.getMinBuildHeight() && pos.getY() < level.getMaxBuildHeight()) {
                chunk.setBlockState(pos, state, false);
            }
        } else {
            level.setBlock(pos, state, 2);
        }
    }

    public BlockState get(int x, int y, int z) {
        return level.getBlockState(origin.offset(x, y, z));
    }

    /** Sets a block only where there is nothing solid already, so it does not eat what is there. */
    public void setFree(int x, int y, int z, BlockState state) {
        BlockPos pos = origin.offset(x, y, z);
        if (!box.isInside(pos)) return;
        BlockState existing = level.getBlockState(pos);
        if (existing.isAir() || existing.canBeReplaced()) level.setBlock(pos, state, 2);
    }

    public void air(int x, int y, int z) {
        set(x, y, z, Blocks.AIR.defaultBlockState());
    }

    public void fill(int x1, int y1, int z1, int x2, int y2, int z2, BlockState state) {
        for (int x = Math.min(x1, x2); x <= Math.max(x1, x2); x++) {
            for (int y = Math.min(y1, y2); y <= Math.max(y1, y2); y++) {
                for (int z = Math.min(z1, z2); z <= Math.max(z1, z2); z++) set(x, y, z, state);
            }
        }
    }

    public void carve(int x1, int y1, int z1, int x2, int y2, int z2) {
        fill(x1, y1, z1, x2, y2, z2, Blocks.AIR.defaultBlockState());
        // a pad cut out of the surface gets the land around it graded back in a slope, not left as a wall
        if (y1 == 0 && y2 >= 3 && x2 - x1 >= 6 && z2 - z1 >= 6) {
            TerrainBlend.ring(level, box, origin, Math.min(x1, x2), Math.min(z1, z2), Math.max(x1, x2),
                    Math.max(z1, z2), y2);
        }
    }

    /** From {@code topY} down to the ground, so a structure on a slope does not float. */
    public void foot(int x, int z, int topY, BlockState state) {
        for (int y = topY; y > topY - 40; y--) {
            BlockPos pos = origin.offset(x, y, z);
            if (!box.isInside(pos)) return;
            BlockState existing = level.getBlockState(pos);
            if (!existing.isAir() && !existing.canBeReplaced() && existing.getFluidState().isEmpty()) return;
            level.setBlock(pos, state, 2);
        }
    }

    public void disc(int cx, int y, int cz, double radius, BlockState state) {
        int span = (int) Math.ceil(radius);
        for (int dx = -span; dx <= span; dx++) {
            for (int dz = -span; dz <= span; dz++) {
                if (dx * dx + dz * dz <= radius * radius + radius * 0.4) set(cx + dx, y, cz + dz, state);
            }
        }
    }

    public void ring(int cx, int y, int cz, double radius, BlockState state) {
        int span = (int) Math.ceil(radius) + 1;
        for (int dx = -span; dx <= span; dx++) {
            for (int dz = -span; dz <= span; dz++) {
                double d = Math.sqrt(dx * dx + dz * dz);
                if (d <= radius + 0.5 && d > radius - 0.5) set(cx + dx, y, cz + dz, state);
            }
        }
    }

    public void cylinder(int cx, int cz, double radius, int y1, int y2, BlockState state) {
        for (int y = y1; y <= y2; y++) disc(cx, y, cz, radius, state);
    }

    public void sphere(double cx, double cy, double cz, double rx, double ry, double rz, BlockState state) {
        int ix = (int) Math.ceil(rx), iy = (int) Math.ceil(ry), iz = (int) Math.ceil(rz);
        for (int dx = -ix; dx <= ix; dx++) {
            for (int dy = -iy; dy <= iy; dy++) {
                for (int dz = -iz; dz <= iz; dz++) {
                    double d = dx * dx / (rx * rx) + dy * dy / (ry * ry) + dz * dz / (rz * rz);
                    if (d <= 1.0) set((int) Math.round(cx) + dx, (int) Math.round(cy) + dy,
                            (int) Math.round(cz) + dz, state);
                }
            }
        }
    }

    /** A straight line of blocks; a log or pillar lies along it. */
    public void line(int x1, int y1, int z1, int x2, int y2, int z2, BlockState state) {
        int steps = Math.max(Math.abs(x2 - x1), Math.max(Math.abs(y2 - y1), Math.abs(z2 - z1)));
        BlockState placed = state;
        if (state.hasProperty(RotatedPillarBlock.AXIS)) {
            int ax = Math.abs(x2 - x1), ay = Math.abs(y2 - y1), az = Math.abs(z2 - z1);
            Direction.Axis axis = ax >= ay && ax >= az ? Direction.Axis.X :
                    az >= ay ? Direction.Axis.Z : Direction.Axis.Y;
            placed = state.setValue(RotatedPillarBlock.AXIS, axis);
        }
        for (int i = 0; i <= steps; i++) {
            double t = steps == 0 ? 0 : i / (double) steps;
            set((int) Math.round(x1 + (x2 - x1) * t), (int) Math.round(y1 + (y2 - y1) * t),
                    (int) Math.round(z1 + (z2 - z1) * t), placed);
        }
    }

    public void chest(int x, int y, int z, Direction facing) {
        BlockPos pos = origin.offset(x, y, z);
        if (!box.isInside(pos)) return;
        level.setBlock(pos, Blocks.CHEST.defaultBlockState().setValue(ChestBlock.FACING, facing), 2);
        if (level.getBlockEntity(pos) instanceof RandomizableContainerBlockEntity container) {
            container.setLootTable(loot, hash(x, y, z));
        }
    }

    /** A wandering trader that stays where it is put. Spawned only by the chunk its position is in. */
    public void trader(int x, int y, int z) {
        BlockPos pos = origin.offset(x, y, z);
        if (!box.isInside(pos)) return;
        WanderingTrader trader = EntityType.WANDERING_TRADER.create(level.getLevel());
        if (trader == null) return;
        trader.moveTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, rnd.nextFloat() * 360f, 0f);
        trader.setPersistenceRequired();
        trader.restrictTo(pos, 8);
        trader.finalizeSpawn(level, level.getCurrentDifficultyAt(pos), MobSpawnType.STRUCTURE, null);
        level.addFreshEntityWithPassengers(trader);
    }

    // *** Randomness ***

    public long hash(int x, int y, int z) {
        long h = seed ^ (x * 73856093L) ^ (y * 19349663L) ^ (z * 83492791L);
        h ^= h >>> 33;
        h *= 0xff51afd7ed558ccdL;
        h ^= h >>> 33;
        return h;
    }

    /** A number from 0 to 1 that depends only on the position. */
    public double at(int x, int y, int z) {
        return ((hash(x, y, z) >>> 11) & 0xFFFFFFFFL) / (double) 0x100000000L;
    }

    public BlockState axis(BlockState state, Direction.Axis axis) {
        return state.hasProperty(RotatedPillarBlock.AXIS) ? state.setValue(RotatedPillarBlock.AXIS, axis) : state;
    }
}
