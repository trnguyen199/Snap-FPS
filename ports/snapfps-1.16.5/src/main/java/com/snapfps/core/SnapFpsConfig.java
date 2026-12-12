package com.snapfps.core;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

/**
 * Persistent JSON configuration for SnapFPS (config/snapfps.json).
 * Pure Java — operates purely on java.nio.file.Path so it can be shared unchanged
 * across Minecraft versions and mod loaders.
 */
public class SnapFpsConfig {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static Path configPath = Paths.get("config", "snapfps.json");
    private static SnapFpsConfig instance = new SnapFpsConfig();

    public SnapFpsPreset preset = SnapFpsPreset.BALANCED;

    // --- Module 1: Render & Culling ---
    public boolean enableBlockEntityCulling = true;
    public boolean enableFrustumCheckForBlockEntities = true;
    public int blockEntityCullDistance = 48;
    public boolean keepImportantGlowingBlockEntities = true;

    public boolean enableStaticDecorativeEntityCulling = true;
    public int staticEntityCullDistance = 48;

    public boolean enableRaycastOcclusionCulling = true;
    public int occlusionMinOpaqueLayers = 2;
    public int occlusionMaxDistance = 48;
    public int hostileMobSafetyRadius = 16;

    public boolean enableFarAnimationThrottle = true;
    public int animationThrottleStartDistance = 32;
    public int animationThrottleMaxDistance = 64;
    /** 2 = 10Hz (every 2 ticks), 4 = 5Hz (every 4 ticks) */
    public int animationThrottleTickDivisor = 4;
    public boolean throttleOffscreenAnimations = true;

    // --- Module 2: Adaptive Particles & Sound Deduplication ---
    public boolean enableAdaptiveParticleLimiter = true;
    public int targetFps = 60;
    /** Percentage (0-100) of decorative/ambient particles allowed when FPS drops below targetFps */
    public int lowFpsParticlePercent = 40;
    public int maxActiveParticles = 1750;
    public boolean preservePriorityParticles = true;

    public boolean enableSoundDeduplicator = true;
    public int maxSameSoundPerTick = 3;
    public int soundDedupRadiusBlocks = 12;

    // --- Module 3: Vanilla Loop & Math Optimization ---
    public boolean enableBiomeColorCache = true;
    public int biomeCacheTtlTicks = 20;
    public boolean enableLightLookupCache = true;
    public int lightCacheTtlTicks = 2;

    public boolean enableClientPushSkip = true;
    public int clientPushSkipDistance = 24;
    public boolean skipClientPushForIdleEntities = true;

    public boolean enableSignTextCulling = true;
    public int signTextCullDistance = 28;
    public boolean enableNametagCulling = true;
    public int nametagCullDistance = 28;

    // --- Module 4: Memory & Cache Cleanup ---
    public boolean enableDimensionSwitchCleanup = true;
    public boolean enableFastWorldExitCleanup = true;
    public boolean enableChunkUnloadCacheCleanup = true;
    public boolean enableGcHintOnWorldChange = false;

    // --- Module 5: Compatibility Guard & HUD ---
    public boolean enableModCompatibilityGuard = true;
    public boolean showStatsToastOnPresetSwitch = true;
    public boolean showFpsHud = true;
    public boolean showFpsHudBackground = true;
    public int fpsHudUpdateIntervalMs = 400;

    public static SnapFpsConfig get() {
        return instance;
    }

    public static void init(Path configDir) {
        if (configDir != null) {
            configPath = configDir.resolve("snapfps.json");
        }
        load();
    }

    public static void load() {
        if (Files.exists(configPath)) {
            try (Reader reader = Files.newBufferedReader(configPath)) {
                SnapFpsConfig loaded = GSON.fromJson(reader, SnapFpsConfig.class);
                if (loaded != null) {
                    if (loaded.preset == null) {
                        loaded.preset = SnapFpsPreset.BALANCED;
                    }
                    loaded.clamp();
                    instance = loaded;
                }
            } catch (Exception ignored) {
                // Keep defaults on corrupted JSON and rewrite cleanly below
            }
        }
        save();
    }

