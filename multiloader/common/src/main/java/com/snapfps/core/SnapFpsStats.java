package com.snapfps.core;

import java.util.concurrent.atomic.AtomicLong;

/**
 * Lightweight runtime statistics for telemetry, /snapfps stats command, and tests.
 */
public final class SnapFpsStats {
    private static final SnapFpsStats INSTANCE = new SnapFpsStats();

    public final AtomicLong culledBlockEntities = new AtomicLong();
    public final AtomicLong occludedBlockEntities = new AtomicLong();
    public final AtomicLong culledStaticEntities = new AtomicLong();
    public final AtomicLong occludedEntities = new AtomicLong();
    public final AtomicLong throttledAnimations = new AtomicLong();

    // v2 Render & Visual Culling stats
    public final AtomicLong culledEntityShadows = new AtomicLong();
    public final AtomicLong culledItemClusters = new AtomicLong();
    public final AtomicLong culledDistantFeatures = new AtomicLong();
    public final AtomicLong culledFarParticles = new AtomicLong();
    public final AtomicLong blockedGuiBlurFrames = new AtomicLong();

    public final AtomicLong droppedParticles = new AtomicLong();
    public final AtomicLong deduplicatedSounds = new AtomicLong();

    public final AtomicLong biomeCacheHits = new AtomicLong();
    public final AtomicLong lightCacheHits = new AtomicLong();
    public final AtomicLong skippedClientPushChecks = new AtomicLong();
    public final AtomicLong culledSignTexts = new AtomicLong();
    public final AtomicLong culledNametags = new AtomicLong();

    // v2.1.0 Render, Weather, Glint, Detail, Chunk & BE Tick stats
    public final AtomicLong throttledWeatherFrames = new AtomicLong();
    public final AtomicLong culledDistantGlints = new AtomicLong();
    public final AtomicLong culledDistantDetails = new AtomicLong();
    public final AtomicLong cappedChunkUploads = new AtomicLong();
    public final AtomicLong throttledBlockEntityTicks = new AtomicLong();
    public final AtomicLong skippedCloudFrames = new AtomicLong();

    public final AtomicLong cleanupEvents = new AtomicLong();

    private SnapFpsStats() {}

    public static SnapFpsStats get() {
        return INSTANCE;
    }

    public void reset() {
        culledBlockEntities.set(0);
        occludedBlockEntities.set(0);
        culledStaticEntities.set(0);
        occludedEntities.set(0);
        throttledAnimations.set(0);
        culledEntityShadows.set(0);
        culledItemClusters.set(0);
        culledDistantFeatures.set(0);
        culledFarParticles.set(0);
        blockedGuiBlurFrames.set(0);
        droppedParticles.set(0);
        deduplicatedSounds.set(0);
        biomeCacheHits.set(0);
        lightCacheHits.set(0);
        skippedClientPushChecks.set(0);
        culledSignTexts.set(0);
        culledNametags.set(0);
        throttledWeatherFrames.set(0);
        culledDistantGlints.set(0);
        culledDistantDetails.set(0);
        cappedChunkUploads.set(0);
        throttledBlockEntityTicks.set(0);
        skippedCloudFrames.set(0);
        cleanupEvents.set(0);
    }
}
