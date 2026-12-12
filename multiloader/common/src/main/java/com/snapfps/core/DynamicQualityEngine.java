package com.snapfps.core;

/**
 * Hysteresis-smoothed Dynamic Quality Scaler (SnapFPS v2).
 * Gradually tightens culling distances and particle percentages when real FPS dips
 * significantly below targetFps, and gently restores them once FPS recovers.
 */
public final class DynamicQualityEngine {
    private static final long STEP_INTERVAL_MS = 1000L;

    private volatile float scale = 1.0f;
    private long lastAdjustMs = 0L;

    public float updateAndGetScale(int avgFps, long nowMs, SnapFpsConfig cfg) {
        if (!cfg.enableDynamicQualityScaling) {
            scale = 1.0f;
            return 1.0f;
        }
        if (nowMs - lastAdjustMs < STEP_INTERVAL_MS) {
            return scale;
        }
        lastAdjustMs = nowMs;

        int target = Math.max(20, cfg.targetFps);
        float s = scale;
        if (avgFps < target * 0.70) {
            s = Math.max(0.65f, s - 0.10f);
        } else if (avgFps < target * 0.88) {
            s = Math.max(0.75f, s - 0.05f);
        } else if (avgFps >= target * 0.95) {
            s = Math.min(1.0f, s + 0.05f);
        }
        scale = s;
        return s;
    }

    public float getScale(SnapFpsConfig cfg) {
        return cfg.enableDynamicQualityScaling ? scale : 1.0f;
    }

    public int scaledDistance(int baseBlocks, SnapFpsConfig cfg) {
        float s = getScale(cfg);
        return s >= 0.999f ? baseBlocks : Math.max(12, Math.round(baseBlocks * s));
    }

    public void reset() {
        scale = 1.0f;
        lastAdjustMs = 0L;
    }
}
