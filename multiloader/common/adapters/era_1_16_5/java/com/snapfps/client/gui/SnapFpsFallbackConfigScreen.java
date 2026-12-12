package com.snapfps.client.gui;

import com.mojang.blaze3d.matrix.MatrixStack;
import com.snapfps.core.ModCompatState;
import com.snapfps.core.SnapFpsConfig;
import com.snapfps.core.SnapFpsPreset;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.button.Button;
import net.minecraft.util.text.StringTextComponent;
import net.minecraft.util.text.TranslationTextComponent;

/**
 * Dependency-free built-in settings screen (1.16.5 Mojmap MatrixStack / Button).
 */
public class SnapFpsFallbackConfigScreen extends Screen {
    private final Screen parent;

    public SnapFpsFallbackConfigScreen(Screen parent) {
        super(new TranslationTextComponent("config.snapfps.title"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        this.buttons.clear();
        this.children.clear();
        final SnapFpsConfig cfg = SnapFpsConfig.get();
        int cx = this.width / 2;
        int y = 38;
        int w = 280;
        int h = 20;

        int pw = 90;
        addButton(new Button(cx - 140, y, pw, h,
                new StringTextComponent((cfg.preset == SnapFpsPreset.SAFE ? "[*] " : "") + "Safe"),
                new Button.IPressable() {
                    @Override
                    public void onPress(Button btn) {
                        cfg.applyPreset(SnapFpsPreset.SAFE);
                        SnapFpsConfig.save();
                        init();
                    }
                }));
        addButton(new Button(cx - 45, y, pw, h,
                new StringTextComponent((cfg.preset == SnapFpsPreset.BALANCED ? "[*] " : "") + "Balanced"),
                new Button.IPressable() {
                    @Override
                    public void onPress(Button btn) {
                        cfg.applyPreset(SnapFpsPreset.BALANCED);
                        SnapFpsConfig.save();
                        init();
                    }
                }));
        addButton(new Button(cx + 50, y, pw, h,
                new StringTextComponent((cfg.preset == SnapFpsPreset.POTATO ? "[*] " : "") + "Potato PC"),
                new Button.IPressable() {
                    @Override
                    public void onPress(Button btn) {
                        cfg.applyPreset(SnapFpsPreset.POTATO);
                        SnapFpsConfig.save();
                        init();
                    }
                }));
        y += 24;

        addButton(new Button(cx - w / 2, y, w, h,
                new StringTextComponent("BE & Entity Culling: " + (cfg.enableBlockEntityCulling ? "ON (" + cfg.blockEntityCullDistance + "m)" : "OFF")),
                new Button.IPressable() {
                    @Override
                    public void onPress(Button btn) {
                        cfg.enableBlockEntityCulling = !cfg.enableBlockEntityCulling;
                        cfg.enableStaticDecorativeEntityCulling = cfg.enableBlockEntityCulling;
                        SnapFpsConfig.save();
                        init();
                    }
                }));
        y += 22;

        addButton(new Button(cx - w / 2, y, w, h,
                new StringTextComponent("Raycast & Mob Wall Occlusion: " + (cfg.enableRaycastOcclusionCulling ? (cfg.enableMobOcclusionCulling ? "FULL" : "SMALL") : "OFF")),
                new Button.IPressable() {
                    @Override
                    public void onPress(Button btn) {
                        cfg.enableRaycastOcclusionCulling = !cfg.enableRaycastOcclusionCulling;
                        SnapFpsConfig.save();
                        init();
                    }
                }));
        y += 22;

        addButton(new Button(cx - w / 2, y, w, h,
                new StringTextComponent("Shadows, Armor & Item Cluster: " + (cfg.enableEntityShadowCulling && cfg.enableItemClusterCulling ? "ON" : "OFF")),
                new Button.IPressable() {
                    @Override
                    public void onPress(Button btn) {
                        boolean next = !(cfg.enableEntityShadowCulling && cfg.enableItemClusterCulling);
                        cfg.enableEntityShadowCulling = next;
                        cfg.enableItemClusterCulling = next;
                        cfg.enableDistantFeatureCulling = next;
                        SnapFpsConfig.save();
                        init();
                    }
                }));
        y += 22;

        addButton(new Button(cx - w / 2, y, w, h,
                new StringTextComponent("Far Anim & Dynamic Quality: " + (cfg.enableFarAnimationThrottle ? "ON" : "OFF")),
                new Button.IPressable() {
                    @Override
                    public void onPress(Button btn) {
                        cfg.enableFarAnimationThrottle = !cfg.enableFarAnimationThrottle;
                        SnapFpsConfig.save();
                        init();
                    }
                }));
        y += 22;

        addButton(new Button(cx - w / 2, y, w, h,
                new StringTextComponent("Adaptive Particles & Sound Dedup: " + (cfg.enableAdaptiveParticleLimiter ? "ON" : "OFF")),
                new Button.IPressable() {
                    @Override
                    public void onPress(Button btn) {
                        boolean next = !cfg.enableAdaptiveParticleLimiter;
                        cfg.enableAdaptiveParticleLimiter = next;
                        cfg.enableSoundDeduplicator = next;
                        SnapFpsConfig.save();
                        init();
                    }
                }));
        y += 22;

        addButton(new Button(cx - w / 2, y, w, h,
                new StringTextComponent("Biome/Light Cache + Push Skip: " + (cfg.enableBiomeColorCache && cfg.enableClientPushSkip ? "ON" : "OFF")),
                new Button.IPressable() {
                    @Override
                    public void onPress(Button btn) {
                        boolean next = !(cfg.enableBiomeColorCache && cfg.enableClientPushSkip);
                        cfg.enableBiomeColorCache = next;
                        cfg.enableLightLookupCache = next;
                        cfg.enableClientPushSkip = next;
                        SnapFpsConfig.save();
                        init();
                    }
                }));
        y += 22;

        addButton(new Button(cx - w / 2, y, w, h,
                new StringTextComponent("Compat Guard: " + (cfg.enableModCompatibilityGuard ? "ON" : "OFF") + " [" + ModCompatState.get().summaryLine() + "]"),
                new Button.IPressable() {
                    @Override
                    public void onPress(Button btn) {
                        cfg.enableModCompatibilityGuard = !cfg.enableModCompatibilityGuard;
                        SnapFpsConfig.save();
                        init();
                    }
                }));
        y += 22;

        addButton(new Button(cx - w / 2, y, w, h,
                new StringTextComponent("Top-Right FPS HUD: " + (cfg.showFpsHud ? "ON" : "OFF")),
                new Button.IPressable() {
                    @Override
                    public void onPress(Button btn) {
                        cfg.showFpsHud = !cfg.showFpsHud;
                        SnapFpsConfig.save();
                        init();
                    }
                }));
        y += 26;

        addButton(new Button(cx - 75, y, 150, h, new TranslationTextComponent("gui.done"),
                new Button.IPressable() {
                    @Override
                    public void onPress(Button btn) {
                        onClose();
                    }
                }));
    }

    @Override
    public void render(MatrixStack matrices, int mouseX, int mouseY, float partialTick) {
        this.renderBackground(matrices);
        super.render(matrices, mouseX, mouseY, partialTick);
        drawCenteredString(matrices, this.font, this.title, this.width / 2, 16, 0x55FFFF);
    }

    @Override
    public void onClose() {
        SnapFpsConfig.save();
        if (this.minecraft != null) {
            this.minecraft.setScreen(parent);
        }
    }
}
