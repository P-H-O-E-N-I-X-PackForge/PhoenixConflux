package net.phoenix.conflux.common.ending;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.common.ItemAbilities;
import net.neoforged.neoforge.event.level.BlockEvent;
import net.phoenix.conflux.PhoenixConflux;

import com.tterrag.registrate.util.entry.BlockEntry;
import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.Map;
import java.util.Random;

import static net.phoenix.conflux.PhoenixConflux.REGISTRATE;

/**
 * The wood of the epilogue: for each discipline a log, a stripped log, planks, non-decaying leaves and a sapling, built
 * from the twisted-wood base textures. It also grows the layered trees of the halls.
 */
@EventBusSubscriber(modid = PhoenixConflux.MOD_ID)
public final class EpilogueTrees {

    private EpilogueTrees() {}

    static {
        REGISTRATE.creativeModeTab(() -> PhoenixConflux.PHOENIX_CREATIVE_TAB);
    }

    private static final Map<String, BlockEntry<RotatedPillarBlock>> LOGS = new HashMap<>();
    private static final Map<String, BlockEntry<RotatedPillarBlock>> STRIPPED = new HashMap<>();
    private static final Map<String, BlockEntry<Block>> PLANKS = new HashMap<>();
    private static final Map<String, BlockEntry<Block>> LEAVES = new HashMap<>();
    private static final Map<String, BlockEntry<EpilogueSaplingBlock>> SAPLINGS = new HashMap<>();

    /** Four planks from a log, the way vanilla does it. */
    static void planksFrom(net.minecraft.world.level.ItemLike log, String id, String from,
                           com.tterrag.registrate.providers.RegistrateRecipeProvider prov) {
        net.minecraft.data.recipes.ShapelessRecipeBuilder
                .shapeless(net.minecraft.data.recipes.RecipeCategory.BUILDING_BLOCKS, PLANKS.get(id).get(), 4)
                .requires(log)
                .unlockedBy("has_log", com.tterrag.registrate.providers.RegistrateRecipeProvider.has(log))
                .save(prov, net.phoenix.conflux.PhoenixConflux.id(id + "_planks_from_" + from));
    }

    private static void wood(String id, String name) {
        LOGS.put(id, REGISTRATE
                .block(id + "_log", RotatedPillarBlock::new)
                .initialProperties(() -> Blocks.OAK_LOG)
                .tag(BlockTags.LOGS, BlockTags.LOGS_THAT_BURN, BlockTags.MINEABLE_WITH_AXE)
                .blockstate((ctx, prov) -> prov.logBlock(ctx.get()))
                .lang(name + " Log")
                .recipe((ctx, prov) -> planksFrom(ctx.get(), id, "log", prov))
                .item()
                .tag(ItemTags.LOGS, ItemTags.LOGS_THAT_BURN)
                .build()
                .register());
        STRIPPED.put(id, REGISTRATE
                .block(id + "_stripped_log", RotatedPillarBlock::new)
                .initialProperties(() -> Blocks.STRIPPED_OAK_LOG)
                .tag(BlockTags.LOGS, BlockTags.LOGS_THAT_BURN, BlockTags.MINEABLE_WITH_AXE)
                .blockstate((ctx, prov) -> prov.logBlock(ctx.get()))
                .lang("Stripped " + name + " Log")
                .recipe((ctx, prov) -> planksFrom(ctx.get(), id, "stripped_log", prov))
                .item()
                .tag(ItemTags.LOGS, ItemTags.LOGS_THAT_BURN)
                .build()
                .register());
        PLANKS.put(id, REGISTRATE
                .block(id + "_planks", Block::new)
                .initialProperties(() -> Blocks.OAK_PLANKS)
                .tag(BlockTags.PLANKS, BlockTags.MINEABLE_WITH_AXE)
                .lang(name + " Planks")
                .item()
                .tag(ItemTags.PLANKS)
                .build()
                .register());
        LEAVES.put(id, REGISTRATE
                .block(id + "_leaves", Block::new)
                .initialProperties(() -> Blocks.OAK_LEAVES)
                .properties(p -> p.noOcclusion().isViewBlocking((s, l, pos) -> false)
                        .isSuffocating((s, l, pos) -> false).isValidSpawn((s, l, pos, e) -> false))
                .tag(BlockTags.LEAVES, BlockTags.MINEABLE_WITH_HOE)
                .blockstate((ctx, prov) -> prov.simpleBlock(ctx.get(), prov.models()
                        .singleTexture(ctx.getName(), prov.mcLoc("block/cube_all"), "all",
                                prov.modLoc("block/" + ctx.getName()))
                        .renderType("minecraft:cutout_mipped")))
                .lang(name + " Leaves")
                .loot((lt, block) -> lt.add(block, lt.createLeavesDrops(block, SAPLINGS.get(id).get(), 0.05F, 0.0625F,
                        0.083333336F, 0.1F)))
                .item()
                .tag(ItemTags.LEAVES)
                .build()
                .register());
        SAPLINGS.put(id, REGISTRATE
                .block(id + "_sapling", p -> new EpilogueSaplingBlock(p, id))
                .initialProperties(() -> Blocks.OAK_SAPLING)
                .tag(BlockTags.SAPLINGS)
                .blockstate((ctx, prov) -> prov.simpleBlock(ctx.get(), prov.models()
                        .cross(ctx.getName(), prov.modLoc("block/" + ctx.getName())).renderType("minecraft:cutout")))
                .lang(name + " Sapling")
                .item()
                .model((ctx, prov) -> prov.generated(ctx, prov.modLoc("block/" + ctx.getName())))
                .build()
                .register());
    }

