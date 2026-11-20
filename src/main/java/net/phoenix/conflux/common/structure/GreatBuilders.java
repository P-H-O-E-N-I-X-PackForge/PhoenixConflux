package net.phoenix.conflux.common.structure;

import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

import static net.phoenix.conflux.common.structure.MegaBuilders.dist;

/**
 * The rest of the megastructures (see {@link MegaBuilders}): a skeleton, two halls and an archive, an observatory, a
 * foundry, a maze, a breathing dome, and a gate that every discipline has one of. Built the same way: the same thing
 * every time, visiting only the columns inside the chunk being written.
 */
public final class GreatBuilders {

    private GreatBuilders() {}

    private static final BlockState AIR = Blocks.AIR.defaultBlockState();

    private static int c1(int v, int min) {
        return Math.max(v, min);
    }

    // *** The Ash Titan (Phoenix) ***

    /**
     * The skeleton of something enormous, lying on its side in the ash: a spine, a double row of ribs rising and falling
     * along it, a skull with a cavern for a head and embers in its eyes, and a pair of long bones thrown aside.
     */
    public static void ashTitan(DecorPen p) {
        DecorPalette pal = p.pal;
        BlockState bone = Blocks.BONE_BLOCK.defaultBlockState();
        p.carve(-38, 0, -19, 38, 24, 19);

        // a bed of ash under it all
        for (int x = c1(-38, p.bx1()); x <= Math.min(38, p.bx2()); x++) {
            for (int z = c1(-19, p.bz1()); z <= Math.min(19, p.bz2()); z++) {
                double e = (x * x) / (37.0 * 37.0) + (z * z) / (18.0 * 18.0);
                if (e > 1.0) continue;
                p.foot(x, z, -2, pal.wall);
                p.set(x, -1, z, p.at(x, 0, z) < 0.35 ? pal.dark : p.at(x, 1, z) < 0.5 ? pal.floor : pal.wallAlt);
            }
        }

        // the spine, with a fatter bone every third block
        for (int x = c1(-24, p.bx1()); x <= Math.min(24, p.bx2()); x++) {
            if (p.at(x, 9, 0) < 0.05) continue;
            for (int y = 2; y <= 3; y++) p.set(x, y, 0, bone);
            if (Math.floorMod(x, 3) == 0) {
                for (int dz = -1; dz <= 1; dz++) for (int y = 1; y <= 4; y++) p.set(x, y, dz, bone);
            }
        }

        // the ribs: arches from the ground on one side, over the spine, down to the ground on the other
        for (int rx = -20; rx <= 20; rx += 4) {
            double rr = 5.0 + 6.5 * (1.0 - Math.abs(rx) / 24.0);
            for (int t = 0; t <= 64; t++) {
                if (p.at(rx, t, 5) < 0.045) continue;
                double th = t / 64.0 * Math.PI;
                int z = (int) Math.round(Math.cos(th) * rr * 1.4);
                int y = 3 + (int) Math.round(Math.sin(th) * rr * 1.15);
                if (y > 22) continue;
                p.set(rx, y, z, bone);
                p.set(rx + 1, y, z, bone);
                if (t % 9 == 0) p.set(rx, y + 1, z, pal.accent);
            }
        }

        // the skull, at the west end, facing out
        int sx = -29;
        int x0 = c1(sx - 9, p.bx1()), x1 = Math.min(sx + 9, p.bx2());
        int z0 = c1(-9, p.bz1()), z1 = Math.min(9, p.bz2());
        for (int x = x0; x <= x1; x++) {
            for (int y = 0; y <= 15; y++) {
                for (int z = z0; z <= z1; z++) {
                    double dx = (x - sx) / 8.5, dy = (y - 7.5) / 7.5, dz = z / 7.5;
                    double d = Math.sqrt(dx * dx + dy * dy + dz * dz);
                    if (d > 1.0) continue;
                    p.set(x, y, z, d > 0.78 ? (p.at(x, y, z) < 0.1 ? pal.wallAlt : bone) : AIR);
                }
            }
        }
        // sockets that glow, and teeth along the front
        for (int side = -1; side <= 1; side += 2) {
            for (int dx = 0; dx <= 1; dx++) {
                for (int dy = 0; dy <= 1; dy++) {
                    p.set(sx - 8 + dx, 9 + dy, side * 3, AIR);
                    p.set(sx - 7 + dx, 9 + dy, side * 3, AIR);
                }
            }
            p.set(sx - 5, 9, side * 3, pal.accent);
        }
        for (int dz = -4; dz <= 4; dz += 2) {
            p.set(sx - 8, 1, dz, bone);
            p.set(sx - 8, 2, dz, bone);
            p.set(sx - 8, 3, dz, pal.fence);
        }
        p.set(sx - 7, 0, 0, AIR);
        p.chest(sx + 2, 0, 0, Direction.EAST);
        p.chest(sx + 2, 0, 2, Direction.EAST);

        // two long bones thrown aside
        for (int side = -1; side <= 1; side += 2) {
            int zz = side * 15;
            p.line(8, 0, zz, 27, 3, zz + side * 2, bone);
            p.line(8, 1, zz, 27, 4, zz + side * 2, bone);
            p.line(26, 3, zz + side * 2, 31, 3, zz + side * 3, bone);
            p.set(31, 4, zz + side * 3, bone);
            p.set(31, 3, zz + side * 4, bone);
        }
    }

