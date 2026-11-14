package net.phoenix.conflux.common.panoptic;

public final class PanopticEngineShape {

    public static final double OUTER_RADIUS = 14.5;
    public static final int CENTRE = 18;
    public static final int SIZE = CENTRE * 2 + 1;

    public static final int RING_Y = 18;
    public static final int HEIGHT = 35;

    public static final int WELL_DEPTH = SIZE - 1 - CENTRE;

    public static final int CONTROLLER_Y = 3;

    private static final double TILT = Math.toRadians(55);
    private static final double[] RING_OFFSETS = { 0.0, 2.3, 4.3 };

    private PanopticEngineShape() {}

    private static char[][][] grid() {
        char[][][] g = new char[SIZE][HEIGHT][SIZE];
        for (char[][] plane : g) for (char[] row : plane) java.util.Arrays.fill(row, ' ');
        return g;
    }

    private static void put(char[][][] g, int x, int y, int z, char c) {
        if (x < 0 || y < 0 || z < 0 || x >= SIZE || y >= HEIGHT || z >= SIZE) return;
        if (g[z][y][x] == ' ') g[z][y][x] = c;
    }

    private static void line(char[][][] g, int x0, int y0, int z0, int x1, int y1, int z1, char c) {
        int n = Math.max(Math.abs(x1 - x0), Math.max(Math.abs(y1 - y0), Math.abs(z1 - z0)));
        for (int i = 0; i <= n; i++) {
            float t = n == 0 ? 0f : i / (float) n;
            put(g, Math.round(x0 + (x1 - x0) * t), Math.round(y0 + (y1 - y0) * t), Math.round(z0 + (z1 - z0) * t), c);
        }
    }

    private static void ball(char[][][] g, double cx, double cy, double cz, double r, char c) {
        int n = (int) Math.ceil(r);
        for (int x = (int) Math.floor(cx) - n; x <= (int) Math.ceil(cx) + n; x++) {
            for (int y = (int) Math.floor(cy) - n; y <= (int) Math.ceil(cy) + n; y++) {
                for (int z = (int) Math.floor(cz) - n; z <= (int) Math.ceil(cz) + n; z++) {
                    double dx = x - cx;
                    double dy = y - cy;
                    double dz = z - cz;
                    if (dx * dx + dy * dy + dz * dz <= r * r) put(g, x, y, z, c);
                }
            }
        }
    }

    private static void column(char[][][] g, int x, int z, int y0, int y1, char c) {
        for (int y = y0; y <= y1; y++) put(g, x, y, z, c);
    }

    private static double[] normal(int k) {
        double phi = Math.PI * 2.0 * k / 3.0;
        return new double[] { Math.sin(TILT) * Math.cos(phi), Math.cos(TILT), Math.sin(TILT) * Math.sin(phi) };
    }

    private static double[][] basis(double[] n) {
        double ux = -n[2];
        double uy = 0;
        double uz = n[0];
        double l = Math.sqrt(ux * ux + uz * uz);
        ux /= l;
        uz /= l;
        double vx = n[1] * uz - n[2] * uy;
        double vy = n[2] * ux - n[0] * uz;
        double vz = n[0] * uy - n[1] * ux;
        return new double[][] { { ux, uy, uz }, { vx, vy, vz } };
    }

    private static int[] ringSet(char[][][] g, int k) {
        double[] n = normal(k);
        double[][] b = basis(n);
        double thick = 0.5 * (Math.abs(n[0]) + Math.abs(n[1]) + Math.abs(n[2]));
        int[] lowest = { 0, Integer.MAX_VALUE, 0 };
        for (int z = 0; z < SIZE; z++) {
            for (int y = 0; y < HEIGHT; y++) {
                for (int x = 0; x < SIZE; x++) {
                    double px = x - CENTRE;
                    double py = y - RING_Y;
                    double pz = z - CENTRE;
                    double h = n[0] * px + n[1] * py + n[2] * pz;
                    if (Math.abs(h) > thick) continue;
                    double rho = Math.sqrt(Math.max(0, px * px + py * py + pz * pz - h * h));

                    if (y >= CONTROLLER_Y && Math.abs(px) <= 2 && Math.abs(pz) <= 2) continue;
                    for (int i = 0; i < RING_OFFSETS.length; i++) {
                        double r = OUTER_RADIUS - RING_OFFSETS[i] - k * 0.0;
                        if (Math.abs(rho - r) > 0.62) continue;
                        double a = Math.atan2(px * b[1][0] + py * b[1][1] + pz * b[1][2],
                                px * b[0][0] + py * b[0][1] + pz * b[0][2]);
                        int bucket = (int) Math.floor((a + Math.PI) / (2 * Math.PI) * 36);
                        char c = (bucket + i * 2) % 6 == 0 ? 'G' : 'C';
                        put(g, x, y, z, c);
                        if (i == 0 && y < lowest[1]) {
                            lowest[0] = x;
                            lowest[1] = y;
                            lowest[2] = z;
                        }
                    }
                }
            }
        }
        return lowest;
    }

