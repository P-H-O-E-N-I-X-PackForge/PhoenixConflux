package net.phoenix.conflux.common.structure;

import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/**
 * How each colossus is made (see {@link ColossalSites}). Every builder works from formulas for the shape, and visits only
 * the columns of the chunk it was asked for: a colossus is a few hundred blocks across, so anything that walked all of it
 * for every chunk would never finish. Coordinates are offsets from the colossus's middle, with the ground there at 0.
 */
public final class ColossalBuilders {

    private ColossalBuilders() {}

    private static final BlockState AIR = Blocks.AIR.defaultBlockState();
    private static final double TAU = Math.PI * 2;

    public static void build(ColossalSites.Kind kind, DecorPen p) {
        switch (kind) {
            case WINGS_OF_THE_FIRST_FLAME -> wings(p);
            case CALDERA_OF_ASH_AND_SUN -> caldera(p);
            case RESONANCE_ARRAY -> resonanceArray(p);
            case DREAMING_TREE -> dreamingTree(p);
            case GYROSCOPE -> gyroscope(p);
            case FALLEN_STAR -> fallenStar(p);
            case MEGAGEAR -> megagear(p);
            case COOLING_ARRAY -> coolingArray(p);
            case LOOKING_GLASS_RING -> lookingGlassRing(p);
            case SLEEPING_GIANT -> sleepingGiant(p);
        }
    }

    // *** Shared bits ***

    private static boolean near(DecorPen p, double cx, double cz, double margin) {
        return cx + margin >= p.bx1() && cx - margin <= p.bx2() && cz + margin >= p.bz1() && cz - margin <= p.bz2();
    }

    /** A ball, clipped to the chunk. */
    private static void blob(DecorPen p, double cx, double cy, double cz, double r, BlockState s) {
        if (!near(p, cx, cz, r)) return;
        int ir = (int) Math.ceil(r);
        int x0 = Math.max((int) Math.floor(cx) - ir, p.bx1()), x1 = Math.min((int) Math.ceil(cx) + ir, p.bx2());
        int z0 = Math.max((int) Math.floor(cz) - ir, p.bz1()), z1 = Math.min((int) Math.ceil(cz) + ir, p.bz2());
        double r2 = r * r;
        for (int x = x0; x <= x1; x++) {
            for (int z = z0; z <= z1; z++) {
                double dx = x - cx, dz = z - cz;
                double rem = r2 - dx * dx - dz * dz;
                if (rem < 0) continue;
                int h = (int) Math.floor(Math.sqrt(rem));
                for (int y = (int) Math.round(cy) - h; y <= (int) Math.round(cy) + h; y++) p.set(x, y, z, s);
            }
        }
    }

    /** A line of balls from one point to another. */
    private static void tube(DecorPen p, double x1, double y1, double z1, double x2, double y2, double z2, double r,
                             BlockState s) {
        double len = Math.sqrt((x2 - x1) * (x2 - x1) + (y2 - y1) * (y2 - y1) + (z2 - z1) * (z2 - z1));
        int steps = Math.max(1, (int) Math.ceil(len / Math.max(1.0, r * 0.8)));
        for (int i = 0; i <= steps; i++) {
            double t = i / (double) steps;
            blob(p, x1 + (x2 - x1) * t, y1 + (y2 - y1) * t, z1 + (z2 - z1) * t, r, s);
        }
    }