    // *** The Listening Cathedral (Sculk) ***

    /**
     * A nave of deepslate, with narrow windows and a vaulted roof, that ends in a great sculk "ear": a spiralling pillar
     * ringed with catalysts and shriekers, under a roof hung with more catalysts.
     */
    public static void listeningCathedral(DecorPen p) {
        DecorPalette pal = p.pal;
        p.carve(-16, 0, -28, 16, 34, 28);
        int x0 = c1(-15, p.bx1()), x1 = Math.min(15, p.bx2());
        int z0 = c1(-27, p.bz1()), z1 = Math.min(27, p.bz2());

        for (int x = x0; x <= x1; x++) {
            for (int z = z0; z <= z1; z++) {
                p.foot(x, z, -2, pal.wall);
                boolean aisle = Math.abs(x) <= 2;
                p.set(x, -1, z, aisle ? (p.at(x, 0, z) < 0.35 ? pal.accent : pal.dark) : (((x + z) & 1) == 0 ? pal.floor : pal.wall));
            }
        }
        for (int x = x0; x <= x1; x++) {
            for (int z = z0; z <= z1; z++) {
                boolean side = Math.abs(x) == 14 || Math.abs(x) == 15;
                boolean end = Math.abs(z) >= 26;
                int roof = 19 + (int) Math.round((1.0 - (x / 15.0) * (x / 15.0)) * 11.0);
                // the walls
                if (side || end) {
                    int h = side ? 19 : 22;
                    for (int y = 0; y < h; y++) {
                        boolean window = side && Math.floorMod(z, 6) == 3 && y >= 6 && y <= 14 && Math.abs(x) == 14;
                        boolean door = end && z < 0 && Math.abs(x) <= 3 && y <= 7;
                        if (door) {
                            p.set(x, y, z, AIR);
                        } else {
                            p.set(x, y, z, window ? pal.glass : (p.at(x, y, z) < 0.14 ? pal.wallAlt : pal.wall));
                        }
                    }
                }
                // the vaulted roof, two thick, with a skylight at every eighth step
                boolean sky = Math.floorMod(z, 8) == 4 && Math.abs(x) <= 2;
                for (int y = roof; y <= roof + 1; y++) {
                    p.set(x, y, z, sky ? pal.glass : (Math.floorMod(z, 6) == 0 ? pal.pillar : pal.wall));
                }
                // nothing between the walls and the roof but air
                if (!side && !end) {
                    int top = roof - 1;
                    for (int y = 0; y <= top; y++) p.set(x, y, z, AIR);
                }
            }
        }
        // the pillars of the nave, in two rows, with a rib across the roof above each pair
        for (int z = -24; z <= 20; z += 6) {
            for (int side = -1; side <= 1; side += 2) {
                int px = side * 9;
                for (int y = 0; y < 20; y++) p.set(px, y, z, y % 6 == 5 ? pal.wallAlt : pal.pillar);
                p.set(px, 20, z, pal.light);
            }
        }
        // the ear at the north end: a spiral pillar of sculk, a ring of catalysts, shriekers
        int ez = 18;
        for (int y = 0; y <= 24; y++) {
            double a = y * 0.55;
            for (int k = 0; k < 2; k++) {
                int x = (int) Math.round(Math.cos(a + k * Math.PI) * 2.2);
                int z = ez + (int) Math.round(Math.sin(a + k * Math.PI) * 2.2);
                p.set(x, y, z, pal.accent);
                p.set(x, y, z + 0, y % 5 == 0 ? Blocks.SCULK_CATALYST.defaultBlockState() : pal.accent);
            }
            p.set(0, y, ez, pal.dark);
        }
        for (int k = 0; k < 8; k++) {
            double a = k * Math.PI / 4;
            int x = (int) Math.round(Math.cos(a) * 5);
            int z = ez + (int) Math.round(Math.sin(a) * 5);
            p.set(x, 0, z, k % 2 == 0 ? Blocks.SCULK_CATALYST.defaultBlockState() : Blocks.SCULK_SHRIEKER.defaultBlockState());
        }
        for (int x = x0; x <= x1; x++) {
            for (int z = z0; z <= z1; z++) {
                if (Math.abs(x) >= 3 && Math.abs(x) <= 13 && p.at(x, 5, z) < 0.012) {
                    int roof = 19 + (int) Math.round((1.0 - (x / 15.0) * (x / 15.0)) * 11.0);
                    p.set(x, roof - 1, z, Blocks.SCULK_CATALYST.defaultBlockState());
                }
            }
        }
        p.chest(-4, 0, ez - 2, Direction.EAST);
        p.chest(4, 0, ez - 2, Direction.WEST);
    }

