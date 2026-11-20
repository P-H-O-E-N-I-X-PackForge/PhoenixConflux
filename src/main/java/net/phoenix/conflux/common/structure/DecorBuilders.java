package net.phoenix.conflux.common.structure;

import net.minecraft.core.Direction;
import net.minecraft.world.level.block.AnvilBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.level.block.LadderBlock;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.SkullBlock;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayList;
import java.util.List;

/**
 * How each structure is built. Coordinates are offsets from the structure's origin: x east, z south, y up from the
 * first free block above the ground, so the ground is at -1. Every builder makes the same thing every time it is
 * called for the same seed, which is how a structure reaching over several chunks comes out whole.
 */
public final class DecorBuilders {

    private DecorBuilders() {}

    public static void build(DecorKind kind, DecorPen p) {
        switch (kind) {
            case CINDER_FORGE -> cinderForge(p);
            case BURNT_GROVE -> burntGrove(p);
            case PHOENIX_NEST -> phoenixNest(p);
            case FUMAROLE_FIELD -> fumaroleField(p);
            case ECHO_WELL -> echoWell(p);
            case SUNKEN_LIBRARY -> sunkenLibrary(p);
            case LISTENING_POST -> listeningPost(p);
            case GRAVITY_ARCH -> gravityArch(p);
            case VOIDGLASS_OBSERVATORY -> observatory(p);
            case NULL_GARDEN -> nullGarden(p);
            case DEAD_FACTORY -> deadFactory(p);
            case PYLON_FIELD -> pylonField(p);
            case SILO_BUNKER -> siloBunker(p);
            case SOUL_BRIDGE -> soulBridge(p);
            case SHIFTWARD_GATE -> shiftwardGate(p);
            case BONE_AMPHITHEATRE -> boneAmphitheatre(p);
            case LANDMARK -> landmark(p);
            case MERCHANT_CAMP -> merchantCamp(p);
            case PYRE_COLOSSUS -> MegaBuilders.pyreColossus(p);
            case INVERTED_SPIRE -> MegaBuilders.invertedSpire(p);
            case TUMBLER_VAULT -> MegaBuilders.tumblerVault(p);
            case ASH_TITAN -> GreatBuilders.ashTitan(p);
            case LISTENING_CATHEDRAL -> GreatBuilders.listeningCathedral(p);
            case MYCELIAL_ARCHIVE -> GreatBuilders.mycelialArchive(p);
            case UNLIT_ATLAS -> GreatBuilders.unlitAtlas(p);
            case FOUNDRY_SPINE -> GreatBuilders.foundrySpine(p);
            case MIRROR_CITADEL -> GreatBuilders.mirrorCitadel(p);
            case BREATHING_VAULT -> GreatBuilders.breathingVault(p);
            case CONVERGENCE_GATE -> GreatBuilders.convergenceGate(p);
        }
    }

    // *** Shared bits ***

    private static BlockState campfire(boolean signal) {
        return Blocks.CAMPFIRE.defaultBlockState().setValue(CampfireBlock.LIT, true)
                .setValue(CampfireBlock.SIGNAL_FIRE, signal);
    }

    private static BlockState hangingLantern(BlockState lantern) {
        return lantern.hasProperty(LanternBlock.HANGING) ? lantern.setValue(LanternBlock.HANGING, true) : lantern;
    }

    private static BlockState chain(DecorPen p) {
        return p.axis(Blocks.CHAIN.defaultBlockState(), Direction.Axis.Y);
    }

    /** A crumbled wall around a rectangle: wall to a random height, with gaps. */
    private static void ruinedWall(DecorPen p, int x1, int z1, int x2, int z2, int maxHeight, double gap) {
        for (int x = x1; x <= x2; x++) {
            for (int z = z1; z <= z2; z++) {
                if (x != x1 && x != x2 && z != z1 && z != z2) continue;
                if (p.at(x, 0, z) < gap) continue;
                int height = 1 + (int) (p.at(x, 1, z) * maxHeight);
                for (int y = 0; y < height; y++) {
                    p.set(x, y, z, p.at(x, y, z) < 0.3 ? p.pal.wallAlt : p.pal.wall);
                }
            }
        }
    }

    // *** Phoenix ***

    private static void cinderForge(DecorPen p) {
        DecorPalette pal = p.pal;
        p.carve(-10, 0, -8, 10, 12, 8);
        for (int x = -9; x <= 9; x++) {
            for (int z = -7; z <= 7; z++) {
                p.foot(x, z, -1, pal.floor);
                p.set(x, -1, z, p.at(x, -1, z) < 0.2 ? pal.wallAlt : pal.floor);
            }
        }
        ruinedWall(p, -9, -7, 9, 7, 5, 0.22);
        // the forge itself: a pit of lava in a collar of stone
        p.fill(-2, -1, -2, 2, 0, 2, pal.wall);
        p.fill(-1, 0, -1, 1, 0, 1, pal.liquid);
        p.fill(-1, -1, -1, 1, -1, 1, pal.accent);
        // channels of lava running out of it, with rims
        for (int x = 3; x <= 8; x++) {
            p.set(x, -1, 0, pal.liquid);
            p.set(x, -1, -1, pal.wall);
            p.set(x, -1, 1, pal.wall);
        }
        for (int z = -6; z <= -3; z++) {
            p.set(0, -1, z, pal.liquid);
            p.set(-1, -1, z, pal.wall);
            p.set(1, -1, z, pal.wall);
        }
        // a chimney
        for (int y = 0; y < 10; y++) {
            p.fill(-8, y, 4, -7, y, 5, y == 9 ? pal.accent : pal.pillar);
        }
        p.set(-8, 10, 4, campfire(true));
        // an anvil, and a bench of barrels
        p.set(4, 0, -3, Blocks.ANVIL.defaultBlockState().setValue(AnvilBlock.FACING, Direction.EAST));
        p.set(5, 0, 4, Blocks.BARREL.defaultBlockState());
        p.set(6, 0, 4, Blocks.BARREL.defaultBlockState());
        p.chest(6, 0, -5, Direction.WEST);
        for (int i = 0; i < 14; i++) {
            int x = -8 + p.rnd.nextInt(17);
            int z = -6 + p.rnd.nextInt(13);
            p.setFree(x, 0, z, pal.accent);
        }
        p.set(0, 5, 0, hangingLantern(pal.light));
        p.line(0, 9, 0, 0, 6, 0, chain(p));
    }

