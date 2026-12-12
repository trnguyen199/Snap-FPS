package com.snapfps.client.gui;

import com.snapfps.core.ModCompatState;
import com.snapfps.core.SnapFpsConfig;
import com.snapfps.core.SnapFpsPreset;
import me.shedaniel.clothconfig2.api.ConfigBuilder;
import me.shedaniel.clothconfig2.api.ConfigCategory;
import me.shedaniel.clothconfig2.api.ConfigEntryBuilder;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.LiteralText;
import net.minecraft.text.TranslatableText;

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
                .setTitle(new TranslatableText("config.snapfps.title"));
        builder.setSavingRunnable(SnapFpsConfig::save);

        ConfigEntryBuilder eb = builder.entryBuilder();

        // 0. Presets & Compatibility Guard
        ConfigCategory general = builder.getOrCreateCategory(new TranslatableText("config.snapfps.category.general"));
        general.addEntry(eb.startEnumSelector(
                        new TranslatableText("config.snapfps.preset"),
                        SnapFpsPreset.class,
                        cfg.preset)
                .setDefaultValue(SnapFpsPreset.BALANCED)
                .setEnumNameProvider(p -> new TranslatableText("config.snapfps.preset." + ((SnapFpsPreset) p).id()))
                .setTooltip(new TranslatableText("config.snapfps.preset.tooltip"))
                .setSaveConsumer(val -> {
                    if (val != initialPreset) {
                        presetChanged[0] = true;
                        cfg.applyPreset(val);
                    }
                })
                .build());
        general.addEntry(eb.startBooleanToggle(
                        new TranslatableText("config.snapfps.compat_guard"),
                        cfg.enableModCompatibilityGuard)
                .setDefaultValue(true)
                .setTooltip(new LiteralText("Detected: " + ModCompatState.get().summaryLine()))
                .setSaveConsumer(v -> { if (!presetChanged[0]) cfg.enableModCompatibilityGuard = v; })
                .build());
        general.addEntry(eb.startBooleanToggle(
                        new TranslatableText("config.snapfps.show_fps_hud"),
                        cfg.showFpsHud)
                .setDefaultValue(true)
                .setSaveConsumer(v -> { cfg.showFpsHud = v; })
                .build());
        general.addEntry(eb.startBooleanToggle(
                        new TranslatableText("config.snapfps.show_fps_hud_bg"),
                        cfg.showFpsHudBackground)
                .setDefaultValue(true)
                .setSaveConsumer(v -> { cfg.showFpsHudBackground = v; })
                .build());
        general.addEntry(eb.startIntSlider(
                        new TranslatableText("config.snapfps.fps_hud_interval"),
                        cfg.fpsHudUpdateIntervalMs, 100, 1500)
                .setDefaultValue(400)
                .setSaveConsumer(v -> { cfg.fpsHudUpdateIntervalMs = v; })
                .build());

        // 1. Render & Culling
        ConfigCategory culling = builder.getOrCreateCategory(new TranslatableText("config.snapfps.category.culling"));
        culling.addEntry(eb.startBooleanToggle(new TranslatableText("config.snapfps.be_culling"), cfg.enableBlockEntityCulling)
                .setDefaultValue(true)
                .setSaveConsumer(v -> { if (!presetChanged[0]) cfg.enableBlockEntityCulling = v; })
                .build());
        culling.addEntry(eb.startBooleanToggle(new TranslatableText("config.snapfps.be_frustum"), cfg.enableFrustumCheckForBlockEntities)
                .setDefaultValue(true)
                .setSaveConsumer(v -> { if (!presetChanged[0]) cfg.enableFrustumCheckForBlockEntities = v; })
                .build());
        culling.addEntry(eb.startIntSlider(new TranslatableText("config.snapfps.be_distance"), cfg.blockEntityCullDistance, 16, 128)
                .setDefaultValue(48)
                .setSaveConsumer(v -> { if (!presetChanged[0]) cfg.blockEntityCullDistance = v; })
                .build());
        culling.addEntry(eb.startBooleanToggle(new TranslatableText("config.snapfps.keep_glowing_be"), cfg.keepImportantGlowingBlockEntities)
                .setDefaultValue(true)
                .setSaveConsumer(v -> { if (!presetChanged[0]) cfg.keepImportantGlowingBlockEntities = v; })
                .build());
        culling.addEntry(eb.startBooleanToggle(new TranslatableText("config.snapfps.static_entity_culling"), cfg.enableStaticDecorativeEntityCulling)
                .setDefaultValue(true)
                .setSaveConsumer(v -> { if (!presetChanged[0]) cfg.enableStaticDecorativeEntityCulling = v; })
                .build());
        culling.addEntry(eb.startIntSlider(new TranslatableText("config.snapfps.static_entity_distance"), cfg.staticEntityCullDistance, 16, 128)
                .setDefaultValue(48)
                .setSaveConsumer(v -> { if (!presetChanged[0]) cfg.staticEntityCullDistance = v; })
                .build());
        culling.addEntry(eb.startBooleanToggle(new TranslatableText("config.snapfps.raycast_occlusion"), cfg.enableRaycastOcclusionCulling)
                .setDefaultValue(true)
                .setSaveConsumer(v -> { if (!presetChanged[0]) cfg.enableRaycastOcclusionCulling = v; })
                .build());
        culling.addEntry(eb.startIntSlider(new TranslatableText("config.snapfps.occlusion_layers"), cfg.occlusionMinOpaqueLayers, 1, 4)
                .setDefaultValue(2)
                .setSaveConsumer(v -> { if (!presetChanged[0]) cfg.occlusionMinOpaqueLayers = v; })
                .build());
        culling.addEntry(eb.startIntSlider(new TranslatableText("config.snapfps.hostile_safety_radius"), cfg.hostileMobSafetyRadius, 8, 32)
                .setDefaultValue(16)
                .setSaveConsumer(v -> { if (!presetChanged[0]) cfg.hostileMobSafetyRadius = v; })
                .build());
        culling.addEntry(eb.startBooleanToggle(new TranslatableText("config.snapfps.far_anim_throttle"), cfg.enableFarAnimationThrottle)
                .setDefaultValue(true)
                .setSaveConsumer(v -> { if (!presetChanged[0]) cfg.enableFarAnimationThrottle = v; })
                .build());
        culling.addEntry(eb.startIntSlider(new TranslatableText("config.snapfps.anim_start_dist"), cfg.animationThrottleStartDistance, 16, 64)
                .setDefaultValue(32)
                .setSaveConsumer(v -> { if (!presetChanged[0]) cfg.animationThrottleStartDistance = v; })
                .build());
        culling.addEntry(eb.startIntSlider(new TranslatableText("config.snapfps.anim_divisor"), cfg.animationThrottleTickDivisor, 2, 6)
                .setDefaultValue(4)
                .setSaveConsumer(v -> { if (!presetChanged[0]) cfg.animationThrottleTickDivisor = v; })
                .build());

        // 2. Adaptive Particles & Sound Deduplication
        ConfigCategory particlesAudio = builder.getOrCreateCategory(new TranslatableText("config.snapfps.category.particles_audio"));
        particlesAudio.addEntry(eb.startBooleanToggle(new TranslatableText("config.snapfps.adaptive_particles"), cfg.enableAdaptiveParticleLimiter)
                .setDefaultValue(true)
                .setSaveConsumer(v -> { if (!presetChanged[0]) cfg.enableAdaptiveParticleLimiter = v; })
                .build());
        particlesAudio.addEntry(eb.startIntSlider(new TranslatableText("config.snapfps.target_fps"), cfg.targetFps, 30, 165)
                .setDefaultValue(60)
                .setSaveConsumer(v -> { if (!presetChanged[0]) cfg.targetFps = v; })
                .build());
        particlesAudio.addEntry(eb.startIntSlider(new TranslatableText("config.snapfps.low_fps_particle_pct"), cfg.lowFpsParticlePercent, 10, 100)
                .setDefaultValue(40)
                .setSaveConsumer(v -> { if (!presetChanged[0]) cfg.lowFpsParticlePercent = v; })
                .build());
        particlesAudio.addEntry(eb.startIntSlider(new TranslatableText("config.snapfps.max_particles"), cfg.maxActiveParticles, 500, 8000)
                .setDefaultValue(1750)
                .setSaveConsumer(v -> { if (!presetChanged[0]) cfg.maxActiveParticles = v; })
                .build());
        particlesAudio.addEntry(eb.startBooleanToggle(new TranslatableText("config.snapfps.priority_particles"), cfg.preservePriorityParticles)
                .setDefaultValue(true)
                .setSaveConsumer(v -> { if (!presetChanged[0]) cfg.preservePriorityParticles = v; })
                .build());
        particlesAudio.addEntry(eb.startBooleanToggle(new TranslatableText("config.snapfps.sound_dedup"), cfg.enableSoundDeduplicator)
                .setDefaultValue(true)
                .setSaveConsumer(v -> { if (!presetChanged[0]) cfg.enableSoundDeduplicator = v; })
                .build());
        particlesAudio.addEntry(eb.startIntSlider(new TranslatableText("config.snapfps.max_same_sound"), cfg.maxSameSoundPerTick, 1, 10)
                .setDefaultValue(3)
                .setSaveConsumer(v -> { if (!presetChanged[0]) cfg.maxSameSoundPerTick = v; })
                .build());

        // 3. Vanilla Loop & Text Culling
        ConfigCategory cpuText = builder.getOrCreateCategory(new TranslatableText("config.snapfps.category.cpu_text"));
        cpuText.addEntry(eb.startBooleanToggle(new TranslatableText("config.snapfps.biome_cache"), cfg.enableBiomeColorCache)
                .setDefaultValue(true)
                .setSaveConsumer(v -> { if (!presetChanged[0]) cfg.enableBiomeColorCache = v; })
                .build());
        cpuText.addEntry(eb.startBooleanToggle(new TranslatableText("config.snapfps.light_cache"), cfg.enableLightLookupCache)
                .setDefaultValue(true)
                .setSaveConsumer(v -> { if (!presetChanged[0]) cfg.enableLightLookupCache = v; })
                .build());
        cpuText.addEntry(eb.startBooleanToggle(new TranslatableText("config.snapfps.client_push_skip"), cfg.enableClientPushSkip)
                .setDefaultValue(true)
                .setSaveConsumer(v -> { if (!presetChanged[0]) cfg.enableClientPushSkip = v; })
                .build());
        cpuText.addEntry(eb.startIntSlider(new TranslatableText("config.snapfps.client_push_dist"), cfg.clientPushSkipDistance, 8, 64)
                .setDefaultValue(24)
                .setSaveConsumer(v -> { if (!presetChanged[0]) cfg.clientPushSkipDistance = v; })
                .build());
        cpuText.addEntry(eb.startBooleanToggle(new TranslatableText("config.snapfps.sign_text_cull"), cfg.enableSignTextCulling)
                .setDefaultValue(true)
                .setSaveConsumer(v -> { if (!presetChanged[0]) cfg.enableSignTextCulling = v; })
                .build());
        cpuText.addEntry(eb.startIntSlider(new TranslatableText("config.snapfps.sign_text_dist"), cfg.signTextCullDistance, 12, 64)
                .setDefaultValue(28)
                .setSaveConsumer(v -> { if (!presetChanged[0]) cfg.signTextCullDistance = v; })
                .build());
        cpuText.addEntry(eb.startBooleanToggle(new TranslatableText("config.snapfps.nametag_cull"), cfg.enableNametagCulling)
                .setDefaultValue(true)
                .setSaveConsumer(v -> { if (!presetChanged[0]) cfg.enableNametagCulling = v; })
                .build());
        cpuText.addEntry(eb.startIntSlider(new TranslatableText("config.snapfps.nametag_dist"), cfg.nametagCullDistance, 12, 64)
                .setDefaultValue(28)
                .setSaveConsumer(v -> { if (!presetChanged[0]) cfg.nametagCullDistance = v; })
                .build());

        // 4. Memory & Cache Cleanup
        ConfigCategory memory = builder.getOrCreateCategory(new TranslatableText("config.snapfps.category.memory"));
        memory.addEntry(eb.startBooleanToggle(new TranslatableText("config.snapfps.dim_switch_cleanup"), cfg.enableDimensionSwitchCleanup)
                .setDefaultValue(true)
                .setSaveConsumer(v -> { if (!presetChanged[0]) cfg.enableDimensionSwitchCleanup = v; })
                .build());
        memory.addEntry(eb.startBooleanToggle(new TranslatableText("config.snapfps.world_exit_cleanup"), cfg.enableFastWorldExitCleanup)
                .setDefaultValue(true)
                .setSaveConsumer(v -> { if (!presetChanged[0]) cfg.enableFastWorldExitCleanup = v; })
                .build());
        memory.addEntry(eb.startBooleanToggle(new TranslatableText("config.snapfps.chunk_unload_cleanup"), cfg.enableChunkUnloadCacheCleanup)
                .setDefaultValue(true)
                .setSaveConsumer(v -> { if (!presetChanged[0]) cfg.enableChunkUnloadCacheCleanup = v; })
                .build());
        memory.addEntry(eb.startBooleanToggle(new TranslatableText("config.snapfps.gc_hint"), cfg.enableGcHintOnWorldChange)
                .setDefaultValue(false)
                .setSaveConsumer(v -> { if (!presetChanged[0]) cfg.enableGcHintOnWorldChange = v; })
                .build());

        return builder.build();
    }
}
