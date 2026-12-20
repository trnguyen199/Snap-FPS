package com.snapfps.client.gui;

import com.snapfps.core.SnapFpsConfig;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.Text;

import java.util.Locale;

/**
 * Interactive HUD Layout Editor: drag-and-drop HUD position, snap to 4 corners,
 * adjust scale/opacity, and toggle individual HUD readouts live in-game.
 */
public class SnapFpsHudEditorScreen extends Screen {
    private final Screen parent;
    private boolean draggingHud = false;
    private int dragOffsetX = 0;
    private int dragOffsetY = 0;

    public SnapFpsHudEditorScreen(Screen parent) {
        super(Text.translatable("config.snapfps.hud_editor"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        clearChildren();
        SnapFpsConfig cfg = SnapFpsConfig.get();
        int cx = this.width / 2;
        int bottomBase = this.height - 108;
        int h = 20;

        // Row 1: 4 Corner Snap Buttons
        int bw4 = 84;
        int start4 = cx - (bw4 * 4 + 12) / 2;
        addDrawableChild(ButtonWidget.builder(Text.literal("Top-Left"), b -> snap("TOP_LEFT"))
                .dimensions(start4, bottomBase, bw4, h).build());
        addDrawableChild(ButtonWidget.builder(Text.literal("Top-Right"), b -> snap("TOP_RIGHT"))
                .dimensions(start4 + bw4 + 4, bottomBase, bw4, h).build());
        addDrawableChild(ButtonWidget.builder(Text.literal("Bot-Left"), b -> snap("BOTTOM_LEFT"))
                .dimensions(start4 + (bw4 + 4) * 2, bottomBase, bw4, h).build());
        addDrawableChild(ButtonWidget.builder(Text.literal("Bot-Right"), b -> snap("BOTTOM_RIGHT"))
                .dimensions(start4 + (bw4 + 4) * 3, bottomBase, bw4, h).build());

        // Row 2: Scale & Opacity Controls
        int row2 = bottomBase + 24;
        addDrawableChild(ButtonWidget.builder(Text.literal("Scale -"), b -> adjustScale(-0.15f))
                .dimensions(cx - 174, row2, 54, h).build());
        addDrawableChild(ButtonWidget.builder(
                Text.literal(String.format(Locale.ROOT, "%.2fx", cfg.hudScale)), b -> adjustScale(0.15f))
                .dimensions(cx - 118, row2, 56, h).build());
        addDrawableChild(ButtonWidget.builder(Text.literal("Scale +"), b -> adjustScale(0.15f))
                .dimensions(cx - 60, row2, 54, h).build());

        addDrawableChild(ButtonWidget.builder(Text.literal("Bg -"), b -> adjustOpacity(-15))
                .dimensions(cx + 6, row2, 46, h).build());
        addDrawableChild(ButtonWidget.builder(
                Text.literal("Op " + cfg.hudBackgroundOpacity + "%"), b -> adjustOpacity(15))
                .dimensions(cx + 54, row2, 68, h).build());
        addDrawableChild(ButtonWidget.builder(Text.literal("Bg +"), b -> adjustOpacity(15))
                .dimensions(cx + 124, row2, 48, h).build());

        // Row 3: Line Toggles
        int row3 = bottomBase + 48;
        addDrawableChild(ButtonWidget.builder(
                Text.literal("FPS: " + (cfg.showFpsInHud ? "ON" : "OFF")),
                b -> { cfg.showFpsInHud = !cfg.showFpsInHud; SnapFpsConfig.save(); init(); })
                .dimensions(cx - 174, row3, 84, h).build());
        addDrawableChild(ButtonWidget.builder(
                Text.literal("1% Low: " + (cfg.showOnePercentLowInHud ? "ON" : "OFF")),
                b -> { cfg.showOnePercentLowInHud = !cfg.showOnePercentLowInHud; SnapFpsConfig.save(); init(); })
                .dimensions(cx - 86, row3, 88, h).build());
        addDrawableChild(ButtonWidget.builder(
                Text.literal("ms: " + (cfg.showFrameTimeInHud ? "ON" : "OFF")),
                b -> { cfg.showFrameTimeInHud = !cfg.showFrameTimeInHud; SnapFpsConfig.save(); init(); })
                .dimensions(cx + 6, row3, 76, h).build());
        addDrawableChild(ButtonWidget.builder(
                Text.literal("BG: " + (cfg.showFpsHudBackground ? "ON" : "OFF")),
                b -> { cfg.showFpsHudBackground = !cfg.showFpsHudBackground; SnapFpsConfig.save(); init(); })
                .dimensions(cx + 86, row3, 86, h).build());

        // Row 4: Reset & Save
        int row4 = bottomBase + 74;
        addDrawableChild(ButtonWidget.builder(Text.literal("Reset HUD"), b -> {
            cfg.showFpsHud = true;
            cfg.showFpsHudBackground = true;
            cfg.hudBackgroundOpacity = 56;
            cfg.showFpsInHud = true;
            cfg.showOnePercentLowInHud = true;
            cfg.showFrameTimeInHud = true;
            cfg.hudAnchor = "TOP_RIGHT";
            cfg.hudScale = 1.0f;
            cfg.hudCustomX = 0.92f;
            cfg.hudCustomY = 0.04f;
            SnapFpsConfig.save();
            init();
        }).dimensions(cx - 125, row4, 115, h).build());

        addDrawableChild(ButtonWidget.builder(Text.translatable("gui.done"), b -> close())
                .dimensions(cx + 10, row4, 115, h).build());
    }

    private void snap(String anchor) {
        SnapFpsConfig cfg = SnapFpsConfig.get();
        cfg.hudAnchor = anchor;
        cfg.showFpsHud = true;
        SnapFpsConfig.save();
        init();
    }

    private void adjustScale(float delta) {
        SnapFpsConfig cfg = SnapFpsConfig.get();
        cfg.hudScale = Math.round(Math.max(0.75f, Math.min(2.0f, cfg.hudScale + delta)) * 100f) / 100f;
        SnapFpsConfig.save();
        init();
    }

    private void adjustOpacity(int delta) {
        SnapFpsConfig cfg = SnapFpsConfig.get();
        cfg.hudBackgroundOpacity = Math.max(0, Math.min(100, cfg.hudBackgroundOpacity + delta));
        cfg.showFpsHudBackground = cfg.hudBackgroundOpacity > 0;
        SnapFpsConfig.save();
        init();
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0) {
            int[] bounds = SnapFpsHud.computeHudBounds(this.width, this.height);
            int hx = bounds[0], hy = bounds[1], hw = bounds[2], hh = bounds[3];
            if (mouseX >= hx - 4 && mouseX <= hx + hw + 4 && mouseY >= hy - 4 && mouseY <= hy + hh + 4) {
                draggingHud = true;
                dragOffsetX = (int) Math.round(mouseX - hx);
                dragOffsetY = (int) Math.round(mouseY - hy);
                return true;
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double deltaX, double deltaY) {
        if (draggingHud && button == 0) {
            int[] bounds = SnapFpsHud.computeHudBounds(this.width, this.height);
            int hw = bounds[2], hh = bounds[3];
            int maxX = Math.max(1, this.width - hw);
            int maxY = Math.max(1, this.height - hh);
            int newX = Math.max(0, Math.min(maxX, (int) Math.round(mouseX - dragOffsetX)));
            int newY = Math.max(0, Math.min(maxY, (int) Math.round(mouseY - dragOffsetY)));
            SnapFpsConfig cfg = SnapFpsConfig.get();
            cfg.hudAnchor = "CUSTOM";
            cfg.showFpsHud = true;
            cfg.hudCustomX = newX / (float) maxX;
            cfg.hudCustomY = newY / (float) maxY;
            return true;
        }
        return super.mouseDragged(mouseX, mouseY, button, deltaX, deltaY);
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        if (draggingHud && button == 0) {
            draggingHud = false;
            SnapFpsConfig.save();
            return true;
        }
        return super.mouseReleased(mouseX, mouseY, button);
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        context.fill(0, 0, this.width, this.height, 0x550B111E);
        super.render(context, mouseX, mouseY, delta);
        SnapFpsHud.renderPreview(context, this.width, this.height, true);

        int textBaseY = Math.max(66, this.height - 144);
        context.drawCenteredTextWithShadow(this.textRenderer, this.title, this.width / 2, textBaseY, 0xFF38BDF8);
        SnapFpsConfig cfg = SnapFpsConfig.get();
        String hint = "Drag the FPS HUD box anywhere with your mouse  |  Anchor: " + cfg.hudAnchor;
        context.drawCenteredTextWithShadow(this.textRenderer, Text.literal(hint), this.width / 2, textBaseY + 14, 0xFFE2E8F0);
    }

    @Override
    public void close() {
        SnapFpsConfig.save();
        if (this.client != null) {
            this.client.setScreen(parent);
        }
    }
}
