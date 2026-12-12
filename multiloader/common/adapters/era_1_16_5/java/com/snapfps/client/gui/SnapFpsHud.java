package com.snapfps.client.gui;

import com.mojang.blaze3d.matrix.MatrixStack;
import com.snapfps.core.FpsTracker;
import com.snapfps.core.SnapFpsConfig;
import com.snapfps.core.SnapFpsRuntime;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.AbstractGui;

import java.util.Locale;

public final class SnapFpsHud {
    private static int displayedFps = -1;
    private static int displayedLowFps = -1;
    private static double displayedFrameMs = 16.7;
    private static long lastRefreshNanos = 0L;

    private SnapFpsHud() {}

    public static void render(MatrixStack matrices) {
        SnapFpsConfig cfg = SnapFpsConfig.get();
        if (!cfg.showFpsHud) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        if (mc == null || mc.player == null || mc.options.hideGui || mc.options.renderDebug) {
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

        int mainWidth = mc.font.width(fpsText);
        int subWidth = subText != null ? mc.font.width(subText) : 0;
        int textWidth = Math.max(mainWidth, subWidth);
        int screenWidth = mc.getWindow().getGuiScaledWidth();

        int padX = 6;
        int padY = 4;
        int boxWidth = textWidth + padX * 2 + 2;
        int boxHeight = (subText != null ? mc.font.lineHeight * 2 + 2 : mc.font.lineHeight) + padY * 2;
        int x = screenWidth - boxWidth - 8;
        int y = 8;

        if (cfg.showFpsHudBackground) {
            AbstractGui.fill(matrices, x, y, x + boxWidth, y + boxHeight, 0x90101622);
            AbstractGui.fill(matrices, x + boxWidth - 2, y, x + boxWidth, y + boxHeight, textColor);
        }

        mc.font.drawShadow(matrices, fpsText, x + padX, y + padY, textColor);
        if (subText != null) {
            mc.font.drawShadow(matrices, subText, x + padX, y + padY + mc.font.lineHeight + 2, 0xFFE2E8F0);
        }
    }
}
