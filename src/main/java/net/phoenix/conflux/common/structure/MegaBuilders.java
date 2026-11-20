package net.phoenix.conflux.common.structure;

import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.level.block.state.BlockState;

/**
 * The megastructures: one or two a discipline, each over a hundred blocks across. They are built the way the others are
 * (a structure is built again for every chunk it covers, so each of these makes the same thing every time and only
 * visits the columns inside the chunk being written), but they are rare and they are big.
 */
public final class MegaBuilders {

    private MegaBuilders() {}

    private static final BlockState AIR = Blocks.AIR.defaultBlockState();

    static double dist(int x, int z) {
        return Math.sqrt((double) x * x + (double) z * z);
    }

    /** The first and last column of a radius that fall inside the chunk being written. */
    static int lo(DecorPen p, int radius, boolean x) {
        return Math.max(-radius, x ? p.bx1() : p.bz1());
    }

    static int hi(DecorPen p, int radius, boolean x) {
        return Math.min(radius, x ? p.bx2() : p.bz2());
    }

    /** The shortest angle between two directions, in radians. */
    static double angleBetween(double a, double b) {
        double d = Math.abs(a - b) % (Math.PI * 2);
        return d > Math.PI ? Math.PI * 2 - d : d;
    }

    // *** The Pyre Colossus (Phoenix) ***

    private static final int PYRE_R = 40;
    private static final int PYRE_TOWERS = 7;
    private static final int PYRE_TOWER_RING = 30;
    private static final int PYRE_CRATER_DEPTH = 14;

    /** The radius of the crater at a depth: wide at the rim, narrow where the lava lies. */
    private static double craterRadius(int y) {
        return 8.0 + (y + PYRE_CRATER_DEPTH) * (9.0 / (PYRE_CRATER_DEPTH - 1));
    }