    // *** The Mycelial Archive (Sculk) ***

    /** A stepped hill of terraces, each ringed with shelves of books, climbed by a stair on the south side. */
    public static void mycelialArchive(DecorPen p) {
        DecorPalette pal = p.pal;
        int terraces = 5;
        p.carve(-30, 0, -30, 30, 36, 30);
        int x0 = c1(-30, p.bx1()), x1 = Math.min(30, p.bx2());
        int z0 = c1(-30, p.bz1()), z1 = Math.min(30, p.bz2());

        for (int x = x0; x <= x1; x++) {
            for (int z = z0; z <= z1; z++) {
                int edge = Math.max(Math.abs(x), Math.abs(z));
                int lv = -1;
                for (int i = 0; i < terraces; i++) if (edge <= 28 - 5 * i) lv = i;
                if (lv < 0) continue;
                int top = 6 * lv + 5;
                p.foot(x, z, -2, pal.wall);
                for (int y = -1; y < top; y++) p.set(x, y, z, p.at(x, y, z) < 0.12 ? pal.wallAlt : pal.wall);
                p.set(x, top, z, (x + z) % 4 == 0 ? pal.accent : pal.floor);
                // the shelves along the edge of each terrace
                boolean onEdge = edge == 28 - 5 * lv;
                boolean door = Math.abs(x) <= 1 && z > 0;
                if (onEdge && !door) {
                    for (int y = top + 1; y <= top + 3; y++) {
                        BlockState shelf = Math.floorMod(x + z, 4) == 0 ? pal.pillar : (y == top + 2 && p.at(x, y, z) < 0.35 ?
                                Blocks.CHISELED_BOOKSHELF.defaultBlockState() : Blocks.BOOKSHELF.defaultBlockState());
                        p.set(x, y, z, shelf);
                    }
                    if (Math.floorMod(x + z, 8) == 0) p.set(x, top + 4, z, pal.light);
                }
            }
        }
        // the stair up the south side, one flight for each terrace
        for (int i = 1; i < terraces; i++) {
            int lowerTop = 6 * (i - 1) + 5;
            for (int k = 1; k <= 5; k++) {
                int z = 28 - 5 * i + k;
                int y = lowerTop + (6 - k);
                for (int x = -1; x <= 1; x++) {
                    for (int below = lowerTop + 1; below < y; below++) p.set(x, below, z, pal.wall);
                    p.set(x, y, z, pal.stair(Direction.NORTH));
                    for (int above = 1; above <= 3; above++) p.set(x, y + above, z, AIR);
                }
            }
        }
        // chests at the corners of the terraces, and a light at the top
        for (int i = 0; i < terraces; i++) {
            int top = 6 * i + 5;
            int e = 28 - 5 * i - 2;
            p.chest(e, top + 1, e, Direction.NORTH);
            if (i % 2 == 0) p.chest(-e, top + 1, -e, Direction.SOUTH);
        }
        p.set(0, 6 * (terraces - 1) + 6, 0, pal.glow);
        p.set(0, 6 * (terraces - 1) + 7, 0, pal.light);
    }

