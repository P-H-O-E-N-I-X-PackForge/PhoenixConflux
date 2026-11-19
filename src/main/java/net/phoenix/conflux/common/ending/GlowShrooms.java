package net.phoenix.conflux.common.ending;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.core.Direction;

import com.tterrag.registrate.util.entry.BlockEntry;
import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.Map;
import java.util.Random;

import static net.phoenix.conflux.PhoenixConflux.REGISTRATE;

/**
 * Glowing mushrooms for the epilogue halls, in four colours. The textures come from Regions Unexplored (MIT, by Apollo;
 * see CREDITS.md).
 */
public final class GlowShrooms {

    private GlowShrooms() {}

    static {
        REGISTRATE.creativeModeTab(() -> net.phoenix.conflux.PhoenixConflux.PHOENIX_CREATIVE_TAB);
    }

    private record Set(BlockEntry<Block> cap, BlockEntry<Block> glow, BlockEntry<RotatedPillarBlock> stem) {}

    private static final Map<String, Set> SETS = new HashMap<>();

    private static void shroom(String color, String name) {
        var cap = REGISTRATE.block(color + "_bioshroom_block", Block::new)
                .initialProperties(() -> Blocks.RED_MUSHROOM_BLOCK)
                .properties(p -> p.sound(SoundType.FUNGUS))
                .tag(BlockTags.MINEABLE_WITH_AXE)
                .lang(name + " Bioshroom Block")
                .simpleItem()
                .register();
        var glow = REGISTRATE.block(color + "_bioshroom_block_glowing", Block::new)
                .initialProperties(() -> Blocks.RED_MUSHROOM_BLOCK)
                .properties(p -> p.sound(SoundType.FUNGUS).lightLevel(s -> 12))
                .tag(BlockTags.MINEABLE_WITH_AXE)
                .lang("Glowing " + name + " Bioshroom Block")
                .simpleItem()
                .register();
        var stem = REGISTRATE.block(color + "_bioshroom_stem", RotatedPillarBlock::new)
                .initialProperties(() -> Blocks.MUSHROOM_STEM)
                .properties(p -> p.sound(SoundType.FUNGUS))
                .tag(BlockTags.LOGS, BlockTags.LOGS_THAT_BURN, BlockTags.MINEABLE_WITH_AXE)
                .blockstate((ctx, prov) -> prov.logBlock(ctx.get()))
                .lang(name + " Bioshroom Stem")
                .recipe((ctx, prov) -> net.minecraft.data.recipes.ShapelessRecipeBuilder
                        .shapeless(net.minecraft.data.recipes.RecipeCategory.BUILDING_BLOCKS,
                                Blocks.OAK_PLANKS, 4)
                        .requires(ctx.get())
                        .unlockedBy("has_stem",
                                com.tterrag.registrate.providers.RegistrateRecipeProvider.has(ctx.get()))
                        .save(prov, net.phoenix.conflux.PhoenixConflux.id(color + "_bioshroom_stem_to_planks")))
                .item()
                .tag(net.minecraft.tags.ItemTags.LOGS, net.minecraft.tags.ItemTags.LOGS_THAT_BURN)
                .build()
                .register();
        SETS.put(color, new Set(cap, glow, stem));
    }

    static {
        shroom("blue", "Blue");
        shroom("green", "Green");
        shroom("pink", "Pink");
        shroom("yellow", "Yellow");
    }

    public static void touch() {}

    /** The colour of mushroom a hall of this discipline grows, or null for none. */
    public static @Nullable String colorFor(@Nullable String theme) {
        if (theme == null) return null;
        return switch (theme) {
            case "phoenix" -> "yellow";
            case "sculk" -> "green";
            case "void" -> "blue";
            case "sealed_b" -> "pink";
            default -> null;
        };
    }

    public static @Nullable Block stem(String color) {
        Set set = SETS.get(color);
        return set == null ? null : set.stem().get();
    }

    /** Grow one mushroom with its foot at {@code base}: a stem, a flat glowing cap, and an unlit underside. */
    public static void grow(ServerLevel level, BlockPos base, String color, long seed) {
        Set set = SETS.get(color);
        if (set == null) return;
        Random random = new Random(seed);
        BlockState stem = set.stem().get().defaultBlockState().setValue(BlockStateProperties.AXIS, Direction.Axis.Y);
        BlockState cap = set.cap().get().defaultBlockState();
        BlockState glow = set.glow().get().defaultBlockState();
        int height = 3 + random.nextInt(3);
        for (int y = 0; y < height; y++) level.setBlock(base.above(y), stem, 3);
        double[] radii = { 2.6, 3.2, 2.2, 1.2 };
        for (int layer = 0; layer < radii.length; layer++) {
            int y = height - 1 + layer;
            int reach = (int) Math.ceil(radii[layer]);
            for (int dx = -reach; dx <= reach; dx++) {
                for (int dz = -reach; dz <= reach; dz++) {
                    double bump = 0.85 + 0.3 * random.nextDouble();
                    if (Math.sqrt(dx * dx + dz * dz) > radii[layer] * bump) continue;
                    BlockPos pos = base.offset(dx, y, dz);
                    if (level.getBlockState(pos).isAir()) level.setBlock(pos, layer == 0 ? cap : glow, 3);
                }
            }
        }
    }
}