    private static void burntGrove(DecorPen p) {
        DecorPalette pal = p.pal;
        p.carve(-14, 0, -14, 14, 11, 14);
        for (int x = -13; x <= 13; x++) {
            for (int z = -13; z <= 13; z++) {
                if (x * x + z * z > 13 * 13) continue;
                BlockState ground = p.get(x, -1, z);
                if (!ground.isAir() && p.at(x, -1, z) < 0.4) p.set(x, -1, z, pal.dark);
            }
        }
        for (int i = 0; i < 16; i++) {
            double angle = p.rnd.nextDouble() * Math.PI * 2;
            double d = 3 + p.rnd.nextDouble() * 10;
            int x = (int) Math.round(Math.cos(angle) * d), z = (int) Math.round(Math.sin(angle) * d);
            int height = 2 + p.rnd.nextInt(5);
            for (int y = 0; y < height; y++) p.set(x, y, z, pal.log);
            if (height >= 4 && p.rnd.nextBoolean()) {
                Direction dir = Direction.Plane.HORIZONTAL.getRandomDirection(net.minecraft.util.RandomSource
                        .create(p.hash(x, 7, z)));
                p.set(x + dir.getStepX(), height - 2, z + dir.getStepZ(), p.axis(pal.log, dir.getAxis()));
            }
        }
        for (int i = 0; i < 6; i++) {
            double angle = p.rnd.nextDouble() * Math.PI * 2;
            double d = 3 + p.rnd.nextDouble() * 9;
            int x = (int) Math.round(Math.cos(angle) * d), z = (int) Math.round(Math.sin(angle) * d);
            int length = 4 + p.rnd.nextInt(6);
            boolean alongX = p.rnd.nextBoolean();
            for (int k = 0; k < length; k++) {
                p.set(alongX ? x + k : x, 0, alongX ? z : z + k, p.axis(pal.log, alongX ? Direction.Axis.X :
                        Direction.Axis.Z));
            }
        }
        for (int i = 0; i < 3; i++) {
            int x = -6 + p.rnd.nextInt(13), z = -6 + p.rnd.nextInt(13);
            p.set(x, 0, z, campfire(false));
        }
        p.set(0, 0, 0, pal.accent);
        p.chest(1, 0, 1, Direction.NORTH);
    }

    private static void phoenixNest(DecorPen p) {
        DecorPalette pal = p.pal;
        int cy = 7;
        p.carve(-14, 0, -14, 14, 16, 14);
        // the bowl: a shell of logs around a hollow, open at the top
        for (int x = -10; x <= 10; x++) {
            for (int y = -3; y <= cy + 2; y++) {
                for (int z = -10; z <= 10; z++) {
                    double d = Math.sqrt(x * x + (y - cy) * (y - cy) + z * z);
                    if (d > 7.2 && d <= 9.2 && y <= cy + 2 && p.at(x, y, z) > 0.12) {
                        p.set(x, y, z, p.axis(pal.log, p.at(x, y, z) < 0.5 ? Direction.Axis.X : Direction.Axis.Z));
                    } else if (d <= 7.2 && y <= cy + 2) {
                        p.air(x, y, z);
                    }
                }
            }
        }
        // straw and embers on the floor of the bowl
        for (int x = -6; x <= 6; x++) {
            for (int z = -6; z <= 6; z++) {
                if (x * x + z * z > 36) continue;
                p.set(x, -1, z, p.at(x, 0, z) < 0.18 ? pal.accent : Blocks.HAY_BLOCK.defaultBlockState());
            }
        }
        // twigs sticking out of the rim
        for (int i = 0; i < 14; i++) {
            double angle = p.rnd.nextDouble() * Math.PI * 2;
            int x1 = (int) Math.round(Math.cos(angle) * 9), z1 = (int) Math.round(Math.sin(angle) * 9);
            int x2 = (int) Math.round(Math.cos(angle) * (13 + p.rnd.nextInt(2))), z2 = (int) Math.round(
                    Math.sin(angle) * (13 + p.rnd.nextInt(2)));
            p.line(x1, cy, z1, x2, cy + 3 + p.rnd.nextInt(5), z2, pal.log);
        }
        // the egg
        p.sphere(0, 2, 0, 2.2, 3.2, 2.2, Blocks.OCHRE_FROGLIGHT.defaultBlockState());
        p.sphere(0, 2, 0, 1.0, 1.6, 1.0, pal.glow);
        p.chest(4, 0, -4, Direction.SOUTH);
        p.chest(-4, 0, 3, Direction.EAST);
    }

