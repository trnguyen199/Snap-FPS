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
 * Persistent JSON configuration for SnapFPS v2 (config/snapfps.json).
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
    public boolean enableMobOcclusionCulling = true;
    public int occlusionMinOpaqueLayers = 2;
    public int occlusionMaxDistance = 48;
    public int hostileMobSafetyRadius = 16;

    // v2 Entity Shadow, Item Cluster, Distant Feature & Dynamic Quality
    public boolean enableEntityShadowCulling = true;
    public int entityShadowCullDistance = 20;
    public boolean enableItemClusterCulling = true;
    public int maxRenderedItemsPerCluster = 8;
    public boolean enableDistantFeatureCulling = true;
    public int distantFeatureCullDistance = 28;
    public boolean enableDynamicQualityScaling = true;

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
    public int particleMaxDistance = 36;
    public boolean preservePriorityParticles = true;

    public boolean enableSoundDeduplicator = true;
    public int maxSameSoundPerTick = 3;
    public int soundDedupRadiusBlocks = 12;

    // --- Module 3: Vanilla Loop, Blur & Math Optimization ---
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

    public boolean enableUnfocusedFpsLimit = true;
    public int unfocusedMaxFps = 15;
    public boolean disableGuiBackgroundBlur = false;

    // --- v2.1.0 High-Impact GPU/CPU & 1% Low Optimizations ---
    public boolean enableWeatherOptimization = true;
    public boolean disableWeatherOnLowFps = false;
    public boolean enableDistantGlintCulling = true;
    public int distantGlintCullDistance = 24;
    public boolean enableDistantDetailCulling = true;
    public int distantDetailCullDistance = 28;
    public boolean enableChunkUploadBudget = true;
    public int maxChunkUploadsPerFrame = 16;
    public boolean enableFarBlockEntityTickThrottle = true;
    public int blockEntityTickThrottleDistance = 32;
    public boolean enableCloudOptimization = true;
    public boolean disableCloudsOnPotato = false;
    public boolean enableSecondaryAnimSkip = true;
    public int secondaryAnimSkipDistance = 32;

    // --- Module 4: Memory & Cache Cleanup ---
    public boolean enableDimensionSwitchCleanup = true;
    public boolean enableFastWorldExitCleanup = true;
    public boolean enableChunkUnloadCacheCleanup = true;
    public boolean enableGcHintOnWorldChange = false;

    // --- Module 5: Compatibility Guard & Customizable HUD ---
    public boolean enableModCompatibilityGuard = true;
    public boolean showStatsToastOnPresetSwitch = true;
    public boolean showFpsHud = true;
    public boolean showFpsHudBackground = true;
    public int hudBackgroundOpacity = 56;
    public boolean showFpsInHud = true;
    public boolean showOnePercentLowInHud = true;
    public boolean showFrameTimeInHud = true;
    public int fpsHudUpdateIntervalMs = 400;
    public String hudAnchor = "TOP_RIGHT"; // TOP_RIGHT, TOP_LEFT, BOTTOM_RIGHT, BOTTOM_LEFT, CUSTOM
    public float hudCustomX = 0.92f;
    public float hudCustomY = 0.04f;
    public float hudScale = 1.0f;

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
                enableMobOcclusionCulling = true;
                occlusionMinOpaqueLayers = 2;
                occlusionMaxDistance = 40;
                hostileMobSafetyRadius = 16;

                enableEntityShadowCulling = true;
                entityShadowCullDistance = 28;
                enableItemClusterCulling = true;
                maxRenderedItemsPerCluster = 12;
                enableDistantFeatureCulling = true;
                distantFeatureCullDistance = 36;
                enableDynamicQualityScaling = false;

                enableFarAnimationThrottle = true;
                animationThrottleStartDistance = 40;
                animationThrottleMaxDistance = 64;
                animationThrottleTickDivisor = 2; // 10 Hz
                throttleOffscreenAnimations = true;

                enableAdaptiveParticleLimiter = true;
                targetFps = 60;
                lowFpsParticlePercent = 50;
                maxActiveParticles = 2000;
                particleMaxDistance = 48;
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
                enableUnfocusedFpsLimit = true;
                unfocusedMaxFps = 15;
                disableGuiBackgroundBlur = false;

                enableWeatherOptimization = true;
                disableWeatherOnLowFps = false;
                enableDistantGlintCulling = true;
                distantGlintCullDistance = 24;
                enableDistantDetailCulling = true;
                distantDetailCullDistance = 28;
                enableChunkUploadBudget = true;
                maxChunkUploadsPerFrame = 16;
                enableFarBlockEntityTickThrottle = true;
                blockEntityTickThrottleDistance = 32;
                enableCloudOptimization = true;
                disableCloudsOnPotato = false;
                enableSecondaryAnimSkip = true;
                secondaryAnimSkipDistance = 32;

                enableWeatherOptimization = true;
                disableWeatherOnLowFps = false;
                enableDistantGlintCulling = true;
                distantGlintCullDistance = 32;
                enableDistantDetailCulling = true;
                distantDetailCullDistance = 36;
                enableChunkUploadBudget = true;
                maxChunkUploadsPerFrame = 24;
                enableFarBlockEntityTickThrottle = true;
                blockEntityTickThrottleDistance = 40;
                enableCloudOptimization = false;
                disableCloudsOnPotato = false;
                enableSecondaryAnimSkip = true;
                secondaryAnimSkipDistance = 40;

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
                enableMobOcclusionCulling = true;
                occlusionMinOpaqueLayers = 2;
                occlusionMaxDistance = 48;
                hostileMobSafetyRadius = 16;

                enableEntityShadowCulling = true;
                entityShadowCullDistance = 20;
                enableItemClusterCulling = true;
                maxRenderedItemsPerCluster = 8;
                enableDistantFeatureCulling = true;
                distantFeatureCullDistance = 28;
                enableDynamicQualityScaling = true;

                enableFarAnimationThrottle = true;
                animationThrottleStartDistance = 32;
                animationThrottleMaxDistance = 64;
                animationThrottleTickDivisor = 4; // 5 Hz
                throttleOffscreenAnimations = true;

                enableAdaptiveParticleLimiter = true;
                targetFps = 60;
                lowFpsParticlePercent = 40;
                maxActiveParticles = 1750;
                particleMaxDistance = 36;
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
                enableUnfocusedFpsLimit = true;
                unfocusedMaxFps = 15;
                disableGuiBackgroundBlur = false;

                enableWeatherOptimization = true;
                disableWeatherOnLowFps = false;
                enableDistantGlintCulling = true;
                distantGlintCullDistance = 24;
                enableDistantDetailCulling = true;
                distantDetailCullDistance = 28;
                enableChunkUploadBudget = true;
                maxChunkUploadsPerFrame = 16;
                enableFarBlockEntityTickThrottle = true;
                blockEntityTickThrottleDistance = 32;
                enableCloudOptimization = true;
                disableCloudsOnPotato = false;
                enableSecondaryAnimSkip = true;
                secondaryAnimSkipDistance = 32;

                enableWeatherOptimization = true;
                disableWeatherOnLowFps = false;
                enableDistantGlintCulling = true;
                distantGlintCullDistance = 32;
                enableDistantDetailCulling = true;
                distantDetailCullDistance = 36;
                enableChunkUploadBudget = true;
                maxChunkUploadsPerFrame = 24;
                enableFarBlockEntityTickThrottle = true;
                blockEntityTickThrottleDistance = 40;
                enableCloudOptimization = false;
                disableCloudsOnPotato = false;
                enableSecondaryAnimSkip = true;
                secondaryAnimSkipDistance = 40;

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
                enableMobOcclusionCulling = true;
                occlusionMinOpaqueLayers = 2;
                occlusionMaxDistance = 56;
                hostileMobSafetyRadius = 16;

                enableEntityShadowCulling = true;
                entityShadowCullDistance = 12;
                enableItemClusterCulling = true;
                maxRenderedItemsPerCluster = 4;
                enableDistantFeatureCulling = true;
                distantFeatureCullDistance = 20;
                enableDynamicQualityScaling = true;

                enableFarAnimationThrottle = true;
                animationThrottleStartDistance = 20;
                animationThrottleMaxDistance = 64;
                animationThrottleTickDivisor = 4; // 5 Hz
                throttleOffscreenAnimations = true;

                enableAdaptiveParticleLimiter = true;
                targetFps = 60;
                lowFpsParticlePercent = 30;
                maxActiveParticles = 1500;
                particleMaxDistance = 24;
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
                enableUnfocusedFpsLimit = true;
                unfocusedMaxFps = 10;
                disableGuiBackgroundBlur = true;

                enableWeatherOptimization = true;
                disableWeatherOnLowFps = true;
                enableDistantGlintCulling = true;
                distantGlintCullDistance = 16;
                enableDistantDetailCulling = true;
                distantDetailCullDistance = 20;
                enableChunkUploadBudget = true;
                maxChunkUploadsPerFrame = 8;
                enableFarBlockEntityTickThrottle = true;
                blockEntityTickThrottleDistance = 24;
                enableCloudOptimization = true;
                disableCloudsOnPotato = true;
                enableSecondaryAnimSkip = true;
                secondaryAnimSkipDistance = 24;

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

        entityShadowCullDistance = clampInt(entityShadowCullDistance, 8, 64);
        maxRenderedItemsPerCluster = clampInt(maxRenderedItemsPerCluster, 1, 32);
        distantFeatureCullDistance = clampInt(distantFeatureCullDistance, 12, 64);

        animationThrottleStartDistance = clampInt(animationThrottleStartDistance, 12, 64);
        animationThrottleMaxDistance = clampInt(animationThrottleMaxDistance, animationThrottleStartDistance, 128);
        if (animationThrottleTickDivisor < 2) animationThrottleTickDivisor = 2;
        if (animationThrottleTickDivisor > 6) animationThrottleTickDivisor = 6;

        targetFps = clampInt(targetFps, 20, 240);
        lowFpsParticlePercent = clampInt(lowFpsParticlePercent, 10, 100);
        maxActiveParticles = clampInt(maxActiveParticles, 250, 16384);
        particleMaxDistance = clampInt(particleMaxDistance, 12, 96);

        maxSameSoundPerTick = clampInt(maxSameSoundPerTick, 1, 16);
        soundDedupRadiusBlocks = clampInt(soundDedupRadiusBlocks, 4, 32);

        biomeCacheTtlTicks = clampInt(biomeCacheTtlTicks, 1, 200);
        lightCacheTtlTicks = clampInt(lightCacheTtlTicks, 1, 10);
        clientPushSkipDistance = clampInt(clientPushSkipDistance, 4, 64);
        signTextCullDistance = clampInt(signTextCullDistance, 8, 64);
        nametagCullDistance = clampInt(nametagCullDistance, 8, 64);
        unfocusedMaxFps = clampInt(unfocusedMaxFps, 5, 60);

        distantGlintCullDistance = clampInt(distantGlintCullDistance, 8, 64);
        distantDetailCullDistance = clampInt(distantDetailCullDistance, 12, 64);
        maxChunkUploadsPerFrame = clampInt(maxChunkUploadsPerFrame, 4, 64);
        blockEntityTickThrottleDistance = clampInt(blockEntityTickThrottleDistance, 16, 64);
        secondaryAnimSkipDistance = clampInt(secondaryAnimSkipDistance, 16, 64);

        hudBackgroundOpacity = clampInt(hudBackgroundOpacity, 0, 100);
        if (hudScale < 0.75f) hudScale = 0.75f;
        if (hudScale > 2.0f) hudScale = 2.0f;
        if (hudCustomX < 0.0f) hudCustomX = 0.0f;
        if (hudCustomX > 1.0f) hudCustomX = 1.0f;
        if (hudCustomY < 0.0f) hudCustomY = 0.0f;
        if (hudCustomY > 1.0f) hudCustomY = 1.0f;
        if (hudAnchor == null || hudAnchor.isEmpty()) hudAnchor = "TOP_RIGHT";

        fpsHudUpdateIntervalMs = clampInt(fpsHudUpdateIntervalMs, 100, 2000);
    }

    private static int clampInt(int value, int min, int max) {
        return Math.max(min, Math.min(max, value));
    }
}
