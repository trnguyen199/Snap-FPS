package com.snapfps.core;

/**
 * Adaptive particle limiter that monitors 1-second average FPS and scales down
 * non-essential particles when FPS dips below the target threshold, while preserving
 * gameplay-critical particles (crit hits, potions, quest/building indicators).
 */
public final class ParticleBudgetEngine {
    public enum ParticlePriority {
        /** Crit damage, potions, quest/guide sparkles — never dropped unless extreme cap */
        PRIORITY,
        /** Smoke, water splash, flame, rain, campfire, ash — first to be throttled */
        AMBIENT_REDUCIBLE,
        /** All other standard particles */
        STANDARD
    }

    private long prngState = 0x9E3779B97F4A7C15L;

    public boolean shouldSpawnParticle(
            ParticlePriority priority,
            int activeParticleCount,
            int avgFps,
            SnapFpsConfig cfg) {
        if (!cfg.enableAdaptiveParticleLimiter) {
            return true;
        }

        // Priority particles (crit, potion, quest/guide) bypass normal throttling and soft cap
        if (cfg.preservePriorityParticles && priority == ParticlePriority.PRIORITY) {
            // Only guard against catastrophic runaway (> 2x configured cap)
            if (activeParticleCount < Math.max(cfg.maxActiveParticles * 2, 3000)) {
                return true;
            }
            SnapFpsStats.get().droppedParticles.incrementAndGet();
            return false;
        }

        // Enforce active particle ceiling (e.g. 1500-2000 instead of Vanilla's 16384)
        if (activeParticleCount >= cfg.maxActiveParticles) {
            SnapFpsStats.get().droppedParticles.incrementAndGet();
            return false;
        }

        // FPS >= target: keep 100% of particles
        if (avgFps >= cfg.targetFps) {
            return true;
        }

        // FPS < target: throttle ambient particles down to lowFpsParticlePercent (e.g. 30-50%)
        // and apply milder scaling to standard particles
        int allowPercent;
        if (priority == ParticlePriority.AMBIENT_REDUCIBLE) {
            allowPercent = cfg.lowFpsParticlePercent;
        } else {
            // Standard particles scale halfway between 100% and lowFpsParticlePercent
            allowPercent = Math.min(100, (100 + cfg.lowFpsParticlePercent) / 2);
        }

        if (allowPercent >= 100) {
            return true;
        }
        if (allowPercent <= 0) {
            SnapFpsStats.get().droppedParticles.incrementAndGet();
            return false;
        }

        int roll = nextPercent();
        boolean allow = roll < allowPercent;
        if (!allow) {
            SnapFpsStats.get().droppedParticles.incrementAndGet();
        }
        return allow;
    }

    private int nextPercent() {
        long x = prngState;
        x ^= (x << 13);
        x ^= (x >>> 7);
        x ^= (x << 17);
        prngState = x;
        return (int) (Math.abs(x) % 100);
    }
}