    private static void fumaroleField(DecorPen p) {
        DecorPalette pal = p.pal;
        p.carve(-17, 0, -17, 17, 9, 17);
        List<int[]> vents = new ArrayList<>();
        for (int tries = 0; tries < 60 && vents.size() < 9; tries++) {
            double angle = p.rnd.nextDouble() * Math.PI * 2;
            double d = 2 + p.rnd.nextDouble() * 13;
            int x = (int) Math.round(Math.cos(angle) * d), z = (int) Math.round(Math.sin(angle) * d);
            boolean near = false;
            for (int[] v : vents) if (Math.abs(v[0] - x) + Math.abs(v[1] - z) < 7) near = true;
            if (!near) vents.add(new int[] { x, z, 2 + p.rnd.nextInt(3) });
        }
        for (int[] v : vents) {
            int h = v[2];
            for (int y = 0; y <= h; y++) {
                double r = 3.0 - y * (3.0 / (h + 1));
                p.disc(v[0], y, v[1], r, y == 0 ? pal.dark : pal.pillar);
                p.foot(v[0], v[1], y - 1, pal.dark);
            }
            p.set(v[0], h - 1, v[1], pal.accent);
            p.set(v[0], h, v[1], Blocks.HAY_BLOCK.defaultBlockState());
            p.set(v[0], h + 1, v[1], campfire(true));
        }
        for (int i = 0; i < 4; i++) {
            double angle = p.rnd.nextDouble() * Math.PI * 2;
            int length = 5 + p.rnd.nextInt(4);
            int x = 0, z = 0;
            for (int k = 0; k < length; k++) {
                x += (int) Math.round(Math.cos(angle) * 1);
                z += (int) Math.round(Math.sin(angle) * 1);
                p.set(x, -1, z, pal.accent);
            }
        }
        for (int i = 0; i < 2; i++) {
            int x = -12 + p.rnd.nextInt(25), z = -12 + p.rnd.nextInt(25);
            p.disc(x, -2, z, 2.2, pal.liquid);
            p.ring(x, -1, z, 3.0, pal.dark);
        }
    }

    // *** Sculk ***

    private static void echoWell(DecorPen p) {
        DecorPalette pal = p.pal;
        p.carve(-6, 0, -6, 6, 8, 6);
        p.ring(0, 0, 0, 4, pal.wall);
        p.ring(0, 1, 0, 4, pal.wallAlt);
        p.ring(0, 0, 0, 5, pal.dark);
        // the shaft
        for (int y = -28; y <= -1; y++) {
            p.disc(0, y, 0, 3, Blocks.AIR.defaultBlockState());
            p.ring(0, y, 0, 4, p.at(4, y, 0) < 0.25 ? pal.accent : pal.wall);
        }
        // a ledge spiralling down the wall, with sensors on it
        int cells = 80;
        for (int k = 0; k < cells; k++) {
            double angle = k * 0.34;
            int x = (int) Math.round(Math.cos(angle) * 3);
            int z = (int) Math.round(Math.sin(angle) * 3);
            int y = -2 - k / 3;
            p.set(x, y, z, pal.wallAlt);
            if (k % 6 == 3) p.set(x, y + 1, z, Blocks.SCULK_SENSOR.defaultBlockState());
            if (k % 9 == 0) p.set(x, y + 2, z, hangingLantern(pal.light));
        }
        // the vault at the bottom
        p.carve(-5, -34, -5, 5, -29, 5);
        p.fill(-6, -35, -6, 6, -35, 6, pal.floor);
        for (int y = -34; y <= -28; y++) p.ring(0, y, 0, 6, pal.wall);
        p.disc(0, -35, 0, 6, pal.floor);
        p.fill(-1, -34, -1, 1, -34, 1, pal.accent);
        p.chest(0, -33, 0, Direction.NORTH);
        p.set(3, -34, 3, Blocks.SCULK_SHRIEKER.defaultBlockState());
        p.set(-3, -34, -3, Blocks.SCULK_CATALYST.defaultBlockState());
        for (int[] c : new int[][] { { 4, 4 }, { -4, 4 }, { 4, -4 }, { -4, -4 } }) {
            p.set(c[0], -30, c[1], hangingLantern(pal.light));
        }
    }

    private static void sunkenLibrary(DecorPen p) {
        DecorPalette pal = p.pal;
        p.carve(-13, -6, -8, 13, 10, 8);
        p.fill(-10, -6, -7, 10, -6, 7, pal.floor);
        p.fill(-9, -5, -6, 9, -4, 6, pal.liquid);
        // outer wall
        for (int y = -6; y <= 5; y++) {
            for (int x = -10; x <= 10; x++) {
                for (int z = -7; z <= 7; z++) {
                    if (Math.abs(x) != 10 && Math.abs(z) != 7) continue;
                    if (y > 2 && p.at(x, y, z) < 0.35) continue;
                    p.set(x, y, z, p.at(x, y, z) < 0.25 ? pal.wallAlt : pal.wall);
                }
            }
        }
        // a walkway down the middle, shelves along the walls, pillars either side
        p.fill(-9, -4, -1, 9, -4, 1, pal.floor);
        for (int x = -9; x <= 9; x++) {
            for (int y = -3; y <= 3; y++) {
                if (p.at(x, y, 6) > 0.18) p.set(x, y, 6, Blocks.BOOKSHELF.defaultBlockState());
                if (p.at(x, y, -6) > 0.18) p.set(x, y, -6, Blocks.BOOKSHELF.defaultBlockState());
            }
            if (x % 3 == 0) {
                p.set(x, -3, -2, Blocks.LECTERN.defaultBlockState());
                p.set(x, -3, 2, Blocks.LECTERN.defaultBlockState());
            }
        }
        for (int x : new int[] { -8, -4, 4, 8 }) {
            for (int z : new int[] { -3, 3 }) p.fill(x, -5, z, x, 6, z, pal.pillar);
        }
        // a roof that has mostly fallen in
        for (int x = -10; x <= 10; x++) {
            for (int z = -7; z <= 7; z++) {
                if (p.at(x, 9, z) > 0.45) p.set(x, 6, z, pal.slab);
            }
        }
        for (int x : new int[] { -6, 0, 6 }) {
            p.line(x, 6, 0, x, 3, 0, chain(p));
            p.set(x, 2, 0, hangingLantern(pal.light));
        }
        p.chest(9, -3, 0, Direction.WEST);
        // the way in: stairs down the west end
        for (int k = 0; k <= 5; k++) {
            p.carve(-11 - k, -k - 1, -1, -11 - k, 3, 1);
            p.fill(-11 - k, -k - 2, -1, -11 - k, -k - 2, 1, pal.stair(Direction.EAST));
        }
        p.carve(-10, -4, -1, -10, -2, 1);
    }

