package com.snapfps.client.gui;

import com.snapfps.core.FpsTracker;
import com.snapfps.core.SnapFpsConfig;
import com.snapfps.core.SnapFpsRuntime;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.render.RenderTickCounter;

import java.util.Locale;

/**
 * SnapFPS v2 HUD: Renders a compact, color-coded FPS counter (with optional 1% Low & ms)
 * in the top-right corner of the screen: deep red -> orange -> bright green.
 */
public final class SnapFpsHud {
    private static int displayedFps = -1;
    private static int displayedLowFps = -1;
    private static double displayedFrameMs = 16.7;
    private static long lastRefreshNanos = 0L;

    private SnapFpsHud() {}

    public static void render(DrawContext context, RenderTickCounter tickCounter) {
        SnapFpsConfig cfg = SnapFpsConfig.get();
        if (!cfg.showFpsHud) {
            return;
        }
        MinecraftClient client = MinecraftClient.getInstance();
        if (client == null || client.player == null || client.options.hudHidden) {
            return;
        }
        if (client.getDebugHud().shouldShowDebugHud()) {
            return;
        }

        long nowNanos = System.nanoTime();
        long intervalNanos = Math.max(100L, cfg.fpsHudUpdateIntervalMs) * 1_000_000L;
        if (displayedFps < 0 || (nowNanos - lastRefreshNanos) >= intervalNanos) {
            FpsTracker tracker = SnapFpsRuntime.get().fpsTracker;
            int rawFps = tracker.getAverageFps();
            int rawLow = tracker.getOnePercentLowFps();
            double rawMs = tracker.getAverageFrameTimeMs();
            if (displayedFps < 0 || Math.abs(rawFps - displayedFps) >= 15) {
                displayedFps = rawFps;
            } else {
                displayedFps = Math.round(displayedFps * 0.3f + rawFps * 0.7f);
            }
            displayedLowFps = rawLow;
            displayedFrameMs = rawMs;
            lastRefreshNanos = nowNanos;
        }

        int fps = displayedFps;
        int rgb = FpsTracker.colorForFps(fps);
        int textColor = 0xFF000000 | rgb;

        String fpsText = fps + " FPS";
        String subText = cfg.showOnePercentLowInHud
                ? String.format(Locale.ROOT, "1%% Low %d | %.1fms", displayedLowFps, displayedFrameMs)
                : null;

        int mainWidth = client.textRenderer.getWidth(fpsText);
        int subWidth = subText != null ? client.textRenderer.getWidth(subText) : 0;
        int textWidth = Math.max(mainWidth, subWidth);
        int screenWidth = context.getScaledWindowWidth();

        int padX = 6;
        int padY = 4;
        int lineH = client.textRenderer.fontHeight;
        int boxWidth = textWidth + padX * 2 + 2;
        int boxHeight = (subText != null ? (lineH * 2 + 2) : lineH) + padY * 2;
        int x = screenWidth - boxWidth - 8;
        int y = 8;

        if (cfg.showFpsHudBackground) {
            context.fill(x, y, x + boxWidth, y + boxHeight, 0x90101622);
            context.fill(x + boxWidth - 2, y, x + boxWidth, y + boxHeight, textColor);
        }

        context.drawTextWithShadow(
                client.textRenderer,
                fpsText,
                x + padX,
                y + padY,
                textColor);

        if (subText != null) {
            int lowColor = 0xFFCBD5E1;
            context.drawTextWithShadow(
                    client.textRenderer,
                    subText,
                    x + padX,
                    y + padY + lineH + 2,
                    lowColor);
        }
    }
}
