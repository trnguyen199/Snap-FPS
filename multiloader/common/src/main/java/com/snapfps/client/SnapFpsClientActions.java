package com.snapfps.client;

import com.snapfps.core.ModCompatState;
import com.snapfps.core.SnapFpsConfig;
import com.snapfps.core.SnapFpsPreset;
import com.snapfps.core.SnapFpsRuntime;
import com.snapfps.core.SnapFpsStats;

import java.util.Locale;

/**
 * Loader-agnostic pure-Java command actions & telemetry formatter shared across Fabric, Forge, and NeoForge.
 */
public final class SnapFpsClientActions {
    private SnapFpsClientActions() {}

    public static boolean toggleHud() {
        SnapFpsConfig cfg = SnapFpsConfig.get();
        cfg.showFpsHud = !cfg.showFpsHud;
        SnapFpsConfig.save();
        return cfg.showFpsHud;
    }

    public static String applyPreset(String rawPreset) {
        SnapFpsPreset preset = SnapFpsPreset.fromId(rawPreset);
        SnapFpsConfig.get().applyPreset(preset);
        SnapFpsConfig.save();
        return preset.id();
    }

    public static void runCleanup() {
        SnapFpsRuntime.get().memoryCleanup.runManualCleanup(SnapFpsConfig.get());
    }

    public static String formatStatsLine() {
        SnapFpsStats s = SnapFpsStats.get();
        SnapFpsRuntime rt = SnapFpsRuntime.get();
        SnapFpsConfig cfg = SnapFpsConfig.get();
        return String.format(
                Locale.ROOT,
                "[SnapFPS v2] Preset=%s Scale=%.2f | Avg=%d FPS (1%%Low=%d, %.1fms) | Compat=[%s] | CulledBE=%d OccBE=%d | CulledEnt=%d OccEnt=%d | Shadows=%d ItemCap=%d Feat=%d | Anim=%d | Particles=%d FarP=%d | DedupSnd=%d | Cache=%d/%d | Push=%d Text=%d Blur=%d",
                cfg.preset.id(),
                rt.dynamicQuality.getScale(cfg),
                rt.fpsTracker.getAverageFps(),
                rt.fpsTracker.getOnePercentLowFps(),
                rt.fpsTracker.getAverageFrameTimeMs(),
                ModCompatState.get().summaryLine(),
                s.culledBlockEntities.get(),
                s.occludedBlockEntities.get(),
                s.culledStaticEntities.get(),
                s.occludedEntities.get(),
                s.culledEntityShadows.get(),
                s.culledItemClusters.get(),
                s.culledDistantFeatures.get(),
                s.throttledAnimations.get(),
                s.droppedParticles.get(),
                s.culledFarParticles.get(),
                s.deduplicatedSounds.get(),
                s.biomeCacheHits.get(),
                s.lightCacheHits.get(),
                s.skippedClientPushChecks.get(),
                s.culledSignTexts.get() + s.culledNametags.get(),
                s.blockedGuiBlurFrames.get());
    }
}