    private static void listeningPost(DecorPen p) {
        DecorPalette pal = p.pal;
        p.carve(-13, 0, -13, 13, 17, 13);
        for (int i = 0; i < 8; i++) {
            double angle = i * Math.PI / 4;
            int x = (int) Math.round(Math.cos(angle) * 10), z = (int) Math.round(Math.sin(angle) * 10);
            int h = 7 + (int) (p.at(x, 2, z) * 5);
            for (int y = 0; y < h; y++) p.set(x, y, z, p.at(x, y, z) < 0.25 ? pal.wallAlt : pal.wall);
            p.foot(x, z, -1, pal.wall);
            p.set(x, h, z, Blocks.CALIBRATED_SCULK_SENSOR.defaultBlockState());
            // a vein of sculk across the ground to the middle
            for (int k = 3; k < 10; k++) {
                int vx = (int) Math.round(Math.cos(angle) * k), vz = (int) Math.round(Math.sin(angle) * k);
                if (!p.get(vx, -1, vz).isAir()) p.set(vx, -1, vz, pal.accent);
            }
        }
        p.disc(0, 0, 0, 3, pal.floor);
        p.fill(0, 1, 0, 0, 3, 0, pal.pillar);
        p.set(0, 4, 0, Blocks.BELL.defaultBlockState());
        p.set(0, 5, 0, Blocks.SCULK_SHRIEKER.defaultBlockState());
        p.chest(2, 1, 0, Direction.WEST);
    }

    // *** Void ***

    private static void gravityArch(DecorPen p) {
        DecorPalette pal = p.pal;
        p.carve(-16, 0, -16, 16, 42, 16);
        // two arches crossing at right angles, the taller one wider
        for (int arch = 0; arch < 2; arch++) {
            double span = arch == 0 ? 13 : 9;
            double height = arch == 0 ? 32 : 22;
            int lastX = Integer.MIN_VALUE, lastY = 0;
            for (int i = 0; i <= 120; i++) {
                double t = Math.PI * i / 120.0;
                double x = Math.cos(t) * span, y = Math.sin(t) * height;
                int ix = (int) Math.round(x), iy = (int) Math.round(y);
                if (ix == lastX && iy == lastY) continue;
                lastX = ix;
                lastY = iy;
                double r = 1.6 + (1.0 - Math.sin(t)) * 0.9;
                for (int dx = -2; dx <= 2; dx++) {
                    for (int dy = -2; dy <= 2; dy++) {
                        for (int dz = -2; dz <= 2; dz++) {
                            if (dx * dx + dy * dy + dz * dz > r * r) continue;
                            int px = arch == 0 ? ix + dx : dz;
                            int pz = arch == 0 ? dz : ix + dx;
                            p.set(px, iy + dy, pz, p.at(px, iy + dy, pz) < 0.35 ? pal.glow : pal.dark);
                        }
                    }
                }
                if (i % 12 == 6) {
                    int px = arch == 0 ? (int) Math.round(Math.cos(t) * (span - 3)) : 0;
                    int pz = arch == 0 ? 0 : (int) Math.round(Math.cos(t) * (span - 3));
                    p.set(px, (int) Math.round(Math.sin(t) * (height - 3)), pz, pal.light);
                }
            }
            for (int s : new int[] { -1, 1 }) {
                int fx = arch == 0 ? (int) (s * span) : 0, fz = arch == 0 ? 0 : (int) (s * span);
                for (int dx = -2; dx <= 2; dx++) {
                    for (int dz = -2; dz <= 2; dz++) p.foot(fx + dx, fz + dz, 0, pal.dark);
                }
            }
        }
        // shards that hang in the air around the crown
        for (int i = 0; i < 9; i++) {
            double angle = p.rnd.nextDouble() * Math.PI * 2;
            double d = 3 + p.rnd.nextDouble() * 9;
            int y = 20 + p.rnd.nextInt(18);
            p.sphere(Math.cos(angle) * d, y, Math.sin(angle) * d, 1.0 + p.rnd.nextInt(2), 1.6 + p.rnd.nextInt(2),
                    1.0 + p.rnd.nextInt(2), pal.accent);
        }
        p.disc(0, -1, 0, 4, pal.pillar);
        p.ring(0, 0, 0, 4, pal.dark);
        p.chest(0, 0, 0, Direction.SOUTH);
    }

