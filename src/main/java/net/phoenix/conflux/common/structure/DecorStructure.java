package net.phoenix.conflux.common.structure;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.LevelHeightAccessor;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureType;
import net.phoenix.conflux.common.dimension.DisciplineChunkGenerator;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import java.util.Optional;

/** A structure of {@link DecorKind}: which one and which discipline's materials come from its data file. */
public class DecorStructure extends Structure {

    public static final MapCodec<DecorStructure> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            settingsCodec(instance),
            Codec.STRING.fieldOf("kind").forGetter(s -> s.kind),
            Codec.STRING.fieldOf("theme").forGetter(s -> s.theme)).apply(instance, DecorStructure::new));

    /** The most the ground under a structure may rise and fall across it. */
    private static final int MAX_SPREAD = 5;

    private final String kind;
    private final String theme;

    public DecorStructure(StructureSettings settings, String kind, String theme) {
        super(settings);
        this.kind = kind;
        this.theme = theme;
    }

    @Override
    protected Optional<GenerationStub> findGenerationPoint(GenerationContext context) {
        DecorKind decor = DecorKind.byId(kind);
        if (decor == null) return Optional.empty();
        ChunkPos chunk = context.chunkPos();
        int cx = chunk.getMiddleBlockX();
        int cz = chunk.getMiddleBlockZ();
        ChunkGenerator generator = context.chunkGenerator();
        LevelHeightAccessor heights = context.heightAccessor();
        RandomState randomState = context.randomState();

        int low = Integer.MAX_VALUE;
        int high = Integer.MIN_VALUE;
        int[] samples = new int[25];
        int n = 0;
        for (int dx = -2; dx <= 2; dx++) {
            for (int dz = -2; dz <= 2; dz++) {
                int h = generator.getFirstOccupiedHeight(cx + dx * decor.radiusX / 2, cz + dz * decor.radiusZ / 2,
                        Heightmap.Types.WORLD_SURFACE_WG, heights, randomState);
                if (h <= heights.getMinBuildHeight() + 1) return Optional.empty();
                low = Math.min(low, h);
                high = Math.max(high, h);
                samples[n++] = h;
            }
        }
        // a structure on hilly ground ends up on a high wall or in a deep cut, so it is only built on gentle ground
        if (high - low > Math.min(decor.maxSlope, MAX_SPREAD)) return Optional.empty();
        java.util.Arrays.sort(samples);
        int ground = samples[n / 2];
        if (low <= generator.getSeaLevel() + 2) return Optional.empty();
        if (low - decor.down < heights.getMinBuildHeight() + 4) return Optional.empty();
        if (high + decor.up > heights.getMaxBuildHeight() - 2) return Optional.empty();
        if (generator instanceof DisciplineChunkGenerator discipline &&
                discipline.landformNear(cx, cz, Math.max(decor.radiusX, decor.radiusZ) + 6, randomState)) {
            return Optional.empty();
        }

        long seed = context.random().nextLong();
        // stand at the middle of the ground it covers: the high side is cut a little and the low side built up a little
        BlockPos origin = new BlockPos(cx, ground, cz);
        return Optional.of(new GenerationStub(origin,
                builder -> builder.addPiece(new DecorPiece(decor, theme, origin, seed))));
    }

    @Override
    public StructureType<?> type() {
        return ConfluxStructures.DECOR.get();
    }
}
