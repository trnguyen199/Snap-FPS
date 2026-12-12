package com.snapfps.test;

import com.snapfps.core.CullingMath;
import com.snapfps.core.FpsTracker;
import com.snapfps.core.ModCompatState;
import com.snapfps.core.ParticleBudgetEngine.ParticlePriority;
import com.snapfps.core.SnapFpsConfig;
import com.snapfps.core.SnapFpsPreset;
import com.snapfps.core.SnapFpsRuntime;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Standalone Java 8 test suite verifying SnapFPS 1.16.5 core engines.
 */
public final class SnapFpsCoreUnitTest {
    private static void check(boolean cond, String msg) {
        if (!cond) {
            throw new AssertionError("Test failed: " + msg);
        }
    }

    public static void main(String[] args) throws Exception {
        // 1. Presets & JSON round-trip
        Path tmp = Files.createTempDirectory("snapfps-1165-test");
        SnapFpsConfig.init(tmp);
        SnapFpsConfig cfg = SnapFpsConfig.get();
        cfg.applyPreset(SnapFpsPreset.SAFE);
        check(cfg.blockEntityCullDistance == 64 && cfg.maxActiveParticles == 2000, "SAFE preset values");
        cfg.applyPreset(SnapFpsPreset.POTATO);
        check(cfg.blockEntityCullDistance == 32 && cfg.maxActiveParticles == 1500, "POTATO preset values");
        cfg.applyPreset(SnapFpsPreset.BALANCED);
        SnapFpsConfig.save();
        SnapFpsConfig.load();
        check(SnapFpsConfig.get().preset == SnapFpsPreset.BALANCED, "JSON reload preset");

        // 2. Adaptive Particle Limiter
        SnapFpsRuntime rt = SnapFpsRuntime.get();
        int allowedHigh = 0;
        for (int i = 0; i < 50; i++) {
            if (rt.particleBudget.shouldSpawnParticle(ParticlePriority.AMBIENT_REDUCIBLE, 100, 75, cfg)) {
                allowedHigh++;
            }
        }
        check(allowedHigh == 50, "High FPS keeps 100% ambient particles");
        int allowedLow = 0;
        for (int i = 0; i < 200; i++) {
            if (rt.particleBudget.shouldSpawnParticle(ParticlePriority.AMBIENT_REDUCIBLE, 100, 25, cfg)) {
                allowedLow++;
            }
        }
        check(allowedLow > 40 && allowedLow < 120, "Low FPS throttles ambient particles");
        check(rt.particleBudget.shouldSpawnParticle(ParticlePriority.PRIORITY, cfg.maxActiveParticles + 50, 20, cfg),
                "Priority particles bypass soft cap");

        // 3. Sound Deduplicator & Caches & Cleanup
        rt.soundDeduplicator.clear();
        int played = 0;
        for (int i = 0; i < 10; i++) {
            if (rt.soundDeduplicator.shouldPlaySound("minecraft:entity.zombie.ambient", 0, 64, 0, false, 10L, cfg)) {
                played++;
            }
        }
        check(played == cfg.maxSameSoundPerTick, "Sound deduplicator caps per-tick repeats");
        rt.biomeColorCache.put(16, 32, 1, 0x3F76E4, 10L, 20);
        check(rt.biomeColorCache.getIfPresent(16, 32, 1, 15L) == 0x3F76E4, "Biome cache hit");
        rt.memoryCleanup.onChunkUnloaded(1, 2, cfg);
        check(rt.biomeColorCache.getIfPresent(16, 32, 1, 15L) == Integer.MIN_VALUE, "Chunk unload invalidates biome cache");

        AtomicBoolean cleared = new AtomicBoolean(false);
        rt.memoryCleanup.registerParticleAndAudioClearHook(() -> cleared.set(true));
        rt.memoryCleanup.onDimensionSwitch(cfg);
        check(cleared.get(), "Dimension switch runs cleanup hooks");

        // 4. Animation throttle & HUD color gradient
        int farTicks = 0;
        for (long t = 0; t < 20; t++) {
            if (CullingMath.shouldUpdateAnimationThisTick(1, t, 1600.0, true, cfg)) {
                farTicks++;
            }
        }
        check(farTicks == 5, "Far animation updates 5 times in 20 ticks");
        int lowRgb = FpsTracker.colorForFps(15);
        int highRgb = FpsTracker.colorForFps(140);
        check(((lowRgb >> 16) & 0xFF) > ((lowRgb >> 8) & 0xFF) * 3, "Low FPS color is deep red");
        check(((highRgb >> 8) & 0xFF) > ((highRgb >> 16) & 0xFF) * 3, "High FPS color is bright green");

        ModCompatState compat = new ModCompatState(true, true, false, true, false, false, false, false, false);
        check(compat.shouldYieldOcclusionToEntityCulling(cfg) && compat.shouldYieldBiomeCacheToSodium(cfg), "Compat guard yields");

        System.out.println("SnapFPS 1.16.5 core unit tests: ALL 4 SUITES PASSED!");
    }
}
