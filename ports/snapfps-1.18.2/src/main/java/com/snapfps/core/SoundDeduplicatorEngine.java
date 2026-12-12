package com.snapfps.core;

import java.util.HashMap;
import java.util.Map;

/**
 * Prevents audio distortion and main-thread overhead when dozens of entities emit the same
 * sound (footsteps, mob groans, item pickups) within the same tick and close proximity.
 * Uses a lightweight per-tick map keyed by (soundId + quantized spatial cell).
 */
public final class SoundDeduplicatorEngine {
    private static final class Bucket {
        long tick;
        int count;
    }

    private final Map<String, Bucket> tickBuckets = new HashMap<>(64);
    private long lastCleanupTick = Long.MIN_VALUE;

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

        if (currentTick != lastCleanupTick) {
            // Clear stale buckets when tick advances (zero heavy retention)
            if (Math.abs(currentTick - lastCleanupTick) > 20 || tickBuckets.size() > 256) {
                tickBuckets.clear();
            }
            lastCleanupTick = currentTick;
        }

        int cellSize = Math.max(4, cfg.soundDedupRadiusBlocks);
        int cx = (int) Math.floor(x / cellSize);
        int cy = (int) Math.floor(y / cellSize);
        int cz = (int) Math.floor(z / cellSize);

        String key = soundId + "|" + cx + "," + cy + "," + cz;
        Bucket bucket = tickBuckets.get(key);
        if (bucket == null) {
            bucket = new Bucket();
            bucket.tick = currentTick;
            bucket.count = 1;
            tickBuckets.put(key, bucket);
            return true;
        }

        if (bucket.tick != currentTick) {
            bucket.tick = currentTick;
            bucket.count = 1;
            return true;
        }

        if (bucket.count >= cfg.maxSameSoundPerTick) {
            SnapFpsStats.get().deduplicatedSounds.incrementAndGet();
            return false;
        }

        bucket.count++;
        return true;
    }

    public synchronized void clear() {
        tickBuckets.clear();
        lastCleanupTick = Long.MIN_VALUE;
    }
}
