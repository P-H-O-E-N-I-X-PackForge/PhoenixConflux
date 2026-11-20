package net.phoenix.conflux.common.structure;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.structure.BoundingBox;

import java.util.ArrayList;
import java.util.List;

/**
 * The colossi: two a discipline, hundreds of blocks across and very rare. A normal structure cannot be this big (the
 * generator only looks eight chunks out for a structure that reaches a chunk), so these are not structures at all. Each
 * kind is laid on a coarse grid by the world seed alone, and every chunk asks which sites are near it and builds its own
 * part. That is the same thing every time, for any chunk, in any order, and it needs no neighbour to have been made.
 */
public final class ColossalSites {

    private ColossalSites() {}

    public enum Kind {

        WINGS_OF_THE_FIRST_FLAME("wings_of_the_first_flame", "phoenix", 345, "Wings of the First Flame"),
        CALDERA_OF_ASH_AND_SUN("caldera_of_ash_and_sun", "phoenix", 310, "Caldera of Ash and Sun"),
        RESONANCE_ARRAY("resonance_array", "sculk", 300, "The Resonance Array"),
        DREAMING_TREE("dreaming_tree", "sculk", 330, "The Dreaming Tree"),
        GYROSCOPE("gyroscope", "void", 340, "The Gyroscope"),
        FALLEN_STAR("fallen_star", "void", 320, "The Fallen Star"),
        MEGAGEAR("megagear", "sealed_a", 335, "The Megagear"),
        COOLING_ARRAY("cooling_array", "sealed_a", 320, "The Cooling Arrays"),
        LOOKING_GLASS_RING("looking_glass_ring", "sealed_b", 330, "The Looking-Glass Ring"),
        SLEEPING_GIANT("sleeping_giant", "sealed_b", 310, "The Sleeping Giant");

        public final String id;
        public final String theme;
        public final int radius;
        public final String label;

        Kind(String id, String theme, int radius, String label) {
            this.id = id;
            this.theme = theme;
            this.radius = radius;
            this.label = label;
        }

        public static Kind byId(String id) {
            for (Kind k : values()) if (k.id.equals(id)) return k;
            return null;
        }
    }

    /** One colossus: where its middle is, and the number that its builder takes the details from. */
    public record Site(Kind kind, int x, int z, long seed) {}

    /** The side of a cell of the grid, in blocks: one colossus of a kind at most in each. */
    public static final int CELL = 2048;

    /** How many cells hold one. Two kinds a discipline, so the chance of coming on either is about twice this. */
    private static final double CHANCE = 0.11;

    private static long mix(long h) {
        h ^= h >>> 33;
        h *= 0xff51afd7ed558ccdL;
        h ^= h >>> 33;
        h *= 0xc4ceb9fe1a85ec53L;
        h ^= h >>> 33;
        return h;
    }

    private static long hash(long seed, Kind kind, int cellX, int cellZ, int salt) {
        long h = seed ^ (kind.ordinal() * 0x9E3779B97F4A7C15L) ^ (cellX * 0xBF58476D1CE4E5B9L) ^
                (cellZ * 0x94D049BB133111EBL) ^ (salt * 0xD6E8FEB86659FD93L);
        return mix(h);
    }

    /** The colossus of this kind in this cell, or null if the cell has none. */
    public static Site inCell(long worldSeed, Kind kind, int cellX, int cellZ) {
        if (((hash(worldSeed, kind, cellX, cellZ, 1) >>> 11) & 0xFFFFFFFFL) / (double) 0x100000000L >= CHANCE) return null;
        int margin = kind.radius + 32;
        int span = CELL - 2 * margin;
        long h = hash(worldSeed, kind, cellX, cellZ, 2);
        int x = cellX * CELL + margin + (int) Math.floorMod(h, (long) span);
        int z = cellZ * CELL + margin + (int) Math.floorMod(h >>> 20, (long) span);
        // not on top of where the players arrive
        if (Math.hypot(x, z) < kind.radius + 400) return null;
        return new Site(kind, x, z, hash(worldSeed, kind, cellX, cellZ, 3));
    }

    /** Every colossus of a discipline whose footprint comes within {@code reach} blocks of the point. */
    public static List<Site> near(String theme, long worldSeed, int px, int pz, int reach) {
        List<Site> out = new ArrayList<>();
        for (Kind kind : Kind.values()) {
            if (!kind.theme.equals(theme)) continue;
            int range = kind.radius + reach;
            int c0x = Math.floorDiv(px - range, CELL), c1x = Math.floorDiv(px + range, CELL);
            int c0z = Math.floorDiv(pz - range, CELL), c1z = Math.floorDiv(pz + range, CELL);
            for (int cx = c0x; cx <= c1x; cx++) {
                for (int cz = c0z; cz <= c1z; cz++) {
                    Site site = inCell(worldSeed, kind, cx, cz);
                    if (site == null) continue;
                    if (Math.abs(site.x() - px) <= range && Math.abs(site.z() - pz) <= range) out.add(site);
                }
            }
        }
        return out;
    }

    /** The nearest colossus of a kind to a point, looking this many cells out each way; null if there is none. */
    public static Site nearest(long worldSeed, Kind kind, int px, int pz, int cells) {
        int ccx = Math.floorDiv(px, CELL), ccz = Math.floorDiv(pz, CELL);
        Site best = null;
        double bestDist = Double.MAX_VALUE;
        for (int cx = ccx - cells; cx <= ccx + cells; cx++) {
            for (int cz = ccz - cells; cz <= ccz + cells; cz++) {
                Site site = inCell(worldSeed, kind, cx, cz);
                if (site == null) continue;
                double d = Math.hypot(site.x() - px, site.z() - pz);
                if (d < bestDist) {
                    bestDist = d;
                    best = site;
                }
            }
        }
        return best;
    }

    /** Builds the part of every near colossus that falls in the chunk being written. */
    public static void build(WorldGenLevel level, ChunkGenerator generator, RandomState randomState, String theme,
                             BoundingBox chunkBox) {
        int midX = (chunkBox.minX() + chunkBox.maxX()) / 2;
        int midZ = (chunkBox.minZ() + chunkBox.maxZ()) / 2;
        for (Site site : near(theme, level.getSeed(), midX, midZ, 24)) {
            int r = site.kind().radius + 16;
            if (chunkBox.maxX() < site.x() - r || chunkBox.minX() > site.x() + r || chunkBox.maxZ() < site.z() - r ||
                    chunkBox.minZ() > site.z() + r) {
                continue;
            }
            int ground = generator.getBaseHeight(site.x(), site.z(), Heightmap.Types.WORLD_SURFACE_WG, level, randomState);
            BlockPos origin = new BlockPos(site.x(), ground, site.z());
            DecorPen pen = new DecorPen(level, chunkBox, origin, site.seed(), site.kind().theme,
                    level.getChunk(chunkBox.minX() >> 4, chunkBox.minZ() >> 4));
            pen.ground = (wx, wz) -> generator.getBaseHeight(wx, wz, Heightmap.Types.WORLD_SURFACE_WG, level, randomState);
            ColossalBuilders.build(site.kind(), pen);
        }
    }
}