    // *** The Unlit Atlas Observatory (Void) ***

    /**
     * A round hall with a dome of glass over it. The floor is a chart of stars, joined into constellations; an orrery of
     * small worlds turns, still, around a dark sun; and a long telescope points out through a slot in the dome.
     */
    public static void unlitAtlas(DecorPen p) {
        DecorPalette pal = p.pal;
        p.carve(-24, 0, -24, 24, 42, 24);
        int x0 = c1(-24, p.bx1()), x1 = Math.min(24, p.bx2());
        int z0 = c1(-24, p.bz1()), z1 = Math.min(24, p.bz2());

        // the floor and the drum wall
        for (int x = x0; x <= x1; x++) {
            for (int z = z0; z <= z1; z++) {
                double d = dist(x, z);
                if (d > 21.5) continue;
                p.foot(x, z, -2, pal.wall);
                p.set(x, -1, z, p.at(x, 0, z) < 0.025 ? pal.accent : pal.dark);
                if (d > 19.5) {
                    boolean door = z > 0 && Math.abs(x) <= 2;
                    for (int y = 0; y <= 8; y++) {
                        if (door && y <= 5) p.set(x, y, z, AIR);
                        else p.set(x, y, z, y == 8 ? pal.pillar : (p.at(x, y, z) < 0.15 ? pal.wallAlt : pal.wall));
                    }
                }
            }
        }
        // constellations: lines of light between stars
        for (int c = 0; c < 6; c++) {
            double a1 = c * 1.05 + 0.3, a2 = a1 + 0.85;
            double r1 = 6 + (c * 7) % 11, r2 = 8 + (c * 5) % 9;
            p.line((int) Math.round(Math.cos(a1) * r1), -1, (int) Math.round(Math.sin(a1) * r1),
                    (int) Math.round(Math.cos(a2) * r2), -1, (int) Math.round(Math.sin(a2) * r2), pal.glow);
        }
        // the dome: a half sphere of glass, with ribs
        for (int x = x0; x <= x1; x++) {
            for (int z = z0; z <= z1; z++) {
                for (int y = 9; y <= 32; y++) {
                    double d = Math.sqrt(x * x + (y - 9.0) * (y - 9.0) + z * z);
                    if (d > 22.0 || d < 20.5) continue;
                    double az = Math.atan2(z, x);
                    boolean rib = Math.floorMod((int) Math.round(az / (Math.PI / 12)), 2) == 0 &&
                            Math.abs(az - Math.round(az / (Math.PI / 12)) * (Math.PI / 12)) * d < 0.9;
                    boolean slot = x > 0 && Math.abs(z) <= 2 && (y - 9.0) / Math.max(1.0, Math.abs(x)) > 0.55 &&
                            (y - 9.0) / Math.max(1.0, Math.abs(x)) < 1.15;
                    if (slot) continue;
                    p.set(x, y, z, rib ? pal.pillar : pal.glass);
                }
            }
        }
        // the telescope, through the slot
        p.line(0, 5, 0, 15, 21, 0, pal.pillar);
        p.line(0, 6, 0, 15, 22, 0, pal.wallAlt);
        p.line(15, 21, 0, 18, 24, 0, pal.glow);
        for (int y = -1; y <= 4; y++) p.set(0, y, 0, pal.pillar);
        // the orrery: a dark sun and five small worlds
        p.sphere(0, 15, 0, 3, 3, 3, pal.dark);
        p.sphere(0, 15, 0, 2, 2, 2, pal.glow);
        BlockState[] worlds = { pal.accent, pal.wall, pal.wallAlt, pal.glass, pal.light };
        for (int i = 0; i < worlds.length; i++) {
            double a = i * 1.26 + 0.5;
            double r = 7 + i * 2.2;
            p.sphere(Math.cos(a) * r, 15 + (i % 3) * 2 - 2, Math.sin(a) * r, 1.4, 1.4, 1.4, worlds[i]);
        }
        p.chest(-6, 0, -8, Direction.SOUTH);
        p.chest(6, 0, -8, Direction.SOUTH);
    }

