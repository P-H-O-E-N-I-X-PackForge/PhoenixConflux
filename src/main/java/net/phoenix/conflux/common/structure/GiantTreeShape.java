package net.phoenix.conflux.common.structure;

import java.util.Random;

/**
 * The shape of a giant tree, with no Minecraft in it: voxels with a role, around an origin at the foot of the trunk
 * (x and z are offsets, y is up from the ground). Used by the structure, which places the voxels that fall in each
 * chunk, and by the command that places one by hand, so both make the same tree from the same seed.
 */
public final class GiantTreeShape {

    public enum Role {
        TRUNK(5), ROOT(5), BRANCH(4), ACCENT(3), LEAF(2), HANGING(1),
        /** Empty: carved out of what is already there. */
        AIR(6),
        PLANK(7), FENCE(7), LIGHT(8), CHEST(9),
        /** A stair, climbing the way it points. */
        STAIR_N(9), STAIR_E(9), STAIR_S(9), STAIR_W(9),
        /** A ladder, facing the way it points. */
        LADDER_N(9), LADDER_E(9), LADDER_S(9), LADDER_W(9);

        public final int priority;

        Role(int priority) {
            this.priority = priority;
        }
    }

    public enum Theme {
        VOID, SCULK, PHOENIX;

        public static Theme byName(String name) {
            for (Theme theme : values()) if (theme.name().equalsIgnoreCase(name)) return theme;
            return null;
        }
    }

    public enum Archetype {
        /** A wide crown on stacked tiers, with long limbs. */
        SPREADING,
        /** A tall column with many short limbs, narrow and dense. */
        TOWERING,
        /** A trunk that spirals as it climbs, with crowns off to the sides. */
        TWISTED,
        /** Drooping limbs and curtains of leaves hanging from them. */
        WEEPING,
        /** A broken, barren trunk with a few bare limbs. */
        SNAG,
        /** A thick trunk forking into huge limbs under a vast, layered, flat-topped crown, like a giant monkeypod. */
        CANOPY;

        public static Archetype byName(String name) {
            for (Archetype a : values()) if (a.name().equalsIgnoreCase(name)) return a;
            return null;
        }
    }

    public interface Sink {

        void set(int x, int y, int z, Role role);
    }

    /**
     * What a tree is like before it is grown.
     *
     * @param leafDensity how much of the crown is there: 1 for a full crown, little for a barren tree
     */
    public record Plan(Theme theme, Archetype archetype, int height, double trunkRadius, double leafDensity,
                       double accentChance) {}

    private static final double TAU = Math.PI * 2;

    private GiantTreeShape() {}

    /** Picks what kind of tree it is, how tall and how thick, from the seed unless the archetype is given. */
    public static Plan plan(Theme theme, Archetype forced, long seed) {
        Random r = new Random(seed ^ 0x5DEECE66DL);
        Archetype archetype = forced != null ? forced : pickArchetype(theme, r);
        boolean barren = theme == Theme.PHOENIX;
        int height = barren ? 44 + r.nextInt(30) : 72 + r.nextInt(48);
        double radius = barren ? 3.2 + r.nextDouble() * 2.0 : 5.5 + r.nextDouble() * 3.0;
        double density = barren ? 0.10 + r.nextDouble() * 0.12 : 1.0;
        double accent = switch (theme) {
            case VOID -> 0.07;
            case SCULK -> 0.09;
            case PHOENIX -> 0.22;
        };
        if (archetype == Archetype.TOWERING) height += 8;
        if (archetype == Archetype.CANOPY) {
            // not the tallest, but by far the widest: a thick short trunk under a crown that covers a hill
            height = barren ? 52 + r.nextInt(20) : 70 + r.nextInt(30);
            radius = barren ? 4.8 + r.nextDouble() * 1.6 : 7.0 + r.nextDouble() * 2.5;
        }
        if (archetype == Archetype.SNAG) density = Math.min(density, 0.12);
        // a sculk tree always has a room in its trunk, which takes a trunk to put it in
        if (theme == Theme.SCULK && archetype != Archetype.TWISTED) radius = Math.max(radius, 7.6);
        return new Plan(theme, archetype, height, radius, density, accent);
    }

