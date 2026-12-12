package com.snapfps.core;

/**
 * Central pure-Java runtime holding SnapFPS engines and lifecycle hooks.
 */
public final class SnapFpsRuntime {
    private static final SnapFpsRuntime INSTANCE = new SnapFpsRuntime();

    public final FpsTracker fpsTracker = new FpsTracker();
    public final ParticleBudgetEngine particleBudget = new ParticleBudgetEngine();
    public final SoundDeduplicatorEngine soundDeduplicator = new SoundDeduplicatorEngine();
    public final BiomeColorCacheEngine biomeColorCache = new BiomeColorCacheEngine();
    public final LightLookupCacheEngine lightLookupCache = new LightLookupCacheEngine();
    public final MemoryCleanupEngine memoryCleanup = new MemoryCleanupEngine();

    private SnapFpsRuntime() {
        memoryCleanup.registerGlobalClearHook(biomeColorCache::clear);
        memoryCleanup.registerGlobalClearHook(lightLookupCache::clear);
        memoryCleanup.registerParticleAndAudioClearHook(soundDeduplicator::clear);
        memoryCleanup.registerChunkUnloadHook((cx, cz) -> {
            biomeColorCache.invalidateChunk(cx, cz);
            lightLookupCache.invalidateChunk(cx, cz);
        });
    }

    public static SnapFpsRuntime get() {
        return INSTANCE;
    }
}