    // *** The Foundry Spine (Sealed A) ***

    /**
     * A long dead assembly line across the land: a gantry on pillars, giant gears standing in the line, rows of cold
     * furnaces, a conveyor along the middle, and smokestacks at the end.
     */
    public static void foundrySpine(DecorPen p) {
        DecorPalette pal = p.pal;
        p.carve(-47, 0, -15, 47, 32, 15);
        int x0 = c1(-47, p.bx1()), x1 = Math.min(47, p.bx2());
        int z0 = c1(-14, p.bz1()), z1 = Math.min(14, p.bz2());

        for (int x = x0; x <= x1; x++) {
            for (int z = z0; z <= z1; z++) {
                p.foot(x, z, -2, pal.wall);
                p.set(x, -1, z, Math.abs(z) <= 1 ? pal.dark : (Math.floorMod(x, 6) < 3 ? pal.floor : pal.wall));
            }
        }
        // the conveyor, in the middle, with a rail on each side
        for (int x = x0; x <= x1; x++) {
            p.set(x, 0, 0, pal.slab);
            p.set(x, 0, -2, pal.fence);
            p.set(x, 0, 2, pal.fence);
        }
        // the gantry: pillars every eight blocks, with long beams across the top
        for (int x = -44; x <= 44; x += 8) {
            for (int side = -1; side <= 1; side += 2) {
                int z = side * 9;
                for (int y = 0; y <= 14; y++) p.set(x, y, z, y == 14 ? pal.pillar : (y % 5 == 4 ? pal.wallAlt : pal.pillar));
            }
            p.line(x, 14, -9, x, 14, 9, pal.pillar);
            p.set(x, 13, 0, pal.light);
        }
        for (int x = x0; x <= x1; x++) {
            for (int side = -1; side <= 1; side += 2) p.set(x, 14, side * 9, pal.pillar);
        }
        // cold furnaces along the south edge
        for (int x = -42; x <= 42; x += 5) {
            p.set(x, 0, 6, Blocks.BLAST_FURNACE.defaultBlockState().setValue(
                    net.minecraft.world.level.block.BlastFurnaceBlock.FACING, Direction.NORTH));
            p.set(x, 1, 6, pal.wall);
            p.set(x, 2, 6, pal.dark);
        }
        // three gears, standing on edge across the line
        int[] gearX = { -30, -4, 22 };
        for (int g = 0; g < gearX.length; g++) gear(p, gearX[g], 8, 3 + (g % 2));
        // smokestacks at the east end
        for (int s = 0; s < 3; s++) {
            int sx = 36 + s * 4;
            int sz = 10 + (s % 2) * 2;
            for (int y = 0; y <= 28; y++) {
                for (int dx = -2; dx <= 2; dx++) {
                    for (int dz = -2; dz <= 2; dz++) {
                        double d = Math.sqrt(dx * dx + dz * dz);
                        if (d > 2.4) continue;
                        p.set(sx + dx, y, sz + dz, d > 1.4 ? (y % 6 == 5 ? pal.accent : pal.dark) : AIR);
                    }
                }
            }
        }
        p.chest(-44, 0, -6, Direction.EAST);
        p.chest(44, 0, -6, Direction.WEST);
    }