    /**
     * Seven towers in a ring around a caldera, joined to it by raised causeways, each with a fin like a feather swept out
     * from its top. A spiral ramp runs down the inside of the caldera to a lake of lava, and a charred pillar stands in
     * the lake with a fire on its top.
     */
    public static void pyreColossus(DecorPen p) {
        DecorPalette pal = p.pal;
        p.carve(-PYRE_R, 0, -PYRE_R, PYRE_R, 44, PYRE_R);

        int x0 = lo(p, PYRE_R, true), x1 = hi(p, PYRE_R, true), z0 = lo(p, PYRE_R, false), z1 = hi(p, PYRE_R, false);

        // the platform, built up to the ground it stands on, in plates of two kinds of stone
        for (int x = x0; x <= x1; x++) {
            for (int z = z0; z <= z1; z++) {
                double d = dist(x, z);
                if (d > 38.5) continue;
                p.foot(x, z, -2, pal.wall);
                p.set(x, -1, z, p.at(x, 0, z) < 0.18 ? pal.wallAlt : (((x >> 2) + (z >> 2)) & 1) == 0 ? pal.floor : pal.dark);
            }
        }

        // the caldera: carved down in a cone, lined, with a lake of lava at the bottom
        for (int x = x0; x <= x1; x++) {
            for (int z = z0; z <= z1; z++) {
                double d = dist(x, z);
                if (d > 20) continue;
                for (int y = -1; y >= -PYRE_CRATER_DEPTH; y--) {
                    double cr = craterRadius(y);
                    if (d <= cr) {
                        p.set(x, y, z, y == -PYRE_CRATER_DEPTH ? (d <= 7 ? pal.liquid : pal.dark) : AIR);
                    } else if (d <= cr + 1.6) {
                        p.set(x, y, z, p.at(x, y, z) < 0.3 ? pal.wallAlt : pal.wall);
                    }
                }
                if (d <= 7.5) p.set(x, -PYRE_CRATER_DEPTH - 1, z, pal.dark);
            }
        }

        // a rim wall around the crater, with gaps where the causeways come in
        for (int x = x0; x <= x1; x++) {
            for (int z = z0; z <= z1; z++) {
                double d = dist(x, z);
                if (d < 17.5 || d > 19.5) continue;
                double a = Math.atan2(z, x);
                boolean gap = false;
                for (int k = 0; k < PYRE_TOWERS; k++) {
                    if (angleBetween(a, k * Math.PI * 2 / PYRE_TOWERS) * d < 2.6) gap = true;
                }
                if (gap) continue;
                int h = 2 + (int) (p.at(x, 1, z) * 3);
                for (int y = 0; y < h; y++) p.set(x, y, z, p.at(x, y, z) < 0.25 ? pal.wallAlt : pal.wall);
            }
        }

        // the spiral ramp down the inside of the crater, three wide
        int steps = 150;
        for (int i = 0; i <= steps; i++) {
            double a = i * 0.07;
            int y = -1 - (int) Math.round(i * (PYRE_CRATER_DEPTH - 2.0) / steps);
            double r = craterRadius(y) - 2.2;
            for (int w = -1; w <= 1; w++) {
                double rr = r + w;
                int x = (int) Math.round(Math.cos(a) * rr);
                int z = (int) Math.round(Math.sin(a) * rr);
                p.set(x, y, z, w == 0 ? pal.floor : pal.wallAlt);
                for (int up = 1; up <= 3; up++) p.set(x, y + up, z, AIR);
            }
        }

        // the towers, their fins, and the causeways
        for (int k = 0; k < PYRE_TOWERS; k++) {
            double a = k * Math.PI * 2 / PYRE_TOWERS;
            int tx = (int) Math.round(Math.cos(a) * PYRE_TOWER_RING);
            int tz = (int) Math.round(Math.sin(a) * PYRE_TOWER_RING);
            tower(p, tx, tz, a);
            causeway(p, a);
        }

        // the pillar in the lava, and a fire on its top
        for (int y = -PYRE_CRATER_DEPTH; y <= 26; y++) {
            for (int x = Math.max(-3, p.bx1()); x <= Math.min(3, p.bx2()); x++) {
                for (int z = Math.max(-3, p.bz1()); z <= Math.min(3, p.bz2()); z++) {
                    double d = dist(x, z);
                    if (d > 2.6) continue;
                    boolean core = d <= 1.2 && y < 24;
                    p.set(x, y, z, core ? pal.liquid : (y % 7 == 6 ? pal.accent : pal.dark));
                }
            }
        }
        p.disc(0, 27, 0, 5.2, pal.wall);
        p.ring(0, 28, 0, 5, pal.accent);
        p.set(0, 28, 0, Blocks.CAMPFIRE.defaultBlockState().setValue(CampfireBlock.LIT, true)
                .setValue(CampfireBlock.SIGNAL_FIRE, true));

        // a few chests, at the foot of the first tower
        int cx = (int) Math.round(Math.cos(0) * PYRE_TOWER_RING);
        p.chest(cx - 2, 0, 0, Direction.EAST);
        p.chest(cx + 2, 0, 1, Direction.WEST);
    }