    private static void observatory(DecorPen p) {
        DecorPalette pal = p.pal;
        p.carve(-10, 0, -10, 10, 24, 10);
        for (int y = 0; y <= 7; y++) {
            p.ring(0, y, 0, 8, y % 4 == 0 ? pal.wallAlt : pal.wall);
            p.ring(0, y, 0, 7, y % 4 == 0 ? pal.wallAlt : pal.wall);
        }
        for (int x = -8; x <= 8; x++) {
            for (int z = -8; z <= 8; z++) if (x * x + z * z <= 64) p.foot(x, z, -1, pal.wall);
        }
        p.disc(0, 0, 0, 6, pal.floor);
        // the dome: ribs of stone between panes of glass, with an opening at the top
        for (int x = -9; x <= 9; x++) {
            for (int y = 8; y <= 16; y++) {
                for (int z = -9; z <= 9; z++) {
                    double d = Math.sqrt(x * x + (y - 8) * (y - 8) + z * z);
                    if (d > 7.0 && d <= 8.4 && y >= 8) {
                        if (y >= 15 && x * x + z * z < 10) continue;
                        boolean rib = (Math.abs(x) % 4 == 0) || (Math.abs(z) % 4 == 0);
                        p.set(x, y, z, rib ? pal.pillar : pal.glass);
                    }
                }
            }
        }
        // a doorway on the south side
        p.carve(-1, 1, 6, 1, 3, 9);
        for (int k = 0; k < 3; k++) p.set(0, 0, 9 + k, pal.stair(Direction.NORTH));
        // the lens: a ring of glass held up on a column
        p.fill(0, 1, 0, 0, 3, 0, pal.pillar);
        for (int i = 0; i < 24; i++) {
            double t = Math.PI * 2 * i / 24;
            p.set((int) Math.round(Math.cos(t) * 3), 7 + (int) Math.round(Math.sin(t) * 3), 0, pal.glow);
        }
        p.fill(-2, 5, 0, 2, 9, 0, pal.glass);
        // and the telescope, aimed out of the opening
        p.line(2, 4, 2, 5, 11, 2, pal.pillar);
        p.chest(-5, 1, 0, Direction.EAST);
        p.set(5, 1, 0, Blocks.LECTERN.defaultBlockState());
    }

    private static void nullGarden(DecorPen p) {
        DecorPalette pal = p.pal;
        p.carve(-16, 0, -16, 16, 26, 16);
        int plateY = 16;
        p.disc(0, plateY, 0, 11, pal.wall);
        p.disc(0, plateY + 1, 0, 10, pal.wallAlt);
        p.disc(0, plateY - 1, 0, 8, pal.wall);
        p.disc(0, plateY - 2, 0, 5, pal.wall);
        // trees that grow down out of it, their roots in the air above
        for (int i = 0; i < 8; i++) {
            double angle = i * Math.PI / 4 + p.rnd.nextDouble() * 0.5;
            double d = 3 + p.rnd.nextDouble() * 6;
            int x = (int) Math.round(Math.cos(angle) * d), z = (int) Math.round(Math.sin(angle) * d);
            int bottom = plateY - 6 - p.rnd.nextInt(6);
            for (int y = bottom; y < plateY; y++) p.set(x, y, z, pal.log);
            p.sphere(x, bottom - 1, z, 3, 2.5, 3, pal.accent.getBlock() == Blocks.AMETHYST_BLOCK ?
                    Blocks.AZALEA_LEAVES.defaultBlockState() : pal.accent);
            p.sphere(x, bottom - 1, z, 2, 1.5, 2, pal.glow);
            // the roots, climbing out of the top
            for (int k = 0; k < 3; k++) {
                double rootAngle = p.rnd.nextDouble() * Math.PI * 2;
                p.line(x, plateY + 1, z, x + (int) Math.round(Math.cos(rootAngle) * 4),
                        plateY + 3 + p.rnd.nextInt(4), z + (int) Math.round(Math.sin(rootAngle) * 4), pal.log);
            }
        }
        // stepping stones climbing to it
        for (int k = 0; k < 9; k++) {
            double angle = k * 0.8;
            int x = (int) Math.round(Math.cos(angle) * 8), z = (int) Math.round(Math.sin(angle) * 8);
            p.disc(x, 1 + k * 2, z, 1.6, pal.wallAlt);
        }
        p.disc(0, -1, 0, 3, pal.pillar);
        p.ring(0, 0, 0, 3, pal.glow);
        p.chest(0, plateY + 2, 0, Direction.SOUTH);
    }

    // *** Sealed A ***