    private static Archetype pickArchetype(Theme theme, Random r) {
        int roll = r.nextInt(100);
        return switch (theme) {
            case VOID -> roll < 40 ? Archetype.CANOPY : roll < 60 ? Archetype.SPREADING :
                    roll < 75 ? Archetype.TOWERING : roll < 90 ? Archetype.TWISTED : Archetype.WEEPING;
            case SCULK -> roll < 40 ? Archetype.CANOPY : roll < 65 ? Archetype.WEEPING :
                    roll < 80 ? Archetype.SPREADING : roll < 92 ? Archetype.TWISTED : Archetype.TOWERING;
            case PHOENIX -> roll < 40 ? Archetype.CANOPY : roll < 70 ? Archetype.SNAG :
                    roll < 90 ? Archetype.TWISTED : Archetype.TOWERING;
        };
    }

    /** Grows the tree. The same plan and seed always give the same voxels. */
    public static void generate(Plan plan, long seed, Sink out) {
        new Grower(plan, new Random(seed * 0x9E3779B97F4A7C15L + 12345L), out).grow();
    }

    private static final class Grower {

        private final Plan plan;
        private final Random r;
        private final Sink out;
        private final int height;
        private final double[] cx;
        private final double[] cz;
        private int breakY;
        private int forkY;
        private double canopyReach;
        /** The ends of the main limbs, for rope bridges. */
        private final java.util.List<double[]> tips = new java.util.ArrayList<>();
        /** The points along the one limb that carries a treehouse, if there is one. */
        private java.util.List<double[]> accessPath;
        private boolean tracking;
        private double accessTheta;

        Grower(Plan plan, Random r, Sink out) {
            this.plan = plan;
            this.r = r;
            this.out = out;
            this.height = plan.height();
            this.cx = new double[height + 1];
            this.cz = new double[height + 1];
        }

        private boolean leafy() {
            return plan.leafDensity() > 0.2;
        }

        void grow() {
            centerline();
            trunk();
            roots();
            branches();
            crown();
            extras();
        }

        private void centerline() {
            double phase = r.nextDouble() * TAU;
            double phase2 = r.nextDouble() * TAU;
            boolean twisted = plan.archetype() == Archetype.TWISTED;
            double amp = twisted ? 3.5 + r.nextDouble() * 2.5 : 1.2 + r.nextDouble() * 1.6;
            double freq = TAU / height * (twisted ? 2.2 : 1.1);
            for (int y = 0; y <= height; y++) {
                double ease = Math.min(1.0, y / 14.0);
                if (twisted) {
                    double angle = phase + y * 0.10;
                    cx[y] = (amp * Math.cos(angle) - amp * Math.cos(phase)) * ease;
                    cz[y] = (amp * Math.sin(angle) - amp * Math.sin(phase)) * ease;
                } else {
                    cx[y] = amp * Math.sin(y * freq + phase) * ease;
                    cz[y] = amp * Math.sin(y * freq * 0.8 + phase2) * ease;
                }
            }
        }

        private double trunkRadius(int y) {
            double t = Math.min(1.0, y / (double) height);
            double radius = plan.trunkRadius() * (1.0 - 0.58 * Math.pow(t, 0.9));
            if (y < 9) radius += (9 - y) * 0.30;
            return Math.max(1.3, radius);
        }