    private static void tower(DecorPen p, int tx, int tz, double angle) {
        DecorPalette pal = p.pal;
        int x0 = Math.max(tx - 6, p.bx1()), x1 = Math.min(tx + 6, p.bx2());
        int z0 = Math.max(tz - 6, p.bz1()), z1 = Math.min(tz + 6, p.bz2());
        for (int y = 0; y <= 34; y++) {
            double r = 4.6 - y * 0.042;
            for (int x = x0; x <= x1; x++) {
                for (int z = z0; z <= z1; z++) {
                    double d = dist(x - tx, z - tz);
                    if (d > r) continue;
                    boolean shell = d > r - 1.3 || y % 8 == 7;
                    if (!shell) {
                        p.set(x, y, z, AIR);
                        continue;
                    }
                    boolean slit = y % 8 == 4 && (x == tx || z == tz) && d > r - 1.3;
                    p.set(x, y, z, slit ? pal.glass : (p.at(x, y, z) < 0.22 ? pal.wallAlt : y % 8 == 0 ? pal.pillar : pal.wall));
                }
            }
        }
        // the brazier on top
        p.disc(tx, 35, tz, 3.6, pal.wall);
        p.set(tx, 36, tz, Blocks.CAMPFIRE.defaultBlockState().setValue(CampfireBlock.LIT, true)
                .setValue(CampfireBlock.SIGNAL_FIRE, true));
        // a door at the foot, facing the crater
        int dx = (int) Math.round(tx - Math.cos(angle) * 4);
        int dz = (int) Math.round(tz - Math.sin(angle) * 4);
        for (int y = 0; y <= 2; y++) p.set(dx, y, dz, AIR);
        // the fin: swept out and up from the top, like a feather, two blocks thick
        for (int t = 0; t <= 16; t++) {
            double out = 2.2 + t * 0.75;
            int fy = 22 + (int) Math.round(t * 1.5);
            int fx = (int) Math.round(tx + Math.cos(angle) * out);
            int fz = (int) Math.round(tz + Math.sin(angle) * out);
            BlockState b = t % 4 == 3 ? pal.accent : pal.dark;
            p.set(fx, fy, fz, b);
            p.set(fx, fy + 1, fz, b);
            if (t < 12) p.set((int) Math.round(fx + Math.cos(angle + 1.57)), fy, (int) Math.round(fz + Math.sin(angle + 1.57)), pal.wallAlt);
        }
    }

    private static void causeway(DecorPen p, double angle) {
        DecorPalette pal = p.pal;
        for (int r = 19; r <= 26; r++) {
            for (int w = -1; w <= 1; w++) {
                int x = (int) Math.round(Math.cos(angle) * r - Math.sin(angle) * w);
                int z = (int) Math.round(Math.sin(angle) * r + Math.cos(angle) * w);
                p.set(x, -1, z, w == 0 ? pal.floor : pal.wallAlt);
                if (Math.abs(w) == 1 && r % 3 == 0) {
                    p.set(x, 0, z, pal.fence);
                    p.set(x, 1, z, pal.light);
                }
            }
        }
    }

    // *** The Inverted Spire (Void) ***

    private static final int SPIRE_R = 34;
    private static final int SPIRE_BASE = 14;
    private static final int SPIRE_TOP = 64;

    private static double spireRadius(int y) {
        return 2.0 + (y - SPIRE_BASE) * (28.0 / (SPIRE_TOP - SPIRE_BASE));
    }

