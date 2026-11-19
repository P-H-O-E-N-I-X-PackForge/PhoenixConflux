package net.phoenix.conflux.common.structure;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.LevelHeightAccessor;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureType;
import net.phoenix.conflux.common.dimension.DisciplineChunkGenerator;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import java.util.Optional;

/** A rare giant tree standing in a discipline world. The theme says which one: void, sculk or phoenix. */
public class GiantTreeStructure extends Structure {

    public static final MapCodec<GiantTreeStructure> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            settingsCodec(instance),
            Codec.STRING.fieldOf("theme").forGetter(s -> s.theme)).apply(instance, GiantTreeStructure::new));

    private static final int REACH = 58;

    private final String theme;

    public GiantTreeStructure(StructureSettings settings, String theme) {
        super(settings);
        this.theme = theme;
    }

    @Override
    protected Optional<GenerationStub> findGenerationPoint(GenerationContext context) {
        GiantTreeShape.Theme kind = GiantTreeShape.Theme.byName(theme);
        if (kind == null) return Optional.empty();
        ChunkPos chunk = context.chunkPos();
        int cx = chunk.getMiddleBlockX();
        int cz = chunk.getMiddleBlockZ();
        ChunkGenerator generator = context.chunkGenerator();
        LevelHeightAccessor heights = context.heightAccessor();
        RandomState randomState = context.randomState();

        // the ground under the trunk and its roots has to be reasonably level, and dry
        int low = Integer.MAX_VALUE;
        int high = Integer.MIN_VALUE;
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                int h = generator.getFirstOccupiedHeight(cx + dx * 9, cz + dz * 9, Heightmap.Types.WORLD_SURFACE_WG,
                        heights, randomState);
                if (h <= heights.getMinBuildHeight() + 1) return Optional.empty();
                low = Math.min(low, h);
                high = Math.max(high, h);
            }
        }
        if (high - low > 7) return Optional.empty();
        if (low <= generator.getSeaLevel() + 2) return Optional.empty();
        if (generator instanceof DisciplineChunkGenerator discipline &&
                discipline.landformNear(cx, cz, REACH, randomState)) {
            return Optional.empty();
        }

        long seed = context.random().nextLong();
        GiantTreeShape.Plan plan = GiantTreeShape.plan(kind, null, seed);
        int room = heights.getMaxBuildHeight() - 6 - high;
        if (room < 48) return Optional.empty();
        if (plan.height() > room) {
            plan = new GiantTreeShape.Plan(plan.theme(), plan.archetype(), room, plan.trunkRadius(),
                    plan.leafDensity(), plan.accentChance());
        }

        BlockPos origin = new BlockPos(cx, high, cz);
        GiantTreeVoxels voxels = GiantTreeVoxels.of(plan, seed);
        BoundingBox box = new BoundingBox(origin.getX() + voxels.minX, origin.getY() + voxels.minY,
                origin.getZ() + voxels.minZ, origin.getX() + voxels.maxX, origin.getY() + voxels.maxY,
                origin.getZ() + voxels.maxZ);
        GiantTreeShape.Plan finalPlan = plan;
        return Optional.of(new GenerationStub(origin,
                builder -> builder.addPiece(new GiantTreePiece(finalPlan, origin, seed, box))));
    }

    @Override
    public StructureType<?> type() {
        return ConfluxStructures.GIANT_TREE.get();
    }
}