        private void trunk() {
            breakY = height;
            if (plan.archetype() == Archetype.CANOPY) {
                forkY = (int) (height * (0.55 + r.nextDouble() * 0.10));
                breakY = forkY;
            }
            if (plan.archetype() == Archetype.SNAG) breakY = (int) (height * (0.62 + r.nextDouble() * 0.2));
            // below the ground, so the tree stands on something
            for (int y = -8; y < 0; y++) disc(0, y, 0, plan.trunkRadius() + 2.2 - Math.abs(y) * 0.15, Role.TRUNK);
            for (int y = 0; y <= breakY; y++) {
                double radius = trunkRadius(y);
                disc(cx[y], y, cz[y], radius, Role.TRUNK);
            }
            if (plan.archetype() == Archetype.SNAG) {
                // a jagged top: columns of different heights where it broke
                double radius = trunkRadius(breakY);
                int span = (int) Math.ceil(radius) + 1;
                for (int dx = -span; dx <= span; dx++) {
                    for (int dz = -span; dz <= span; dz++) {
                        if (dx * dx + dz * dz > radius * radius) continue;
                        int extra = r.nextInt(7);
                        for (int k = 1; k <= extra; k++) {
                            set(cx[breakY] + dx, breakY + k, cz[breakY] + dz, Role.TRUNK);
                        }
                    }
                }
            }
        }

        private void roots() {
            int count = 5 + r.nextInt(4);
            double base = plan.trunkRadius();
            for (int i = 0; i < count; i++) {
                double angle = i * TAU / count + (r.nextDouble() - 0.5) * 0.5;
                int length = 8 + r.nextInt(9) + (int) base;
                root(angle, length, base, 0);
            }
        }

        private void root(double angle, int length, double base, int depth) {
            double dx = Math.cos(angle), dz = Math.sin(angle);
            for (int s = 0; s <= length; s++) {
                double f = s / (double) length;
                double x = dx * (base * 0.6 + s);
                double z = dz * (base * 0.6 + s);
                double y = 5.0 - s * 0.45 - f * f * 3.0;
                double radius = Math.max(0.9, base * 0.55 * (1 - f) + 0.7);
                ball(x, y, z, radius, Role.ROOT);
                if (depth == 0 && s > length / 3 && s < length * 2 / 3 && r.nextInt(100) < 9) {
                    root(angle + (r.nextBoolean() ? 0.7 : -0.7), length / 2, base * 0.7, 1);
                }
            }
        }

        private void branches() {
            Archetype a = plan.archetype();
            if (a == Archetype.CANOPY) {
                canopyLimbs();
                return;
            }
            int count = switch (a) {
                case SPREADING -> 9 + r.nextInt(5);
                case TOWERING -> 13 + r.nextInt(6);
                case TWISTED -> 8 + r.nextInt(4);
                case WEEPING -> 9 + r.nextInt(4);
                case SNAG, CANOPY -> 4 + r.nextInt(4);
            };
            double tMin = a == Archetype.TOWERING ? 0.18 : a == Archetype.SNAG ? 0.22 : 0.32;
            double tMax = a == Archetype.SNAG ? Math.max(0.3, breakY / (double) height - 0.06) : 0.93;
            double theta = r.nextDouble() * TAU;
            for (int i = 0; i < count; i++) {
                double t = tMin + (tMax - tMin) * ((i + r.nextDouble() * 0.6) / count);
                int y = Math.min(breakY, (int) (t * height));
                theta += 2.39996 + (r.nextDouble() - 0.5) * 0.4;
                double length = switch (a) {
                    case SPREADING -> Math.min(34, height * 0.40);
                    case TOWERING -> Math.min(18, height * 0.21);
                    case TWISTED -> Math.min(26, height * 0.32);
                    case WEEPING -> Math.min(30, height * 0.36);
                    case SNAG, CANOPY -> Math.min(22, height * 0.28);
                };
                length *= (1 - 0.55 * t) * (0.75 + r.nextDouble() * 0.5);
                double rise = switch (a) {
                    case SPREADING -> 0.35;
                    case TOWERING -> 0.75;
                    case TWISTED -> 0.5;
                    case WEEPING -> 0.45;
                    case SNAG, CANOPY -> 0.3;
                };
                double startRadius = Math.max(1.1, trunkRadius(y) * 0.45);
                if (accessPath == null && t > 0.42 && t < 0.72 && r.nextInt(100) < 40) {
                    accessPath = new java.util.ArrayList<>();
                    accessTheta = theta;
                    tracking = true;
                }
                branch(cx[y], y, cz[y], theta, length, startRadius, rise, 0);
                tracking = false;
            }
        }