    /** A gear on edge in the XY plane: a ring, spokes, and teeth. */
    private static void gear(DecorPen p, int cx, int cy, int radius) {
        DecorPalette pal = p.pal;
        int r = radius + 4;
        for (int dz = -1; dz <= 1; dz++) {
            for (int dx = -(r + 2); dx <= r + 2; dx++) {
                for (int dy = -(r + 2); dy <= r + 2; dy++) {
                    double d = Math.sqrt(dx * dx + dy * dy);
                    boolean ring = d >= r - 1.2 && d <= r;
                    double a = Math.atan2(dy, dx);
                    boolean tooth = d > r && d <= r + 1.6 && Math.floorMod((int) Math.round(a / (Math.PI / 6)), 2) == 0 &&
                            Math.abs(a - Math.round(a / (Math.PI / 6)) * (Math.PI / 6)) * d < 1.1;
                    boolean spoke = d < r && (dx == 0 || dy == 0 || Math.abs(Math.abs(dx) - Math.abs(dy)) == 0);
                    boolean hub = d <= 1.5;
                    if (ring || tooth || spoke || hub) p.set(cx + dx, cy + dy, dz + 8, hub ? pal.accent : pal.pillar);
                }
            }
        }
    }

    // *** The Mirror Maze Citadel (Sealed B) ***

    private static int mazeChoice(DecorPen p, int cx, int cz) {
        // 0 opens east, 1 opens south; a cell on an edge can only open the way that is left
        if (cx == 14) return 1;
        if (cz == 14) return 0;
        return p.at(cx, 77, cz) < 0.5 ? 0 : 1;
    }

    private static boolean mazeOpen(DecorPen p, int ax, int az, int bx, int bz) {
        // the wall round the outside is shut, but for four gates in the middle of its sides
        boolean aOut = ax < 0 || ax > 14 || az < 0 || az > 14;
        boolean bOut = bx < 0 || bx > 14 || bz < 0 || bz > 14;
        if (aOut || bOut) {
            int ix = aOut ? bx : ax, iz = aOut ? bz : az;
            return ax != bx ? iz == 7 : ix == 7;
        }
        if (ax == 7 && az == 7 || bx == 7 && bz == 7) return true;
        int lx = Math.min(ax, bx), lz = Math.min(az, bz);
        if (ax != bx) return mazeChoice(p, lx, lz) == 0;
        return mazeChoice(p, lx, lz) == 1;
    }