    /**
     * A cone standing on its point, hanging in the air over the ground by a chain, wide and flat at the top with a
     * plaza and a crown of pillars. A shaft runs up the middle, with a floor every twelve blocks, and three rings float
     * around it.
     */
    public static void invertedSpire(DecorPen p) {
        DecorPalette pal = p.pal;
        int x0 = lo(p, SPIRE_R, true), x1 = hi(p, SPIRE_R, true), z0 = lo(p, SPIRE_R, false), z1 = hi(p, SPIRE_R, false);

        // the cone, as a shell, with a shaft through its middle
        for (int y = SPIRE_BASE; y <= SPIRE_TOP; y++) {
            double r = spireRadius(y);
            for (int x = x0; x <= x1; x++) {
                for (int z = z0; z <= z1; z++) {
                    double d = dist(x, z);
                    if (d > r) continue;
                    if (d <= 4.2) {
                        p.set(x, y, z, AIR);
                        continue;
                    }
                    if (d <= 5.6) {
                        // the shaft's lining, with a glowing ring every six blocks
                        p.set(x, y, z, y % 6 == 0 ? pal.glow : pal.pillar);
                        continue;
                    }
                    boolean shell = d > r - 3.0;
                    boolean floor = (y - SPIRE_BASE) % 12 == 11;
                    if (shell) {
                        double h = p.at(x, y, z);
                        boolean vein = (x + z + y) % 9 == 0 && h < 0.5;
                        p.set(x, y, z, vein ? pal.accent : h < 0.18 ? pal.dark : h < 0.5 ? pal.wallAlt : pal.wall);
                    } else if (floor) {
                        p.set(x, y, z, pal.floor);
                    } else {
                        p.set(x, y, z, AIR);
                    }
                }
            }
        }

        // the plaza on the top, with a low wall, and a crown of eight pillars
        for (int x = x0; x <= x1; x++) {
            for (int z = z0; z <= z1; z++) {
                double d = dist(x, z);
                if (d <= 4.2 || d > 31.5) continue;
                p.set(x, SPIRE_TOP + 1, z, (x + z) % 5 == 0 ? pal.accent : pal.floor);
                if (d > 29.5) p.set(x, SPIRE_TOP + 2, z, pal.wall);
            }
        }
        for (int k = 0; k < 8; k++) {
            double a = k * Math.PI / 4;
            int px = (int) Math.round(Math.cos(a) * 24);
            int pz = (int) Math.round(Math.sin(a) * 24);
            for (int y = 2; y <= 14; y++) p.set(px, SPIRE_TOP + y, pz, y == 14 ? pal.glow : pal.pillar);
            p.set(px, SPIRE_TOP + 15, pz, pal.light);
        }

        // three rings floating around the cone
        for (int ring = 0; ring < 3; ring++) {
            int y = 26 + ring * 14;
            double r = spireRadius(y) + 4.5;
            for (int x = x0; x <= x1; x++) {
                for (int z = z0; z <= z1; z++) {
                    double d = dist(x, z);
                    if (d < r - 0.8 || d > r + 0.8) continue;
                    p.set(x, y, z, pal.floor);
                    p.set(x, y + 1, z, ((x + z) & 3) == 0 ? pal.light : AIR);
                }
            }
        }

        // the chain down to the ground, and a landing under it
        for (int y = 0; y < SPIRE_BASE; y++) {
            p.set(0, y, 0, p.axis(Blocks.CHAIN.defaultBlockState(), Direction.Axis.Y));
        }
        p.disc(0, -1, 0, 7, pal.floor);
        for (int x = Math.max(-8, p.bx1()); x <= Math.min(8, p.bx2()); x++) {
            for (int z = Math.max(-8, p.bz1()); z <= Math.min(8, p.bz2()); z++) {
                if (dist(x, z) <= 7) p.foot(x, z, -2, pal.wall);
            }
        }
        for (int k = 0; k < 8; k++) {
            double a = k * Math.PI / 4;
            int px = (int) Math.round(Math.cos(a) * 6);
            int pz = (int) Math.round(Math.sin(a) * 6);
            p.set(px, 0, pz, pal.accent);
        }
        p.chest(3, 0, 0, Direction.WEST);
        p.chest(-3, 0, 0, Direction.EAST);
    }

    // *** The Tumbler Vault (Sealed A) ***

    private static final int VAULT_R = 30;
    private static final int[] RINGS = { 9, 15, 21, 27 };