        private void branch(double x, double y, double z, double theta, double length, double radius, double rise,
                            int depth) {
            double dx = Math.cos(theta), dz = Math.sin(theta);
            int steps = Math.max(3, (int) length);
            boolean weeping = plan.archetype() == Archetype.WEEPING;
            for (int i = 0; i <= steps; i++) {
                double f = i / (double) steps;
                x += dx;
                z += dz;
                y += rise * (1.0 - f * 1.7) - (weeping ? 0.18 * f : 0.0);
                double rr = Math.max(0.6, radius * (1 - 0.72 * f));
                ball(x, y, z, rr, Role.BRANCH);
                if (tracking && depth == 0) accessPath.add(new double[] { x, y, z, rr });
                if (depth < 2 && f > 0.3 && f < 0.85 && r.nextInt(100) < 11) {
                    double turn = (0.6 + r.nextDouble() * 0.6) * (r.nextBoolean() ? 1 : -1);
                    branch(x, y, z, theta + turn, length * 0.5, rr * 0.85, rise * 0.8, depth + 1);
                }
                if (leafy() && f > 0.4 && r.nextInt(100) < 7) {
                    clump(x, y + 1, z, 2.5 + r.nextDouble() * 1.5, 1.8 + r.nextDouble());
                }
            }
            if (depth == 0) tips.add(new double[] { x, y, z });
            boolean broken = !leafy() && r.nextInt(100) < 70;
            if (!broken && r.nextDouble() < plan.leafDensity() + 0.05) {
                double size = depth == 0 ? 6.5 + r.nextDouble() * 3.5 : 3.5 + r.nextDouble() * 2.5;
                if (plan.archetype() == Archetype.TOWERING) size *= 0.7;
                clump(x, y + 1, z, size, size * (plan.archetype() == Archetype.SPREADING ? 0.5 : 0.65));
            }
        }

        /** Huge limbs out of the top of the trunk: up steeply, then out nearly level, forking as they go. */
        private void canopyLimbs() {
            int count = 8 + r.nextInt(4);
            canopyReach = Math.min(54.0, height * 0.62 + 12);
            double theta = r.nextDouble() * TAU;
            int accessPick = r.nextInt(count);
            for (int i = 0; i < count; i++) {
                double angle = theta + i * TAU / count + (r.nextDouble() - 0.5) * 0.4;
                int y = Math.max(0, forkY - 3 + r.nextInt(5));
                double length = canopyReach * (0.70 + r.nextDouble() * 0.45);
                double radius = Math.max(1.6, trunkRadius(y) * 0.5);
                if (i == accessPick) {
                    accessPath = new java.util.ArrayList<>();
                    accessTheta = angle;
                    tracking = true;
                }
                canopyBranch(cx[y], y, cz[y], angle, length, radius, 0);
                tracking = false;
            }
        }

        private void canopyBranch(double x, double y, double z, double theta, double length, double radius,
                                  int depth) {
            double dx = Math.cos(theta), dz = Math.sin(theta);
            int steps = Math.max(4, (int) length);
            for (int i = 0; i <= steps; i++) {
                double f = i / (double) steps;
                x += dx;
                z += dz;
                y += f < 0.35 ? 0.75 : 0.10;
                double rr = Math.max(0.8, radius * (1 - 0.7 * f));
                ball(x, y, z, rr, Role.BRANCH);
                if (tracking && depth == 0) accessPath.add(new double[] { x, y, z, rr });
                if (depth < 2 && f > 0.35 && f < 0.8 && r.nextInt(100) < 10) {
                    double turn = (0.5 + r.nextDouble() * 0.5) * (r.nextBoolean() ? 1 : -1);
                    canopyBranch(x, y, z, theta + turn, length * 0.45, rr * 0.8, depth + 1);
                }
            }
            if (depth == 0) tips.add(new double[] { x, y, z });
            if (leafy() && r.nextDouble() < plan.leafDensity()) clump(x, y + 1, z, 5.0, 3.0);
        }