    /**
     * A square labyrinth of mirrored walls (tinted glass in a frame of nether brick), fifteen cells a side, open to the sky.
     * Its hub, in the middle, is reached by every path, and holds the treasure.
     */
    public static void mirrorCitadel(DecorPen p) {
        DecorPalette pal = p.pal;
        p.carve(-31, 0, -31, 31, 14, 31);
        int x0 = c1(-30, p.bx1()), x1 = Math.min(30, p.bx2());
        int z0 = c1(-30, p.bz1()), z1 = Math.min(30, p.bz2());

        for (int x = x0; x <= x1; x++) {
            for (int z = z0; z <= z1; z++) {
                int ux = x + 30, uz = z + 30;
                p.foot(x, z, -2, pal.wall);
                p.set(x, -1, z, (((ux / 4) + (uz / 4)) & 1) == 0 ? pal.floor : pal.wallAlt);
                boolean vx = ux % 4 == 0, vz = uz % 4 == 0;
                if (!vx && !vz) continue;
                boolean open;
                if (vx && vz) {
                    open = false;
                } else if (vx) {
                    int cz = uz / 4, cxr = ux / 4;
                    open = mazeOpen(p, cxr - 1, cz, cxr, cz);
                } else {
                    int cx = ux / 4, czr = uz / 4;
                    open = mazeOpen(p, cx, czr - 1, cx, czr);
                }
                if (open) continue;
                boolean post = vx && vz;
                boolean mirror = !post && p.at(x, 2, z) < 0.22;
                for (int y = 0; y < 7; y++) {
                    p.set(x, y, z, post ? pal.pillar : (mirror && y >= 1 && y <= 5 ? pal.glass : pal.wall));
                }
                p.set(x, 7, z, post ? pal.light : pal.wallAlt);
            }
        }
        // the hub: a raised dais with mirrors round it, and four chests
        for (int x = Math.max(-5, p.bx1()); x <= Math.min(5, p.bx2()); x++) {
            for (int z = Math.max(-5, p.bz1()); z <= Math.min(5, p.bz2()); z++) {
                double d = dist(x, z);
                if (d <= 4.5) p.set(x, 0, z, d <= 3.2 ? pal.accent : pal.floor);
            }
        }
        for (int k = 0; k < 4; k++) {
            double a = k * Math.PI / 2 + Math.PI / 4;
            int px = (int) Math.round(Math.cos(a) * 4);
            int pz = (int) Math.round(Math.sin(a) * 4);
            for (int y = 1; y <= 5; y++) p.set(px, y, pz, pal.glass);
            p.set(px, 6, pz, pal.light);
        }
        p.chest(2, 1, 0, Direction.WEST);
        p.chest(-2, 1, 0, Direction.EAST);
        p.chest(0, 1, 2, Direction.NORTH);
        p.chest(0, 1, -2, Direction.SOUTH);
    }

    // *** The Breathing Vault (Sealed B) ***

    /**
     * A dome with a skin of soul sand and warted bands, ridged like a lung, with four doors; inside it a pool of lava with
     * a rim of soul soil, shroomlights in the walls, and six ribbed pillars.
     */
    public static void breathingVault(DecorPen p) {
        DecorPalette pal = p.pal;
        p.carve(-26, 0, -26, 26, 28, 26);
        int x0 = c1(-26, p.bx1()), x1 = Math.min(26, p.bx2());
        int z0 = c1(-26, p.bz1()), z1 = Math.min(26, p.bz2());
        double inner = 20.0, outer = 23.6;

        for (int x = x0; x <= x1; x++) {
            for (int z = z0; z <= z1; z++) {
                double dh = dist(x, z);
                if (dh <= 24) {
                    p.foot(x, z, -2, pal.wall);
                    p.set(x, -1, z, p.at(x, 0, z) < 0.3 ? pal.dark : pal.accent);
                }
                for (int y = 0; y <= 25; y++) {
                    double d = Math.sqrt(x * x + y * y + z * z);
                    if (d > outer) continue;
                    if (d < inner) {
                        p.set(x, y, z, AIR);
                        continue;
                    }
                    double elevation = Math.atan2(y, dh);
                    double az = Math.atan2(z, x);
                    boolean gate = y <= 6 && ((Math.abs(x) <= 2 && Math.abs(z) > 14) || (Math.abs(z) <= 2 && Math.abs(x) > 14));
                    if (gate && d < outer - 0.2) {
                        p.set(x, y, z, AIR);
                        continue;
                    }
                    int band = (int) Math.floor(elevation / 0.2);
                    boolean ridge = Math.abs(az - Math.round(az / (Math.PI / 8)) * (Math.PI / 8)) * dh < 0.8;
                    BlockState b = (band & 1) == 0 ? pal.dark : pal.glow;
                    if (p.at(x, y, z) < 0.03) b = Blocks.SHROOMLIGHT.defaultBlockState();
                    else if (ridge) b = pal.pillar;
                    else if (p.at(x, y, z) < 0.2) b = pal.wallAlt;
                    p.set(x, y, z, d > outer - 1.2 && d <= outer && ridge ? pal.pillar : b);
                }
            }
        }
        // the lava pool and its rim
        for (int x = Math.max(-9, p.bx1()); x <= Math.min(9, p.bx2()); x++) {
            for (int z = Math.max(-9, p.bz1()); z <= Math.min(9, p.bz2()); z++) {
                double d = dist(x, z);
                if (d <= 6.5) {
                    p.set(x, -1, z, pal.liquid);
                    p.set(x, -2, z, pal.dark);
                } else if (d <= 8.0) {
                    p.set(x, -1, z, pal.accent);
                    p.set(x, 0, z, pal.wall);
                }
            }
        }
        for (int k = 0; k < 6; k++) {
            double a = k * Math.PI / 3 + 0.5;
            int px = (int) Math.round(Math.cos(a) * 14);
            int pz = (int) Math.round(Math.sin(a) * 14);
            for (int y = 0; y <= 14; y++) p.set(px, y, pz, y % 5 == 4 ? pal.wallAlt : pal.pillar);
            p.set(px, 15, pz, pal.light);
        }
        p.chest(0, 0, 11, Direction.NORTH);
        p.chest(11, 0, 0, Direction.WEST);
        p.chest(-11, 0, 0, Direction.EAST);
    }

