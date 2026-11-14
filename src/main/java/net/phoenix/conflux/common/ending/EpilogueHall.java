package net.phoenix.conflux.common.ending;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.phoenix.conflux.cinema.CinemaBlocks;
import net.phoenix.conflux.cinema.CinemaScreenBlock;
import net.phoenix.conflux.cinema.CinemaScreenBlockEntity;

import java.util.List;

/**
 * The hall of one ending, built the first time someone arrives for it. Each hall wears the look of the discipline the
 * run finished in, and its cinema screens carry the eulogy.
 */
public final class EpilogueHall {

    private static final int SPACING = 400;
    private static final int FLOOR_Y = 100;
    private static final int WX = 22;
    private static final int WZ = 20;
    private static final int HEIGHT = 14;
    private static final int TREE_X = 16;
    private static final int TREE_Z = 0;

    private static final int[][] SHROOMS = { { -12, 10 }, { 12, 10 }, { -19, -10 }, { 19, -10 } };

    private EpilogueHall() {}

    private record Style(Block floorA, Block floorB, Block wall, Block light, int color,
                         CinemaScreenBlockEntity.Background background) {}

    private static Style style(String theme) {
        if (theme == null) return new Style(Blocks.QUARTZ_BLOCK, Blocks.CALCITE, Blocks.SMOOTH_QUARTZ, Blocks.GLOWSTONE,
                0xFFE8E0D0, CinemaScreenBlockEntity.Background.NEBULA);
        return switch (theme) {
            case "phoenix" -> new Style(Blocks.POLISHED_BLACKSTONE, Blocks.CRACKED_POLISHED_BLACKSTONE_BRICKS,
                    Blocks.BLACKSTONE, Blocks.SHROOMLIGHT, 0xFFFFB05A, CinemaScreenBlockEntity.Background.SUNFLARE);
            case "sculk" -> new Style(Blocks.DEEPSLATE_TILES, Blocks.SCULK, Blocks.DEEPSLATE_BRICKS,
                    Blocks.VERDANT_FROGLIGHT, 0xFF6EE8E0, CinemaScreenBlockEntity.Background.SCULK_ABYSS);
            case "void" -> new Style(Blocks.OBSIDIAN, Blocks.PURPUR_BLOCK, Blocks.OBSIDIAN, Blocks.SEA_LANTERN,
                    0xFFC8A0FF, CinemaScreenBlockEntity.Background.VOID_GALAXY);
            case "sealed_a" -> new Style(Blocks.SMOOTH_STONE, Blocks.IRON_BLOCK, Blocks.STONE_BRICKS,
                    Blocks.OCHRE_FROGLIGHT, 0xFFD8D8E8, CinemaScreenBlockEntity.Background.SEALED_INDUSTRIAL);
            case "sealed_b" -> new Style(Blocks.AMETHYST_BLOCK, Blocks.MAGENTA_GLAZED_TERRACOTTA, Blocks.PURPLE_CONCRETE,
                    Blocks.PEARLESCENT_FROGLIGHT, 0xFFFF70C8, CinemaScreenBlockEntity.Background.SEALED_CHAOS);
            default -> style(null);
        };
    }

    /** The middle of the hall's floor. */
    public static BlockPos centre(Ending ending) {
        return new BlockPos(ending.index() * SPACING, FLOOR_Y, 0);
    }

    /** Where a visitor stands, looking at the screens. */
    public static BlockPos spawn(Ending ending) {
        return centre(ending).offset(0, 1, WZ - 5);
    }

    /** Make sure the hall stands, building it if it does not. */
    public static void ensure(ServerLevel level, Ending ending, List<String> eulogy, String title, ItemStack gift) {
        BlockPos centre = centre(ending);
        BlockPos screen = centre.offset(0, 7, -WZ + 1);
        if (level.getBlockState(screen).getBlock() == CinemaBlocks.CINEMA_SCREEN.get() &&
                level.getBlockEntity(screen) instanceof CinemaScreenBlockEntity be &&
                be.getLines().size() == eulogy.size() && treesStand(level, centre, ending.theme())) {
            return;
        }
        build(level, ending, eulogy, title, gift);
    }

    private static boolean treesStand(ServerLevel level, BlockPos centre, String theme) {
        if (!EpilogueTrees.hasTree(theme)) return true;
        String color = GlowShrooms.colorFor(theme);
        if (color != null && level.getBlockState(centre.offset(SHROOMS[0][0], 1, SHROOMS[0][1])).getBlock() != GlowShrooms.stem(color)) {
            return false;
        }
        return level.getBlockState(centre.offset(-TREE_X, 2, TREE_Z)).getBlock() == EpilogueTrees.log(theme);
    }