        /** Two flat tiers of leaves, domed, with holes and a ragged edge, and strands hanging from the rim. */
        private void canopyCrown() {
            double centerX = cx[forkY], centerZ = cz[forkY];
            double baseRadius = canopyReach + 6;
            int baseY = forkY + (int) (canopyReach * 0.28) + 4;
            double[][] tiers = { { baseRadius, baseY, 8 }, { baseRadius * 0.62, baseY + 9, 6 } };
            for (double[] tier : tiers) {
                double radius = tier[0];
                int cy = (int) tier[1];
                int domeHeight = (int) tier[2];
                int span = (int) Math.ceil(radius);
                for (int ix = -span; ix <= span; ix++) {
                    for (int iz = -span; iz <= span; iz++) {
                        double f = (ix * ix + iz * iz) / (radius * radius);
                        if (f > 1.0) continue;
                        int top = cy + (int) Math.round((1.0 - f) * domeHeight);
                        int thickness = 3 + (f < 0.4 ? 1 : 0);
                        for (int k = 0; k < thickness; k++) {
                            int roll = r.nextInt(100);
                            if (roll < 12 || (f > 0.6 && roll < 38)) continue;
                            if (plan.leafDensity() < 1.0 && r.nextDouble() > plan.leafDensity() + 0.2) continue;
                            Role role = r.nextDouble() < plan.accentChance() ? Role.ACCENT : Role.LEAF;
                            set(centerX + ix, top - k, centerZ + iz, role);
                        }
                    }
                }
            }
            int strands = leafy() ? 26 + r.nextInt(14) : 3;
            for (int i = 0; i < strands; i++) {
                double angle = r.nextDouble() * TAU;
                double d = baseRadius * (0.5 + r.nextDouble() * 0.45);
                double f = d * d / (baseRadius * baseRadius);
                int y = baseY + (int) Math.round((1.0 - f) * 8) - 3;
                int drop = 4 + r.nextInt(9);
                for (int k = 1; k <= drop; k++) {
                    set(centerX + Math.cos(angle) * d, y - k, centerZ + Math.sin(angle) * d, Role.HANGING);
                }
            }
        }

        private void crown() {
            if (plan.archetype() == Archetype.CANOPY) {
                canopyCrown();
                return;
            }
            if (plan.archetype() == Archetype.SNAG || !leafy()) {
                // a barren tree keeps a few leaf pockets near the top
                if (r.nextDouble() < 0.7) {
                    clump(cx[Math.min(breakY, height)], Math.min(breakY, height) - 3, cz[Math.min(breakY, height)],
                            4 + r.nextDouble() * 2, 3);
                }
                return;
            }
            double topX = cx[height], topZ = cz[height];
            switch (plan.archetype()) {
                case SPREADING -> {
                    clump(topX, height - 6, topZ, 17, 5);
                    clump(topX, height - 1, topZ, 13, 5);
                    clump(topX, height + 4, topZ, 8, 4);
                }
                case TOWERING -> {
                    clump(topX, height - 4, topZ, 8, 11);
                    clump(topX, height + 6, topZ, 5, 6);
                }
                case TWISTED -> {
                    clump(topX, height, topZ, 11, 7);
                    clump(topX + 7, height - 9, topZ - 6, 7, 5);
                    clump(topX - 8, height - 5, topZ + 7, 7, 5);
                }
                default -> {
                    clump(topX, height - 2, topZ, 14, 6);
                    clump(topX, height + 3, topZ, 8, 4);
                }
            }
        }

