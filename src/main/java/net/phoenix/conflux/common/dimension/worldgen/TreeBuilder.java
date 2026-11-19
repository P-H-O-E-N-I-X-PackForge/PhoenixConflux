package net.phoenix.conflux.common.dimension.worldgen;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.state.BlockState;

import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;

public final class TreeBuilder {

    private TreeBuilder() {}

    private enum Shape {
        ROUND,
        CONE,
        SPIRE,
        UMBRELLA,
        STUMP,
        /** A short thick trunk and limbs spreading out under a very wide, layered crown, like a monkeypod. */
        CANOPY
    }

    /** How a tree is grown. Most are the classic shape; the others give the forest limbs, forks, curtains and elders. */
    private enum Variant {
        CLASSIC, BRANCHY, FORKED, WEEPING, ELDER
    }

    private record Style(Shape shape, BlockState trunk, BlockState[] leaves, BlockState[] accents, float accentChance,
                         boolean leafy) {}

    private static final Map<String, Style> STYLES = new HashMap<>();

    private static BlockState b(Block block) {
        return block.defaultBlockState();
    }

    private static BlockState[] arr(Block... blocks) {
        BlockState[] out = new BlockState[blocks.length];
        for (int i = 0; i < blocks.length; i++) out[i] = b(blocks[i]);
        return out;
    }

    private static final BlockState[] NONE = new BlockState[0];

    private static void leafy(String type, Shape shape, Block trunk, Block[] leaves, Block[] accents,
                              float accentChance) {
        STYLES.put(type, new Style(shape, b(trunk), arr(leaves), arr(accents), accentChance, true));
    }

    private static void solid(String type, Shape shape, Block trunk, Block crown) {
        STYLES.put(type, new Style(shape, b(trunk), arr(crown), NONE, 0f, false));
    }

    private static void ours(String type, Shape shape, String wood, String accent, float chance) {
        Block accentBlock = accent == null ? Blocks.AIR : resolve(accent, Blocks.AIR);
        leafy(type, shape, resolve("phoenixconflux:" + wood + "_log", Blocks.OAK_LOG),
                new Block[] { resolve("phoenixconflux:" + wood + "_leaves", Blocks.OAK_LEAVES) },
                accentBlock == Blocks.AIR ? new Block[0] : new Block[] { accentBlock }, chance);
    }

    private static Block resolve(String id, Block fallback) {
        Block block = BuiltInRegistries.BLOCK.get(ResourceLocation.parse(id));
        return block == Blocks.AIR ? fallback : block;
    }

