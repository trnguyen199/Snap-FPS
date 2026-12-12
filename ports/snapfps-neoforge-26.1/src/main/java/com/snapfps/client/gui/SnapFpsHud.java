package com.snapfps.client.gui;

import com.snapfps.core.FpsTracker;
import com.snapfps.core.SnapFpsConfig;
import com.snapfps.core.SnapFpsRuntime;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;

/**
 * Renders a compact, color-coded FPS counter in the top-right corner of the screen
 * (NeoForge 26.1.x GuiGraphicsExtractor HUD).
 */
public final class SnapFpsHud {
    private static int displayedFps = -1;
    private static long lastRefreshNanos = 0L;

    private SnapFpsHud() {}

    public static void render(GuiGraphicsExtractor graphics, DeltaTracker deltaTracker) {
        SnapFpsConfig cfg = SnapFpsConfig.get();
        if (!cfg.showFpsHud) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        if (mc == null || mc.player == null || mc.options.hideGui) {
            return;
        }
        if (mc.getDebugOverlay().showDebugScreen()) {
            return;
        }

        long nowNanos = System.nanoTime();
        long intervalNanos = Math.max(100L, cfg.fpsHudUpdateIntervalMs) * 1_000_000L;
        if (displayedFps < 0 || (nowNanos - lastRefreshNanos) >= intervalNanos) {
            int rawFps = SnapFpsRuntime.get().fpsTracker.getAverageFps();
            if (displayedFps < 0 || Math.abs(rawFps - displayedFps) >= 15) {
                displayedFps = rawFps;
            } else {
                displayedFps = Math.round(displayedFps * 0.3f + rawFps * 0.7f);
            }
            lastRefreshNanos = nowNanos;
        }

        int fps = displayedFps;
        int rgb = FpsTracker.colorForFps(fps);
        int textColor = 0xFF000000 | rgb;

        String fpsText = fps + " FPS";
        int textWidth = mc.font.width(fpsText);
        int screenWidth = graphics.guiWidth();

        int padX = 6;
        int padY = 4;
        int boxWidth = textWidth + padX * 2 + 2;
        int boxHeight = mc.font.lineHeight + padY * 2;
        int x = screenWidth - boxWidth - 8;
        int y = 8;

        if (cfg.showFpsHudBackground) {
            graphics.fill(x, y, x + boxWidth, y + boxHeight, 0x90101622);
            graphics.fill(x + boxWidth - 2, y, x + boxWidth, y + boxHeight, textColor);
        }

        graphics.text(mc.font, fpsText, x + padX, y + padY, textColor, true);
    }
}
