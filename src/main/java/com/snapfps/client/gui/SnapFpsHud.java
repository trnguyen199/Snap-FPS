package com.snapfps.client.gui;

import com.snapfps.core.FpsTracker;
import com.snapfps.core.SnapFpsConfig;
import com.snapfps.core.SnapFpsRuntime;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.render.RenderTickCounter;

import java.util.Locale;

/**
 * SnapFPS v2.1.0 Customizable HUD: Supports 4-corner snapping or free drag-and-drop position,
 * custom scale (0.75x-2.0x), adjustable background opacity, and per-line toggles (FPS, 1% Low, ms).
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
        if (client.currentScreen != null) {
            return;
        }
        renderInternal(context, context.getScaledWindowWidth(), context.getScaledWindowHeight(), false, false);
    }

    public static void renderPreview(DrawContext context, int screenW, int screenH, boolean highlightOutline) {
        renderInternal(context, screenW, screenH, true, highlightOutline);
    }

    public static int[] computeHudBounds(int screenW, int screenH) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (client == null || client.textRenderer == null) {
            return new int[]{8, 8, 90, 24};
        }
        SnapFpsConfig cfg = SnapFpsConfig.get();
        refreshMetricsIfNeeded(cfg, false);
        String mainText = buildMainText(cfg, displayedFps);
        String subText = buildSubText(cfg, displayedLowFps, displayedFrameMs);
        if (mainText == null && subText == null) {
            mainText = "SnapFPS";
        }
        int mainWidth = mainText != null ? client.textRenderer.getWidth(mainText) : 0;
        int subWidth = subText != null ? client.textRenderer.getWidth(subText) : 0;
        int textWidth = Math.max(mainWidth, subWidth);
        int padX = 6;
        int padY = 4;
        int lineH = client.textRenderer.fontHeight;
        int lines = (mainText != null ? 1 : 0) + (subText != null ? 1 : 0);
        int unscaledW = textWidth + padX * 2 + 2;
        int unscaledH = (lines == 2 ? (lineH * 2 + 2) : lineH) + padY * 2;
        float scale = cfg.hudScale;
        int scaledW = Math.max(16, Math.round(unscaledW * scale));
        int scaledH = Math.max(12, Math.round(unscaledH * scale));
        int[] pos = resolveAnchorPosition(cfg, screenW, screenH, scaledW, scaledH);
        return new int[]{pos[0], pos[1], scaledW, scaledH};
    }

    private static void renderInternal(DrawContext context, int screenW, int screenH, boolean previewMode, boolean highlightOutline) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (client == null || client.textRenderer == null) {
            return;
        }
        SnapFpsConfig cfg = SnapFpsConfig.get();
        refreshMetricsIfNeeded(cfg, previewMode);

        int fps = displayedFps;
        int rgb = FpsTracker.colorForFps(fps);
        int textColor = 0xFF000000 | rgb;

        String mainText = buildMainText(cfg, fps);
        String subText = buildSubText(cfg, displayedLowFps, displayedFrameMs);
        if (mainText == null && subText == null) {
            if (!previewMode) {
                return;
            }
            mainText = "SnapFPS HUD";
        }

        int mainWidth = mainText != null ? client.textRenderer.getWidth(mainText) : 0;
        int subWidth = subText != null ? client.textRenderer.getWidth(subText) : 0;
        int textWidth = Math.max(mainWidth, subWidth);

        int padX = 6;
        int padY = 4;
        int lineH = client.textRenderer.fontHeight;
        int lines = (mainText != null ? 1 : 0) + (subText != null ? 1 : 0);
        int unscaledW = textWidth + padX * 2 + 2;
        int unscaledH = (lines == 2 ? (lineH * 2 + 2) : lineH) + padY * 2;

        float scale = cfg.hudScale;
        int scaledW = Math.round(unscaledW * scale);
        int scaledH = Math.round(unscaledH * scale);
        int[] pos = resolveAnchorPosition(cfg, screenW, screenH, scaledW, scaledH);
        int x = pos[0];
        int y = pos[1];

        context.getMatrices().push();
        context.getMatrices().translate(x, y, 0.0f);
        context.getMatrices().scale(scale, scale, 1.0f);

        if (cfg.showFpsHudBackground && cfg.hudBackgroundOpacity > 0) {
            int alpha = Math.max(0, Math.min(255, Math.round(cfg.hudBackgroundOpacity * 2.55f)));
            int bgColor = (alpha << 24) | 0x101622;
            context.fill(0, 0, unscaledW, unscaledH, bgColor);
            boolean rightEdge = "TOP_RIGHT".equals(cfg.hudAnchor) || "BOTTOM_RIGHT".equals(cfg.hudAnchor);
            if (rightEdge) {
                context.fill(unscaledW - 2, 0, unscaledW, unscaledH, textColor);
            } else {
                context.fill(0, 0, 2, unscaledH, textColor);
            }
        }

        if (highlightOutline) {
            int border = 0xFF38BDF8;
            context.fill(0, 0, unscaledW, 1, border);
            context.fill(0, unscaledH - 1, unscaledW, unscaledH, border);
            context.fill(0, 0, 1, unscaledH, border);
            context.fill(unscaledW - 1, 0, unscaledW, unscaledH, border);
        }

        int textX = padX + (("TOP_RIGHT".equals(cfg.hudAnchor) || "BOTTOM_RIGHT".equals(cfg.hudAnchor)) ? 0 : 2);
        int curY = padY;
        if (mainText != null) {
            context.drawTextWithShadow(client.textRenderer, mainText, textX, curY, textColor);
            curY += lineH + 2;
        }
        if (subText != null) {
            context.drawTextWithShadow(client.textRenderer, subText, textX, curY, 0xFFCBD5E1);
        }

        context.getMatrices().pop();
    }

    private static void refreshMetricsIfNeeded(SnapFpsConfig cfg, boolean previewMode) {
        long nowNanos = System.nanoTime();
        long intervalNanos = Math.max(100L, cfg.fpsHudUpdateIntervalMs) * 1_000_000L;
        if (displayedFps < 0 || (nowNanos - lastRefreshNanos) >= intervalNanos) {
            FpsTracker tracker = SnapFpsRuntime.get().fpsTracker;
            int rawFps = tracker.getAverageFps();
            int rawLow = tracker.getOnePercentLowFps();
            double rawMs = tracker.getAverageFrameTimeMs();
            if (previewMode && rawFps <= 0) {
                rawFps = 144;
                rawLow = 118;
                rawMs = 6.9;
            }
            if (displayedFps < 0 || Math.abs(rawFps - displayedFps) >= 15) {
                displayedFps = rawFps;
            } else {
                displayedFps = Math.round(displayedFps * 0.3f + rawFps * 0.7f);
            }
            displayedLowFps = rawLow;
            displayedFrameMs = rawMs;
            lastRefreshNanos = nowNanos;
        }
    }

    private static String buildMainText(SnapFpsConfig cfg, int fps) {
        return cfg.showFpsInHud ? (fps + " FPS") : null;
    }

    private static String buildSubText(SnapFpsConfig cfg, int lowFps, double frameMs) {
        if (cfg.showOnePercentLowInHud && cfg.showFrameTimeInHud) {
            return String.format(Locale.ROOT, "1%% Low %d | %.1fms", lowFps, frameMs);
        }
        if (cfg.showOnePercentLowInHud) {
            return "1% Low " + lowFps;
        }
        if (cfg.showFrameTimeInHud) {
            return String.format(Locale.ROOT, "%.1fms", frameMs);
        }
        return null;
    }

    private static int[] resolveAnchorPosition(SnapFpsConfig cfg, int screenW, int screenH, int boxW, int boxH) {
        int margin = 8;
        int maxX = Math.max(0, screenW - boxW);
        int maxY = Math.max(0, screenH - boxH);
        String anchor = cfg.hudAnchor != null ? cfg.hudAnchor : "TOP_RIGHT";
        return switch (anchor) {
            case "TOP_LEFT" -> new int[]{Math.min(margin, maxX), Math.min(margin, maxY)};
            case "BOTTOM_LEFT" -> new int[]{Math.min(margin, maxX), Math.max(0, maxY - margin)};
            case "BOTTOM_RIGHT" -> new int[]{Math.max(0, maxX - margin), Math.max(0, maxY - margin)};
            case "CUSTOM" -> new int[]{
                    Math.round(cfg.hudCustomX * maxX),
                    Math.round(cfg.hudCustomY * maxY)
            };
            default -> new int[]{Math.max(0, maxX - margin), Math.min(margin, maxY)};
        };
    }
}