    static {
        leafy("rubber_tree", Shape.ROUND, resolve("gtceu:rubber_log", Blocks.OAK_LOG),
                new Block[] { resolve("gtceu:rubber_leaves", Blocks.OAK_LEAVES) }, new Block[0], 0f);
        leafy("phoenix_oak", Shape.ROUND, Blocks.OAK_LOG, new Block[] { Blocks.OAK_LEAVES, Blocks.AZALEA_LEAVES },
                new Block[0], 0f);
        leafy("fire_tree", Shape.UMBRELLA, Blocks.CRIMSON_STEM, new Block[] { Blocks.ACACIA_LEAVES },
                new Block[] { Blocks.SHROOMLIGHT, Blocks.NETHER_WART_BLOCK }, 0.22f);
        leafy("dead_tree", Shape.STUMP, Blocks.CRIMSON_STEM, new Block[] { Blocks.ACACIA_LEAVES },
                new Block[] { Blocks.NETHER_WART_BLOCK }, 0.3f);
        leafy("moss_oak", Shape.ROUND, Blocks.DARK_OAK_LOG,
                new Block[] { Blocks.DARK_OAK_LEAVES, Blocks.AZALEA_LEAVES },
                new Block[] { Blocks.FLOWERING_AZALEA_LEAVES }, 0.1f);
        leafy("sculk_tree", Shape.ROUND, Blocks.DARK_OAK_LOG,
                new Block[] { Blocks.DARK_OAK_LEAVES, Blocks.MANGROVE_LEAVES }, new Block[] { Blocks.SCULK }, 0.12f);
        leafy("cherry_tree", Shape.ROUND, Blocks.CHERRY_LOG, new Block[] { Blocks.CHERRY_LEAVES }, new Block[0], 0f);
        leafy("crystalline_tree", Shape.ROUND, Blocks.DARK_OAK_LOG,
                new Block[] { Blocks.FLOWERING_AZALEA_LEAVES, Blocks.AZALEA_LEAVES },
                new Block[] { Blocks.AMETHYST_BLOCK }, 0.16f);
        leafy("birch_grove", Shape.ROUND, Blocks.BIRCH_LOG, new Block[] { Blocks.BIRCH_LEAVES }, new Block[0], 0f);
        leafy("metal_tree", Shape.CONE, Blocks.STRIPPED_SPRUCE_LOG, new Block[] { Blocks.SPRUCE_LEAVES },
                new Block[] { Blocks.COPPER_BLOCK, Blocks.EXPOSED_COPPER }, 0.12f);
        leafy("warped_tree", Shape.UMBRELLA, Blocks.WARPED_STEM,
                new Block[] { Blocks.JUNGLE_LEAVES, Blocks.MANGROVE_LEAVES },
                new Block[] { Blocks.WARPED_WART_BLOCK }, 0.4f);
        leafy("marsh_tree", Shape.UMBRELLA, Blocks.MANGROVE_LOG, new Block[] { Blocks.MANGROVE_LEAVES },
                new Block[0], 0f);
        leafy("thicket_pine", Shape.CONE, Blocks.DARK_OAK_LOG,
                new Block[] { Blocks.DARK_OAK_LEAVES, Blocks.SPRUCE_LEAVES }, new Block[0], 0f);
        leafy("frost_pine", Shape.CONE, Blocks.SPRUCE_LOG, new Block[] { Blocks.SPRUCE_LEAVES },
                new Block[] { Blocks.SNOW_BLOCK }, 0.25f);
        leafy("glow_tree", Shape.UMBRELLA, Blocks.CRIMSON_STEM, new Block[] { Blocks.JUNGLE_LEAVES },
                new Block[] { Blocks.SHROOMLIGHT }, 0.3f);

        // Phoenix Conflux's own wood, and Regions Unexplored's, as trees of the discipline worlds
        ours("ember_tree", Shape.UMBRELLA, "phoenix", "phoenixconflux:yellow_bioshroom_block_glowing", 0.08f);
        ours("echo_tree", Shape.ROUND, "sculk", "phoenixconflux:green_bioshroom_block_glowing", 0.1f);
        ours("null_tree", Shape.UMBRELLA, "void", "phoenixconflux:blue_bioshroom_block_glowing", 0.08f);
        ours("iron_tree", Shape.CONE, "sealed_a", null, 0f);
        ours("mirror_tree", Shape.ROUND, "sealed_b", "phoenixconflux:pink_bioshroom_block_glowing", 0.1f);
        ours("brimwood_tree", Shape.UMBRELLA, "brimwood", null, 0f);
        ours("cobalt_tree", Shape.ROUND, "cobalt", null, 0f);
        ours("willow_tree", Shape.UMBRELLA, "willow", null, 0f);
        ours("blackwood_tree", Shape.CONE, "blackwood", null, 0f);
        ours("wisteria_tree", Shape.UMBRELLA, "wisteria", null, 0f);
        ours("canopy_phoenix", Shape.CANOPY, "phoenix", "phoenixconflux:yellow_bioshroom_block_glowing", 0.05f);
        ours("canopy_sculk", Shape.CANOPY, "sculk", "phoenixconflux:green_bioshroom_block_glowing", 0.07f);
        ours("canopy_void", Shape.CANOPY, "void", "phoenixconflux:blue_bioshroom_block_glowing", 0.06f);
        ours("canopy_sealed_a", Shape.CANOPY, "sealed_a", null, 0f);
        ours("canopy_sealed_b", Shape.CANOPY, "sealed_b", "phoenixconflux:pink_bioshroom_block_glowing", 0.06f);
        for (String color : new String[] { "blue", "green", "pink", "yellow" }) {
            Block stem = resolve("phoenixconflux:" + color + "_bioshroom_stem", Blocks.MUSHROOM_STEM);
            Block glow = resolve("phoenixconflux:" + color + "_bioshroom_block_glowing", Blocks.RED_MUSHROOM_BLOCK);
            Block cap = resolve("phoenixconflux:" + color + "_bioshroom_block", Blocks.BROWN_MUSHROOM_BLOCK);
            STYLES.put("glow_shroom_" + color, new Style(Shape.UMBRELLA, b(stem), arr(glow), arr(cap), 0.2f, false));
        }

        STYLES.put("mushroom_tree", new Style(Shape.UMBRELLA, b(Blocks.MUSHROOM_STEM),
                arr(Blocks.BROWN_MUSHROOM_BLOCK), arr(Blocks.RED_MUSHROOM_BLOCK), 0.2f, false));
        solid("amethyst_spire", Shape.CONE, Blocks.QUARTZ_PILLAR, Blocks.AMETHYST_BLOCK);
        solid("obsidian_spire", Shape.SPIRE, Blocks.OBSIDIAN, Blocks.MAGMA_BLOCK);
        solid("basalt_column", Shape.SPIRE, Blocks.BASALT, Blocks.BLACKSTONE);
        solid("sculk_spire", Shape.SPIRE, Blocks.DEEPSLATE, Blocks.SCULK);
        solid("antenna", Shape.SPIRE, Blocks.IRON_BARS, Blocks.LIGHTNING_ROD);
        solid("charred_stump", Shape.STUMP, Blocks.STRIPPED_DARK_OAK_LOG, Blocks.AIR);
        solid("rusted_pylon", Shape.STUMP, Blocks.OXIDIZED_COPPER, Blocks.AIR);
        solid("bone_tree", Shape.STUMP, Blocks.BONE_BLOCK, Blocks.AIR);
    }

