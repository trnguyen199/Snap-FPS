package com.snapfps.client.gui;

import com.snapfps.core.FpsTracker;
import com.snapfps.core.SnapFpsConfig;
import com.snapfps.core.SnapFpsRuntime;
import net.minecraft.client.Minecraft;
import com.mojang.blaze3d.matrix.MatrixStack;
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
        if (!cfg.showFpsHud) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc == null || mc.player == null || mc.options.hideGui || mc.options.renderDebug || mc.screen != null) return;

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

        String mainText = cfg.showFpsInHud ? (displayedFps + " FPS") : null;
        String subText = buildSubLine(cfg);
        if (mainText == null && subText == null) return;

        int rgb = FpsTracker.colorForFps(displayedFps);
        int textColor = 0xFF000000 | rgb;
        int mainWidth = mainText != null ? mc.font.width(mainText) : 0;
        int subWidth = subText != null ? mc.font.width(subText) : 0;
        int textWidth = Math.max(mainWidth, subWidth);

        int padX = 6;
        int padY = 4;
        int lineH = mc.font.lineHeight;
        int lines = (mainText != null ? 1 : 0) + (subText != null ? 1 : 0);
        int baseW = textWidth + padX * 2 + 2;
        int baseH = (lines == 2 ? (lineH * 2 + 2) : lineH) + padY * 2;
        float scale = Math.max(0.75f, Math.min(2.0f, cfg.hudScale));
        int boxW = Math.round(baseW * scale);
        int boxH = Math.round(baseH * scale);

        int screenW = mc.getWindow().getGuiScaledWidth();
        int screenH = mc.getWindow().getGuiScaledHeight();
        int margin = 8;
        int x;
        int y;
        String anchor = cfg.hudAnchor != null ? cfg.hudAnchor : "TOP_RIGHT";
        if ("TOP_LEFT".equals(anchor)) {
            x = margin; y = margin;
        } else if ("BOTTOM_LEFT".equals(anchor)) {
            x = margin; y = Math.max(margin, screenH - boxH - margin);
        } else if ("BOTTOM_RIGHT".equals(anchor)) {
            x = Math.max(margin, screenW - boxW - margin); y = Math.max(margin, screenH - boxH - margin);
        } else if ("CUSTOM".equals(anchor)) {
            x = Math.round(Math.max(0.0f, Math.min(1.0f, cfg.hudCustomX)) * Math.max(1, screenW - boxW));
            y = Math.round(Math.max(0.0f, Math.min(1.0f, cfg.hudCustomY)) * Math.max(1, screenH - boxH));
        } else {
            x = Math.max(margin, screenW - boxW - margin); y = margin;
        }

        matrices.pushPose();
        matrices.translate(x, y, 0.0);
        matrices.scale(scale, scale, 1.0f);
        if (cfg.showFpsHudBackground && cfg.hudBackgroundOpacity > 0) {
            int alpha = Math.max(0, Math.min(255, Math.round(cfg.hudBackgroundOpacity * 2.55f)));
            int bgColor = (alpha << 24) | 0x00101622;
            AbstractGui.fill(matrices, 0, 0, baseW, baseH, bgColor);
            AbstractGui.fill(matrices, baseW - 2, 0, baseW, baseH, textColor);
        }
        int lineY = padY;
        if (mainText != null) {
            mc.font.drawShadow(matrices, mainText, padX, lineY, textColor);
            lineY += lineH + 2;
        }
        if (subText != null) {
            mc.font.drawShadow(matrices, subText, padX, lineY, 0xFFCBD5E1);
        }
        matrices.popPose();
    }

    private static String buildSubLine(SnapFpsConfig cfg) {
        if (cfg.showOnePercentLowInHud && cfg.showFrameTimeInHud) {
            return String.format(Locale.ROOT, "1%% Low %d | %.1fms", displayedLowFps, displayedFrameMs);
        }
        if (cfg.showOnePercentLowInHud) {
            return "1% Low " + displayedLowFps;
        }
        if (cfg.showFrameTimeInHud) {
            return String.format(Locale.ROOT, "%.1fms", displayedFrameMs);
        }
        return null;
    }
}
