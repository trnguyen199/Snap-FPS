package com.snapfps.core;

/**
 * Tracks rolling 1-second average FPS from frame timestamps (nanoseconds)
 * without allocating any objects per frame.
 */
public final class FpsTracker {
    private static final int WINDOW_CAPACITY = 2048;
    private static final long ONE_SECOND_NANOS = 1_000_000_000L;

    private final long[] frameTimestamps = new long[WINDOW_CAPACITY];
    private int head = 0;
    private int count = 0;
    private volatile int cachedFps = 60;
    private volatile int overrideFpsForTest = -1;

    public void recordFrame(long nowNanos) {
        frameTimestamps[head] = nowNanos;
        head = (head + 1) % WINDOW_CAPACITY;
        if (count < WINDOW_CAPACITY) {
            count++;
        }

        long cutoff = nowNanos - ONE_SECOND_NANOS;
        int framesInLastSecond = 0;
        for (int i = 0; i < count; i++) {
            if (frameTimestamps[i] >= cutoff) {
                framesInLastSecond++;
            }
        }
        // Only overwrite once we have at least ~0.25s of samples or multiple frames
        if (framesInLastSecond > 0) {
            cachedFps = framesInLastSecond;
        }
    }

    public int getAverageFps() {
        int testOverride = overrideFpsForTest;
        return testOverride >= 0 ? testOverride : cachedFps;
    }

    /**
     * Allows deterministic testing of low-FPS / high-FPS thresholds. Pass -1 to clear.
     */
    public void setTestFpsOverride(int fps) {
        this.overrideFpsForTest = fps;
    }

    public void reset() {
        head = 0;
        count = 0;
        cachedFps = 60;
        overrideFpsForTest = -1;
    }

    /**
     * Computes a smooth 0xRRGGBB color for the FPS HUD:
     * low FPS -> deep dark red, medium FPS -> orange, high FPS -> bright green.
     */
    public static int colorForFps(int fps) {
        if (fps <= 20) {
            return 0xB91C1C; // Dark Red
        }
        if (fps < 45) {
            float t = (fps - 20) / 25.0f; // 20..45: Dark Red -> Orange
            return lerpRgb(0xB91C1C, 0xF97316, t);
        }
        if (fps < 70) {
            float t = (fps - 45) / 25.0f; // 45..70: Orange -> Light Green
            return lerpRgb(0xF97316, 0x65E635, t);
        }
        if (fps < 140) {
            float t = (fps - 70) / 70.0f; // 70..140: Light Green -> Vibrant Green
            return lerpRgb(0x65E635, 0x00F57A, t);
        }
        return 0x00FF88; // Very High FPS: Rich Bright Green
    }

    private static int lerpRgb(int c1, int c2, float t) {
        float clamped = Math.max(0.0f, Math.min(1.0f, t));
        int r1 = (c1 >> 16) & 0xFF;
        int g1 = (c1 >> 8) & 0xFF;
        int b1 = c1 & 0xFF;
        int r2 = (c2 >> 16) & 0xFF;
        int g2 = (c2 >> 8) & 0xFF;
        int b2 = c2 & 0xFF;
        int r = Math.round(r1 + (r2 - r1) * clamped);
        int g = Math.round(g1 + (g2 - g1) * clamped);
        int b = Math.round(b1 + (b2 - b1) * clamped);
        return (r << 16) | (g << 8) | b;
    }
}