    /** The names of the tree types, for commands. */
    public static java.util.Set<String> types() {
        return java.util.Collections.unmodifiableSet(STYLES.keySet());
    }

    private record Claim(int x, int y, int z, int height, int reach) {}

    private static final int REACH = 4;
    private static final int CANOPY_REACH = 13;
    private static final int LEDGER_LIMIT = 40_000;

    private static final Map<String, Map<Long, CopyOnWriteArrayList<Claim>>> LEDGER = new ConcurrentHashMap<>();

    private static long chunkKey(int cx, int cz) {
        return ((long) cx << 32) ^ (cz & 0xFFFFFFFFL);
    }

    private static boolean overlaps(Claim c, int x, int y, int z, int reach) {
        int r = c.reach() + reach;
        return Math.abs(x - c.x()) <= r && Math.abs(z - c.z()) <= r && y >= c.y() - 1 && y <= c.y() + c.height() + 4;
    }

    private static boolean blocked(String dimension, int x, int y, int z, int height) {
        return blocked(dimension, x, y, z, height, 1);
    }

    private static boolean blocked(String dimension, int x, int y, int z, int height, int newReach) {
        Map<Long, CopyOnWriteArrayList<Claim>> chunks = LEDGER.get(dimension);
        if (chunks == null) return false;
        int cx = x >> 4, cz = z >> 4;
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                var list = chunks.get(chunkKey(cx + dx, cz + dz));
                if (list == null) continue;
                for (Claim c : list) {

                    if (overlaps(c, x, y, z, newReach) || overlaps(c, x, y + height, z, newReach)) return true;
                }
            }
        }
        return false;
    }

    private static void claim(String dimension, int x, int y, int z, int height) {
        claim(dimension, x, y, z, height, REACH);
    }

    private static void claim(String dimension, int x, int y, int z, int height, int reach) {
        Map<Long, CopyOnWriteArrayList<Claim>> chunks = LEDGER.computeIfAbsent(dimension,
                k -> new ConcurrentHashMap<>());
        if (chunks.size() > LEDGER_LIMIT) chunks.clear();
        chunks.computeIfAbsent(chunkKey(x >> 4, z >> 4), k -> new CopyOnWriteArrayList<>())
                .add(new Claim(x, y, z, height, reach));
    }

    public static boolean covers(String dimension, int x, int y, int z) {
        Map<Long, CopyOnWriteArrayList<Claim>> chunks = LEDGER.get(dimension);
        if (chunks == null) return false;
        var list = chunks.get(chunkKey(x >> 4, z >> 4));
        if (list == null) return false;
        for (Claim c : list) {
            if (Math.abs(x - c.x()) <= c.reach() && Math.abs(z - c.z()) <= c.reach() && y >= c.y() &&
                    y <= c.y() + c.height() + 4) {
                return true;
            }
        }
        return false;
    }

    public static boolean isFoliage(BlockState state) {
        if (state.is(BlockTags.LEAVES) || state.is(BlockTags.LOGS) || state.is(BlockTags.WART_BLOCKS)) return true;
        Block block = state.getBlock();
        ResourceLocation id = BuiltInRegistries.BLOCK.getKey(block);
        if (id.getNamespace().equals("phoenixconflux") && id.getPath().contains("bioshroom")) return true;
        return block == Blocks.SHROOMLIGHT || block == Blocks.BROWN_MUSHROOM_BLOCK ||
                block == Blocks.RED_MUSHROOM_BLOCK || block == Blocks.MUSHROOM_STEM ||
                block == Blocks.COPPER_BLOCK || block == Blocks.EXPOSED_COPPER || block == Blocks.OXIDIZED_COPPER ||
                block == Blocks.BONE_BLOCK || block == Blocks.IRON_BARS || block == Blocks.LIGHTNING_ROD ||
                block == Blocks.QUARTZ_PILLAR;
    }

    public static void place(WorldGenLevel level, BlockPos base, WorldgenProfile.TreeConfig tree,
                             RandomSource random) {
        if (tree.treeType.startsWith("ars:")) {
            placeArs(level, base, tree, random);
            return;
        }
        Style style = STYLES.getOrDefault(tree.treeType, STYLES.get("dead_tree"));

        int span = Math.max(0, tree.maxHeight - tree.minHeight);
        int height = tree.minHeight + (span > 0 ? random.nextInt(span + 1) : 0);
        if (height < 1) return;
        Variant variant = pickVariant(style, height, random);
        if (variant == Variant.ELDER) height = height + height / 3 + 2;

        BlockState below = level.getBlockState(base.below());
        if (below.isAir() || isFoliage(below)) return;
        String dimension = level.getLevel().dimension().location().toString();

        // a tree needs room for its crown: shrink to the headroom there is, or give up
        boolean leafyStyle = style.shape() != Shape.STUMP && style.leaves().length > 0 &&
                !style.leaves()[0].isAir();
        if (leafyStyle) {
            int room = 0;
            while (room < height + 5 && level.isEmptyBlock(base.above(room))) room++;
            if (room < height + 5) {
                height = Math.min(height, room - 5);
                if (height < Math.max(3, tree.minHeight / 2)) return;
            }
        }

        boolean canopyTree = style.shape() == Shape.CANOPY;
        if (blocked(dimension, base.getX(), base.getY(), base.getZ(), height, canopyTree ? CANOPY_REACH : 1)) return;
        claim(dimension, base.getX(), base.getY(), base.getZ(), height, canopyTree ? CANOPY_REACH : REACH);

        BlockState leaf = style.leaves().length == 0 ? Blocks.AIR.defaultBlockState() :
                style.leaves()[random.nextInt(style.leaves().length)];
        if (canopyTree) {
            canopy(level, base, height, style, leaf, random, tree.treeType.endsWith("_phoenix"));
            return;
        }
        boolean leafyShape = style.shape() == Shape.ROUND || style.shape() == Shape.UMBRELLA ||
                style.shape() == Shape.CONE;

        boolean crown = !leaf.isAir();
        if (variant == Variant.FORKED) {
            forked(level, base, height, style, leaf, random);
            return;
        }
        BlockPos top = growTrunk(level, base, height, style, leafyShape, random, variant == Variant.ELDER);
        if (variant == Variant.BRANCHY || variant == Variant.ELDER) {
            limbs(level, base, top, height, style, leaf, random, variant == Variant.ELDER ? 2 : 0);
            if (variant == Variant.BRANCHY && crown) {
                ellipsoid(level, top, 2, 2, 2, style, leaf, random);
                return;
            }
        }
        switch (style.shape()) {
            case STUMP -> stump(level, base, height, style, random);
            case SPIRE -> {
                if (!crown) break;
                put(level, top, crownBlock(style, leaf, random));
                for (Direction dir : Direction.Plane.HORIZONTAL) {
                    put(level, top.below().relative(dir), crownBlock(style, leaf, random));
                }
            }
            case CONE -> {
                if (crown) cone(level, top, height, style, leaf, random);
            }
            case UMBRELLA -> {
                if (crown) umbrella(level, top, style, leaf, random);
            }
            default -> {
                if (crown) round(level, top, height, style, leaf, random);
            }
        }
        if (variant == Variant.WEEPING && crown) curtains(level, top, style, leaf, random);
    }

    private static Variant pickVariant(Style style, int height, RandomSource random) {
        boolean leafy = style.leaves().length > 0 && !style.leaves()[0].isAir() &&
                (style.shape() == Shape.ROUND || style.shape() == Shape.UMBRELLA);
        if (!leafy) return Variant.CLASSIC;
        int roll = random.nextInt(100);
        if (roll < 50) return Variant.CLASSIC;
        if (roll < 65 && height >= 7) return Variant.BRANCHY;
        if (roll < 77 && height >= 8) return Variant.FORKED;
        if (roll < 90) return Variant.WEEPING;
        return height >= 6 ? Variant.ELDER : Variant.CLASSIC;
    }

    private static BlockState withAxis(BlockState state, Direction.Axis axis) {
        return state.hasProperty(net.minecraft.world.level.block.RotatedPillarBlock.AXIS) ?
                state.setValue(net.minecraft.world.level.block.RotatedPillarBlock.AXIS, axis) : state;
    }

    /** A limb of wood going out from a trunk and curving up, ending in a clump of leaves. Returns where it ends. */
    private static BlockPos limb(WorldGenLevel level, BlockPos from, Direction dir, int length, Style style,
                                 BlockState leaf, RandomSource random, int clumpRadius) {
        BlockPos pos = from;
        for (int i = 1; i <= length; i++) {
            pos = pos.relative(dir);
            if (i % 2 == 0) pos = pos.above();
            put(level, pos, withAxis(style.trunk(), dir.getAxis()), true);
        }
        if (clumpRadius > 0 && !leaf.isAir()) {
            ellipsoid(level, pos.above(), clumpRadius, Math.max(1, clumpRadius - 1), clumpRadius, style, leaf, random);
        }
        return pos;
    }

    /** Limbs out of the upper trunk, each with a clump at its end. A few more come from an elder tree. */
    private static void limbs(WorldGenLevel level, BlockPos base, BlockPos top, int height, Style style,
                              BlockState leaf, RandomSource random, int extra) {
        int count = 3 + random.nextInt(3) + extra;
        Direction first = Direction.Plane.HORIZONTAL.getRandomDirection(random);
        for (int i = 0; i < count; i++) {
            int y = Math.max(2, (int) (height * (0.45 + 0.4 * (i / (double) count))));
            Direction dir = Direction.from2DDataValue((first.get2DDataValue() + i + random.nextInt(2)) & 3);
            BlockPos from = new BlockPos(top.getX(), base.getY() + y, top.getZ());
            if (level.getBlockState(from).isAir()) from = from.below();
            limb(level, from, dir, 3 + random.nextInt(4) + height / 8, style, leaf, random, 2 + random.nextInt(2));
        }
    }

    /** The trunk splits partway up into two leaders that lean apart, each with a crown of its own. */
    private static void forked(WorldGenLevel level, BlockPos base, int height, Style style, BlockState leaf,
                               RandomSource random) {
        int fork = Math.max(3, height * 11 / 20);
        BlockPos split = growTrunk(level, base, fork, style, true, random, false).below();
        Direction side = Direction.Plane.HORIZONTAL.getRandomDirection(random);
        for (Direction dir : new Direction[] { side, side.getOpposite() }) {
            BlockPos pos = split;
            int rest = height - fork;
            for (int i = 1; i <= rest; i++) {
                pos = pos.above();
                if (i % 3 != 0 && i < rest * 2 / 3) pos = pos.relative(dir);
                put(level, pos, style.trunk(), true);
            }
            ellipsoid(level, pos.above(), 3, 2, 3, style, leaf, random);
            ellipsoid(level, pos.above(2).relative(dir.getOpposite()), 2, 2, 2, style, leaf, random);
        }
    }

    /**
     * A thick trunk that forks into spreading limbs under a wide, layered crown: leaves in a shallow dome with holes in
     * it and a ragged edge, and the limbs bare underneath. A sparse one, for the phoenix, has far fewer leaves.
     */
    private static void canopy(WorldGenLevel level, BlockPos base, int height, Style style, BlockState leaf,
                               RandomSource random, boolean sparse) {
        int crotch = Math.max(5, height * (55 + random.nextInt(16)) / 100);
        Direction lean = Direction.Plane.HORIZONTAL.getRandomDirection(random);
        int shiftX = 0, shiftZ = 0;
        for (int i = 0; i < crotch; i++) {
            if (i == crotch / 2) {
                shiftX += lean.getStepX();
                shiftZ += lean.getStepZ();
            }
            BlockPos p = base.offset(shiftX, i, shiftZ);
            put(level, p, style.trunk(), true);
            put(level, p.east(), style.trunk(), true);
            put(level, p.south(), style.trunk(), true);
            put(level, p.east().south(), style.trunk(), true);
        }
        BlockPos fork = base.offset(shiftX, crotch, shiftZ);

        double reach = Math.min(15.0, height * 0.75 + 2);
        int limbs = 5 + random.nextInt(3);
        double phase = random.nextDouble() * Math.PI * 2;
        for (int i = 0; i < limbs; i++) {
            double angle = phase + i * Math.PI * 2 / limbs + (random.nextDouble() - 0.5) * 0.5;
            double length = reach * (0.75 + random.nextDouble() * 0.4);
            canopyLimb(level, fork, angle, length, style, random, 0);
        }

        // the crown: a shallow dome of leaves over the limbs, thin at the rim and open underneath
        double radius = reach + 3;
        int spread = (int) Math.ceil(radius);
        int crownY = fork.getY() + 3;
        for (int dx = -spread; dx <= spread; dx++) {
            for (int dz = -spread; dz <= spread; dz++) {
                double f = (dx * dx + dz * dz) / (radius * radius);
                if (f > 1.0) continue;
                int top = crownY + (int) Math.round((1.0 - f) * 5);
                int thickness = 2 + (f < 0.5 ? 1 : 0);
                for (int k = 0; k < thickness; k++) {
                    int roll = random.nextInt(100);
                    if (roll < 12 || (f > 0.65 && roll < 40) || (sparse && random.nextInt(100) < 62)) continue;
                    put(level, new BlockPos(fork.getX() + dx, top - k, fork.getZ() + dz),
                            crownBlock(style, leaf, random));
                }
            }
        }

        // a few strands hanging from the underside near the rim
        int strands = sparse ? 3 : 8 + random.nextInt(6);
        for (int i = 0; i < strands; i++) {
            double angle = random.nextDouble() * Math.PI * 2;
            double d = radius * (0.55 + random.nextDouble() * 0.4);
            BlockPos start = new BlockPos(fork.getX() + (int) Math.round(Math.cos(angle) * d),
                    crownY + (int) Math.round((1.0 - d * d / (radius * radius)) * 5) - 2,
                    fork.getZ() + (int) Math.round(Math.sin(angle) * d));
            int drop = 2 + random.nextInt(4);
            for (int k = 1; k <= drop; k++) put(level, start.below(k), asLeaf(leaf));
        }
    }

    /** A limb that climbs steeply from the fork and then runs out nearly level, with a side limb partway along. */
    private static void canopyLimb(WorldGenLevel level, BlockPos from, double angle, double length, Style style,
                                   RandomSource random, int depth) {
        double dx = Math.cos(angle), dz = Math.sin(angle);
        double x = from.getX(), y = from.getY(), z = from.getZ();
        int steps = Math.max(3, (int) length);
        boolean sideLimb = depth == 0 && random.nextInt(100) < 55;
        for (int s = 1; s <= steps; s++) {
            x += dx;
            z += dz;
            y += s < steps * 0.4 ? 0.5 : 0.12;
            BlockPos p = BlockPos.containing(x, y, z);
            Direction.Axis axis = Math.abs(dx) > Math.abs(dz) ? Direction.Axis.X : Direction.Axis.Z;
            put(level, p, withAxis(style.trunk(), axis), true);
            if (s < steps * 0.35) put(level, p.below(), withAxis(style.trunk(), axis), true);
            if (sideLimb && s == (int) (steps * 0.6)) {
                double turn = random.nextBoolean() ? 0.9 : -0.9;
                canopyLimb(level, p, angle + turn, length * 0.4, style, random, depth + 1);
            }
        }
    }

    /** Strands of leaves hanging from the rim of the crown. */
    private static void curtains(WorldGenLevel level, BlockPos top, Style style, BlockState leaf,
                                 RandomSource random) {
        int strands = 8 + random.nextInt(8);
        for (int i = 0; i < strands; i++) {
            double angle = random.nextDouble() * Math.PI * 2;
            double radius = 2.5 + random.nextDouble() * 2.0;
            BlockPos start = top.offset((int) Math.round(Math.cos(angle) * radius), -(random.nextInt(3)),
                    (int) Math.round(Math.sin(angle) * radius));
            int drop = 2 + random.nextInt(6);
            for (int k = 1; k <= drop; k++) put(level, start.below(k), asLeaf(leaf));
        }
    }

    /** An Ars Nouveau archwood tree, placed with that mod's own feature. Does nothing if the mod is not there. */
    private static void placeArs(WorldGenLevel level, BlockPos base, WorldgenProfile.TreeConfig tree,
                                 RandomSource random) {
        if (!net.neoforged.fml.ModList.get().isLoaded("ars_nouveau")) return;
        BlockState below = level.getBlockState(base.below());
        if (below.isAir() || isFoliage(below)) return;
        String dimension = level.getLevel().dimension().location().toString();
        int height = Math.max(tree.maxHeight, 9);
        if (blocked(dimension, base.getX(), base.getY(), base.getZ(), height)) return;
        try {
            var key = net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.CONFIGURED_FEATURE,
                    ResourceLocation.fromNamespaceAndPath("ars_nouveau", tree.treeType.substring(4)));
            var feature = level.registryAccess().registryOrThrow(net.minecraft.core.registries.Registries.CONFIGURED_FEATURE)
                    .get(key);
            if (feature == null) return;
            if (feature.place(level, level.getLevel().getChunkSource().getGenerator(), random, base)) {
                claim(dimension, base.getX(), base.getY(), base.getZ(), height);
            }
        } catch (RuntimeException e) {
            // a feature that cannot be placed here is simply skipped
        }
    }

    private static BlockPos growTrunk(WorldGenLevel level, BlockPos base, int height, Style style,
                                      boolean leafyShape, RandomSource random, boolean elder) {
        Direction lean = Direction.Plane.HORIZONTAL.getRandomDirection(random);
        boolean leans = leafyShape && height >= 5 && random.nextInt(100) < 28;
        boolean thick = elder || leafyShape && style.shape() != Shape.CONE && height >= 9 && random.nextInt(100) < 40;
        if (elder) {
            // roots that flare out at the foot
            for (Direction dir : Direction.Plane.HORIZONTAL) {
                put(level, base.relative(dir), style.trunk(), true);
                put(level, base.relative(dir, 2), style.trunk(), true);
                put(level, base.relative(dir).above(), style.trunk(), true);
            }
        }
        int firstBend = Math.max(2, height / 3);
        int secondBend = Math.max(firstBend + 2, (height * 2) / 3);
        int shiftX = 0, shiftZ = 0;
        BlockPos last = base;
        for (int i = 0; i < height; i++) {
            if (leans && (i == firstBend || i == secondBend)) {
                shiftX += lean.getStepX();
                shiftZ += lean.getStepZ();
            }
            BlockPos pos = base.offset(shiftX, i, shiftZ);
            put(level, pos, style.trunk(), true);
            if (thick && i < height * 6 / 10) {
                put(level, pos.east(), style.trunk(), true);
                put(level, pos.south(), style.trunk(), true);
                put(level, pos.east().south(), style.trunk(), true);
            }
            last = pos;
        }
        return last.above();
    }

    private static void stump(WorldGenLevel level, BlockPos base, int height, Style style, RandomSource random) {
        int branches = 1 + random.nextInt(2);
        for (int i = 0; i < branches && height > 2; i++) {
            BlockPos stub = base.above(1 + random.nextInt(height - 1))
                    .relative(Direction.Plane.HORIZONTAL.getRandomDirection(random));
            if (!level.ensureCanWrite(stub) || !level.isEmptyBlock(stub)) continue;
            level.setBlock(stub, style.trunk(), 3);

            if (style.leafy() && style.leaves().length > 0 && random.nextInt(100) < 55) {
                BlockState tuft = style.leaves()[random.nextInt(style.leaves().length)];
                put(level, stub.above(), asLeaf(tuft));
                for (Direction dir : Direction.Plane.HORIZONTAL) {
                    if (random.nextInt(3) == 0) put(level, stub.relative(dir), asLeaf(tuft));
                }
            }
        }
    }

    private static void round(WorldGenLevel level, BlockPos top, int height, Style style, BlockState leaf,
                              RandomSource random) {
        int big = height >= 8 ? 3 : 2;
        switch (random.nextInt(4)) {
            case 0 -> ellipsoid(level, top, big, Math.max(2, big - 1), big, style, leaf, random);
            case 1 -> {
                boolean wide = random.nextBoolean();
                ellipsoid(level, top, wide ? big + 1 : big, big - 1, wide ? big : big + 1, style, leaf, random);
            }
            case 2 -> {

                ellipsoid(level, top.below(1), big + 1, 1, big + 1, style, leaf, random);
                ellipsoid(level, top.above(1), big, 1, big, style, leaf, random);
                ellipsoid(level, top.above(3), Math.max(1, big - 1), 1, Math.max(1, big - 1), style, leaf, random);
            }
            default -> {

                Direction side = Direction.Plane.HORIZONTAL.getRandomDirection(random);
                ellipsoid(level, top, big, big - 1, big, style, leaf, random);
                BlockPos second = top.relative(side, big - 1).below(1);
                ellipsoid(level, second, 2, 2, 2, style, leaf, random);
                ellipsoid(level, top.above(2), 1, 1, 1, style, leaf, random);
            }
        }
    }

    private static void umbrella(WorldGenLevel level, BlockPos top, Style style, BlockState leaf,
                                 RandomSource random) {
        switch (random.nextInt(3)) {
            case 0 -> {

                ellipsoid(level, top, 4, 1, 4, style, leaf, random);
                for (int dx = -4; dx <= 4; dx++) {
                    for (int dz = -4; dz <= 4; dz++) {
                        int d2 = dx * dx + dz * dz;
                        if (d2 >= 10 && d2 <= 16) put(level, top.offset(dx, -1, dz), crownBlock(style, leaf, random));
                    }
                }
            }
            case 1 -> {

                ellipsoid(level, top.below(1), 4, 1, 4, style, leaf, random);
                ellipsoid(level, top, 3, 1, 3, style, leaf, random);
                ellipsoid(level, top.above(1), 2, 1, 2, style, leaf, random);
                put(level, top.above(2), crownBlock(style, leaf, random));
            }
            default -> {

                ellipsoid(level, top, 3, 1, 3, style, leaf, random);
                for (int dx = -3; dx <= 3; dx++) {
                    for (int dz = -3; dz <= 3; dz++) {
                        int d2 = dx * dx + dz * dz;
                        if (d2 < 6 || d2 > 10 || random.nextInt(100) >= 55) continue;
                        int drop = 1 + random.nextInt(3);
                        for (int k = 1; k <= drop; k++) {
                            put(level, top.offset(dx, -k, dz), crownBlock(style, leaf, random));
                        }
                    }
                }
            }
        }
    }

    private static void cone(WorldGenLevel level, BlockPos top, int height, Style style, BlockState leaf,
                             RandomSource random) {
        BlockPos base = top.below(height);
        int build = random.nextInt(3);
        int maxR = build == 1 ? 2 : build == 2 ? 3 : Math.min(4, 2 + height / 4);
        for (int dy = 2; dy <= height + 1; dy++) {
            int r;
            if (build == 2) {

                int cycle = (dy - 2) % 4;
                r = cycle == 3 ? 0 : 3 - cycle;
                if (dy > 2 + (height - 1) * 0.6) r -= 1;
            } else {
                r = Math.min(maxR, (height + 2 - dy) / 2) + (dy % 2 == 0 && build == 0 ? 1 : 0);
                r = Math.min(r, maxR);
            }
            if (r <= 0) continue;
            for (int dx = -r; dx <= r; dx++) {
                for (int dz = -r; dz <= r; dz++) {
                    if (dx * dx + dz * dz > r * r + r / 2) continue;
                    put(level, base.above(dy).offset(dx, 0, dz), crownBlock(style, leaf, random));
                }
            }
        }
        put(level, top.above(1), crownBlock(style, leaf, random));
    }

    private static void ellipsoid(WorldGenLevel level, BlockPos center, int rx, int ry, int rz, Style style,
                                  BlockState leaf, RandomSource random) {
        double ax = Math.max(rx, 0.5) + 0.35, ay = Math.max(ry, 0.5) + 0.35, az = Math.max(rz, 0.5) + 0.35;
        for (int dx = -rx; dx <= rx; dx++) {
            for (int dy = -ry; dy <= ry; dy++) {
                for (int dz = -rz; dz <= rz; dz++) {
                    double d = (dx * dx) / (ax * ax) + (dy * dy) / (ay * ay) + (dz * dz) / (az * az);
                    if (d > 1.0) continue;
                    if (d > 0.7 && random.nextInt(100) < 22) continue;
                    put(level, center.offset(dx, dy, dz), crownBlock(style, leaf, random));
                }
            }
        }
    }

    private static BlockState crownBlock(Style style, BlockState leaf, RandomSource random) {
        if (style.accents().length > 0 && random.nextFloat() < style.accentChance()) {
            return style.accents()[random.nextInt(style.accents().length)];
        }
        if (style.leaves().length > 1 && random.nextInt(100) < 15) {
            return asLeaf(style.leaves()[random.nextInt(style.leaves().length)]);
        }
        return asLeaf(leaf);
    }

    private static BlockState asLeaf(BlockState state) {
        return state.getBlock() instanceof LeavesBlock ? state.setValue(LeavesBlock.PERSISTENT, true) : state;
    }

    private static void put(WorldGenLevel level, BlockPos pos, BlockState state) {
        put(level, pos, state, false);
    }

    private static void put(WorldGenLevel level, BlockPos pos, BlockState state, boolean overwrite) {
        if (!level.ensureCanWrite(pos)) return;
        if (overwrite || level.isEmptyBlock(pos)) level.setBlock(pos, state, 3);
    }
}
