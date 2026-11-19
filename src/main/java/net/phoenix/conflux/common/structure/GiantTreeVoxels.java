package net.phoenix.conflux.common.structure;

import it.unimi.dsi.fastutil.longs.Long2ByteMap;
import it.unimi.dsi.fastutil.longs.Long2ByteOpenHashMap;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * A grown giant tree as a map of packed offsets to roles. A structure piece is asked to place its part once for each
 * chunk it covers, and a tree reaches into dozens, so the last few trees are kept instead of being grown again each
 * time.
 */
public final class GiantTreeVoxels {

    private static final int BIAS_XZ = 4096;
    private static final int BIAS_Y = 512;
    private static final GiantTreeShape.Role[] ROLES = GiantTreeShape.Role.values();

    private final Long2ByteOpenHashMap map = new Long2ByteOpenHashMap();
    public int minX = Integer.MAX_VALUE, minY = Integer.MAX_VALUE, minZ = Integer.MAX_VALUE;
    public int maxX = Integer.MIN_VALUE, maxY = Integer.MIN_VALUE, maxZ = Integer.MIN_VALUE;

    public static long pack(int x, int y, int z) {
        return ((long) (x + BIAS_XZ) << 24) | ((long) (y + BIAS_Y) << 13) | (long) (z + BIAS_XZ);
    }

    public static int unpackX(long key) {
        return (int) (key >> 24) - BIAS_XZ;
    }

    public static int unpackY(long key) {
        return (int) ((key >> 13) & 0x7FF) - BIAS_Y;
    }

    public static int unpackZ(long key) {
        return (int) (key & 0x1FFF) - BIAS_XZ;
    }

    public static GiantTreeShape.Role role(byte ordinal) {
        return ROLES[ordinal];
    }

    public Long2ByteMap map() {
        return map;
    }

    public int size() {
        return map.size();
    }

    private void put(int x, int y, int z, GiantTreeShape.Role role) {
        if (Math.abs(x) >= BIAS_XZ - 1 || Math.abs(z) >= BIAS_XZ - 1 || y < -BIAS_Y + 1 || y > BIAS_Y - 2) return;
        long key = pack(x, y, z);
        byte old = map.getOrDefault(key, (byte) -1);
        if (old >= 0 && ROLES[old].priority >= role.priority) return;
        map.put(key, (byte) role.ordinal());
        if (x < minX) minX = x;
        if (y < minY) minY = y;
        if (z < minZ) minZ = z;
        if (x > maxX) maxX = x;
        if (y > maxY) maxY = y;
        if (z > maxZ) maxZ = z;
    }

    public static GiantTreeVoxels grow(GiantTreeShape.Plan plan, long seed) {
        GiantTreeVoxels voxels = new GiantTreeVoxels();
        GiantTreeShape.generate(plan, seed, voxels::put);
        return voxels;
    }

    private record Key(GiantTreeShape.Plan plan, long seed) {}

    private static final Map<Key, GiantTreeVoxels> CACHE = new LinkedHashMap<>(4, 0.75f, true) {

        @Override
        protected boolean removeEldestEntry(Map.Entry<Key, GiantTreeVoxels> eldest) {
            return size() > 4;
        }
    };

    /** The grown tree, from the cache if it was grown recently. */
    public static GiantTreeVoxels of(GiantTreeShape.Plan plan, long seed) {
        Key key = new Key(plan, seed);
        synchronized (CACHE) {
            GiantTreeVoxels cached = CACHE.get(key);
            if (cached != null) return cached;
        }
        GiantTreeVoxels grown = grow(plan, seed);
        synchronized (CACHE) {
            CACHE.put(key, grown);
        }
        return grown;
    }
}