    public static void save() {
        instance.clamp();
        try {
            Path parent = configPath.getParent();
            if (parent != null) {
                Files.createDirectories(parent);
            }
            try (Writer writer = Files.newBufferedWriter(configPath)) {
                GSON.toJson(instance, writer);
            }
        } catch (IOException ignored) {
        }
    }

    public void applyPreset(SnapFpsPreset newPreset) {
        if (newPreset == null) {
            return;
        }
        this.preset = newPreset;
        switch (newPreset) {
            case SAFE:
                enableBlockEntityCulling = true;
                enableFrustumCheckForBlockEntities = true;
                blockEntityCullDistance = 64;
                keepImportantGlowingBlockEntities = true;
                enableStaticDecorativeEntityCulling = true;
                staticEntityCullDistance = 64;
                enableRaycastOcclusionCulling = true;
                occlusionMinOpaqueLayers = 2;
                occlusionMaxDistance = 40;
                hostileMobSafetyRadius = 16;
                enableFarAnimationThrottle = true;
                animationThrottleStartDistance = 40;
                animationThrottleMaxDistance = 64;
                animationThrottleTickDivisor = 2; // 10 Hz
                throttleOffscreenAnimations = true;

                enableAdaptiveParticleLimiter = true;
                targetFps = 60;
                lowFpsParticlePercent = 50;
                maxActiveParticles = 2000;
                preservePriorityParticles = true;
                enableSoundDeduplicator = true;
                maxSameSoundPerTick = 4;
                soundDedupRadiusBlocks = 10;

                enableBiomeColorCache = true;
                biomeCacheTtlTicks = 20;
                enableLightLookupCache = true;
                lightCacheTtlTicks = 2;
                enableClientPushSkip = true;
                clientPushSkipDistance = 32;
                skipClientPushForIdleEntities = true;
                enableSignTextCulling = true;
                signTextCullDistance = 32;
                enableNametagCulling = true;
                nametagCullDistance = 32;

                enableDimensionSwitchCleanup = true;
                enableFastWorldExitCleanup = true;
                enableChunkUnloadCacheCleanup = true;
                enableGcHintOnWorldChange = false;
                enableModCompatibilityGuard = true;
                break;
            case BALANCED:
                enableBlockEntityCulling = true;
                enableFrustumCheckForBlockEntities = true;
                blockEntityCullDistance = 48;
                keepImportantGlowingBlockEntities = true;
                enableStaticDecorativeEntityCulling = true;
                staticEntityCullDistance = 48;
                enableRaycastOcclusionCulling = true;
                occlusionMinOpaqueLayers = 2;
                occlusionMaxDistance = 48;
                hostileMobSafetyRadius = 16;
                enableFarAnimationThrottle = true;
                animationThrottleStartDistance = 32;
                animationThrottleMaxDistance = 64;
                animationThrottleTickDivisor = 4; // 5 Hz
                throttleOffscreenAnimations = true;

                enableAdaptiveParticleLimiter = true;
                targetFps = 60;
                lowFpsParticlePercent = 40;
                maxActiveParticles = 1750;
                preservePriorityParticles = true;
                enableSoundDeduplicator = true;
                maxSameSoundPerTick = 3;
                soundDedupRadiusBlocks = 12;

                enableBiomeColorCache = true;
                biomeCacheTtlTicks = 20;
                enableLightLookupCache = true;
                lightCacheTtlTicks = 2;
                enableClientPushSkip = true;
                clientPushSkipDistance = 24;
                skipClientPushForIdleEntities = true;
                enableSignTextCulling = true;
                signTextCullDistance = 28;
                enableNametagCulling = true;
                nametagCullDistance = 28;

                enableDimensionSwitchCleanup = true;
                enableFastWorldExitCleanup = true;
                enableChunkUnloadCacheCleanup = true;
                enableGcHintOnWorldChange = false;
                enableModCompatibilityGuard = true;
                break;
            case POTATO:
                enableBlockEntityCulling = true;
                enableFrustumCheckForBlockEntities = true;
                blockEntityCullDistance = 32;
                keepImportantGlowingBlockEntities = true;
                enableStaticDecorativeEntityCulling = true;
                staticEntityCullDistance = 32;
                enableRaycastOcclusionCulling = true;
                occlusionMinOpaqueLayers = 2;
                occlusionMaxDistance = 56;
                hostileMobSafetyRadius = 16;
                enableFarAnimationThrottle = true;
                animationThrottleStartDistance = 20;
                animationThrottleMaxDistance = 64;
                animationThrottleTickDivisor = 4; // 5 Hz
                throttleOffscreenAnimations = true;

                enableAdaptiveParticleLimiter = true;
                targetFps = 60;
                lowFpsParticlePercent = 30;
                maxActiveParticles = 1500;
                preservePriorityParticles = true;
                enableSoundDeduplicator = true;
                maxSameSoundPerTick = 2;
                soundDedupRadiusBlocks = 16;

                enableBiomeColorCache = true;
                biomeCacheTtlTicks = 40;
                enableLightLookupCache = true;
                lightCacheTtlTicks = 3;
                enableClientPushSkip = true;
                clientPushSkipDistance = 12;
                skipClientPushForIdleEntities = true;
                enableSignTextCulling = true;
                signTextCullDistance = 24;
                enableNametagCulling = true;
                nametagCullDistance = 24;

                enableDimensionSwitchCleanup = true;
                enableFastWorldExitCleanup = true;
                enableChunkUnloadCacheCleanup = true;
                enableGcHintOnWorldChange = true;
                enableModCompatibilityGuard = true;
                break;
        }
        clamp();
    }