    /**
     * A lock the size of a hill: four concentric iron rings, each with one gap, the gaps turned away from one another so
     * the way in winds round and round; a dais in the middle with a vault door and a shaft down to the vault itself.
     */
    public static void tumblerVault(DecorPen p) {
        DecorPalette pal = p.pal;
        p.carve(-VAULT_R, 0, -VAULT_R, VAULT_R, 16, VAULT_R);
        int x0 = lo(p, VAULT_R, true), x1 = hi(p, VAULT_R, true), z0 = lo(p, VAULT_R, false), z1 = hi(p, VAULT_R, false);

        for (int x = x0; x <= x1; x++) {
            for (int z = z0; z <= z1; z++) {
                double d = dist(x, z);
                if (d > VAULT_R + 0.5) continue;
                p.foot(x, z, -2, pal.wall);
                boolean spoke = Math.abs(x) <= 0 || Math.abs(z) <= 0;
                p.set(x, -1, z, spoke ? pal.wallAlt : (((int) d / 3) & 1) == 0 ? pal.floor : pal.wall);
            }
        }

        // the rings
        for (int i = 0; i < RINGS.length; i++) {
            int radius = RINGS[i];
            double gap = i * 1.45 + 0.4;
            int height = 6 + i;
            for (int x = x0; x <= x1; x++) {
                for (int z = z0; z <= z1; z++) {
                    double d = dist(x, z);
                    if (d < radius - 1.0 || d > radius + 1.0) continue;
                    if (angleBetween(Math.atan2(z, x), gap) * d < 2.8) continue;
                    for (int y = 0; y < height; y++) {
                        boolean bolt = y == height - 1;
                        p.set(x, y, z, bolt ? pal.pillar : (y % 3 == 2 ? pal.wallAlt : pal.wall));
                    }
                    if ((x + z) % 5 == 0) p.set(x, height, z, pal.light);
                }
            }
            // four bolts on each ring, taller than the wall
            for (int k = 0; k < 4; k++) {
                double ba = k * Math.PI / 2 + 0.7;
                int bx = (int) Math.round(Math.cos(ba) * radius);
                int bz = (int) Math.round(Math.sin(ba) * radius);
                if (angleBetween(ba, gap) * radius < 3.4) continue;
                for (int y = height; y < height + 4; y++) p.set(bx, y, bz, pal.pillar);
                p.set(bx, height + 4, bz, pal.glow);
            }
        }

        // the dais and the door
        for (int x = Math.max(-8, p.bx1()); x <= Math.min(8, p.bx2()); x++) {
            for (int z = Math.max(-8, p.bz1()); z <= Math.min(8, p.bz2()); z++) {
                double d = dist(x, z);
                if (d <= 6.5) {
                    p.set(x, 0, z, pal.wall);
                    p.set(x, 1, z, d <= 5.6 ? pal.floor : pal.wall);
                }
                if (d <= 4.2 && d > 1.8) p.set(x, 2, z, pal.dark);
                if (d > 4.2 && d <= 5.0 && ((x + z) & 1) == 0) p.set(x, 2, z, pal.fence);
            }
        }
        // the shaft in the middle, with a ladder, down to the vault
        for (int y = -20; y <= 3; y++) {
            for (int x = Math.max(-1, p.bx1()); x <= Math.min(1, p.bx2()); x++) {
                for (int z = Math.max(-1, p.bz1()); z <= Math.min(1, p.bz2()); z++) {
                    p.set(x, y, z, x == 0 && z == 0 && y > -16 ? AIR : (y >= -16 ? (x == 0 && z == 0 ? AIR : pal.wall) : AIR));
                }
            }
            if (y > -16 && y <= 1) {
                p.set(0, y, 0, Blocks.LADDER.defaultBlockState()
                        .setValue(net.minecraft.world.level.block.LadderBlock.FACING, Direction.NORTH));
            }
        }

        // the vault: a round room under the lock
        for (int y = -22; y <= -16; y++) {
            for (int x = Math.max(-11, p.bx1()); x <= Math.min(11, p.bx2()); x++) {
                for (int z = Math.max(-11, p.bz1()); z <= Math.min(11, p.bz2()); z++) {
                    double d = dist(x, z);
                    if (d > 10.5) continue;
                    if (y == -16 && Math.abs(x) <= 1 && Math.abs(z) <= 1) {
                        p.set(x, y, z, AIR);
                        continue;
                    }
                    boolean wallCell = d > 9.2 || y == -22 || y == -16;
                    p.set(x, y, z, wallCell ? (p.at(x, y, z) < 0.25 ? pal.wallAlt : pal.wall) : AIR);
                }
            }
        }
        for (int k = 0; k < 6; k++) {
            double pa = k * Math.PI / 3;
            int px = (int) Math.round(Math.cos(pa) * 8);
            int pz = (int) Math.round(Math.sin(pa) * 8);
            for (int y = -21; y <= -17; y++) p.set(px, y, pz, pal.pillar);
            p.set(px, -17, pz, pal.light);
        }
        p.chest(6, -21, 0, Direction.WEST);
        p.chest(-6, -21, 0, Direction.EAST);
        p.chest(0, -21, 6, Direction.NORTH);
        p.chest(0, -21, -6, Direction.SOUTH);
        p.set(0, -21, 0, pal.accent);
        p.set(0, -17, 0, pal.light);
    }
}
