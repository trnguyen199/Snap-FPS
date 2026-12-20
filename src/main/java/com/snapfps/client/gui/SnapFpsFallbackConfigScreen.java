package com.snapfps.client.gui;

import com.snapfps.core.ModCompatState;
import com.snapfps.core.SnapFpsConfig;
import com.snapfps.core.SnapFpsPreset;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.Text;

/**
 * Dependency-free built-in settings screen with 3 Preset buttons (Safe / Balanced / Potato PC)
 * and live toggles/sliders when Cloth Config is not installed.
 */
public class SnapFpsFallbackConfigScreen extends Screen {
    private final Screen parent;

    public SnapFpsFallbackConfigScreen(Screen parent) {
        super(Text.translatable("config.snapfps.title"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        clearChildren();
        SnapFpsConfig cfg = SnapFpsConfig.get();
        int cx = this.width / 2;
        int y = 38;
        int w = 280;
        int h = 20;

        // Preset row (3 buttons side by side)
        int pw = 90;
        addDrawableChild(ButtonWidget.builder(
                Text.literal((cfg.preset == SnapFpsPreset.SAFE ? "[*] " : "") + "Safe"),
                btn -> { cfg.applyPreset(SnapFpsPreset.SAFE); SnapFpsConfig.save(); init(); })
                .dimensions(cx - 140, y, pw, h).build());
        addDrawableChild(ButtonWidget.builder(
                Text.literal((cfg.preset == SnapFpsPreset.BALANCED ? "[*] " : "") + "Balanced"),
                btn -> { cfg.applyPreset(SnapFpsPreset.BALANCED); SnapFpsConfig.save(); init(); })
                .dimensions(cx - 45, y, pw, h).build());
        addDrawableChild(ButtonWidget.builder(
                Text.literal((cfg.preset == SnapFpsPreset.POTATO ? "[*] " : "") + "Potato PC"),
                btn -> { cfg.applyPreset(SnapFpsPreset.POTATO); SnapFpsConfig.save(); init(); })
                .dimensions(cx + 50, y, pw, h).build());
        y += 24;

        addDrawableChild(ButtonWidget.builder(
                Text.literal("BE & Entity Culling: " + (cfg.enableBlockEntityCulling ? "ON (" + cfg.blockEntityCullDistance + "m)" : "OFF")),
                btn -> { cfg.enableBlockEntityCulling = !cfg.enableBlockEntityCulling; cfg.enableStaticDecorativeEntityCulling = cfg.enableBlockEntityCulling; SnapFpsConfig.save(); init(); })
                .dimensions(cx - w / 2, y, w, h).build());
        y += 22;

        addDrawableChild(ButtonWidget.builder(
                Text.literal("Raycast Wall + Mob Occlusion: " + (cfg.enableRaycastOcclusionCulling ? "ON (" + cfg.occlusionMinOpaqueLayers + " walls)" : "OFF")),
                btn -> { cfg.enableRaycastOcclusionCulling = !cfg.enableRaycastOcclusionCulling; cfg.enableMobOcclusionCulling = cfg.enableRaycastOcclusionCulling; SnapFpsConfig.save(); init(); })
                .dimensions(cx - w / 2, y, w, h).build());
        y += 22;

        addDrawableChild(ButtonWidget.builder(
                Text.literal("Shadow/Armor/ItemCluster Culling: " + (cfg.enableEntityShadowCulling && cfg.enableItemClusterCulling ? "ON" : "OFF")),
                btn -> {
                    boolean next = !(cfg.enableEntityShadowCulling && cfg.enableItemClusterCulling);
                    cfg.enableEntityShadowCulling = next;
                    cfg.enableItemClusterCulling = next;
                    cfg.enableDistantFeatureCulling = next;
                    SnapFpsConfig.save();
                    init();
                }).dimensions(cx - w / 2, y, w, h).build());
        y += 22;

        addDrawableChild(ButtonWidget.builder(
                Text.literal("Far Animation Throttle: " + (cfg.enableFarAnimationThrottle ? "ON (" + cfg.animationThrottleStartDistance + "m)" : "OFF")),
                btn -> { cfg.enableFarAnimationThrottle = !cfg.enableFarAnimationThrottle; SnapFpsConfig.save(); init(); })
                .dimensions(cx - w / 2, y, w, h).build());
        y += 22;

        addDrawableChild(ButtonWidget.builder(
                Text.literal("Adaptive Particles: " + (cfg.enableAdaptiveParticleLimiter ? "ON (Max " + cfg.maxActiveParticles + ")" : "OFF")),
                btn -> { cfg.enableAdaptiveParticleLimiter = !cfg.enableAdaptiveParticleLimiter; SnapFpsConfig.save(); init(); })
                .dimensions(cx - w / 2, y, w, h).build());
        y += 22;

        addDrawableChild(ButtonWidget.builder(
                Text.literal("Sound Deduplicator: " + (cfg.enableSoundDeduplicator ? "ON (Max " + cfg.maxSameSoundPerTick + "/tick)" : "OFF")),
                btn -> { cfg.enableSoundDeduplicator = !cfg.enableSoundDeduplicator; SnapFpsConfig.save(); init(); })
                .dimensions(cx - w / 2, y, w, h).build());
        y += 22;

        addDrawableChild(ButtonWidget.builder(
                Text.literal("Biome/Light Cache + Push Skip: " + (cfg.enableBiomeColorCache && cfg.enableClientPushSkip ? "ON" : "OFF")),
                btn -> {
                    boolean next = !(cfg.enableBiomeColorCache && cfg.enableClientPushSkip);
                    cfg.enableBiomeColorCache = next;
                    cfg.enableLightLookupCache = next;
                    cfg.enableClientPushSkip = next;
                    SnapFpsConfig.save();
                    init();
                }).dimensions(cx - w / 2, y, w, h).build());
        y += 22;

        addDrawableChild(ButtonWidget.builder(
                Text.literal("Sign/Nametag Text Culling: " + (cfg.enableSignTextCulling ? "ON (" + cfg.signTextCullDistance + "m)" : "OFF")),
                btn -> {
                    boolean next = !cfg.enableSignTextCulling;
                    cfg.enableSignTextCulling = next;
                    cfg.enableNametagCulling = next;
                    SnapFpsConfig.save();
                    init();
                }).dimensions(cx - w / 2, y, w, h).build());
        y += 22;

        addDrawableChild(ButtonWidget.builder(
                Text.literal("Compat Guard: " + (cfg.enableModCompatibilityGuard ? "ON" : "OFF") + " [" + ModCompatState.get().summaryLine() + "]"),
                btn -> { cfg.enableModCompatibilityGuard = !cfg.enableModCompatibilityGuard; SnapFpsConfig.save(); init(); })
                .dimensions(cx - w / 2, y, w, h).build());
        y += 22;

        addDrawableChild(ButtonWidget.builder(
                Text.literal("FPS HUD: " + (cfg.showFpsHud ? "ON (" + cfg.hudAnchor + ")" : "OFF")
                        + " | Weather/Glint/Details: " + (cfg.enableWeatherOptimization && cfg.enableDistantGlintCulling ? "ON" : "OFF")),
                btn -> {
                    cfg.showFpsHud = !cfg.showFpsHud;
                    SnapFpsConfig.save();
                    init();
                }).dimensions(cx - w / 2, y, w, h).build());
        y += 24;

        addDrawableChild(ButtonWidget.builder(Text.literal("Edit HUD Layout..."),
                btn -> {
                    if (this.client != null) {
                        this.client.setScreen(new SnapFpsHudEditorScreen(this));
                    }
                }).dimensions(cx - 140, y, 136, h).build());

        addDrawableChild(ButtonWidget.builder(Text.translatable("gui.done"), btn -> close())
                .dimensions(cx + 4, y, 136, h).build());
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        super.render(context, mouseX, mouseY, delta);
        context.drawCenteredTextWithShadow(this.textRenderer, this.title, this.width / 2, 16, 0x55FFFF);
    }

    @Override
    public void close() {
        SnapFpsConfig.save();
        if (this.client != null) {
            this.client.setScreen(parent);
        }
    }
}
