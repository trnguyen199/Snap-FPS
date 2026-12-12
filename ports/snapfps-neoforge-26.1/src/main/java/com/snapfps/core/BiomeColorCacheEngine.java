package com.snapfps.core;

import java.util.concurrent.atomic.AtomicInteger;

/**
 * Lock-free, zero-allocation short-lived biome color cache (grass, foliage, water).
 * Uses ThreadLocal fixed-size primitive arrays + atomic global/chunk epoch stamps so
 * Sodium/vanilla worker threads never contend and dimension/chunk invalidation is O(1).
 */
public final class BiomeColorCacheEngine {
    private static final int TABLE_SIZE = 2048; // Power of 2
    private static final int TABLE_MASK = TABLE_SIZE - 1;
    private static final int CHUNK_EPOCH_BUCKETS = 256;
    private static final int CHUNK_EPOCH_MASK = CHUNK_EPOCH_BUCKETS - 1;

    private final AtomicInteger globalEpoch = new AtomicInteger(1);
    private final int[] chunkEpochs = new int[CHUNK_EPOCH_BUCKETS];

    private static final class ThreadCache {
        final long[] keys = new long[TABLE_SIZE];
        final int[] colors = new int[TABLE_SIZE];
        final int[] epochs = new int[TABLE_SIZE];
        final int[] chunkStamps = new int[TABLE_SIZE];
        final long[] expiryTicks = new long[TABLE_SIZE];
        final boolean[] occupied = new boolean[TABLE_SIZE];
    }

    private final ThreadLocal<ThreadCache> threadCache = ThreadLocal.withInitial(ThreadCache::new);

    public static long packKey(int x, int z, int resolverKind) {
        // Pack x (28 bits), z (28 bits), resolverKind (8 bits)
        long lx = ((long) x) & 0x0FFFFFFFL;
        long lz = ((long) z) & 0x0FFFFFFFL;
        long lk = ((long) resolverKind) & 0xFFL;
        return (lx << 36) | (lz << 8) | lk;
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
     * Returns cached RGB color or Integer.MIN_VALUE on cache miss.
     */
    public int getIfPresent(int x, int z, int resolverKind, long currentTick) {
        long key = packKey(x, z, resolverKind);
        int slot = slotFor(key);
        ThreadCache cache = threadCache.get();

        if (!cache.occupied[slot] || cache.keys[slot] != key) {
            return Integer.MIN_VALUE;
        }
        int gEpoch = globalEpoch.get();
        int bucket = chunkBucket(x >> 4, z >> 4);
        int cEpoch = chunkEpochs[bucket];
        if (cache.epochs[slot] != gEpoch
                || cache.chunkStamps[slot] != cEpoch
                || currentTick > cache.expiryTicks[slot]) {
            cache.occupied[slot] = false;
            return Integer.MIN_VALUE;
        }
        SnapFpsStats.get().biomeCacheHits.incrementAndGet();
        return cache.colors[slot];
    }

    public void put(int x, int z, int resolverKind, int rgbColor, long currentTick, int ttlTicks) {
        long key = packKey(x, z, resolverKind);
        int slot = slotFor(key);
        ThreadCache cache = threadCache.get();

        int bucket = chunkBucket(x >> 4, z >> 4);
        cache.keys[slot] = key;
        cache.colors[slot] = rgbColor;
        cache.epochs[slot] = globalEpoch.get();
        cache.chunkStamps[slot] = chunkEpochs[bucket];
        cache.expiryTicks[slot] = currentTick + Math.max(1, ttlTicks);
        cache.occupied[slot] = true;
    }

    public void invalidateChunk(int chunkX, int chunkZ) {
        int bucket = chunkBucket(chunkX, chunkZ);
        chunkEpochs[bucket]++;
    }

    public void clear() {
        globalEpoch.incrementAndGet();
    }
}