    static {
        wood("phoenix", "Ember");
        wood("sculk", "Echo");
        wood("void", "Null");
        wood("sealed_a", "Iron");
        wood("sealed_b", "Mirror");
        // wood sets from Regions Unexplored (MIT, by Apollo), re-coloured where the leaves were greyscale
        wood("brimwood", "Brimwood");
        wood("cobalt", "Cobalt");
        wood("willow", "Willow");
        wood("blackwood", "Blackwood");
        wood("wisteria", "Wisteria");
    }

    /** Brimwood with glowing cracks, from Regions Unexplored. */
    public static final BlockEntry<RotatedPillarBlock> BRIMWOOD_MAGMA_LOG = REGISTRATE
            .block("brimwood_magma_log", RotatedPillarBlock::new)
            .initialProperties(() -> Blocks.OAK_LOG)
            .properties(p -> p.lightLevel(state -> 8))
            .tag(BlockTags.LOGS, BlockTags.MINEABLE_WITH_AXE)
            .blockstate((ctx, prov) -> prov.axisBlock(ctx.get(), prov.modLoc("block/brimwood_log_magma"),
                    prov.modLoc("block/brimwood_log_top")))
            .lang("Brimwood Magma Log")
            .simpleItem()
            .register();

    public static boolean hasTree(@Nullable String discipline) {
        return discipline != null && LOGS.containsKey(discipline);
    }

    public static @Nullable Block log(String discipline) {
        var entry = LOGS.get(discipline);
        return entry == null ? null : entry.get();
    }

    /** An axe turns a log into its stripped log, keeping the way it lies. */
    @SubscribeEvent
    public static void onStrip(BlockEvent.BlockToolModificationEvent event) {
        if (event.getItemAbility() != ItemAbilities.AXE_STRIP) return;
        Block block = event.getState().getBlock();
        for (var e : LOGS.entrySet()) {
            if (e.getValue().get() == block) {
                event.setFinalState(STRIPPED.get(e.getKey()).get().defaultBlockState().setValue(
                        BlockStateProperties.AXIS, event.getState().getValue(BlockStateProperties.AXIS)));
                return;
            }
        }
    }

    /**
     * Grow a tree with its roots at {@code base}: a thick trunk that thins and leans, and three broad, uneven canopies
     * stacked up it, with leaves hanging from their edges.
     */
    public static void grow(ServerLevel level, BlockPos base, String discipline, long seed) {
        if (!hasTree(discipline)) return;
        Random random = new Random(seed);
        BlockState log = LOGS.get(discipline).get().defaultBlockState().setValue(BlockStateProperties.AXIS,
                Direction.Axis.Y);
        BlockState leaf = LEAVES.get(discipline).get().defaultBlockState();
        int height = 8 + random.nextInt(3);
        int lean = random.nextBoolean() ? 1 : -1;

        // trunk: 2 by 2 for the lower half, then a single column that leans a little
        int x = 0;
        for (int y = 0; y < height; y++) {
            if (y < height / 2) {
                for (int dx = 0; dx <= 1; dx++) {
                    for (int dz = 0; dz <= 1; dz++) level.setBlock(base.offset(dx, y, dz), log, 3);
                }
            } else {
                if (y == height * 3 / 4) x += lean;
                level.setBlock(base.offset(x, y, 0), log, 3);
            }
        }
        BlockPos crown = base.offset(x, 0, 0);

        // canopies: low and wide, middle widest, top smaller, each a bumpy disc two thick
        int[] ys = { height - 4, height - 2, height };
        double[] radii = { 4.2, 5.4, 3.4 };
        for (int tier = 0; tier < 3; tier++) {
            int cy = ys[tier];
            double r = radii[tier];
            int cx = tier == 1 ? -lean : tier == 0 ? lean : 0;
            for (int dy = 0; dy <= 1; dy++) {
                double rr = r - dy * 0.9;
                int reach = (int) Math.ceil(rr) + 1;
                for (int dx = -reach; dx <= reach; dx++) {
                    for (int dz = -reach; dz <= reach; dz++) {
                        double bump = 0.78 + 0.42 * random.nextDouble();
                        if (Math.sqrt(dx * dx + dz * dz) > rr * bump) continue;
                        place(level, crown.offset(cx + dx, cy + dy, dz), leaf);
                    }
                }
            }
            // leaves hanging from the underside of the edge
            for (int i = 0; i < 14; i++) {
                double angle = random.nextDouble() * Math.PI * 2;
                double d = r * (0.5 + 0.45 * random.nextDouble());
                BlockPos hang = crown.offset(cx + (int) Math.round(Math.cos(angle) * d), cy - 1,
                        (int) Math.round(Math.sin(angle) * d));
                place(level, hang, leaf);
                if (random.nextInt(3) == 0) place(level, hang.below(), leaf);
            }
        }
        // a cap on the crown
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                if (Math.abs(dx) + Math.abs(dz) <= 1) place(level, crown.offset(dx, height + 2, dz), leaf);
            }
        }
    }

    private static void place(ServerLevel level, BlockPos pos, BlockState state) {
        if (level.getBlockState(pos).isAir()) level.setBlock(pos, state, 3);
    }

    public static void init() {}
}