    private static void moon(char[][][] g, int k) {
        double[] n = normal(k);
        double[][] b = basis(n);
        double a = k * 2.1 + 0.6;
        double ca = Math.cos(a);
        double sa = Math.sin(a);
        double[] dir = { ca * b[0][0] + sa * b[1][0], ca * b[0][1] + sa * b[1][1], ca * b[0][2] + sa * b[1][2] };
        double r0 = OUTER_RADIUS;
        double r1 = OUTER_RADIUS + 2.6;
        line(g, (int) Math.round(CENTRE + dir[0] * r0), (int) Math.round(RING_Y + dir[1] * r0),
                (int) Math.round(CENTRE + dir[2] * r0), (int) Math.round(CENTRE + dir[0] * r1),
                (int) Math.round(RING_Y + dir[1] * r1), (int) Math.round(CENTRE + dir[2] * r1), 'C');
        double r2 = OUTER_RADIUS + 3.4;
        ball(g, CENTRE + dir[0] * r2, RING_Y + dir[1] * r2, CENTRE + dir[2] * r2, 1.6, 'G');
    }

    public static String[][] slices() {
        char[][][] g = grid();
        int c = CENTRE;
        int front = SIZE - 1;

        put(g, c, CONTROLLER_Y, front, 'H');
        char[] hatchRow = { 'E', 'M', 'D', 'F', 'E' };
        for (int i = 0; i < 5; i++) put(g, c - 2 + i, 1, front, hatchRow[i]);
        put(g, c - 2, 2, front, 'F');
        put(g, c + 2, 2, front, 'F');

        for (int x = c - 3; x <= c + 3; x++) for (int y = 0; y <= 5; y++) put(g, x, y, front, 'C');
        for (int y = 0; y <= 6; y++) {
            put(g, c - 4, y, front, 'C');
            put(g, c + 4, y, front, 'C');
        }
        for (int x = c - 4; x <= c + 4; x++) put(g, x, 6, front, x == c ? 'G' : 'C');

        for (int z = c + 8; z < front; z++) {
            for (int x = c - 3; x <= c + 3; x++) put(g, x, 0, z, 'C');
            for (int s = -1; s <= 1; s += 2) {
                put(g, c + s * 3, 1, z, 'C');
                put(g, c + s * 3, 2, z, 'C');
                if ((z - (c + 8)) % 4 == 2) {
                    column(g, c + s * 4, z, 0, 3, 'C');
                    put(g, c + s * 4, 4, z, 'G');
                }
            }
        }

        for (int dx = -CENTRE; dx <= CENTRE; dx++) {
            for (int dz = -CENTRE; dz <= CENTRE; dz++) {
                double r = Math.sqrt(dx * dx + dz * dz);
                if (r <= 2.2) put(g, c + dx, 2, c + dz, 'G');
                if (r <= 5.4) put(g, c + dx, 2, c + dz, 'C');
                if (r <= 7.4) put(g, c + dx, 1, c + dz, r > 6.2 && (dx + dz) % 2 == 0 ? 'G' : 'C');
                if (r <= 9.4) put(g, c + dx, 0, c + dz, 'C');

                if (r >= 3.0 && r <= 4.2) {
                    int bucket = (int) Math.floor((Math.atan2(dz, dx) + Math.PI) / (2 * Math.PI) * 12);
                    put(g, c + dx, 3, c + dz, 'C');
                    put(g, c + dx, 4, c + dz, bucket % 3 == 0 ? 'G' : 'C');
                }
            }
        }

        for (int k = 0; k < 8; k++) {
            double a = Math.PI * 2 * (k + 0.5) / 8;
            int x = c + (int) Math.round(Math.cos(a) * 11.5);
            int z = c + (int) Math.round(Math.sin(a) * 11.5);
            for (int dx = -1; dx <= 1; dx++) for (int dz = -1; dz <= 1; dz++) put(g, x + dx, 0, z + dz, 'C');
            column(g, x, z, 1, 6, 'C');
            put(g, x, 7, z, 'G');
            put(g, x, 8, z, 'C');
        }

        for (int k = 0; k < 3; k++) {
            int[] low = ringSet(g, k);
            for (int dx = -1; dx <= 1; dx++) for (int dz = -1; dz <= 1; dz++) put(g, low[0] + dx, 0, low[2] + dz, 'C');
            column(g, low[0], low[2], 1, low[1] - 1, 'C');
            moon(g, k);
        }

        String[][] out = new String[SIZE][HEIGHT];
        for (int z = 0; z < SIZE; z++) {
            for (int row = 0; row < HEIGHT; row++) {
                int y = HEIGHT - 1 - row;
                out[z][row] = new String(g[z][y]);
            }
        }
        return out;
    }
}