    /** The height of the ground in a column, as an offset from the middle; the lowest possible if there is none. */
    private static int groundRel(DecorPen p, int x, int z) {
        int wx = p.origin.getX() + x, wz = p.origin.getZ() + z;
        int h;
        if (p.ground != null) {
            h = p.ground.applyAsInt(wx, wz);
        } else {
            h = p.level.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.OCEAN_FLOOR_WG, wx, wz);
        }
        // a column the generator knows nothing about is taken to be at the middle's level, never left to run a loop for ever
        if (h <= p.level.getMinBuildHeight() + 1) return 0;
        int rel = h - 1 - p.origin.getY();
        return Math.max(-320, Math.min(320, rel));
    }

    private static void fill(DecorPen p, int x, int z, int fromRel, int toRel, BlockState s) {
        for (int y = fromRel; y <= toRel; y++) p.set(x, y, z, s);
    }

    private static double ang(double x, double z) {
        return Math.atan2(z, x);
    }

    private static double angleGap(double a, double b) {
        double d = Math.abs(a - b) % TAU;
        return d > Math.PI ? TAU - d : d;
    }

    private static int cx0(DecorPen p, int r) {
        return Math.max(-r, p.bx1());
    }

    private static int cx1(DecorPen p, int r) {
        return Math.min(r, p.bx2());
    }

    private static int cz0(DecorPen p, int r) {
        return Math.max(-r, p.bz1());
    }

    private static int cz1(DecorPen p, int r) {
        return Math.min(r, p.bz2());
    }

    // *** Wings of the First Flame (Phoenix) ***

    /**
     * Two vast wings of curved feathers spread over a hollow body that floats in the air, a long tail behind, a head and a
     * beak in front. Each feather is a ribbon with a glowing spine, and every one rises and droops differently.
     */
    public static void wings(DecorPen p) {
        DecorPalette pal = p.pal;
        int lift = 118;

        // the body: a hollow ellipsoid, a floor inside, and four chests
        hollowEllipsoid(p, 0, lift, 0, 27, 17, 50, 3.2, pal.dark, AIR);
        for (int x = cx0(p, 28); x <= cx1(p, 28); x++) {
            for (int z = cz0(p, 50); z <= cz1(p, 50); z++) {
                double e = (x * x) / (24.0 * 24.0) + (z * z) / (47.0 * 47.0);
                if (e <= 1.0) p.set(x, lift - 7, z, (x + z) % 7 == 0 ? pal.accent : pal.floor);
            }
        }
        p.chest(-6, lift - 6, -10, Direction.EAST);
        p.chest(6, lift - 6, -10, Direction.WEST);
        p.chest(-6, lift - 6, 10, Direction.EAST);
        p.chest(6, lift - 6, 10, Direction.WEST);
        // the head, and a beak
        blob(p, 0, lift + 7, 62, 12, pal.wall);
        blob(p, 0, lift + 9, 66, 5, pal.accent);
        for (int k = 0; k <= 26; k++) blob(p, 0, lift + 4 - k * 0.14, 70 + k, Math.max(1.2, 6.0 - k * 0.2), pal.dark);
        blob(p, 6, lift + 11, 68, 2.2, pal.glow);
        blob(p, -6, lift + 11, 68, 2.2, pal.glow);

        // the wings: nine long feathers fanned out on each side, and the shorter ones over them
        for (int side = -1; side <= 1; side += 2) {
            for (int i = 0; i < 9; i++) {
                double a = side > 0 ? -0.55 + i * 0.14 : Math.PI + 0.55 - i * 0.14;
                double length = 338 - Math.abs(i - 4) * 14 - (i % 2) * 7;
                feather(p, a, length, (i - 4) * 15.0 * side, lift + 6, 15 - Math.abs(i - 4) * 0.6,
                        i % 2 == 0 ? pal.wall : pal.dark, pal.accent, pal.glow);
            }
            for (int i = 0; i < 7; i++) {
                double a = side > 0 ? -0.4 + i * 0.12 : Math.PI + 0.4 - i * 0.12;
                feather(p, a, 190 - Math.abs(i - 3) * 14, (i - 3) * 9.0 * side, lift + 12, 11, pal.wallAlt, pal.accent, pal.accent);
            }
        }
        // the tail: five feathers back from the body
        for (int j = 0; j < 5; j++) {
            double a = -Math.PI / 2 + (j - 2) * 0.2;
            feather(p, a, 240 - Math.abs(j - 2) * 22, (j - 2) * 20.0, lift - 4, 12, j % 2 == 0 ? pal.dark : pal.wall,
                    pal.accent, pal.glow);
        }
    }

    private static void hollowEllipsoid(DecorPen p, double cx, double cy, double cz, double rx, double ry, double rz,
                                        double shell, BlockState skin, BlockState inside) {
        if (!near(p, cx, cz, rx > rz ? rx : rz)) return;
        int x0 = Math.max((int) (cx - rx) - 1, p.bx1()), x1 = Math.min((int) (cx + rx) + 1, p.bx2());
        int z0 = Math.max((int) (cz - rz) - 1, p.bz1()), z1 = Math.min((int) (cz + rz) + 1, p.bz2());
        for (int x = x0; x <= x1; x++) {
            for (int z = z0; z <= z1; z++) {
                for (int y = (int) (cy - ry) - 1; y <= (int) (cy + ry) + 1; y++) {
                    double e = Math.pow((x - cx) / rx, 2) + Math.pow((y - cy) / ry, 2) + Math.pow((z - cz) / rz, 2);
                    if (e > 1.0) continue;
                    double ei = Math.pow((x - cx) / (rx - shell), 2) + Math.pow((y - cy) / (ry - shell), 2) +
                            Math.pow((z - cz) / (rz - shell), 2);
                    if (ei > 1.0) p.set(x, y, z, p.at(x, y, z) < 0.12 ? p.pal.wallAlt : skin);
                    else p.set(x, y, z, inside);
                }
            }
        }
    }

    /** One feather: a ribbon swept out from the body, widest in the middle, with a bright spine and a bright tip. */
    private static void feather(DecorPen p, double angle, double length, double sweep, double lift, double maxWidth,
                                BlockState vane, BlockState spine, BlockState tip) {
        int steps = (int) (length * 1.25);
        double px = -Math.sin(angle), pz = Math.cos(angle);
        for (int i = 0; i <= steps; i++) {
            double t = i / (double) steps;
            double r = 20 + length * t;
            double lat = sweep * t * t;
            double cx = Math.cos(angle) * r + px * lat;
            double cz = Math.sin(angle) * r + pz * lat;
            if (!near(p, cx, cz, maxWidth + 3)) continue;
            double cy = lift + Math.sin(t * Math.PI) * lift * 0.18 - t * t * 26;
            double w = maxWidth * Math.sin(Math.min(1.0, t * 1.3) * Math.PI / 2) * (1.0 - t * 0.6);
            int iw = (int) Math.ceil(w);
            for (int s = -iw; s <= iw; s++) {
                int x = (int) Math.round(cx + px * s), z = (int) Math.round(cz + pz * s);
                int y = (int) Math.round(cy + Math.abs(s) * 0.12);
                BlockState b = Math.abs(s) >= iw - 0.5 ? spine : vane;
                p.set(x, y, z, b);
                p.set(x, y + 1, z, b);
            }
            blob(p, cx, cy, cz, 1.7, i % 11 == 0 ? tip : spine);
        }
        blob(p, Math.cos(angle) * (20 + length) + px * sweep, lift - 26 + 6, Math.sin(angle) * (20 + length) + pz * sweep, 4.5,
                tip);
    }

    // *** The Caldera of Ash and Sun (Phoenix) ***

    private static double calderaHeight(double r, double radius) {
        double cone = 120.0 * Math.pow(Math.max(0.0, 1.0 - r / radius), 1.4);
        if (r >= 100) return cone;
        double rimCone = 120.0 * Math.pow(1.0 - 100.0 / radius, 1.4);
        return 24.0 + Math.pow(r / 100.0, 3) * (rimCone - 24.0);
    }

    /**
     * A mountain, a great cone of basalt with a caldera in its top and a lake of lava in the caldera, rivers of lava running
     * down its sides, and five black spires on the rim. It is built on the ground it stands on, so it rises out of the land.
     */
    public static void caldera(DecorPen p) {
        DecorPalette pal = p.pal;
        int R = 312;
        for (int x = cx0(p, R); x <= cx1(p, R); x++) {
            for (int z = cz0(p, R); z <= cz1(p, R); z++) {
                double r = Math.sqrt((double) x * x + (double) z * z);
                if (r > R) continue;
                double h = calderaHeight(r, R) + (p.at(x >> 2, 3, z >> 2) - 0.5) * 7.0 * Math.min(1.0, r / 60.0);
                int top = (int) Math.round(h);
                double a = ang(x, z);
                // lava rivers down the sides, six of them
                boolean river = false;
                if (r > 100 && r < R - 40) {
                    for (int k = 0; k < 6; k++) {
                        double ra = k * Math.PI / 3 + 0.35 + Math.sin(r * 0.03 + k) * 0.05;
                        if (angleGap(a, ra) * r < 4.5) river = true;
                    }
                }
                int g = groundRel(p, x, z);
                if (g >= top) continue;
                for (int y = Math.max(g + 1, top - 40); y <= top; y++) {
                    BlockState b;
                    if (y > top - 3) {
                        if (r < 58) b = pal.liquid;
                        else if (r < 72) b = pal.dark;
                        else if (river && y >= top - 1) b = pal.liquid;
                        else b = p.at(x, y, z) < 0.25 ? pal.accent : p.at(x, y, z) < 0.55 ? pal.floor : pal.dark;
                    } else {
                        b = p.at(x, y, z) < 0.03 ? pal.accent : pal.dark;
                    }
                    p.set(x, y, z, b);
                }
                // the body of the mountain, down to the ground it stands on
                for (int y = g + 1; y < top - 40; y++) p.set(x, y, z, pal.dark);
            }
        }
        // five spires on the rim
        for (int k = 0; k < 5; k++) {
            double a = k * TAU / 5 + 0.4;
            double sx = Math.cos(a) * 104, sz = Math.sin(a) * 104;
            double base = calderaHeight(104, R);
            for (int y = 0; y < 70; y++) blob(p, sx, base + y, sz, Math.max(1.2, 6.0 - y * 0.07), y % 14 == 13 ? pal.accent : pal.wall);
            blob(p, sx, base + 71, sz, 3, pal.light);
        }
        p.chest(60, 24, 0, Direction.WEST);
    }

    // *** The Resonance Array (Sculk) ***

    /**
     * A bowl the size of a village sunk in the ground: a dish of ribs and spokes with a spire in the middle, held up by
     * three struts from the rim. It is carved out of the land, and the sculk grows over everything.
     */
    public static void resonanceArray(DecorPen p) {
        DecorPalette pal = p.pal;
        int R = 268;
        for (int x = cx0(p, R + 8); x <= cx1(p, R + 8); x++) {
            for (int z = cz0(p, R + 8); z <= cz1(p, R + 8); z++) {
                double r = Math.sqrt((double) x * x + (double) z * z);
                if (r > R + 8) continue;
                int g = groundRel(p, x, z);
                if (r > R) {
                    // the rim, a wall round the dish
                    int h = 6;
                    int base = Math.max(g + 1, -2);
                    fill(p, x, z, base, base + h, p.at(x, 0, z) < 0.3 ? pal.wallAlt : pal.wall);
                    continue;
                }
                double u = r / 265.0;
                int yb = (int) Math.round(-62.0 * (1.0 - u * u));
                // everything above the bowl goes: the land the generator knows of, and the towers and water that were put on it
                for (int y = yb + 1; y <= 230; y++) p.set(x, y, z, AIR);
                for (int y = g + 1; y < yb; y++) p.set(x, y, z, pal.wall);
                boolean rib = Math.abs(r % 22 - 11) < 1.0 && r > 14;
                double a = ang(x, z);
                boolean spoke = r > 18 && angleGap(a, Math.round(a / (TAU / 12)) * (TAU / 12)) * r < 1.2;
                BlockState b = rib ? pal.pillar : spoke ? pal.wallAlt : (p.at(x, 0, z) < 0.45 ? pal.accent : pal.floor);
                p.set(x, yb, z, b);
                if (rib && (x + z) % 9 == 0) p.set(x, yb + 1, z, pal.glow);
                if (p.at(x, 5, z) < 0.0006 && r > 30) p.set(x, yb + 1, z, Blocks.SCULK_SHRIEKER.defaultBlockState());
                // the spire in the middle
                if (r < 8) {
                    int top = -62 + (int) Math.round(178.0 * (1.0 - r / 9.0));
                    for (int y = yb + 1; y <= top; y++) {
                        p.set(x, y, z, r < 3.2 && y < top - 4 ? AIR : (y % 9 == 8 ? pal.glow : pal.pillar));
                    }
                }
            }
        }
        // the three struts from the rim to the top of the spire, with a ball of light on the top
        for (int k = 0; k < 3; k++) {
            double a = k * TAU / 3 + 0.5;
            tube(p, Math.cos(a) * 252, -8, Math.sin(a) * 252, 0, 108, 0, 2.6, pal.pillar);
        }
        blob(p, 0, 120, 0, 6, pal.glow);
        p.chest(4, -61, 0, Direction.WEST);
        p.chest(-4, -61, 0, Direction.EAST);
    }

    // *** The Dreaming Tree (Sculk) ***

    /**
     * A tree of a size that only a dream could have: a trunk forty blocks across with a spiral of light up it, roots that
     * spread over the land, a canopy that shades three hundred blocks, and long chains of light hanging from it.
     */
    public static void dreamingTree(DecorPen p) {
        DecorPalette pal = p.pal;
        BlockState moss = Blocks.MOSS_BLOCK.defaultBlockState();
        BlockState sculk = Blocks.SCULK.defaultBlockState();
        BlockState chain = p.axis(Blocks.CHAIN.defaultBlockState(), Direction.Axis.Y);

        // the trunk: a hollow tube with a spiral of light in its skin
        for (int x = cx0(p, 36); x <= cx1(p, 36); x++) {
            for (int z = cz0(p, 36); z <= cz1(p, 36); z++) {
                double r = Math.sqrt((double) x * x + (double) z * z);
                if (r > 34) continue;
                int g = groundRel(p, x, z);
                double a = ang(x, z);
                for (int y = Math.min(0, g + 1); y <= 205; y++) {
                    double rt = 32.0 - y * 0.06;
                    if (r > rt) continue;
                    if (r < rt - 6) {
                        p.set(x, y, z, y == 0 ? pal.floor : AIR);
                        continue;
                    }
                    boolean vein = Math.abs(((a * 3 + y * 0.075) % TAU + TAU) % TAU - 1.0) < 0.22;
                    p.set(x, y, z, vein ? pal.glow : (p.at(x, y, z) < 0.2 ? pal.dark : pal.log));
                }
            }
        }
        // roots: seven of them, thick where they leave the trunk, dipping into the ground
        for (int k = 0; k < 7; k++) {
            double a = k * TAU / 7 + 0.2;
            for (int i = 0; i <= 120; i++) {
                double t = i / 120.0;
                double r = 20 + 135 * t;
                double wob = Math.sin(t * 5 + k) * 10;
                double x = Math.cos(a) * r - Math.sin(a) * wob, z = Math.sin(a) * r + Math.cos(a) * wob;
                double y = 34 * Math.pow(1 - t, 2) - 3;
                blob(p, x, y, z, 11.0 * (1 - t) + 3, pal.log);
            }
        }
        // the canopy: a wide, thick, clumpy lid on top, mossy above and veined with light
        for (int x = cx0(p, 322); x <= cx1(p, 322); x++) {
            for (int z = cz0(p, 322); z <= cz1(p, 322); z++) {
                double r = Math.sqrt((double) x * x + (double) z * z);
                if (r > 322) continue;
                double u = r / 322.0;
                double clump = p.at(x >> 3, 9, z >> 3) * 0.6 + p.at(x >> 1, 10, z >> 1) * 0.4;
                double thick = 38.0 * (1.0 - u * u) * (0.55 + clump * 0.7);
                if (thick < 2) continue;
                int low = 150 + (int) Math.round(u * u * 26.0);
                for (int y = low; y <= low + (int) thick; y++) {
                    BlockState b = y > low + thick - 3 ? moss : (p.at(x, y, z) < 0.05 ? pal.glow : p.at(x, y, z) < 0.45 ? sculk : pal.dark);
                    p.set(x, y, z, b);
                }
                // chains of light hanging underneath
                if (p.at(x, 12, z) < 0.004) {
                    int len = 8 + (int) (p.at(x, 13, z) * 36);
                    for (int y = low - len; y < low; y++) p.set(x, y, z, chain);
                    p.set(x, low - len - 1, z, pal.glow);
                }
            }
        }
    }

    // *** The Gyroscope (Void) ***

    /**
     * Four rings, tilted against one another, each a thick band studded with light, turning (in stillness) round a hollow
     * glass sphere with a dark star in it, joined to it by spokes. It floats high, and four tethers hold it to the ground.
     */
    public static void gyroscope(DecorPen p) {
        DecorPalette pal = p.pal;
        double lift = 175;
        double[][] rings = { { 300, 0, 0 }, { 238, 1.0472, 0 }, { 176, 0, -1.0472 }, { 112, 0.6, 0.6 } };
        for (int ri = 0; ri < rings.length; ri++) {
            double radius = rings[ri][0], rotX = rings[ri][1], rotZ = rings[ri][2];
            int steps = (int) (TAU * radius * 0.9);
            for (int i = 0; i < steps; i++) {
                double t = i / (double) steps * TAU;
                double x = Math.cos(t) * radius, y = 0, z = Math.sin(t) * radius;
                // tilt about X, then Z
                double y1 = y * Math.cos(rotX) - z * Math.sin(rotX), z1 = y * Math.sin(rotX) + z * Math.cos(rotX);
                double x2 = x * Math.cos(rotZ) - y1 * Math.sin(rotZ), y2 = x * Math.sin(rotZ) + y1 * Math.cos(rotZ);
                blob(p, x2, lift + y2, z1, 3.6, i % 36 < 3 ? pal.glow : (i % 12 < 6 ? pal.floor : pal.wall));
                if (i % 90 == 0) blob(p, x2, lift + y2, z1, 5.5, pal.accent);
            }
        }
        // the core: a glass shell, a glowing sphere, a dark star
        hollowShell(p, 0, lift, 0, 44, 3.5, pal.glass);
        blob(p, 0, lift, 0, 22, pal.glow);
        blob(p, 0, lift, 0, 9, pal.dark);
        // spokes to the outer ring
        for (int k = 0; k < 6; k++) {
            double a = k * TAU / 6;
            tube(p, Math.cos(a) * 44, lift, Math.sin(a) * 44, Math.cos(a) * 296, lift, Math.sin(a) * 296, 2.2, pal.pillar);
        }
        // four tethers to the ground
        for (int k = 0; k < 4; k++) {
            double a = k * TAU / 4 + 0.78;
            tube(p, Math.cos(a) * 296, lift - 2, Math.sin(a) * 296, Math.cos(a) * 296, 0, Math.sin(a) * 296, 3, pal.dark);
            blob(p, Math.cos(a) * 296, 2, Math.sin(a) * 296, 9, pal.floor);
        }
        p.chest(0, 0, 0, Direction.NORTH);
    }

    private static void hollowShell(DecorPen p, double cx, double cy, double cz, double r, double thick, BlockState s) {
        if (!near(p, cx, cz, r)) return;
        for (int x = Math.max((int) (cx - r) - 1, p.bx1()); x <= Math.min((int) (cx + r) + 1, p.bx2()); x++) {
            for (int z = Math.max((int) (cz - r) - 1, p.bz1()); z <= Math.min((int) (cz + r) + 1, p.bz2()); z++) {
                for (int y = (int) (cy - r) - 1; y <= (int) (cy + r) + 1; y++) {
                    double d = Math.sqrt((x - cx) * (x - cx) + (y - cy) * (y - cy) + (z - cz) * (z - cz));
                    if (d <= r && d >= r - thick) p.set(x, y, z, s);
                }
            }
        }
    }

    // *** The Fallen Star (Void) ***

    /**
     * A crater, and in it a star that fell: a sphere of black glass and crying obsidian more than a hundred blocks across,
     * hollow, with crystals growing inside and a tunnel in at the side. A ridge of fused glass rings the crater.
     */
    public static void fallenStar(DecorPen p) {
        DecorPalette pal = p.pal;
        int R = 282;
        double mr = 125, my = -30;
        for (int x = cx0(p, R); x <= cx1(p, R); x++) {
            for (int z = cz0(p, R); z <= cz1(p, R); z++) {
                double r = Math.sqrt((double) x * x + (double) z * z);
                if (r > R) continue;
                int g = groundRel(p, x, z);
                if (r > 270) {
                    // the ridge
                    int base = Math.max(g + 1, -3);
                    int h = 8 + (int) (p.at(x >> 1, 4, z >> 1) * 10);
                    for (int y = base; y <= base + h; y++) {
                        p.set(x, y, z, p.at(x, y, z) < 0.3 ? pal.accent : p.at(x, y, z) < 0.65 ? pal.glass : pal.dark);
                    }
                    continue;
                }
                double u = r / 270.0;
                int yb = (int) Math.round(-55.0 * (1.0 - u * u));
                // everything above the bowl goes: the land the generator knows of, and the towers and water that were put on it
                for (int y = yb + 1; y <= 230; y++) p.set(x, y, z, AIR);
                for (int y = g + 1; y < yb; y++) p.set(x, y, z, pal.dark);
                boolean ripple = Math.abs(r % 30 - 15) < 1.3 && r > mr + 10;
                p.set(x, yb + (ripple ? 1 : 0), z, ripple ? pal.wallAlt : (p.at(x, 0, z) < 0.15 ? pal.accent : pal.dark));
                // the star itself: a crust, a cavern, a floor of crystals
                if (r < mr + 1) {
                    double hh = Math.sqrt(Math.max(0, mr * mr - r * r));
                    int lowY = (int) Math.ceil(my - hh), highY = (int) Math.floor(my + hh);
                    for (int y = lowY; y <= highY; y++) {
                        double d = Math.sqrt(r * r + (y - my) * (y - my));
                        boolean doorway = x > 95 && Math.abs(z) < 9 && Math.abs(y + 12) < 8;
                        if (d >= mr - 7) {
                            if (doorway) {
                                p.set(x, y, z, AIR);
                                continue;
                            }
                            double h = p.at(x, y, z);
                            p.set(x, y, z, h < 0.08 ? pal.glow : h < 0.14 ? pal.accent : pal.dark);
                        } else {
                            p.set(x, y, z, AIR);
                        }
                    }
                    if (r < mr - 12 && p.at(x, 6, z) < 0.012) {
                        int floorY = lowY + 7;
                        int len = 6 + (int) (p.at(x, 7, z) * 26);
                        for (int y = floorY; y < floorY + len; y++) p.set(x, y, z, pal.accent);
                    }
                }
            }
        }
        p.chest(60, (int) (my - Math.sqrt(mr * mr - 60 * 60)) + 8, 0, Direction.WEST);
        // twelve crystal spires round the rim, leaning in
        for (int k = 0; k < 12; k++) {
            double a = k * TAU / 12;
            tube(p, Math.cos(a) * 262, 8, Math.sin(a) * 262, Math.cos(a) * 240, 70 + (k % 3) * 12, Math.sin(a) * 240, 4, pal.accent);
        }
    }

    // *** The Megagear (Sealed A) ***

    /**
     * A gear the width of a town, floating high on six pillars: a hub with a shaft, spokes, a thick rim, and forty teeth. A
     * tall tower stands in the hub.
     */
    public static void megagear(DecorPen p) {
        DecorPalette pal = p.pal;
        int lift = 96;
        int R = 322;
        for (int x = cx0(p, R); x <= cx1(p, R); x++) {
            for (int z = cz0(p, R); z <= cz1(p, R); z++) {
                double r = Math.sqrt((double) x * x + (double) z * z);
                if (r > R) continue;
                double a = ang(x, z);
                boolean hub = r < 62 && r > 14;
                boolean innerRing = r >= 62 && r <= 80;
                boolean spoke = false;
                if (r > 80 && r < 275) {
                    for (int k = 0; k < 6; k++) {
                        double gap = angleGap(a, k * Math.PI / 3);
                        if (gap < Math.PI / 2 && r * Math.sin(gap) < 9) spoke = true;
                    }
                }
                boolean rim = r >= 275 && r <= 299;
                boolean tooth = false;
                if (r > 299 && r <= 320) {
                    double phase = (((a / TAU) * 40) % 1.0 + 1.0) % 1.0;
                    tooth = phase > 0.2 && phase < 0.8 && r <= 320 - Math.abs(phase - 0.5) * 12;
                }
                if (!(hub || innerRing || spoke || rim || tooth)) continue;
                boolean girder = spoke && r % 16 < 2;
                for (int y = lift; y <= lift + 5; y++) {
                    BlockState b = y == lift + 5 ? (tooth && (int) r == 318 ? pal.light : pal.floor) :
                            (y == lift ? pal.dark : pal.wall);
                    p.set(x, y, z, b);
                }
                if (spoke || innerRing || rim) for (int y = lift - 3; y < lift; y++) p.set(x, y, z, girder ? pal.pillar : pal.wallAlt);
            }
        }
        // the tower in the hub
        for (int x = cx0(p, 14); x <= cx1(p, 14); x++) {
            for (int z = cz0(p, 14); z <= cz1(p, 14); z++) {
                double r = Math.sqrt((double) x * x + (double) z * z);
                if (r > 12) continue;
                for (int y = lift + 6; y <= lift + 90; y++) {
                    p.set(x, y, z, r > 9 ? (y % 8 == 7 ? pal.light : pal.pillar) : AIR);
                }
                p.set(x, lift + 91, z, pal.glow);
            }
        }
        p.chest(20, lift + 6, 0, Direction.WEST);
        p.chest(-20, lift + 6, 0, Direction.EAST);
        // six pillars down to the ground
        for (int k = 0; k < 6; k++) {
            double a = k * Math.PI / 3 + Math.PI / 6;
            double px = Math.cos(a) * 190, pz = Math.sin(a) * 190;
            if (!near(p, px, pz, 12)) continue;
            for (int x = Math.max((int) px - 10, p.bx1()); x <= Math.min((int) px + 10, p.bx2()); x++) {
                for (int z = Math.max((int) pz - 10, p.bz1()); z <= Math.min((int) pz + 10, p.bz2()); z++) {
                    double d = Math.sqrt((x - px) * (x - px) + (z - pz) * (z - pz));
                    if (d > 8) continue;
                    int g = groundRel(p, x, z);
                    for (int y = Math.min(g + 1, lift - 4); y < lift - 3; y++) {
                        p.set(x, y, z, d > 5.5 ? (y % 12 == 11 ? pal.light : pal.pillar) : pal.wall);
                    }
                }
            }
        }
    }

    // *** The Cooling Arrays (Sealed A) ***

    private static double towerRadius(int y) {
        double u = (y - 85) / 85.0;
        return 18.0 + 18.0 * u * u;
    }

    /**
     * Eight cooling towers in a ring, each a hundred and seventy blocks high, joined by two levels of pipes; a glass dome
     * over a reactor stands in the middle of them.
     */
    public static void coolingArray(DecorPen p) {
        DecorPalette pal = p.pal;
        double ringR = 248;
        double[][] towers = new double[8][2];
        for (int k = 0; k < 8; k++) {
            towers[k][0] = Math.cos(k * TAU / 8) * ringR;
            towers[k][1] = Math.sin(k * TAU / 8) * ringR;
        }
        for (int k = 0; k < 8; k++) {
            double tx = towers[k][0], tz = towers[k][1];
            if (!near(p, tx, tz, 42)) continue;
            for (int x = Math.max((int) tx - 42, p.bx1()); x <= Math.min((int) tx + 42, p.bx2()); x++) {
                for (int z = Math.max((int) tz - 42, p.bz1()); z <= Math.min((int) tz + 42, p.bz2()); z++) {
                    double d = Math.sqrt((x - tx) * (x - tx) + (z - tz) * (z - tz));
                    if (d > 40) continue;
                    int g = groundRel(p, x, z);
                    for (int y = Math.min(0, g + 1); y <= 0; y++) if (d <= towerRadius(0) + 2) p.set(x, y, z, pal.wall);
                    for (int y = 1; y <= 172; y++) {
                        double rr = towerRadius(y);
                        if (d > rr || d < rr - 4.5) continue;
                        boolean arch = y < 14 && Math.floorMod((int) Math.round(ang(x - tx, z - tz) / (TAU / 16)), 2) == 0;
                        if (arch) continue;
                        p.set(x, y, z, y % 14 == 13 ? pal.pillar : (p.at(x, y, z) < 0.18 ? pal.wallAlt : pal.wall));
                    }
                    if (d <= towerRadius(172)) p.set(x, 173, z, d > towerRadius(172) - 3 ? pal.light : AIR);
                }
            }
        }
        // pipes between neighbours, two levels, on piers
        for (int k = 0; k < 8; k++) {
            double[] a = towers[k], b = towers[(k + 1) % 8];
            for (int level = 0; level < 2; level++) {
                double y = 62 + level * 52;
                tube(p, a[0], y, a[1], b[0], y, b[1], 3.4, level == 0 ? pal.pillar : pal.dark);
            }
            for (int q = 1; q <= 3; q++) {
                double t = q / 4.0;
                double px = a[0] + (b[0] - a[0]) * t, pz = a[1] + (b[1] - a[1]) * t;
                if (!near(p, px, pz, 6)) continue;
                for (int x = Math.max((int) px - 4, p.bx1()); x <= Math.min((int) px + 4, p.bx2()); x++) {
                    for (int z = Math.max((int) pz - 4, p.bz1()); z <= Math.min((int) pz + 4, p.bz2()); z++) {
                        if (Math.sqrt((x - px) * (x - px) + (z - pz) * (z - pz)) > 3) continue;
                        int g = groundRel(p, x, z);
                        for (int yy = Math.min(g + 1, 0); yy < 59; yy++) p.set(x, yy, z, pal.pillar);
                    }
                }
            }
        }
        // the reactor dome in the middle
        hollowShell(p, 0, 0, 0, 86, 2.5, pal.glass);
        blob(p, 0, 30, 0, 18, pal.glow);
        for (int x = cx0(p, 90); x <= cx1(p, 90); x++) {
            for (int z = cz0(p, 90); z <= cz1(p, 90); z++) {
                double d = Math.sqrt((double) x * x + (double) z * z);
                if (d > 86) continue;
                int g = groundRel(p, x, z);
                for (int y = Math.min(g + 1, -1); y <= -1; y++) p.set(x, y, z, pal.wall);
                p.set(x, 0, z, d > 84 ? pal.pillar : ((x + z) & 1) == 0 ? pal.floor : pal.wallAlt);
            }
        }
        p.chest(24, 1, 0, Direction.WEST);
        p.chest(-24, 1, 0, Direction.EAST);
    }

    // *** The Looking-Glass Ring (Sealed B) ***

    /**
     * A wall a hundred feet high round a circle six hundred blocks across, of tinted glass in a frame of brick, with eight
     * gates; inside it two lower rings, and in the middle a great shard of glass, ringed by eight smaller ones.
     */
    public static void lookingGlassRing(DecorPen p) {
        DecorPalette pal = p.pal;
        int R = 306;
        for (int x = cx0(p, R); x <= cx1(p, R); x++) {
            for (int z = cz0(p, R); z <= cz1(p, R); z++) {
                double r = Math.sqrt((double) x * x + (double) z * z);
                double a = ang(x, z);
                int g = groundRel(p, x, z);
                if (r >= 297 && r <= 303) {
                    boolean gate = false;
                    for (int k = 0; k < 8; k++) if (angleGap(a, k * TAU / 8) * r < 9) gate = true;
                    int top = Math.max(70, g + 36);
                    boolean post = Math.abs((a * r) % 10) < 2;
                    for (int y = Math.min(g + 1, 0) - 2; y <= top; y++) {
                        int h = y - Math.max(g, 0);
                        if (gate && h < 30) {
                            boolean arch = h > 24;
                            if (!arch) continue;
                        }
                        boolean frame = post || y > top - 6 || h < 4;
                        p.set(x, y, z, frame ? (y % 12 == 11 ? pal.light : pal.pillar) : pal.glass);
                    }
                } else if ((r >= 199 && r <= 202) || (r >= 99 && r <= 102)) {
                    for (int y = Math.min(g + 1, 0); y <= Math.max(g, 0) + 9; y++) p.set(x, y, z, p.at(x, y, z) < 0.3 ? pal.wallAlt : pal.wall);
                }
            }
        }
        // the great shard: an eight-sided spike of glass, hollow, with a brick spiral up it
        for (int x = cx0(p, 22); x <= cx1(p, 22); x++) {
            for (int z = cz0(p, 22); z <= cz1(p, 22); z++) {
                double r = Math.sqrt((double) x * x + (double) z * z);
                if (r > 20) continue;
                double a = ang(x, z);
                int g = groundRel(p, x, z);
                for (int y = Math.min(g + 1, 0); y <= 160; y++) {
                    double rr = 19.0 * (1.0 - y / 175.0);
                    if (r > rr) continue;
                    if (r < rr - 3.0) {
                        p.set(x, y, z, y == 0 ? pal.floor : AIR);
                        continue;
                    }
                    boolean spiral = Math.abs(((a * 2 + y * 0.09) % TAU + TAU) % TAU - 1.0) < 0.3;
                    p.set(x, y, z, spiral ? pal.wall : pal.glass);
                }
            }
        }
        for (int k = 0; k < 8; k++) {
            double a = k * TAU / 8 + Math.PI / 8;
            tube(p, Math.cos(a) * 62, 0, Math.sin(a) * 62, Math.cos(a) * 34, 96 + (k % 2) * 20, Math.sin(a) * 34, 5.5, pal.glass);
            tube(p, Math.cos(a) * 62, 0, Math.sin(a) * 62, Math.cos(a) * 34, 96 + (k % 2) * 20, Math.sin(a) * 34, 2.2, pal.wall);
        }
        p.chest(5, 1, 0, Direction.WEST);
        p.chest(-5, 1, 0, Direction.EAST);
    }

    // *** The Sleeping Giant (Sealed B) ***

    private record Part(double x1, double y1, double z1, double x2, double y2, double z2, double r) {}

    private static double partDistance(Part c, double x, double y, double z) {
        double dx = c.x2 - c.x1, dy = c.y2 - c.y1, dz = c.z2 - c.z1;
        double len2 = dx * dx + dy * dy + dz * dz;
        double t = len2 == 0 ? 0 : ((x - c.x1) * dx + (y - c.y1) * dy + (z - c.z1) * dz) / len2;
        t = Math.max(0, Math.min(1, t));
        double px = c.x1 + dx * t, py = c.y1 + dy * t, pz = c.z1 + dz * t;
        return Math.sqrt((x - px) * (x - px) + (y - py) * (y - py) + (z - pz) * (z - pz)) / c.r;
    }

    /**
     * Something enormous lying on its back in the land, asleep: a head, a neck, a body, two arms along its sides and two
     * legs. Its skin is brick and soul sand, warted in patches; a tunnel runs in through the mouth to a heart that is a
     * pool of lava with chests round it.
     */
    public static void sleepingGiant(DecorPen p) {
        DecorPalette pal = p.pal;
        Part[] body = {
                new Part(-205, 50, 0, -278, 54, 0, 54), // head
                new Part(-210, 46, 0, -140, 48, 0, 30), // neck
                new Part(-130, 48, 0, 110, 46, 0, 62), // torso
                new Part(-110, 44, 74, 60, 34, 112, 24), // right upper arm
                new Part(60, 34, 112, 190, 26, 120, 19), // right forearm
                new Part(-110, 44, -74, 60, 34, -112, 24), // left upper arm
                new Part(60, 34, -112, 190, 26, -120, 19), // left forearm
                new Part(110, 38, 28, 205, 34, 40, 34), // right thigh
                new Part(205, 34, 40, 292, 28, 44, 29), // right shin
                new Part(110, 38, -28, 205, 34, -40, 34), // left thigh
                new Part(205, 34, -40, 292, 28, -44, 29), // left shin
        };
        for (int x = cx0(p, 312); x <= cx1(p, 312); x++) {
            for (int z = cz0(p, 150); z <= cz1(p, 150); z++) {
                int g = groundRel(p, x, z);
                for (int y = Math.max(-4, Math.min(g + 1, 0)); y <= 112; y++) {
                    boolean in = false;
                    double d = 9;
                    for (Part c : body) {
                        double v = partDistance(c, x, y, z);
                        if (v <= 1.0) {
                            in = true;
                            d = Math.min(d, v);
                        }
                    }
                    if (!in) continue;
                    double h = p.at(x, y, z);
                    BlockState b;
                    if (d > 0.9) b = h < 0.28 ? pal.glow : h < 0.55 ? pal.accent : pal.wall;
                    else b = h < 0.04 ? pal.light : pal.dark;
                    // the face: a brow and a nose
                    p.set(x, y, z, b);
                }
            }
        }
        // the tunnel in through the mouth to the heart, and the heart
        tube(p, -285, 40, 0, -120, 48, 0, 7, AIR);
        blob(p, -40, 50, 0, 26, AIR);
        blob(p, -40, 38, 0, 15, pal.liquid);
        for (int x = Math.max(-70, p.bx1()); x <= Math.min(-10, p.bx2()); x++) {
            for (int z = cz0(p, 28); z <= cz1(p, 28); z++) {
                double d = Math.sqrt((x + 40.0) * (x + 40.0) + (double) z * z);
                if (d <= 26 && d > 15) p.set(x, 36, z, pal.floor);
            }
        }
        p.chest(-40, 37, 18, Direction.NORTH);
        p.chest(-40, 37, -18, Direction.SOUTH);
        p.chest(-22, 37, 0, Direction.WEST);
        p.chest(-58, 37, 0, Direction.EAST);
    }
}