        /** A blob of leaves with holes in it, and with strands hanging from it on a weeping tree. */
        private void clump(double x, double y, double z, double radiusXZ, double radiusY) {
            double density = plan.leafDensity();
            double erode = 0.30 + (1.0 - density) * 0.45;
            int rx = (int) Math.ceil(radiusXZ), ry = (int) Math.ceil(radiusY);
            boolean hang = plan.archetype() == Archetype.WEEPING;
            for (int ix = -rx; ix <= rx; ix++) {
                for (int iy = -ry; iy <= ry; iy++) {
                    for (int iz = -rx; iz <= rx; iz++) {
                        double d = (ix * ix + iz * iz) / (radiusXZ * radiusXZ) + (iy * iy) / (radiusY * radiusY);
                        if (d > 1.0) continue;
                        if (d > 0.55 && r.nextDouble() < erode) continue;
                        if (density < 1.0 && r.nextDouble() > density + 0.35) continue;
                        Role role = r.nextDouble() < plan.accentChance() ? Role.ACCENT : Role.LEAF;
                        set(x + ix, y + iy, z + iz, role);
                        if (hang && d > 0.7 && iy < 0 && r.nextInt(100) < 6) {
                            int drop = 3 + r.nextInt(12);
                            for (int k = 1; k <= drop; k++) set(x + ix, y + iy - k, z + iz, Role.HANGING);
                        }
                    }
                }
            }
        }

        // *** Things to find in a tree: a hollow with a stair, a treehouse on a limb, a rope bridge ***

        private void extras() {
            boolean hollow = plan.theme() == Theme.SCULK || r.nextInt(100) < 40;
            if (hollow && plan.trunkRadius() >= 5.0) hollowInterior();
            if (accessPath != null && accessPath.size() > 6 && r.nextInt(100) < (plan.archetype() == Archetype.CANOPY ?
                    75 : 35)) {
                treehouse();
            }
            if (tips.size() >= 2 && plan.archetype() != Archetype.SNAG && r.nextInt(100) < 55) ropeBridge();
        }

        private static Role stairRole(double tx, double tz) {
            if (Math.abs(tx) > Math.abs(tz)) return tx > 0 ? Role.STAIR_E : Role.STAIR_W;
            return tz > 0 ? Role.STAIR_S : Role.STAIR_N;
        }

        private static Role ladderRole(int qx, int qz) {
            if (qx != 0) return qx > 0 ? Role.LADDER_E : Role.LADDER_W;
            return qz > 0 ? Role.LADDER_S : Role.LADDER_N;
        }

        /** A room inside the trunk with a door at the foot and a spiral stair up the wall, lit by glowing knots. */
        private void hollowInterior() {
            // the room and its stair are laid out around a fixed centre, so the trunk may not wander off it
            int top = 0;
            for (int y = 1; y < Math.min(breakY - 2, (int) (height * 0.42)); y++) {
                double drift = Math.hypot(cx[y] - cx[1], cz[y] - cz[1]);
                if (drift > 2.0 || Math.min(4.3, trunkRadius(y) - 2.4 - drift * 0.6) < 3.0) break;
                top = y;
            }
            if (top < 10) return;
            int fx = (int) Math.round(cx[1]), fz = (int) Math.round(cz[1]);
            double doorAngle = r.nextInt(4) * Math.PI / 2;
            for (int y = 1; y <= top; y++) {
                double cr = Math.min(4.3, trunkRadius(y) - 2.4 - Math.hypot(cx[y] - cx[1], cz[y] - cz[1]) * 0.6);
                disc(fx, y, fz, cr, Role.AIR);
                if (y % 2 == 0) {
                    double a = y * 0.42;
                    set(fx + Math.cos(a) * (cr + 1.3), y, fz + Math.sin(a) * (cr + 1.3), Role.LIGHT);
                }
            }
            // the door: two wide, three high, from the room out through the wall
            int dirX = (int) Math.round(Math.cos(doorAngle)), dirZ = (int) Math.round(Math.sin(doorAngle));
            int length = (int) Math.ceil(trunkRadius(1)) + 3;
            for (int t = 0; t <= length; t++) {
                for (int w = -1; w <= 0; w++) {
                    for (int y = 1; y <= 3; y++) {
                        set(fx + dirX * t + (dirZ != 0 ? w : 0), y, fz + dirZ * t + (dirX != 0 ? w : 0), Role.AIR);
                    }
                }
            }
            // the stair: one step to each block of the ring around the wall
            double rho = 2.3;
            for (int k = 0; k <= top - 1; k++) {
                double a = k / rho;
                set(fx + Math.cos(a) * rho, 1 + k, fz + Math.sin(a) * rho, stairRole(-Math.sin(a), Math.cos(a)));
            }
            // a landing at the top with a chest and a light
            disc(fx, top - 1, fz, 2.9, Role.PLANK);
            set(fx - 1, top, fz - 1, Role.CHEST);
            set(fx + 1, top, fz + 1, Role.LIGHT);
        }

