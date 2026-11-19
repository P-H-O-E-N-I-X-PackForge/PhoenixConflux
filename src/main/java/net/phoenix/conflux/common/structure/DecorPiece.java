package net.phoenix.conflux.common.structure;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;

/** One of the structures of {@link DecorKind}. It keeps what it is built from, and builds its part of each chunk. */
public class DecorPiece extends StructurePiece {

    private final DecorKind kind;
    private final String theme;
    private final BlockPos origin;
    private final long seed;

    public DecorPiece(DecorKind kind, String theme, BlockPos origin, long seed) {
        super(ConfluxStructures.DECOR_PIECE.get(), 0, boxFor(kind, origin));
        this.kind = kind;
        this.theme = theme;
        this.origin = origin;
        this.seed = seed;
    }

    public DecorPiece(StructurePieceSerializationContext context, CompoundTag tag) {
        super(ConfluxStructures.DECOR_PIECE.get(), tag);
        DecorKind saved = DecorKind.byId(tag.getString("Kind"));
        this.kind = saved == null ? DecorKind.LANDMARK : saved;
        this.theme = tag.getString("Theme");
        this.origin = new BlockPos(tag.getInt("OX"), tag.getInt("OY"), tag.getInt("OZ"));
        this.seed = tag.getLong("Seed");
    }

    public static BoundingBox boxFor(DecorKind kind, BlockPos o) {
        int m = TerrainBlend.MARGIN;
        return new BoundingBox(o.getX() - kind.radiusX - m, o.getY() - Math.max(kind.down, 16), o.getZ() - kind.radiusZ - m,
                o.getX() + kind.radiusX + m, o.getY() + kind.up, o.getZ() + kind.radiusZ + m);
    }

    @Override
    protected void addAdditionalSaveData(StructurePieceSerializationContext context, CompoundTag tag) {
        tag.putString("Kind", kind.id);
        tag.putString("Theme", theme);
        tag.putInt("OX", origin.getX());
        tag.putInt("OY", origin.getY());
        tag.putInt("OZ", origin.getZ());
        tag.putLong("Seed", seed);
    }

    @Override
    public void postProcess(WorldGenLevel level, StructureManager structures, ChunkGenerator generator,
                            RandomSource random, BoundingBox box, ChunkPos chunkPos, BlockPos pivot) {
        DecorBuilders.build(kind, new DecorPen(level, box, origin, seed, theme));
    }

    /** Builds the whole structure at once, for the command that places one by hand. */
    public static void place(WorldGenLevel level, DecorKind kind, String theme, BlockPos origin, long seed) {
        DecorBuilders.build(kind, new DecorPen(level, boxFor(kind, origin), origin, seed, theme));
    }
}
