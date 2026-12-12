package com.snapfps.core;

import java.util.concurrent.atomic.AtomicInteger;

/**
 * Lock-free, zero-allocation short-TTL cache for block/sky lightmap lookups.
 * Prevents redundant lighting queries when rendering particles, entities, and blocks
 * in the same neighborhood across consecutive frames/ticks.
 */
public final class LightLookupCacheEngine {
    private static final int TABLE_SIZE = 4096;
    private static final int TABLE_MASK = TABLE_SIZE - 1;
    private static final int CHUNK_EPOCH_BUCKETS = 256;
    private static final int CHUNK_EPOCH_MASK = CHUNK_EPOCH_BUCKETS - 1;

    private final AtomicInteger globalEpoch = new AtomicInteger(1);
    private final int[] chunkEpochs = new int[CHUNK_EPOCH_BUCKETS];

    private static final class ThreadCache {
        final long[] keys = new long[TABLE_SIZE];
        final int[] lightValues = new int[TABLE_SIZE];
        final int[] epochs = new int[TABLE_SIZE];
        final int[] chunkStamps = new int[TABLE_SIZE];
        final long[] expiryTicks = new long[TABLE_SIZE];
        final boolean[] occupied = new boolean[TABLE_SIZE];
    }

    private final ThreadLocal<ThreadCache> threadCache = ThreadLocal.withInitial(ThreadCache::new);

    public static long packBlockPos(int x, int y, int z) {
        // Standard 26-bit X, 12-bit Y, 26-bit Z packing
        return (((long) x & 0x3FFFFFFL) << 38)
                | (((long) z & 0x3FFFFFFL) << 12)
                | ((long) y & 0xFFFL);
    }

    private static int chunkBucket(int chunkX, int chunkZ) {
        return ((chunkX * 73856093) ^ (chunkZ * 19349663)) & CHUNK_EPOCH_MASK;
    }

    private static int slotFor(long key) {
        long h = key * 0x9E3779B97F4A7C15L;
        h ^= (h >>> 32);
        return ((int) h) & TABLE_MASK;
    }

    /**
     * Returns packed lightmap integer or -1 on cache miss.
     */
    public int getIfPresent(int x, int y, int z, long currentTick) {
        long key = packBlockPos(x, y, z);
        int slot = slotFor(key);
        ThreadCache cache = threadCache.get();

        if (!cache.occupied[slot] || cache.keys[slot] != key) {
            return -1;
        }
        int gEpoch = globalEpoch.get();
        int bucket = chunkBucket(x >> 4, z >> 4);
        int cEpoch = chunkEpochs[bucket];
        if (cache.epochs[slot] != gEpoch
                || cache.chunkStamps[slot] != cEpoch
                || currentTick > cache.expiryTicks[slot]) {
            cache.occupied[slot] = false;
            return -1;
        }
        SnapFpsStats.get().lightCacheHits.incrementAndGet();
        return cache.lightValues[slot];
    }

    public void put(int x, int y, int z, int packedLight, long currentTick, int ttlTicks) {
        long key = packBlockPos(x, y, z);
        int slot = slotFor(key);
        ThreadCache cache = threadCache.get();

        int bucket = chunkBucket(x >> 4, z >> 4);
        cache.keys[slot] = key;
        cache.lightValues[slot] = packedLight;
        cache.epochs[slot] = globalEpoch.get();
        cache.chunkStamps[slot] = chunkEpochs[bucket];
        cache.expiryTicks[slot] = currentTick + Math.max(1, ttlTicks);
        cache.occupied[slot] = true;
    }

    public void invalidateChunk(int chunkX, int chunkZ) {
        chunkEpochs[chunkBucket(chunkX, chunkZ)]++;
    }

    public void clear() {
        globalEpoch.incrementAndGet();
    }
}