    private static void deadFactory(DecorPen p) {
        DecorPalette pal = p.pal;
        p.carve(-13, 0, -8, 13, 16, 8);
        for (int x = -12; x <= 12; x++) {
            for (int z = -7; z <= 7; z++) {
                p.foot(x, z, -1, pal.floor);
                p.set(x, -1, z, pal.floor);
            }
        }
        for (int x = -12; x <= 12; x++) {
            for (int z = -7; z <= 7; z++) {
                if (Math.abs(x) != 12 && Math.abs(z) != 7) continue;
                int height = 4 + (int) (p.at(x, 3, z) * 6);
                if (p.at(x, 0, z) < 0.2) continue;
                for (int y = 0; y < height; y++) {
                    if (y > 1 && y < 5 && Math.abs(z) == 7 && x % 4 != 0) p.set(x, y, z, pal.glass);
                    else p.set(x, y, z, p.at(x, y, z) < 0.3 ? pal.wallAlt : pal.wall);
                }
            }
        }
        // two production lines: track, and a machine every few blocks
        for (int z : new int[] { -3, 3 }) {
            for (int x = -10; x <= 10; x++) p.set(x, 0, z, Blocks.RAIL.defaultBlockState());
            for (int x = -8; x <= 8; x += 6) {
                p.fill(x, 0, z - 1, x + 2, 1, z + 1, pal.pillar);
                p.set(x + 1, 2, z, pal.accent);
                p.set(x + 1, 3, z, Blocks.LIGHTNING_ROD.defaultBlockState());
            }
        }
        // a fuse box on the north wall
        p.fill(-2, 1, -6, 2, 3, -6, pal.wallAlt);
        for (int x = -1; x <= 1; x++) for (int y = 1; y <= 3; y++) p.set(x, y, -5, pal.glow);
        p.set(-2, 0, -5, Blocks.LEVER.defaultBlockState());
        p.set(0, 0, -5, Blocks.LEVER.defaultBlockState());
        p.set(2, 0, -5, Blocks.LEVER.defaultBlockState());
        // stacks
        for (int[] s : new int[][] { { -10, 5 }, { 10, 5 } }) {
            for (int y = 0; y < 15; y++) p.fill(s[0], y, s[1], s[0] + 1, y, s[1] + 1, pal.pillar);
        }
        // the office at the back
        p.fill(8, 0, -7, 12, 0, -3, pal.wallAlt);
        p.chest(11, 1, -6, Direction.WEST);
        p.set(9, 5, 0, hangingLantern(pal.light));
        p.line(9, 9, 0, 9, 6, 0, chain(p));
    }

    private static void pylonField(DecorPen p) {
        DecorPalette pal = p.pal;
        p.carve(-18, 0, -18, 18, 26, 18);
        for (int gx = -2; gx <= 2; gx++) {
            for (int gz = -2; gz <= 2; gz++) {
                int x = gx * 7, z = gz * 7;
                if (p.at(x, 0, z) < 0.22) continue;
                boolean broken = p.at(x, 1, z) < 0.3;
                int height = broken ? 4 + (int) (p.at(x, 2, z) * 8) : 18 + (int) (p.at(x, 2, z) * 6);
                p.fill(x - 1, 0, z - 1, x + 1, 0, z + 1, pal.pillar);
                for (int y = 1; y <= height; y++) {
                    int leg = y < height / 2 ? 1 : 0;
                    for (int dx : new int[] { -leg, leg }) {
                        for (int dz : new int[] { -leg, leg }) p.set(x + dx, y, z + dz, pal.fence);
                    }
                    if (y % 5 == 0) p.fill(x - 1, y, z, x + 1, y, z, pal.pillar);
                }
                if (!broken) {
                    p.set(x, height + 1, z, Blocks.LIGHTNING_ROD.defaultBlockState());
                    p.fill(x - 3, height - 3, z, x + 3, height - 3, z, pal.accent);
                } else {
                    p.line(x, height, z, x + 5, 0, z + 2, pal.pillar);
                }
                p.foot(x, z, -1, pal.dark);
            }
        }
        // cables hung between neighbours
        for (int gx = -2; gx <= 1; gx++) {
            for (int gz = -2; gz <= 2; gz++) {
                int x = gx * 7, z = gz * 7;
                if (p.at(x, 0, z) < 0.22 || p.at(x + 7, 0, z) < 0.22) continue;
                if (p.at(x, 1, z) < 0.3 || p.at(x + 7, 1, z) < 0.3) continue;
                int y = 16 + (int) (p.at(x, 2, z) * 6) - 3;
                p.line(x + 3, y, z, x + 4, y - 1, z, chain(p).setValue(RotatedPillarBlock.AXIS, Direction.Axis.X));
                p.line(x + 4, y - 1, z, x + 7 - 3, y, z, chain(p).setValue(RotatedPillarBlock.AXIS, Direction.Axis.X));
            }
        }
        p.chest(0, 1, 2, Direction.NORTH);
    }

    private static void siloBunker(DecorPen p) {
        DecorPalette pal = p.pal;
        p.carve(-9, 0, -9, 9, 8, 9);
        // a low mound with the hatch in the top
        for (int y = 0; y <= 3; y++) {
            p.disc(0, y, 0, 5.5 - y * 1.3, y % 2 == 0 ? pal.wall : pal.wallAlt);
        }
        for (int x = -5; x <= 5; x++) for (int z = -5; z <= 5; z++) if (x * x + z * z <= 30) p.foot(x, z, -1, pal.wall);
        p.set(0, 3, 0, Blocks.IRON_TRAPDOOR.defaultBlockState());
        for (int y = 2; y >= -17; y--) p.air(0, y, 0);
        for (int y = 2; y >= -17; y--) {
            p.set(1, y, 0, pal.pillar);
            p.set(0, y, 0, Blocks.LADDER.defaultBlockState().setValue(LadderBlock.FACING, Direction.WEST));
        }
        // the store at the bottom
        p.carve(-7, -22, -4, 7, -17, 4);
        p.fill(-8, -23, -5, 8, -23, 5, pal.floor);
        p.fill(-8, -16, -5, 8, -16, 5, pal.wall);
        for (int y = -22; y <= -17; y++) {
            for (int x = -8; x <= 8; x++) {
                for (int z = -5; z <= 5; z++) if (Math.abs(x) == 8 || Math.abs(z) == 5) p.set(x, y, z, pal.wall);
            }
        }
        p.set(0, -17, 0, Blocks.LADDER.defaultBlockState().setValue(LadderBlock.FACING, Direction.WEST));
        p.set(0, -18, 0, Blocks.LADDER.defaultBlockState().setValue(LadderBlock.FACING, Direction.WEST));
        for (int x = -7; x <= 7; x += 2) {
            p.set(x, -22, -4, Blocks.BARREL.defaultBlockState());
            p.set(x, -21, -4, Blocks.BARREL.defaultBlockState());
        }
        for (int x = -6; x <= 6; x += 4) p.set(x, -17, 3, pal.glow);
        p.chest(-6, -22, 3, Direction.NORTH);
        p.chest(0, -22, 3, Direction.NORTH);
        p.chest(6, -22, 3, Direction.NORTH);
        p.fill(-7, -22, 0, -7, -22, 0, pal.fence);
    }

