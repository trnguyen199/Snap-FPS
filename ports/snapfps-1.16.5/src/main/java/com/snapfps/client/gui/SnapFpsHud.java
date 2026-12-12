package com.snapfps.client.gui;

import com.snapfps.core.FpsTracker;
import com.snapfps.core.SnapFpsConfig;
import com.snapfps.core.SnapFpsRuntime;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawableHelper;
import net.minecraft.client.util.math.MatrixStack;

/**
 * Renders a compact, color-coded FPS counter in the top-right corner (1.19.2 MatrixStack HUD).
 */
public final class SnapFpsHud {
    private static int displayedFps = -1;
    private static long lastRefreshNanos = 0L;

    private SnapFpsHud() {}

    public static void render(MatrixStack matrices, float tickDelta) {
        SnapFpsConfig cfg = SnapFpsConfig.get();
        if (!cfg.showFpsHud) {
            return;
        }
        MinecraftClient client = MinecraftClient.getInstance();
        if (client == null || client.player == null || client.options.hudHidden || client.options.debugEnabled) {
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
        int textWidth = client.textRenderer.getWidth(fpsText);
        int screenWidth = client.getWindow().getScaledWidth();

        int padX = 6;
        int padY = 4;
        int boxWidth = textWidth + padX * 2 + 2;
        int boxHeight = client.textRenderer.fontHeight + padY * 2;
        int x = screenWidth - boxWidth - 8;
        int y = 8;

        if (cfg.showFpsHudBackground) {
            DrawableHelper.fill(matrices, x, y, x + boxWidth, y + boxHeight, 0x90101622);
            DrawableHelper.fill(matrices, x + boxWidth - 2, y, x + boxWidth, y + boxHeight, textColor);
        }

        client.textRenderer.drawWithShadow(matrices, fpsText, x + padX, y + padY, textColor);
    }
}
