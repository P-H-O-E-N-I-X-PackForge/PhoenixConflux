package net.phoenix.conflux.common.structure;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity;
import net.minecraft.world.level.storage.loot.LootTable;
import net.phoenix.conflux.PhoenixConflux;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;

/**
 * A giant tree. The piece only keeps what the tree is grown from, and grows it again to place the part that falls in
 * each chunk it is asked about.
 */
public class GiantTreePiece extends StructurePiece {

    private final GiantTreeShape.Theme theme;
    private final GiantTreeShape.Archetype archetype;
    private final int height;
    private final double trunkRadius;
    private final double leafDensity;
    private final double accentChance;
    private final BlockPos origin;
    private final long seed;

    public GiantTreePiece(GiantTreeShape.Plan plan, BlockPos origin, long seed, BoundingBox box) {
        super(ConfluxStructures.GIANT_TREE_PIECE.get(), 0, box);
        this.theme = plan.theme();
        this.archetype = plan.archetype();
        this.height = plan.height();
        this.trunkRadius = plan.trunkRadius();
        this.leafDensity = plan.leafDensity();
        this.accentChance = plan.accentChance();
        this.origin = origin;
        this.seed = seed;
    }

    public GiantTreePiece(StructurePieceSerializationContext context, CompoundTag tag) {
        super(ConfluxStructures.GIANT_TREE_PIECE.get(), tag);
        GiantTreeShape.Theme savedTheme = GiantTreeShape.Theme.byName(tag.getString("Theme"));
        GiantTreeShape.Archetype savedArchetype = GiantTreeShape.Archetype.byName(tag.getString("Archetype"));
        this.theme = savedTheme == null ? GiantTreeShape.Theme.VOID : savedTheme;
        this.archetype = savedArchetype == null ? GiantTreeShape.Archetype.SPREADING : savedArchetype;
        this.height = tag.getInt("Height");
        this.trunkRadius = tag.getDouble("TrunkRadius");
        this.leafDensity = tag.getDouble("LeafDensity");
        this.accentChance = tag.getDouble("AccentChance");
        this.origin = new BlockPos(tag.getInt("OX"), tag.getInt("OY"), tag.getInt("OZ"));
        this.seed = tag.getLong("Seed");
    }

    @Override
    protected void addAdditionalSaveData(StructurePieceSerializationContext context, CompoundTag tag) {
        tag.putString("Theme", theme.name());
        tag.putString("Archetype", archetype.name());
        tag.putInt("Height", height);
        tag.putDouble("TrunkRadius", trunkRadius);
        tag.putDouble("LeafDensity", leafDensity);
        tag.putDouble("AccentChance", accentChance);
        tag.putInt("OX", origin.getX());
        tag.putInt("OY", origin.getY());
        tag.putInt("OZ", origin.getZ());
        tag.putLong("Seed", seed);
    }

    private GiantTreeShape.Plan plan() {
        return new GiantTreeShape.Plan(theme, archetype, height, trunkRadius, leafDensity, accentChance);
    }

    @Override
    public void postProcess(WorldGenLevel level, StructureManager structures, ChunkGenerator generator,
                            RandomSource random, BoundingBox box, ChunkPos chunkPos, BlockPos pivot) {
        place(level, GiantTreeVoxels.of(plan(), seed), theme, origin, box, 2);
    }

    /**
     * Puts the voxels of a tree into the level, only those inside {@code box} if there is one. Wood goes through the
     * ground and everything but bedrock, leaves only where there is room for them. Used by the structure, for the part
     * in each chunk, and by the command that places a tree by hand.
     *
     * @return how many blocks were set
     */
    public static int place(LevelAccessor level, GiantTreeVoxels voxels, GiantTreeShape.Theme theme, BlockPos origin,
                            BoundingBox box, int flags) {
        GiantTreePalette palette = GiantTreePalette.of(theme);
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        int placed = 0;
        var entries = it.unimi.dsi.fastutil.longs.Long2ByteMaps.fastIterator(voxels.map());
        while (entries.hasNext()) {
            var entry = entries.next();
            long key = entry.getLongKey();
            int x = origin.getX() + GiantTreeVoxels.unpackX(key);
            int y = origin.getY() + GiantTreeVoxels.unpackY(key);
            int z = origin.getZ() + GiantTreeVoxels.unpackZ(key);
            if (box != null && !box.isInside(x, y, z)) continue;
            pos.set(x, y, z);
            GiantTreeShape.Role role = GiantTreeVoxels.role(entry.getByteValue());
            BlockState existing = level.getBlockState(pos);
            // leaves and the like only where there is room; everything else goes through what is there
            boolean freeOnly = role == GiantTreeShape.Role.LEAF || role == GiantTreeShape.Role.HANGING ||
                    role == GiantTreeShape.Role.ACCENT;
            if (freeOnly ? !(existing.isAir() || existing.canBeReplaced()) : existing.is(Blocks.BEDROCK)) continue;
            long mixed = key * 0x9E3779B97F4A7C15L;
            int hash = (int) (mixed >>> 40) & 0x7FFFFFFF;
            if (role == GiantTreeShape.Role.CHEST) {
                if (level.setBlock(pos, Blocks.CHEST.defaultBlockState().setValue(ChestBlock.FACING,
                        Direction.SOUTH), 2)) {
                    placed++;
                    if (level.getBlockEntity(pos) instanceof RandomizableContainerBlockEntity chest) {
                        chest.setLootTable(ResourceKey.create(Registries.LOOT_TABLE, PhoenixConflux
                                .id("chests/conflux/ruin/" + theme.name().toLowerCase())), mixed);
                    }
                }
                continue;
            }
            // stairs, ladders and fences have to see their neighbours
            boolean shaped = role == GiantTreeShape.Role.FENCE;
            if (level.setBlock(pos, palette.stateFor(role, hash), shaped ? flags & ~16 : flags)) placed++;
        }
        return placed;
    }
}