    // *** Sealed B ***

    private static void soulBridge(DecorPen p) {
        DecorPalette pal = p.pal;
        // a ravine, jagged at its edges, with a path cleared along it for the bridge
        for (int x = -26; x <= 26; x++) {
            int width = 3 + (int) (p.at(x, 0, 0) * 3);
            for (int z = -8; z <= 8; z++) {
                int edge = Math.abs(z);
                p.carve(x, 0, z, x, 14, z);
                if (edge <= width) {
                    p.carve(x, -14, z, x, -1, z);
                    p.set(x, -15, z, p.at(x, -15, z) < 0.5 ? pal.accent : pal.dark);
                    if (p.at(x, -14, z) < 0.04) p.set(x, -14, z, Blocks.SOUL_FIRE.defaultBlockState());
                }
            }
        }
        // the deck, three wide, with rails and lanterns
        for (int x = -26; x <= 26; x++) {
            for (int z = -1; z <= 1; z++) {
                p.foot(x, z, -1, pal.plank);
                p.set(x, -1, z, pal.plank);
            }
            for (int z : new int[] { -2, 2 }) {
                p.set(x, 0, z, pal.fence);
                if (x % 6 == 0) {
                    p.set(x, 1, z, pal.fence);
                    p.set(x, 2, z, pal.light);
                }
            }
            if (x % 8 == 0) p.line(x, -2, 0, x, -9, 0, chain(p));
        }
        // a platform in the middle with a fire, and a cache
        for (int x = -4; x <= 4; x++) {
            for (int z = -4; z <= 4; z++) if (Math.abs(x) + Math.abs(z) <= 6) p.set(x, -1, z, pal.floor);
        }
        p.set(0, 0, 0, Blocks.SOUL_CAMPFIRE.defaultBlockState());
        p.chest(3, 0, 3, Direction.WEST);
        // towers at the two ends
        for (int sx : new int[] { -24, 24 }) {
            for (int y = -1; y <= 9; y++) {
                for (int dx = 0; dx <= 2; dx++) for (int dz = -1; dz <= 1; dz++) p.set(sx + dx - 1, y, dz + 4, pal.wall);
            }
            p.set(sx, 10, 4, pal.light);
        }
    }

    private static void shiftwardGate(DecorPen p) {
        DecorPalette pal = p.pal;
        p.carve(-8, 0, -5, 8, 16, 5);
        for (int step = 0; step < 3; step++) {
            for (int x = -6 + step; x <= 6 - step; x++) {
                for (int z = -3 + step; z <= 3 - step; z++) {
                    p.foot(x, z, step - 1, pal.floor);
                    p.set(x, step - 1, z, pal.floor);
                }
            }
        }
        // two pillars and a lintel, chipped
        for (int side : new int[] { -4, 4 }) {
            for (int y = 2; y <= 12; y++) {
                for (int dx = -1; dx <= 1; dx++) {
                    for (int dz = -1; dz <= 1; dz++) {
                        if (p.at(side + dx, y, dz) < 0.08 && y > 7) continue;
                        p.set(side + dx, y, dz, y % 4 == 0 ? pal.pillar : pal.wall);
                    }
                }
            }
        }
        for (int x = -5; x <= 5; x++) {
            for (int y = 12; y <= 13; y++) {
                for (int z = -1; z <= 1; z++) if (p.at(x, y, z) > 0.1) p.set(x, y, z, pal.wallAlt);
            }
        }
        // the dark mirror in the frame, with holes
        for (int x = -2; x <= 2; x++) {
            for (int y = 2; y <= 11; y++) if (p.at(x, y, 0) > 0.12) p.set(x, y, 0, pal.glass);
        }
        p.set(-3, 2, -2, pal.light);
        p.set(3, 2, -2, pal.light);
        for (int i = 0; i < 8; i++) {
            p.setFree(-6 + p.rnd.nextInt(13), 4 + p.rnd.nextInt(10), -3 + p.rnd.nextInt(2) * 6, pal.accent);
        }
        p.chest(5, 2, 3, Direction.NORTH);
    }

