package com.snapfps.core;

/**
 * Zero-allocation open-addressed primitive hash table preventing audio distortion and
 * main-thread overhead when dozens of entities emit the same sound in close proximity.
 */
public final class SoundDeduplicatorEngine {
    private static final int TABLE_SIZE = 512;
    private static final int TABLE_MASK = TABLE_SIZE - 1;
    private static final int PROBE_LIMIT = 8;

    private final long[] slotKeys = new long[TABLE_SIZE];
    private final long[] slotTicks = new long[TABLE_SIZE];
    private final int[] slotCounts = new int[TABLE_SIZE];
    private long lastTick = Long.MIN_VALUE;

    public synchronized boolean shouldPlaySound(
            String soundId,
            double x,
            double y,
            double z,
            boolean relativeToPlayer,
            long currentTick,
            SnapFpsConfig cfg) {
        if (!cfg.enableSoundDeduplicator || soundId == null) {
            return true;
        }

        // Never drop UI clicks, music, or global relative sounds
        if (relativeToPlayer || soundId.startsWith("minecraft:ui.") || soundId.startsWith("minecraft:music.")) {
            return true;
        }

        if (currentTick != lastTick && Math.abs(currentTick - lastTick) > 40) {
            clear();
        }
        lastTick = currentTick;

        int cellSize = Math.max(4, cfg.soundDedupRadiusBlocks);
        int cx = (int) Math.floor(x / cellSize);
        int cy = (int) Math.floor(y / cellSize);
        int cz = (int) Math.floor(z / cellSize);

        long key = mixKey(soundId.hashCode(), cx, cy, cz);
        int start = ((int) (key ^ (key >>> 32))) & TABLE_MASK;

        int freeSlot = -1;
        for (int probe = 0; probe < PROBE_LIMIT; probe++) {
            int idx = (start + probe) & TABLE_MASK;
            long existingKey = slotKeys[idx];
            if (existingKey == 0L || slotTicks[idx] != currentTick) {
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
                if (count >= cfg.maxSameSoundPerTick) {
                    SnapFpsStats.get().deduplicatedSounds.incrementAndGet();
                    return false;
                }
                slotCounts[idx] = count + 1;
                return true;
            }
        }

        int target = freeSlot >= 0 ? freeSlot : start;
        slotKeys[target] = key;
        slotTicks[target] = currentTick;
        slotCounts[target] = 1;
        return true;
    }

    private static long mixKey(int idHash, int cx, int cy, int cz) {
        long h = ((long) idHash << 32)
                ^ ((long) cx * 0x9E3779B97F4A7C15L)
                ^ ((long) cy * 0xBF58476D1CE4E5B9L)
                ^ ((long) cz * 0x94D049BB133111EBL);
        h ^= (h >>> 30);
        h *= 0xBF58476D1CE4E5B9L;
        h ^= (h >>> 27);
        return h == 0L ? 1L : h;
    }

    public synchronized void clear() {
        for (int i = 0; i < TABLE_SIZE; i++) {
            slotKeys[i] = 0L;
            slotCounts[i] = 0;
        }
        lastTick = Long.MIN_VALUE;
    }
}
