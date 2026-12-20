package com.snapfps.client.gui;

import com.snapfps.core.ModCompatState;
import com.snapfps.core.SnapFpsConfig;
import com.snapfps.core.SnapFpsPreset;
import me.shedaniel.clothconfig2.api.ConfigBuilder;
import me.shedaniel.clothconfig2.api.ConfigCategory;
import me.shedaniel.clothconfig2.api.ConfigEntryBuilder;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;

/**
 * Cloth Config GUI for SnapFPS with Preset selector (Safe / Balanced / Potato PC)
 * and live toggles/sliders for all 5 optimization modules.
 */
public final class ClothConfigScreenBuilder {
    private ClothConfigScreenBuilder() {}

    public static Screen build(Screen parent) {
        SnapFpsConfig cfg = SnapFpsConfig.get();
        SnapFpsPreset initialPreset = cfg.preset;
        final boolean[] presetChanged = {false};

        ConfigBuilder builder = ConfigBuilder.create()
                .setParentScreen(parent)
                .setTitle(Text.translatable("config.snapfps.title"));
        builder.setSavingRunnable(SnapFpsConfig::save);

        ConfigEntryBuilder eb = builder.entryBuilder();

        // 0. Presets & Compatibility Guard
        ConfigCategory general = builder.getOrCreateCategory(Text.translatable("config.snapfps.category.general"));
        general.addEntry(eb.startEnumSelector(
                        Text.translatable("config.snapfps.preset"),
                        SnapFpsPreset.class,
                        cfg.preset)
                .setDefaultValue(SnapFpsPreset.BALANCED)
                .setEnumNameProvider(p -> Text.translatable("config.snapfps.preset." + ((SnapFpsPreset) p).id()))
                .setTooltip(Text.translatable("config.snapfps.preset.tooltip"))
                .setSaveConsumer(val -> {
                    if (val != initialPreset) {
                        presetChanged[0] = true;
                        cfg.applyPreset(val);
                    }
                })
                .build());
        general.addEntry(eb.startBooleanToggle(
                        Text.translatable("config.snapfps.compat_guard"),
                        cfg.enableModCompatibilityGuard)
                .setDefaultValue(true)
                .setTooltip(Text.literal("Detected: " + ModCompatState.get().summaryLine()))
                .setSaveConsumer(v -> { if (!presetChanged[0]) cfg.enableModCompatibilityGuard = v; })
                .build());
        general.addEntry(eb.startBooleanToggle(
                        Text.translatable("config.snapfps.show_fps_hud"),
                        cfg.showFpsHud)
                .setDefaultValue(true)
                .setSaveConsumer(v -> { cfg.showFpsHud = v; })
                .build());
        general.addEntry(eb.startBooleanToggle(
                        Text.translatable("config.snapfps.show_fps_hud_bg"),
                        cfg.showFpsHudBackground)
                .setDefaultValue(true)
                .setSaveConsumer(v -> { cfg.showFpsHudBackground = v; })
                .build());
        general.addEntry(eb.startBooleanToggle(
                        Text.translatable("config.snapfps.show_fps_in_hud"),
                        cfg.showFpsInHud)
                .setDefaultValue(true)
                .setSaveConsumer(v -> { cfg.showFpsInHud = v; })
                .build());
        general.addEntry(eb.startBooleanToggle(
                        Text.translatable("config.snapfps.show_one_percent_low"),
                        cfg.showOnePercentLowInHud)
                .setDefaultValue(true)
                .setSaveConsumer(v -> { cfg.showOnePercentLowInHud = v; })
                .build());
        general.addEntry(eb.startBooleanToggle(
                        Text.translatable("config.snapfps.show_frame_time"),
                        cfg.showFrameTimeInHud)
                .setDefaultValue(true)
                .setSaveConsumer(v -> { cfg.showFrameTimeInHud = v; })
                .build());
        general.addEntry(eb.startIntSlider(
                        Text.translatable("config.snapfps.hud_bg_opacity"),
                        cfg.hudBackgroundOpacity, 0, 100)
                .setDefaultValue(56)
                .setSaveConsumer(v -> { cfg.hudBackgroundOpacity = v; })
                .build());
        general.addEntry(eb.startIntSlider(
                        Text.translatable("config.snapfps.hud_scale_pct"),
                        Math.round(cfg.hudScale * 100f), 75, 200)
                .setDefaultValue(100)
                .setSaveConsumer(v -> { cfg.hudScale = v / 100.0f; })
                .build());
        general.addEntry(eb.startSelector(
                        Text.translatable("config.snapfps.hud_anchor"),
                        new String[]{"TOP_RIGHT", "TOP_LEFT", "BOTTOM_RIGHT", "BOTTOM_LEFT", "CUSTOM"},
                        cfg.hudAnchor)
                .setDefaultValue("TOP_RIGHT")
                .setSaveConsumer(v -> { cfg.hudAnchor = v; })
                .build());
        general.addEntry(eb.startIntSlider(
                        Text.translatable("config.snapfps.fps_hud_interval"),
                        cfg.fpsHudUpdateIntervalMs, 100, 1500)
                .setDefaultValue(400)
                .setSaveConsumer(v -> { cfg.fpsHudUpdateIntervalMs = v; })
                .build());
        general.addEntry(eb.startBooleanToggle(
                        Text.translatable("config.snapfps.dynamic_quality"),
                        cfg.enableDynamicQualityScaling)
                .setDefaultValue(true)
                .setSaveConsumer(v -> { if (!presetChanged[0]) cfg.enableDynamicQualityScaling = v; })
                .build());

        // 1. Render & Culling
        ConfigCategory culling = builder.getOrCreateCategory(Text.translatable("config.snapfps.category.culling"));
        culling.addEntry(eb.startBooleanToggle(Text.translatable("config.snapfps.be_culling"), cfg.enableBlockEntityCulling)
                .setDefaultValue(true)
                .setSaveConsumer(v -> { if (!presetChanged[0]) cfg.enableBlockEntityCulling = v; })
                .build());
        culling.addEntry(eb.startBooleanToggle(Text.translatable("config.snapfps.be_frustum"), cfg.enableFrustumCheckForBlockEntities)
                .setDefaultValue(true)
                .setSaveConsumer(v -> { if (!presetChanged[0]) cfg.enableFrustumCheckForBlockEntities = v; })
                .build());
        culling.addEntry(eb.startIntSlider(Text.translatable("config.snapfps.be_distance"), cfg.blockEntityCullDistance, 16, 128)
                .setDefaultValue(48)
                .setSaveConsumer(v -> { if (!presetChanged[0]) cfg.blockEntityCullDistance = v; })
                .build());
        culling.addEntry(eb.startBooleanToggle(Text.translatable("config.snapfps.keep_glowing_be"), cfg.keepImportantGlowingBlockEntities)
                .setDefaultValue(true)
                .setSaveConsumer(v -> { if (!presetChanged[0]) cfg.keepImportantGlowingBlockEntities = v; })
                .build());
        culling.addEntry(eb.startBooleanToggle(Text.translatable("config.snapfps.static_entity_culling"), cfg.enableStaticDecorativeEntityCulling)
                .setDefaultValue(true)
                .setSaveConsumer(v -> { if (!presetChanged[0]) cfg.enableStaticDecorativeEntityCulling = v; })
                .build());
        culling.addEntry(eb.startIntSlider(Text.translatable("config.snapfps.static_entity_distance"), cfg.staticEntityCullDistance, 16, 128)
                .setDefaultValue(48)
                .setSaveConsumer(v -> { if (!presetChanged[0]) cfg.staticEntityCullDistance = v; })
                .build());
        culling.addEntry(eb.startBooleanToggle(Text.translatable("config.snapfps.raycast_occlusion"), cfg.enableRaycastOcclusionCulling)
                .setDefaultValue(true)
                .setSaveConsumer(v -> { if (!presetChanged[0]) cfg.enableRaycastOcclusionCulling = v; })
                .build());
        culling.addEntry(eb.startBooleanToggle(Text.translatable("config.snapfps.mob_occlusion"), cfg.enableMobOcclusionCulling)
                .setDefaultValue(true)
                .setSaveConsumer(v -> { if (!presetChanged[0]) cfg.enableMobOcclusionCulling = v; })
                .build());
        culling.addEntry(eb.startBooleanToggle(Text.translatable("config.snapfps.shadow_culling"), cfg.enableEntityShadowCulling)
                .setDefaultValue(true)
                .setSaveConsumer(v -> { if (!presetChanged[0]) cfg.enableEntityShadowCulling = v; })
                .build());
        culling.addEntry(eb.startIntSlider(Text.translatable("config.snapfps.shadow_distance"), cfg.entityShadowCullDistance, 8, 64)
                .setDefaultValue(20)
                .setSaveConsumer(v -> { if (!presetChanged[0]) cfg.entityShadowCullDistance = v; })
                .build());
        culling.addEntry(eb.startBooleanToggle(Text.translatable("config.snapfps.item_cluster_cull"), cfg.enableItemClusterCulling)
                .setDefaultValue(true)
                .setSaveConsumer(v -> { if (!presetChanged[0]) cfg.enableItemClusterCulling = v; })
                .build());
        culling.addEntry(eb.startIntSlider(Text.translatable("config.snapfps.item_cluster_max"), cfg.maxRenderedItemsPerCluster, 1, 32)
                .setDefaultValue(8)
                .setSaveConsumer(v -> { if (!presetChanged[0]) cfg.maxRenderedItemsPerCluster = v; })
                .build());
        culling.addEntry(eb.startBooleanToggle(Text.translatable("config.snapfps.distant_feature_cull"), cfg.enableDistantFeatureCulling)
                .setDefaultValue(true)
                .setSaveConsumer(v -> { if (!presetChanged[0]) cfg.enableDistantFeatureCulling = v; })
                .build());
        culling.addEntry(eb.startIntSlider(Text.translatable("config.snapfps.distant_feature_dist"), cfg.distantFeatureCullDistance, 12, 64)
                .setDefaultValue(28)
                .setSaveConsumer(v -> { if (!presetChanged[0]) cfg.distantFeatureCullDistance = v; })
                .build());
        culling.addEntry(eb.startIntSlider(Text.translatable("config.snapfps.occlusion_layers"), cfg.occlusionMinOpaqueLayers, 1, 4)
                .setDefaultValue(2)
                .setSaveConsumer(v -> { if (!presetChanged[0]) cfg.occlusionMinOpaqueLayers = v; })
                .build());
        culling.addEntry(eb.startIntSlider(Text.translatable("config.snapfps.hostile_safety_radius"), cfg.hostileMobSafetyRadius, 8, 32)
                .setDefaultValue(16)
                .setSaveConsumer(v -> { if (!presetChanged[0]) cfg.hostileMobSafetyRadius = v; })
                .build());
        culling.addEntry(eb.startBooleanToggle(Text.translatable("config.snapfps.far_anim_throttle"), cfg.enableFarAnimationThrottle)
                .setDefaultValue(true)
                .setSaveConsumer(v -> { if (!presetChanged[0]) cfg.enableFarAnimationThrottle = v; })
                .build());
        culling.addEntry(eb.startIntSlider(Text.translatable("config.snapfps.anim_start_dist"), cfg.animationThrottleStartDistance, 16, 64)
                .setDefaultValue(32)
                .setSaveConsumer(v -> { if (!presetChanged[0]) cfg.animationThrottleStartDistance = v; })
                .build());
        culling.addEntry(eb.startIntSlider(Text.translatable("config.snapfps.anim_divisor"), cfg.animationThrottleTickDivisor, 2, 6)
                .setDefaultValue(4)
                .setSaveConsumer(v -> { if (!presetChanged[0]) cfg.animationThrottleTickDivisor = v; })
                .build());

        // 2. Adaptive Particles & Sound Deduplication
        ConfigCategory particlesAudio = builder.getOrCreateCategory(Text.translatable("config.snapfps.category.particles_audio"));
        particlesAudio.addEntry(eb.startBooleanToggle(Text.translatable("config.snapfps.adaptive_particles"), cfg.enableAdaptiveParticleLimiter)
                .setDefaultValue(true)
                .setSaveConsumer(v -> { if (!presetChanged[0]) cfg.enableAdaptiveParticleLimiter = v; })
                .build());
        particlesAudio.addEntry(eb.startIntSlider(Text.translatable("config.snapfps.target_fps"), cfg.targetFps, 30, 165)
                .setDefaultValue(60)
                .setSaveConsumer(v -> { if (!presetChanged[0]) cfg.targetFps = v; })
                .build());
        particlesAudio.addEntry(eb.startIntSlider(Text.translatable("config.snapfps.low_fps_particle_pct"), cfg.lowFpsParticlePercent, 10, 100)
                .setDefaultValue(40)
                .setSaveConsumer(v -> { if (!presetChanged[0]) cfg.lowFpsParticlePercent = v; })
                .build());
        particlesAudio.addEntry(eb.startIntSlider(Text.translatable("config.snapfps.max_particles"), cfg.maxActiveParticles, 500, 8000)
                .setDefaultValue(1750)
                .setSaveConsumer(v -> { if (!presetChanged[0]) cfg.maxActiveParticles = v; })
                .build());
        particlesAudio.addEntry(eb.startIntSlider(Text.translatable("config.snapfps.particle_max_dist"), cfg.particleMaxDistance, 12, 96)
                .setDefaultValue(36)
                .setSaveConsumer(v -> { if (!presetChanged[0]) cfg.particleMaxDistance = v; })
                .build());
        particlesAudio.addEntry(eb.startBooleanToggle(Text.translatable("config.snapfps.priority_particles"), cfg.preservePriorityParticles)
                .setDefaultValue(true)
                .setSaveConsumer(v -> { if (!presetChanged[0]) cfg.preservePriorityParticles = v; })
                .build());
        particlesAudio.addEntry(eb.startBooleanToggle(Text.translatable("config.snapfps.sound_dedup"), cfg.enableSoundDeduplicator)
                .setDefaultValue(true)
                .setSaveConsumer(v -> { if (!presetChanged[0]) cfg.enableSoundDeduplicator = v; })
                .build());
        particlesAudio.addEntry(eb.startIntSlider(Text.translatable("config.snapfps.max_same_sound"), cfg.maxSameSoundPerTick, 1, 10)
                .setDefaultValue(3)
                .setSaveConsumer(v -> { if (!presetChanged[0]) cfg.maxSameSoundPerTick = v; })
                .build());

        // 3. Vanilla Loop & Text Culling
        ConfigCategory cpuText = builder.getOrCreateCategory(Text.translatable("config.snapfps.category.cpu_text"));
        cpuText.addEntry(eb.startBooleanToggle(Text.translatable("config.snapfps.biome_cache"), cfg.enableBiomeColorCache)
                .setDefaultValue(true)
                .setSaveConsumer(v -> { if (!presetChanged[0]) cfg.enableBiomeColorCache = v; })
                .build());
        cpuText.addEntry(eb.startBooleanToggle(Text.translatable("config.snapfps.light_cache"), cfg.enableLightLookupCache)
                .setDefaultValue(true)
                .setSaveConsumer(v -> { if (!presetChanged[0]) cfg.enableLightLookupCache = v; })
                .build());
        cpuText.addEntry(eb.startBooleanToggle(Text.translatable("config.snapfps.client_push_skip"), cfg.enableClientPushSkip)
                .setDefaultValue(true)
                .setSaveConsumer(v -> { if (!presetChanged[0]) cfg.enableClientPushSkip = v; })
                .build());
        cpuText.addEntry(eb.startIntSlider(Text.translatable("config.snapfps.client_push_dist"), cfg.clientPushSkipDistance, 8, 64)
                .setDefaultValue(24)
                .setSaveConsumer(v -> { if (!presetChanged[0]) cfg.clientPushSkipDistance = v; })
                .build());
        cpuText.addEntry(eb.startBooleanToggle(Text.translatable("config.snapfps.sign_text_cull"), cfg.enableSignTextCulling)
                .setDefaultValue(true)
                .setSaveConsumer(v -> { if (!presetChanged[0]) cfg.enableSignTextCulling = v; })
                .build());
        cpuText.addEntry(eb.startIntSlider(Text.translatable("config.snapfps.sign_text_dist"), cfg.signTextCullDistance, 12, 64)
                .setDefaultValue(28)
                .setSaveConsumer(v -> { if (!presetChanged[0]) cfg.signTextCullDistance = v; })
                .build());
        cpuText.addEntry(eb.startBooleanToggle(Text.translatable("config.snapfps.nametag_cull"), cfg.enableNametagCulling)
                .setDefaultValue(true)
                .setSaveConsumer(v -> { if (!presetChanged[0]) cfg.enableNametagCulling = v; })
                .build());
        cpuText.addEntry(eb.startIntSlider(Text.translatable("config.snapfps.nametag_dist"), cfg.nametagCullDistance, 12, 64)
                .setDefaultValue(28)
                .setSaveConsumer(v -> { if (!presetChanged[0]) cfg.nametagCullDistance = v; })
                .build());
        cpuText.addEntry(eb.startBooleanToggle(Text.translatable("config.snapfps.unfocused_fps_limit"), cfg.enableUnfocusedFpsLimit)
                .setDefaultValue(true)
                .setSaveConsumer(v -> { if (!presetChanged[0]) cfg.enableUnfocusedFpsLimit = v; })
                .build());
        cpuText.addEntry(eb.startIntSlider(Text.translatable("config.snapfps.unfocused_max_fps"), cfg.unfocusedMaxFps, 5, 60)
                .setDefaultValue(15)
                .setSaveConsumer(v -> { if (!presetChanged[0]) cfg.unfocusedMaxFps = v; })
                .build());
        cpuText.addEntry(eb.startBooleanToggle(Text.translatable("config.snapfps.disable_gui_blur"), cfg.disableGuiBackgroundBlur)
                .setDefaultValue(false)
                .setSaveConsumer(v -> { if (!presetChanged[0]) cfg.disableGuiBackgroundBlur = v; })
                .build());
        cpuText.addEntry(eb.startBooleanToggle(Text.translatable("config.snapfps.weather_opt"), cfg.enableWeatherOptimization)
                .setDefaultValue(true)
                .setSaveConsumer(v -> { if (!presetChanged[0]) cfg.enableWeatherOptimization = v; })
                .build());
        cpuText.addEntry(eb.startBooleanToggle(Text.translatable("config.snapfps.glint_cull"), cfg.enableDistantGlintCulling)
                .setDefaultValue(true)
                .setSaveConsumer(v -> { if (!presetChanged[0]) cfg.enableDistantGlintCulling = v; })
                .build());
        cpuText.addEntry(eb.startIntSlider(Text.translatable("config.snapfps.glint_cull_dist"), cfg.distantGlintCullDistance, 8, 64)
                .setDefaultValue(24)
                .setSaveConsumer(v -> { if (!presetChanged[0]) cfg.distantGlintCullDistance = v; })
                .build());
        cpuText.addEntry(eb.startBooleanToggle(Text.translatable("config.snapfps.detail_cull"), cfg.enableDistantDetailCulling)
                .setDefaultValue(true)
                .setSaveConsumer(v -> { if (!presetChanged[0]) cfg.enableDistantDetailCulling = v; })
                .build());
        cpuText.addEntry(eb.startIntSlider(Text.translatable("config.snapfps.detail_cull_dist"), cfg.distantDetailCullDistance, 12, 64)
                .setDefaultValue(28)
                .setSaveConsumer(v -> { if (!presetChanged[0]) cfg.distantDetailCullDistance = v; })
                .build());
        cpuText.addEntry(eb.startBooleanToggle(Text.translatable("config.snapfps.chunk_budget"), cfg.enableChunkUploadBudget)
                .setDefaultValue(true)
                .setSaveConsumer(v -> { if (!presetChanged[0]) cfg.enableChunkUploadBudget = v; })
                .build());
        cpuText.addEntry(eb.startIntSlider(Text.translatable("config.snapfps.chunk_budget_max"), cfg.maxChunkUploadsPerFrame, 4, 64)
                .setDefaultValue(16)
                .setSaveConsumer(v -> { if (!presetChanged[0]) cfg.maxChunkUploadsPerFrame = v; })
                .build());
        cpuText.addEntry(eb.startBooleanToggle(Text.translatable("config.snapfps.be_tick_throttle"), cfg.enableFarBlockEntityTickThrottle)
                .setDefaultValue(true)
                .setSaveConsumer(v -> { if (!presetChanged[0]) cfg.enableFarBlockEntityTickThrottle = v; })
                .build());
        cpuText.addEntry(eb.startBooleanToggle(Text.translatable("config.snapfps.cloud_opt"), cfg.enableCloudOptimization)
                .setDefaultValue(true)
                .setSaveConsumer(v -> { if (!presetChanged[0]) cfg.enableCloudOptimization = v; })
                .build());
        cpuText.addEntry(eb.startBooleanToggle(Text.translatable("config.snapfps.secondary_anim_skip"), cfg.enableSecondaryAnimSkip)
                .setDefaultValue(true)
                .setSaveConsumer(v -> { if (!presetChanged[0]) cfg.enableSecondaryAnimSkip = v; })
                .build());

        // 4. Memory & Cache Cleanup
        ConfigCategory memory = builder.getOrCreateCategory(Text.translatable("config.snapfps.category.memory"));
        memory.addEntry(eb.startBooleanToggle(Text.translatable("config.snapfps.dim_switch_cleanup"), cfg.enableDimensionSwitchCleanup)
                .setDefaultValue(true)
                .setSaveConsumer(v -> { if (!presetChanged[0]) cfg.enableDimensionSwitchCleanup = v; })
                .build());
        memory.addEntry(eb.startBooleanToggle(Text.translatable("config.snapfps.world_exit_cleanup"), cfg.enableFastWorldExitCleanup)
                .setDefaultValue(true)
                .setSaveConsumer(v -> { if (!presetChanged[0]) cfg.enableFastWorldExitCleanup = v; })
                .build());
        memory.addEntry(eb.startBooleanToggle(Text.translatable("config.snapfps.chunk_unload_cleanup"), cfg.enableChunkUnloadCacheCleanup)
                .setDefaultValue(true)
                .setSaveConsumer(v -> { if (!presetChanged[0]) cfg.enableChunkUnloadCacheCleanup = v; })
                .build());
        memory.addEntry(eb.startBooleanToggle(Text.translatable("config.snapfps.gc_hint"), cfg.enableGcHintOnWorldChange)
                .setDefaultValue(false)
                .setSaveConsumer(v -> { if (!presetChanged[0]) cfg.enableGcHintOnWorldChange = v; })
                .build());

        return builder.build();
    }
}