    private static void boneAmphitheatre(DecorPen p) {
        DecorPalette pal = p.pal;
        p.carve(-15, 0, -15, 15, 10, 15);
        Block bone = Blocks.BONE_BLOCK;
        // the seating: tiers of bone in an arc around the stage, facing it
        for (int tier = 0; tier < 6; tier++) {
            double radius = 7 + tier * 1.8;
            for (int deg = 100; deg <= 260; deg += 2) {
                double t = Math.toRadians(deg);
                int x = (int) Math.round(Math.cos(t) * radius), z = (int) Math.round(Math.sin(t) * radius);
                p.foot(x, z, tier - 1, bone.defaultBlockState());
                p.set(x, tier, z, p.at(x, tier, z) < 0.12 ? pal.wallAlt : bone.defaultBlockState());
            }
        }
        // the stage and its fire
        p.disc(0, -1, 0, 5.5, pal.floor);
        p.ring(0, -1, 0, 5, pal.wallAlt);
        p.set(0, 0, 0, Blocks.SOUL_CAMPFIRE.defaultBlockState());
        for (int i = 0; i < 8; i++) {
            double t = i * Math.PI / 4;
            int x = (int) Math.round(Math.cos(t) * 4), z = (int) Math.round(Math.sin(t) * 4);
            p.set(x, 0, z, pal.fence);
            p.set(x, 1, z, pal.light);
        }
        // a wall of bone behind it, topped with skulls
        for (int deg = -60; deg <= 60; deg += 6) {
            double t = Math.toRadians(deg);
            int x = (int) Math.round(Math.cos(t) * 11), z = (int) Math.round(Math.sin(t) * 11);
            int h = 5 + (int) (p.at(x, 1, z) * 3);
            for (int y = 0; y < h; y++) p.set(x, y, z, bone.defaultBlockState());
            p.foot(x, z, -1, bone.defaultBlockState());
            p.set(x, h, z, Blocks.SKELETON_SKULL.defaultBlockState().setValue(SkullBlock.ROTATION,
                    4 + (int) (p.at(x, 2, z) * 8)));
        }
        p.chest(9, 0, 3, Direction.WEST);
    }

    // *** In every discipline ***

    private static void landmark(DecorPen p) {
        DecorPalette pal = p.pal;
        p.carve(-7, 0, -7, 7, 44, 7);
        for (int step = 0; step < 3; step++) {
            int half = 5 - step;
            for (int x = -half; x <= half; x++) {
                for (int z = -half; z <= half; z++) {
                    p.foot(x, z, step - 1, pal.wall);
                    p.set(x, step - 1, z, step == 2 ? pal.wallAlt : pal.wall);
                }
            }
        }
        int height = 34 + (int) (p.rnd.nextDouble() * 8);
        for (int y = 2; y <= height; y++) {
            double t = (y - 2) / (double) height;
            int half = t < 0.7 ? 2 : 1;
            for (int x = -half; x <= half; x++) {
                for (int z = -half; z <= half; z++) {
                    boolean edge = Math.abs(x) == half && Math.abs(z) == half;
                    BlockState state = y % 7 == 0 ? pal.glow : edge ? pal.pillar : pal.wall;
                    // the top is broken
                    if (t > 0.85 && p.at(x, y, z) < (t - 0.85) * 4) continue;
                    p.set(x, y, z, state);
                }
            }
        }
        for (int i = 0; i < 5; i++) {
            double angle = p.rnd.nextDouble() * Math.PI * 2;
            double d = 3 + p.rnd.nextDouble() * 2;
            p.sphere(Math.cos(angle) * d, height - 6 + p.rnd.nextInt(10), Math.sin(angle) * d, 1, 1.5, 1, pal.accent);
        }
        for (int[] c : new int[][] { { 5, 5 }, { -5, 5 }, { 5, -5 }, { -5, -5 } }) {
            for (int y = 0; y < 2 + p.rnd.nextInt(3); y++) p.set(c[0], y, c[1], pal.wallAlt);
        }
    }

    private static void merchantCamp(DecorPen p) {
        DecorPalette pal = p.pal;
        p.carve(-8, 0, -8, 8, 7, 8);
        for (int x = -8; x <= 8; x++) {
            for (int z = -8; z <= 8; z++) if (x * x + z * z <= 66) p.foot(x, z, -1, pal.dark);
        }
        p.set(0, 0, 0, campfire(false));
        for (int i = 0; i < 4; i++) {
            double t = i * Math.PI / 2 + 0.4;
            p.set((int) Math.round(Math.cos(t) * 2), 0, (int) Math.round(Math.sin(t) * 2), pal.log);
        }
        // three tents, facing the fire
        int[][] tents = { { -5, -2, 0 }, { 5, -2, 1 }, { 0, 6, 2 } };
        for (int[] t : tents) {
            int cx = t[0], cz = t[1];
            boolean alongX = t[2] != 2;
            for (int layer = 0; layer < 3; layer++) {
                for (int a = -2; a <= 2; a++) {
                    for (int b = -(2 - layer); b <= 2 - layer; b++) {
                        boolean wall = Math.abs(b) == 2 - layer;
                        if (layer < 2 && !wall && Math.abs(a) < 2) continue;
                        if (!wall && layer == 2) continue;
                        int x = alongX ? cx + a : cx + b;
                        int z = alongX ? cz + b : cz + a;
                        p.set(x, layer, z, pal.tent);
                    }
                }
            }
            p.fill(cx - (alongX ? 2 : 0), -1, cz - (alongX ? 0 : 2), cx + (alongX ? 2 : 0), -1, cz + (alongX ? 0 : 2),
                    pal.plank);
            p.set(cx, 0, cz, Blocks.BARREL.defaultBlockState());
        }
        p.chest(-3, 0, 4, Direction.EAST);
        p.set(3, 0, 4, Blocks.HAY_BLOCK.defaultBlockState());
        p.set(3, 1, 4, Blocks.HAY_BLOCK.defaultBlockState());
        p.set(-7, 0, 6, pal.fence);
        p.set(-7, 1, 6, pal.fence);
        p.set(-7, 2, 6, pal.light);
        p.trader(1, 0, 2);
    }
}