    public void clamp() {
        blockEntityCullDistance = clampInt(blockEntityCullDistance, 16, 128);
        staticEntityCullDistance = clampInt(staticEntityCullDistance, 16, 128);
        occlusionMinOpaqueLayers = clampInt(occlusionMinOpaqueLayers, 1, 4);
        occlusionMaxDistance = clampInt(occlusionMaxDistance, 16, 96);
        hostileMobSafetyRadius = clampInt(hostileMobSafetyRadius, 8, 32);
        animationThrottleStartDistance = clampInt(animationThrottleStartDistance, 12, 64);
        animationThrottleMaxDistance = clampInt(animationThrottleMaxDistance, animationThrottleStartDistance, 128);
        if (animationThrottleTickDivisor < 2) animationThrottleTickDivisor = 2;
        if (animationThrottleTickDivisor > 6) animationThrottleTickDivisor = 6;

        targetFps = clampInt(targetFps, 20, 240);
        lowFpsParticlePercent = clampInt(lowFpsParticlePercent, 10, 100);
        maxActiveParticles = clampInt(maxActiveParticles, 250, 16384);

        maxSameSoundPerTick = clampInt(maxSameSoundPerTick, 1, 16);
        soundDedupRadiusBlocks = clampInt(soundDedupRadiusBlocks, 4, 32);

        biomeCacheTtlTicks = clampInt(biomeCacheTtlTicks, 1, 200);
        lightCacheTtlTicks = clampInt(lightCacheTtlTicks, 1, 10);
        clientPushSkipDistance = clampInt(clientPushSkipDistance, 4, 64);
        signTextCullDistance = clampInt(signTextCullDistance, 8, 64);
        nametagCullDistance = clampInt(nametagCullDistance, 8, 64);
        fpsHudUpdateIntervalMs = clampInt(fpsHudUpdateIntervalMs, 100, 2000);
    }

    private static int clampInt(int value, int min, int max) {
        return Math.max(min, Math.min(max, value));
    }
}
