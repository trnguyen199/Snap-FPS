package com.snapfps.core;

/**
 * Zero-allocation visual item-drop cluster limiter (SnapFPS v2).
 * Prevents hundreds of identical dropped items in a 2x2x2 block cell from saturating
 * CPU/GPU entity draw calls during mob/cobble/raid farms, without affecting actual drops.
 */
public final class ItemClusterLimiterEngine {
    private static final int TABLE_SIZE = 512;
    private static final int TABLE_MASK = TABLE_SIZE - 1;
    private static final int PROBE_LIMIT = 8;

    private final long[] slotKeys = new long[TABLE_SIZE];
    private final long[] slotFrames = new long[TABLE_SIZE];
    private final int[] slotCounts = new int[TABLE_SIZE];

    public boolean shouldRenderItem(
            long frameId,
            double x,
            double y,
            double z,
            int itemIdentityHash,
            int maxPerCluster) {
        int limit = Math.max(1, maxPerCluster);
        int cx = ((int) Math.floor(x)) >> 1;
        int cy = ((int) Math.floor(y)) >> 1;
        int cz = ((int) Math.floor(z)) >> 1;

        long key = mixKey(cx, cy, cz, itemIdentityHash);
        int start = ((int) (key ^ (key >>> 32))) & TABLE_MASK;

        int freeSlot = -1;
        for (int probe = 0; probe < PROBE_LIMIT; probe++) {
            int idx = (start + probe) & TABLE_MASK;
            long existingKey = slotKeys[idx];
            if (existingKey == 0L || slotFrames[idx] != frameId) {
                if (freeSlot < 0) {
                    freeSlot = idx;
                }
                if (existingKey == 0L) {
                    break;
                }
                continue;
            }
            if (existingKey == key) {
                int count = slotCounts[idx];
                if (count >= limit) {
                    SnapFpsStats.get().culledItemClusters.incrementAndGet();
                    return false;
                }
                slotCounts[idx] = count + 1;
                return true;
            }
        }

        int target = freeSlot >= 0 ? freeSlot : start;
        slotKeys[target] = key;
        slotFrames[target] = frameId;
        slotCounts[target] = 1;
        return true;
    }

    private static long mixKey(int cx, int cy, int cz, int itemHash) {
        long h = ((long) itemHash << 32)
                ^ ((long) cx * 0x9E3779B97F4A7C15L)
                ^ ((long) cy * 0xBF58476D1CE4E5B9L)
                ^ ((long) cz * 0x94D049BB133111EBL);
        h ^= (h >>> 30);
        h *= 0xBF58476D1CE4E5B9L;
        h ^= (h >>> 27);
        return h == 0L ? 1L : h;
    }

    public void clear() {
        for (int i = 0; i < TABLE_SIZE; i++) {
            slotKeys[i] = 0L;
            slotFrames[i] = 0L;
            slotCounts[i] = 0;
        }
    }
}