    private static void build(ServerLevel level, Ending ending, List<String> eulogy, String title, ItemStack gift) {
        Style style = style(ending.theme());
        BlockPos c = centre(ending);
        level.getChunkAt(c);

        // floor, in a checker, with a clear room above it
        for (int x = -WX; x <= WX; x++) {
            for (int z = -WZ; z <= WZ; z++) {
                level.setBlock(c.offset(x, 0, z), ((x + z) & 1) == 0 ? style.floorA().defaultBlockState() :
                        style.floorB().defaultBlockState(), 3);
                for (int y = 1; y <= HEIGHT; y++) level.setBlock(c.offset(x, y, z), Blocks.AIR.defaultBlockState(), 3);
            }
        }
        // the back wall the screens hang on
        for (int x = -WX; x <= WX; x++) {
            for (int y = 1; y <= HEIGHT - 1; y++) level.setBlock(c.offset(x, y, -WZ), style.wall().defaultBlockState(), 3);
        }
        // pillars with a light on top
        for (int sx = -1; sx <= 1; sx += 2) {
            for (int sz = -1; sz <= 1; sz += 2) {
                for (int y = 1; y <= 9; y++) level.setBlock(c.offset(sx * (WX - 1), y, sz * (WZ - 2)), style.wall().defaultBlockState(), 3);
                level.setBlock(c.offset(sx * (WX - 1), 10, sz * (WZ - 2)), style.light().defaultBlockState(), 3);
            }
        }

        // two trees in raised planters either side of the hall
        if (EpilogueTrees.hasTree(ending.theme())) {
            for (int side = -1; side <= 1; side += 2) {
                int tx = side * TREE_X;
                for (int dx = -3; dx <= 3; dx++) {
                    for (int dz = -3; dz <= 3; dz++) {
                        if (Math.abs(dx) == 3 && Math.abs(dz) == 3) continue;
                        boolean rim = Math.abs(dx) == 3 || Math.abs(dz) == 3;
                        level.setBlock(c.offset(tx + dx, 1, TREE_Z + dz), (rim ? style.wall() : style.floorB())
                                .defaultBlockState(), 3);
                    }
                }
                EpilogueTrees.grow(level, c.offset(tx - (side < 0 ? 0 : 1), 2, TREE_Z), ending.theme(),
                        ending.index() * 31L + side);
            }
        }

        // glowing mushrooms in the hall's own colour
        String shroom = GlowShrooms.colorFor(ending.theme());
        if (shroom != null) {
            for (int i = 0; i < SHROOMS.length; i++) {
                GlowShrooms.grow(level, c.offset(SHROOMS[i][0], 1, SHROOMS[i][1]), shroom, ending.index() * 17L + i);
            }
        }

        // the eulogy, big, in the middle; the title and a quiet line either side
        List<Component> pages = eulogy.stream().map(p -> (Component) Component.literal(p)).toList();
        placeScreen(level, c.offset(0, 7, -WZ + 1), 13, 7, style, pages, 0.034f);
        placeScreen(level, c.offset(-12, 5, -WZ + 1), 3, 3, style, List.of(Component.literal(title)), 0.045f);
        placeScreen(level, c.offset(12, 5, -WZ + 1), 3, 3, style,
                List.of(Component.literal("Right-click to turn the page")), 0.032f);

        // a chest with the reel, so it can always be fetched again
        if (!gift.isEmpty()) {
            BlockPos chest = c.offset(WX - 3, 1, WZ - 6);
            level.setBlock(chest, Blocks.CHEST.defaultBlockState(), 3);
            if (level.getBlockEntity(chest) instanceof ChestBlockEntity be) be.setItem(13, gift.copy());
        }
    }

    private static void placeScreen(ServerLevel level, BlockPos centre, int cols, int rows, Style style,
                                    List<Component> pages, float scale) {
        BlockState state = CinemaBlocks.CINEMA_SCREEN.get().defaultBlockState().setValue(CinemaScreenBlock.FACING,
                Direction.SOUTH);
        Direction right = Direction.SOUTH.getCounterClockWise();
        int halfCols = (cols - 1) / 2;
        int halfRows = (rows - 1) / 2;
        for (int col = -halfCols; col <= halfCols; col++) {
            for (int row = -halfRows; row <= halfRows; row++) {
                BlockPos pos = centre.relative(right, col).relative(Direction.UP, row);
                level.setBlock(pos, state, 3);
                if (!(level.getBlockEntity(pos) instanceof CinemaScreenBlockEntity be)) continue;
                be.applyConfig(pages, style.color(), scale, CinemaScreenBlockEntity.TextAlign.CENTER.ordinal(),
                        style.background().ordinal());
                be.setAction("");
                be.setLocalPages(true);
            }
        }
    }
}