        /** A little house on the limb, with a deck around it, and a ladder up the trunk to the limb. */
        private void treehouse() {
            double[] spot = accessPath.get(Math.max(3, accessPath.size() * 7 / 10));
            int px = (int) Math.round(spot[0]), pz = (int) Math.round(spot[2]);
            int fy = (int) Math.round(spot[1] + spot[3]) + 1;
            // the side that faces the trunk is the door's
            double toX = cx[Math.min(height, Math.max(0, fy))] - spot[0], toZ = cz[Math.min(height, Math.max(0,
                    fy))] - spot[2];
            int doorX = Math.abs(toX) >= Math.abs(toZ) ? (toX > 0 ? 1 : -1) : 0;
            int doorZ = doorX == 0 ? (toZ > 0 ? 1 : -1) : 0;
            for (int dx = -4; dx <= 4; dx++) {
                for (int dz = -4; dz <= 4; dz++) {
                    int ax = Math.abs(dx), az = Math.abs(dz);
                    set(px + dx, fy, pz + dz, Role.PLANK);
                    if (ax <= 2 && az <= 2) {
                        for (int y = 1; y <= 3; y++) set(px + dx, fy + y, pz + dz, Role.AIR);
                    } else if (ax <= 3 && az <= 3) {
                        for (int y = 1; y <= 3; y++) set(px + dx, fy + y, pz + dz, Role.PLANK);
                    } else {
                        boolean gap = dx == doorX * 4 && dz == doorZ * 4 || (doorX != 0 ? dx == doorX * 4 && az <= 1 :
                                dz == doorZ * 4 && ax <= 1);
                        if (!gap) set(px + dx, fy + 1, pz + dz, Role.FENCE);
                    }
                }
            }
            // door and windows
            for (int y = 1; y <= 2; y++) {
                set(px + doorX * 3, fy + y, pz + doorZ * 3, Role.AIR);
            }
            for (int side = 0; side < 4; side++) {
                int sx = side == 0 ? 3 : side == 1 ? -3 : 0, sz = side == 2 ? 3 : side == 3 ? -3 : 0;
                if (sx == doorX * 3 && sz == doorZ * 3) continue;
                set(px + sx, fy + 2, pz + sz, Role.AIR);
                set(px + sx + (sz != 0 ? 1 : 0), fy + 2, pz + sz + (sx != 0 ? 1 : 0), Role.LIGHT);
            }
            // the roof, in three steps
            for (int dx = -3; dx <= 3; dx++) {
                for (int dz = -3; dz <= 3; dz++) {
                    set(px + dx, fy + 4, pz + dz, Role.PLANK);
                    if (Math.abs(dx) <= 2 && Math.abs(dz) <= 2) set(px + dx, fy + 5, pz + dz, Role.PLANK);
                    if (Math.abs(dx) <= 1 && Math.abs(dz) <= 1) set(px + dx, fy + 6, pz + dz, Role.PLANK);
                }
            }
            set(px - doorX * 2 - (doorZ != 0 ? 1 : 0), fy + 1, pz - doorZ * 2 - (doorX != 0 ? 1 : 0), Role.CHEST);
            ladderUpTrunk(accessPath.get(0));
        }

        /** The cell outside the trunk at a height, on the side the ladder goes up. */
        private int[] ladderCell(int y, int qx, int qz) {
            double radius = trunkRadius(y);
            int t = (int) Math.floor(Math.sqrt(radius * radius + radius * 0.8)) + 1;
            return new int[] { (int) Math.round(cx[y]) + qx * t, (int) Math.round(cz[y]) + qz * t };
        }

