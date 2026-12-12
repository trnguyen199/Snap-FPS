package com.snapfps.client.gui;

import com.snapfps.core.ModCompatState;
import com.snapfps.core.SnapFpsConfig;
import com.snapfps.core.SnapFpsPreset;
import net.minecraft.client.gui.DrawableHelper;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.text.LiteralText;
import net.minecraft.text.TranslatableText;

/**
 * Dependency-free built-in settings screen (1.19.2 MatrixStack / ButtonWidget).
 */
public class SnapFpsFallbackConfigScreen extends Screen {
    private final Screen parent;

    public SnapFpsFallbackConfigScreen(Screen parent) {
        super(new TranslatableText("config.snapfps.title"));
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

        int pw = 90;
        addDrawableChild(new ButtonWidget(cx - 140, y, pw, h,
                new LiteralText((cfg.preset == SnapFpsPreset.SAFE ? "[*] " : "") + "Safe"),
                btn -> { cfg.applyPreset(SnapFpsPreset.SAFE); SnapFpsConfig.save(); init(); }));
        addDrawableChild(new ButtonWidget(cx - 45, y, pw, h,
                new LiteralText((cfg.preset == SnapFpsPreset.BALANCED ? "[*] " : "") + "Balanced"),
                btn -> { cfg.applyPreset(SnapFpsPreset.BALANCED); SnapFpsConfig.save(); init(); }));
        addDrawableChild(new ButtonWidget(cx + 50, y, pw, h,
                new LiteralText((cfg.preset == SnapFpsPreset.POTATO ? "[*] " : "") + "Potato PC"),
                btn -> { cfg.applyPreset(SnapFpsPreset.POTATO); SnapFpsConfig.save(); init(); }));
        y += 24;

        addDrawableChild(new ButtonWidget(cx - w / 2, y, w, h,
                new LiteralText("BE & Entity Culling: " + (cfg.enableBlockEntityCulling ? "ON (" + cfg.blockEntityCullDistance + "m)" : "OFF")),
                btn -> { cfg.enableBlockEntityCulling = !cfg.enableBlockEntityCulling; cfg.enableStaticDecorativeEntityCulling = cfg.enableBlockEntityCulling; SnapFpsConfig.save(); init(); }));
        y += 22;

        addDrawableChild(new ButtonWidget(cx - w / 2, y, w, h,
                new LiteralText("Raycast Wall Occlusion: " + (cfg.enableRaycastOcclusionCulling ? "ON (" + cfg.occlusionMinOpaqueLayers + " walls)" : "OFF")),
                btn -> { cfg.enableRaycastOcclusionCulling = !cfg.enableRaycastOcclusionCulling; SnapFpsConfig.save(); init(); }));
        y += 22;

        addDrawableChild(new ButtonWidget(cx - w / 2, y, w, h,
                new LiteralText("Far Animation Throttle: " + (cfg.enableFarAnimationThrottle ? "ON (" + cfg.animationThrottleStartDistance + "m)" : "OFF")),
                btn -> { cfg.enableFarAnimationThrottle = !cfg.enableFarAnimationThrottle; SnapFpsConfig.save(); init(); }));
        y += 22;

        addDrawableChild(new ButtonWidget(cx - w / 2, y, w, h,
                new LiteralText("Adaptive Particles: " + (cfg.enableAdaptiveParticleLimiter ? "ON (Max " + cfg.maxActiveParticles + ")" : "OFF")),
                btn -> { cfg.enableAdaptiveParticleLimiter = !cfg.enableAdaptiveParticleLimiter; SnapFpsConfig.save(); init(); }));
        y += 22;

        addDrawableChild(new ButtonWidget(cx - w / 2, y, w, h,
                new LiteralText("Sound Deduplicator: " + (cfg.enableSoundDeduplicator ? "ON (Max " + cfg.maxSameSoundPerTick + "/tick)" : "OFF")),
                btn -> { cfg.enableSoundDeduplicator = !cfg.enableSoundDeduplicator; SnapFpsConfig.save(); init(); }));
        y += 22;

        addDrawableChild(new ButtonWidget(cx - w / 2, y, w, h,
                new LiteralText("Biome/Light Cache + Push Skip: " + (cfg.enableBiomeColorCache && cfg.enableClientPushSkip ? "ON" : "OFF")),
                btn -> {
                    boolean next = !(cfg.enableBiomeColorCache && cfg.enableClientPushSkip);
                    cfg.enableBiomeColorCache = next;
                    cfg.enableLightLookupCache = next;
                    cfg.enableClientPushSkip = next;
                    SnapFpsConfig.save();
                    init();
                }));
        y += 22;

        addDrawableChild(new ButtonWidget(cx - w / 2, y, w, h,
                new LiteralText("Sign/Nametag Text Culling: " + (cfg.enableSignTextCulling ? "ON (" + cfg.signTextCullDistance + "m)" : "OFF")),
                btn -> {
                    boolean next = !cfg.enableSignTextCulling;
                    cfg.enableSignTextCulling = next;
                    cfg.enableNametagCulling = next;
                    SnapFpsConfig.save();
                    init();
                }));
        y += 22;

        addDrawableChild(new ButtonWidget(cx - w / 2, y, w, h,
                new LiteralText("Compat Guard: " + (cfg.enableModCompatibilityGuard ? "ON" : "OFF") + " [" + ModCompatState.get().summaryLine() + "]"),
                btn -> { cfg.enableModCompatibilityGuard = !cfg.enableModCompatibilityGuard; SnapFpsConfig.save(); init(); }));
        y += 22;

        addDrawableChild(new ButtonWidget(cx - w / 2, y, w, h,
                new LiteralText("Top-Right FPS HUD: " + (cfg.showFpsHud ? "ON" : "OFF")),
                btn -> { cfg.showFpsHud = !cfg.showFpsHud; SnapFpsConfig.save(); init(); }));
        y += 26;

        addDrawableChild(new ButtonWidget(cx - 75, y, 150, h,
                new TranslatableText("gui.done"), btn -> close()));
    }

    @Override
    public void render(MatrixStack matrices, int mouseX, int mouseY, float delta) {
        renderBackground(matrices);
        super.render(matrices, mouseX, mouseY, delta);
        DrawableHelper.drawCenteredText(matrices, this.textRenderer, this.title, this.width / 2, 16, 0x55FFFF);
    }

    @Override
    public void close() {
        SnapFpsConfig.save();
        if (this.client != null) {
            this.client.setScreen(parent);
        }
    }
}