    // *** The Convergence Gate (every discipline) ***

    /**
     * A tall ring standing on edge in the material of the discipline it is in, with a pylon of each of the five disciplines
     * round the dais in front of it: the one place all five are together.
     */
    public static void convergenceGate(DecorPen p) {
        DecorPalette pal = p.pal;
        p.carve(-17, 0, -17, 17, 28, 17);
        int x0 = c1(-17, p.bx1()), x1 = Math.min(17, p.bx2());
        int z0 = c1(-17, p.bz1()), z1 = Math.min(17, p.bz2());

        for (int x = x0; x <= x1; x++) {
            for (int z = z0; z <= z1; z++) {
                double d = dist(x, z);
                if (d > 16) continue;
                p.foot(x, z, -2, pal.wall);
                p.set(x, -1, z, d <= 5.5 ? pal.accent : (((int) d) & 1) == 0 ? pal.floor : pal.wall);
            }
        }
        // the ring, on edge in the XY plane, two thick
        for (int dz = -1; dz <= 0; dz++) {
            for (int x = x0; x <= x1; x++) {
                for (int y = 0; y <= 26; y++) {
                    double d = Math.sqrt(x * x + (y - 13.0) * (y - 13.0));
                    if (d < 10.0 || d > 12.4) continue;
                    double a = Math.atan2(y - 13.0, x);
                    boolean mark = Math.floorMod((int) Math.round(a / (Math.PI / 10)), 2) == 0;
                    p.set(x, y, dz, d > 11.2 && mark ? pal.glow : pal.pillar);
                }
            }
        }
        // the five pylons, one of each discipline, in a half circle in front of it
        String[] themes = { "phoenix", "sculk", "void", "sealed_a", "sealed_b" };
        for (int i = 0; i < themes.length; i++) {
            DecorPalette t = DecorPalette.of(themes[i]);
            double a = Math.PI * (0.12 + 0.76 * i / 4.0);
            int px = (int) Math.round(Math.cos(a) * 12);
            int pz = 2 + (int) Math.round(Math.sin(a) * 11);
            p.disc(px, 0, pz, 2.2, t.wall);
            for (int y = 1; y <= 9; y++) p.set(px, y, pz, y % 3 == 0 ? t.accent : t.pillar);
            p.set(px, 10, pz, t.glow);
            p.set(px, 11, pz, t.light);
        }
        p.chest(-3, 0, 4, Direction.SOUTH);
        p.chest(3, 0, 4, Direction.SOUTH);
    }
}
