package com.snapfps.client.gui;

import com.snapfps.core.ModCompatState;
import com.snapfps.core.SnapFpsConfig;
import com.snapfps.core.SnapFpsPreset;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/**
 * Dependency-free built-in settings screen for NeoForge 26.1.x (accessible from
 * NeoForge's native Mods -> Config button or /snapfps config).
 */
public class SnapFpsFallbackConfigScreen extends Screen {
    private final Screen parent;

    public SnapFpsFallbackConfigScreen(Screen parent) {
        super(Component.translatable("config.snapfps.title"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        clearWidgets();
        SnapFpsConfig cfg = SnapFpsConfig.get();
        int cx = this.width / 2;
        int y = 38;
        int w = 280;
        int h = 20;

        int pw = 90;
        addRenderableWidget(Button.builder(
                Component.literal((cfg.preset == SnapFpsPreset.SAFE ? "[*] " : "") + "Safe"),
                btn -> { cfg.applyPreset(SnapFpsPreset.SAFE); SnapFpsConfig.save(); init(); })
                .bounds(cx - 140, y, pw, h).build());
        addRenderableWidget(Button.builder(
                Component.literal((cfg.preset == SnapFpsPreset.BALANCED ? "[*] " : "") + "Balanced"),
                btn -> { cfg.applyPreset(SnapFpsPreset.BALANCED); SnapFpsConfig.save(); init(); })
                .bounds(cx - 45, y, pw, h).build());
        addRenderableWidget(Button.builder(
                Component.literal((cfg.preset == SnapFpsPreset.POTATO ? "[*] " : "") + "Potato PC"),
                btn -> { cfg.applyPreset(SnapFpsPreset.POTATO); SnapFpsConfig.save(); init(); })
                .bounds(cx + 50, y, pw, h).build());
        y += 24;

        addRenderableWidget(Button.builder(
                Component.literal("BE & Entity Culling: " + (cfg.enableBlockEntityCulling ? "ON (" + cfg.blockEntityCullDistance + "m)" : "OFF")),
                btn -> { cfg.enableBlockEntityCulling = !cfg.enableBlockEntityCulling; cfg.enableStaticDecorativeEntityCulling = cfg.enableBlockEntityCulling; SnapFpsConfig.save(); init(); })
                .bounds(cx - w / 2, y, w, h).build());
        y += 22;

        addRenderableWidget(Button.builder(
                Component.literal("Raycast Wall Occlusion: " + (cfg.enableRaycastOcclusionCulling ? "ON (" + cfg.occlusionMinOpaqueLayers + " walls)" : "OFF")),
                btn -> { cfg.enableRaycastOcclusionCulling = !cfg.enableRaycastOcclusionCulling; SnapFpsConfig.save(); init(); })
                .bounds(cx - w / 2, y, w, h).build());
        y += 22;

        addRenderableWidget(Button.builder(
                Component.literal("Far Animation Throttle: " + (cfg.enableFarAnimationThrottle ? "ON (" + cfg.animationThrottleStartDistance + "m)" : "OFF")),
                btn -> { cfg.enableFarAnimationThrottle = !cfg.enableFarAnimationThrottle; SnapFpsConfig.save(); init(); })
                .bounds(cx - w / 2, y, w, h).build());
        y += 22;

        addRenderableWidget(Button.builder(
                Component.literal("Adaptive Particles: " + (cfg.enableAdaptiveParticleLimiter ? "ON (Max " + cfg.maxActiveParticles + ")" : "OFF")),
                btn -> { cfg.enableAdaptiveParticleLimiter = !cfg.enableAdaptiveParticleLimiter; SnapFpsConfig.save(); init(); })
                .bounds(cx - w / 2, y, w, h).build());
        y += 22;

        addRenderableWidget(Button.builder(
                Component.literal("Sound Deduplicator: " + (cfg.enableSoundDeduplicator ? "ON (Max " + cfg.maxSameSoundPerTick + "/tick)" : "OFF")),
                btn -> { cfg.enableSoundDeduplicator = !cfg.enableSoundDeduplicator; SnapFpsConfig.save(); init(); })
                .bounds(cx - w / 2, y, w, h).build());
        y += 22;

        addRenderableWidget(Button.builder(
                Component.literal("Biome/Light Cache + Push Skip: " + (cfg.enableBiomeColorCache && cfg.enableClientPushSkip ? "ON" : "OFF")),
                btn -> {
                    boolean next = !(cfg.enableBiomeColorCache && cfg.enableClientPushSkip);
                    cfg.enableBiomeColorCache = next;
                    cfg.enableLightLookupCache = next;
                    cfg.enableClientPushSkip = next;
                    SnapFpsConfig.save();
                    init();
                }).bounds(cx - w / 2, y, w, h).build());
        y += 22;

        addRenderableWidget(Button.builder(
                Component.literal("Sign/Nametag Text Culling: " + (cfg.enableSignTextCulling ? "ON (" + cfg.signTextCullDistance + "m)" : "OFF")),
                btn -> {
                    boolean next = !cfg.enableSignTextCulling;
                    cfg.enableSignTextCulling = next;
                    cfg.enableNametagCulling = next;
                    SnapFpsConfig.save();
                    init();
                }).bounds(cx - w / 2, y, w, h).build());
        y += 22;

        addRenderableWidget(Button.builder(
                Component.literal("Compat Guard: " + (cfg.enableModCompatibilityGuard ? "ON" : "OFF") + " [" + ModCompatState.get().summaryLine() + "]"),
                btn -> { cfg.enableModCompatibilityGuard = !cfg.enableModCompatibilityGuard; SnapFpsConfig.save(); init(); })
                .bounds(cx - w / 2, y, w, h).build());
        y += 22;

        addRenderableWidget(Button.builder(
                Component.literal("Top-Right FPS HUD: " + (cfg.showFpsHud ? "ON" : "OFF")),
                btn -> { cfg.showFpsHud = !cfg.showFpsHud; SnapFpsConfig.save(); init(); })
                .bounds(cx - w / 2, y, w, h).build());
        y += 26;

        addRenderableWidget(Button.builder(Component.translatable("gui.done"), btn -> onClose())
                .bounds(cx - 75, y, 150, h).build());
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        super.extractRenderState(graphics, mouseX, mouseY, partialTick);
        graphics.centeredText(this.font, this.title, this.width / 2, 16, 0xFF55FFFF);
    }

    @Override
    public void onClose() {
        SnapFpsConfig.save();
        if (this.minecraft != null) {
            this.minecraft.setScreen(parent);
        }
    }
}
