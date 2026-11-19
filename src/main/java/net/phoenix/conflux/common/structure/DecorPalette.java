package net.phoenix.conflux.common.structure;

import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Half;

import java.util.HashMap;
import java.util.Map;

/** The blocks the structures of each discipline are made of. */
public final class DecorPalette {

    private static final Map<String, DecorPalette> CACHE = new HashMap<>();

    public final BlockState wall;
    public final BlockState wallAlt;
    public final BlockState floor;
    public final BlockState pillar;
    public final BlockState slab;
    public final BlockState light;
    public final BlockState glow;
    public final BlockState glass;
    public final BlockState accent;
    public final BlockState dark;
    public final BlockState fence;
    public final BlockState log;
    public final BlockState plank;
    public final BlockState liquid;
    public final BlockState tent;
    public final Block stair;

    private DecorPalette(Block wall, Block wallAlt, Block floor, Block pillar, Block slab, Block stair, Block light,
                         Block glow, Block glass, Block accent, Block dark, Block fence, Block log, Block plank,
                         Block liquid, Block tent) {
        this.wall = wall.defaultBlockState();
        this.wallAlt = wallAlt.defaultBlockState();
        this.floor = floor.defaultBlockState();
        this.pillar = pillar.defaultBlockState();
        this.slab = slab.defaultBlockState();
        this.stair = stair;
        this.light = light.defaultBlockState();
        this.glow = glow.defaultBlockState();
        this.glass = glass.defaultBlockState();
        this.accent = accent.defaultBlockState();
        this.dark = dark.defaultBlockState();
        this.fence = fence.defaultBlockState();
        this.log = log.defaultBlockState();
        this.plank = plank.defaultBlockState();
        this.liquid = liquid.defaultBlockState();
        this.tent = tent.defaultBlockState();
    }

    private static Block resolve(String id, Block fallback) {
        Block block = BuiltInRegistries.BLOCK.get(ResourceLocation.parse(id));
        return block == Blocks.AIR ? fallback : block;
    }

    public BlockState stair(Direction facing) {
        return stair.defaultBlockState().setValue(StairBlock.FACING, facing).setValue(StairBlock.HALF, Half.BOTTOM);
    }

    public static synchronized DecorPalette of(String theme) {
        return CACHE.computeIfAbsent(theme, t -> switch (t) {
            case "sculk" -> new DecorPalette(Blocks.DEEPSLATE_BRICKS, Blocks.CRACKED_DEEPSLATE_BRICKS,
                    Blocks.DEEPSLATE_TILES, Blocks.POLISHED_DEEPSLATE, Blocks.DEEPSLATE_TILE_SLAB,
                    Blocks.DEEPSLATE_BRICK_STAIRS, Blocks.SOUL_LANTERN, Blocks.VERDANT_FROGLIGHT,
                    Blocks.CYAN_STAINED_GLASS, Blocks.SCULK, Blocks.DEEPSLATE, Blocks.DARK_OAK_FENCE,
                    resolve("phoenixconflux:sculk_log", Blocks.DARK_OAK_LOG), Blocks.DARK_OAK_PLANKS, Blocks.WATER,
                    Blocks.CYAN_WOOL);
            case "void" -> new DecorPalette(Blocks.END_STONE_BRICKS, Blocks.PURPUR_BLOCK, Blocks.PURPUR_BLOCK,
                    Blocks.PURPUR_PILLAR, Blocks.PURPUR_SLAB, Blocks.PURPUR_STAIRS, Blocks.END_ROD,
                    Blocks.CRYING_OBSIDIAN, Blocks.PURPLE_STAINED_GLASS, Blocks.AMETHYST_BLOCK, Blocks.OBSIDIAN,
                    Blocks.WARPED_FENCE, resolve("phoenixconflux:void_log", Blocks.WARPED_STEM), Blocks.WARPED_PLANKS,
                    Blocks.WATER, Blocks.PURPLE_WOOL);
            case "sealed_a" -> new DecorPalette(Blocks.LIGHT_GRAY_CONCRETE, Blocks.GRAY_CONCRETE,
                    Blocks.SMOOTH_STONE, Blocks.IRON_BLOCK, Blocks.SMOOTH_STONE_SLAB, Blocks.STONE_BRICK_STAIRS,
                    Blocks.LANTERN, Blocks.REDSTONE_LAMP, Blocks.GLASS, Blocks.OXIDIZED_COPPER, Blocks.COBBLESTONE,
                    Blocks.IRON_BARS, resolve("phoenixconflux:sealed_a_log", Blocks.SPRUCE_LOG), Blocks.SPRUCE_PLANKS,
                    Blocks.WATER, Blocks.LIGHT_GRAY_WOOL);
            case "sealed_b" -> new DecorPalette(Blocks.NETHER_BRICKS, Blocks.RED_NETHER_BRICKS,
                    Blocks.NETHER_BRICKS, Blocks.CHISELED_NETHER_BRICKS, Blocks.NETHER_BRICK_SLAB,
                    Blocks.NETHER_BRICK_STAIRS, Blocks.SOUL_LANTERN, Blocks.WARPED_WART_BLOCK, Blocks.TINTED_GLASS,
                    Blocks.SOUL_SAND, Blocks.SOUL_SOIL, Blocks.NETHER_BRICK_FENCE,
                    resolve("phoenixconflux:sealed_b_log", Blocks.WARPED_STEM), Blocks.WARPED_PLANKS, Blocks.LAVA,
                    Blocks.BROWN_WOOL);
            default -> new DecorPalette(Blocks.POLISHED_BLACKSTONE_BRICKS, Blocks.CRACKED_POLISHED_BLACKSTONE_BRICKS,
                    Blocks.BLACKSTONE, Blocks.POLISHED_BASALT, Blocks.BLACKSTONE_SLAB,
                    Blocks.POLISHED_BLACKSTONE_BRICK_STAIRS, Blocks.LANTERN, Blocks.SHROOMLIGHT,
                    Blocks.ORANGE_STAINED_GLASS, Blocks.MAGMA_BLOCK, Blocks.BLACKSTONE, Blocks.NETHER_BRICK_FENCE,
                    resolve("phoenixconflux:phoenix_log", Blocks.CRIMSON_STEM), Blocks.CRIMSON_PLANKS, Blocks.LAVA,
                    Blocks.RED_WOOL);
        });
    }
}
