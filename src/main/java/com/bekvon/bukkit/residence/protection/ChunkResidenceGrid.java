package com.bekvon.bukkit.residence.protection;

import java.util.List;
import java.util.Map;

/**
 * Lock-free, immutable primitive open-addressing hash grid mapping packed (chunkX, chunkZ)
 * coordinates directly to {@code ClaimedResidence[]} without boxing or ReadWriteLock overhead.
 */
public final class ChunkResidenceGrid {

    public static final ChunkResidenceGrid EMPTY = new ChunkResidenceGrid(
            new long[2], new ClaimedResidence[2][], 1, false, null, 0);

    private final long[] keys;
    private final ClaimedResidence[][] values;
    private final int mask;
    private final boolean hasZeroKey;
    private final ClaimedResidence[] zeroValue;
    private final int chunkCount;

    private ChunkResidenceGrid(
            long[] keys,
            ClaimedResidence[][] values,
            int mask,
            boolean hasZeroKey,
            ClaimedResidence[] zeroValue,
            int chunkCount) {
        this.keys = keys;
        this.values = values;
        this.mask = mask;
        this.hasZeroKey = hasZeroKey;
        this.zeroValue = zeroValue;
        this.chunkCount = chunkCount;
    }

    public int getChunkCount() {
        return chunkCount;
    }

    public static long packChunkKey(int chunkX, int chunkZ) {
        return (((long) chunkX) << 32) | (chunkZ & 0xFFFFFFFFL);
    }

    private static int mixHash(long k, int mask) {
        k ^= (k >>> 33);
        k *= 0xff51afd7ed558ccdL;
        k ^= (k >>> 33);
        return ((int) k) & mask;
    }

    public ClaimedResidence[] get(int chunkX, int chunkZ) {
        long key = packChunkKey(chunkX, chunkZ);
        if (key == 0L) {
            return hasZeroKey ? zeroValue : null;
        }
        long[] ks = this.keys;
        int m = this.mask;
        int slot = mixHash(key, m);
        while (true) {
            long k = ks[slot];
            if (k == key) {
                return values[slot];
            }
            if (k == 0L) {
                return null;
            }
            slot = (slot + 1) & m;
        }
    }

    public static ChunkResidenceGrid fromChunkMap(Map<ResidenceManager.ChunkRef, List<ClaimedResidence>> map) {
        if (map == null || map.isEmpty()) {
            return EMPTY;
        }
        int nonZeroCount = 0;
        boolean hasZero = false;
        ClaimedResidence[] zeroVal = null;

        for (Map.Entry<ResidenceManager.ChunkRef, List<ClaimedResidence>> entry : map.entrySet()) {
            List<ClaimedResidence> list = entry.getValue();
            if (list == null || list.isEmpty()) {
                continue;
            }
            ResidenceManager.ChunkRef ref = entry.getKey();
            long key = packChunkKey(ref.getX(), ref.getZ());
            if (key == 0L) {
                hasZero = true;
                zeroVal = list.toArray(new ClaimedResidence[0]);
            } else {
                nonZeroCount++;
            }
        }

        if (!hasZero && nonZeroCount == 0) {
            return EMPTY;
        }

        int cap = 4;
        int needed = Math.max(4, nonZeroCount * 2 + 1);
        while (cap < needed) {
            cap <<= 1;
        }
        int mask = cap - 1;
        long[] keys = new long[cap];
        ClaimedResidence[][] values = new ClaimedResidence[cap][];

        for (Map.Entry<ResidenceManager.ChunkRef, List<ClaimedResidence>> entry : map.entrySet()) {
            List<ClaimedResidence> list = entry.getValue();
            if (list == null || list.isEmpty()) {
                continue;
            }
            ResidenceManager.ChunkRef ref = entry.getKey();
            long key = packChunkKey(ref.getX(), ref.getZ());
            if (key == 0L) {
                continue;
            }
            int slot = mixHash(key, mask);
            while (keys[slot] != 0L) {
                slot = (slot + 1) & mask;
            }
            keys[slot] = key;
            values[slot] = list.toArray(new ClaimedResidence[0]);
        }

        int totalChunks = (hasZero ? 1 : 0) + nonZeroCount;
        return new ChunkResidenceGrid(keys, values, mask, hasZero, zeroVal, totalChunks);
    }
}