        /** A ladder up the outside of the trunk, from the ground to where the limb leaves it. */
        private void ladderUpTrunk(double[] first) {
            int qx = Math.abs(Math.cos(accessTheta)) >= Math.abs(Math.sin(accessTheta)) ?
                    (Math.cos(accessTheta) > 0 ? 1 : -1) : 0;
            int qz = qx == 0 ? (Math.sin(accessTheta) > 0 ? 1 : -1) : 0;
            Role role = ladderRole(qx, qz);
            int top = Math.min(height, (int) Math.round(first[1] + first[3]) + 1);
            for (int y = 1; y <= top; y++) {
                int[] cell = ladderCell(y, qx, qz);
                out.set(cell[0], y, cell[1], role);
                if (y < top) {
                    // where the trunk narrows or leans, the ladder steps over: both cells at this height
                    int[] next = ladderCell(y + 1, qx, qz);
                    for (int x = Math.min(cell[0], next[0]); x <= Math.max(cell[0], next[0]); x++) {
                        out.set(x, y, cell[1], role);
                    }
                    for (int z = Math.min(cell[1], next[1]); z <= Math.max(cell[1], next[1]); z++) {
                        out.set(next[0], y, z, role);
                    }
                }
            }
        }

        /** A bridge of planks with rails, between the ends of two limbs a good way apart and about as high. */
        private void ropeBridge() {
            double[] a = null, b = null;
            double best = Double.MAX_VALUE;
            for (int i = 0; i < tips.size(); i++) {
                for (int j = i + 1; j < tips.size(); j++) {
                    double[] p = tips.get(i), q = tips.get(j);
                    double flat = Math.hypot(p[0] - q[0], p[2] - q[2]);
                    if (flat < 14 || flat > 46 || Math.abs(p[1] - q[1]) > 10) continue;
                    double score = Math.abs(flat - 26) + Math.abs(p[1] - q[1]);
                    if (score < best) {
                        best = score;
                        a = p;
                        b = q;
                    }
                }
            }
            if (a == null) return;
            double length = Math.hypot(b[0] - a[0], b[2] - a[2]);
            int steps = (int) Math.ceil(length * 1.2);
            double sx = -(b[2] - a[2]) / length, sz = (b[0] - a[0]) / length;
            for (int i = 0; i <= steps; i++) {
                double t = i / (double) steps;
                double x = a[0] + (b[0] - a[0]) * t, z = a[2] + (b[2] - a[2]) * t;
                double y = a[1] + (b[1] - a[1]) * t + 1 - Math.sin(Math.PI * t) * 2.5;
                set(x, y, z, Role.PLANK);
                set(x + sx, y + 1, z + sz, Role.FENCE);
                set(x - sx, y + 1, z - sz, Role.FENCE);
                if (i % 9 == 4) {
                    set(x + sx, y + 2, z + sz, Role.LIGHT);
                    set(x - sx, y + 2, z - sz, Role.LIGHT);
                }
            }
        }

        private void disc(double x, int y, double z, double radius, Role role) {
            int span = (int) Math.ceil(radius);
            double limit = radius * radius + radius * 0.8;
            for (int dx = -span; dx <= span; dx++) {
                for (int dz = -span; dz <= span; dz++) {
                    if (dx * dx + dz * dz > limit) continue;
                    Role place = role;
                    if (role == Role.TRUNK && leafy() && r.nextInt(1000) < 4 &&
                            dx * dx + dz * dz > radius * radius * 0.5) {
                        place = Role.ACCENT;
                    }
                    set(x + dx, y, z + dz, place);
                }
            }
        }

        private void ball(double x, double y, double z, double radius, Role role) {
            int span = (int) Math.ceil(radius);
            double limit = radius * radius + 0.5;
            for (int dx = -span; dx <= span; dx++) {
                for (int dy = -span; dy <= span; dy++) {
                    for (int dz = -span; dz <= span; dz++) {
                        if (dx * dx + dy * dy + dz * dz > limit) continue;
                        set(x + dx, y + dy, z + dz, role);
                    }
                }
            }
        }

        private void set(double x, double y, double z, Role role) {
            out.set((int) Math.round(x), (int) Math.round(y), (int) Math.round(z), role);
        }
    }
}
