package com.snapfps.core;

import java.util.Arrays;

/**
 * O(1) ring-buffer tracker for rolling 1-second average FPS, 1% Low FPS,
 * and average frame time (ms) without allocating any objects per frame.
 */
public final class FpsTracker {
    private static final int WINDOW_CAPACITY = 2048;
    private static final int DELTA_CAPACITY = 120;
    private static final long ONE_SECOND_NANOS = 1_000_000_000L;

    private final long[] frameTimestamps = new long[WINDOW_CAPACITY];
    private int head = 0;
    private int tail = 0;
    private int activeCount = 0;
    private long lastFrameNanos = 0L;

    private final long[] recentDeltasNanos = new long[DELTA_CAPACITY];
    private final long[] scratchDeltas = new long[DELTA_CAPACITY];
    private int deltaHead = 0;
    private int deltaCount = 0;

    private volatile int cachedFps = 60;
    private volatile int cachedOnePercentLowFps = 60;
    private volatile double cachedAvgFrameTimeMs = 16.67;
    private volatile int overrideFpsForTest = -1;

    public synchronized void recordFrame(long nowNanos) {
        if (lastFrameNanos > 0L && nowNanos > lastFrameNanos) {
            long delta = nowNanos - lastFrameNanos;
            recentDeltasNanos[deltaHead] = delta;
            deltaHead = (deltaHead + 1) % DELTA_CAPACITY;
            if (deltaCount < DELTA_CAPACITY) {
                deltaCount++;
            }
        }
        lastFrameNanos = nowNanos;

        // Evict oldest timestamp if ring buffer is full
        if (activeCount == WINDOW_CAPACITY) {
            tail = (tail + 1) % WINDOW_CAPACITY;
            activeCount--;
        }

        frameTimestamps[head] = nowNanos;
        head = (head + 1) % WINDOW_CAPACITY;
        activeCount++;

        long cutoff = nowNanos - ONE_SECOND_NANOS;
        while (activeCount > 0 && frameTimestamps[tail] < cutoff) {
            tail = (tail + 1) % WINDOW_CAPACITY;
            activeCount--;
        }

        if (activeCount > 0) {
            cachedFps = activeCount;
        }
        updateDerivedMetrics();
    }

    private void updateDerivedMetrics() {
        if (deltaCount <= 0) {
            return;
        }
        long sum = 0L;
        for (int i = 0; i < deltaCount; i++) {
            long d = recentDeltasNanos[i];
            scratchDeltas[i] = d;
            sum += d;
        }
        cachedAvgFrameTimeMs = (sum / (double) deltaCount) / 1_000_000.0;

        Arrays.sort(scratchDeltas, 0, deltaCount);
        int p99Index = Math.max(0, Math.min(deltaCount - 1, (int) Math.ceil((deltaCount - 1) * 0.99)));
        long p99DeltaNs = Math.max(100_000L, scratchDeltas[p99Index]);
        cachedOnePercentLowFps = (int) Math.max(1L, Math.round(1_000_000_000.0 / p99DeltaNs));
    }

    public int getAverageFps() {
        int testOverride = overrideFpsForTest;
        return testOverride >= 0 ? testOverride : cachedFps;
    }

    public int getOnePercentLowFps() {
        int testOverride = overrideFpsForTest;
        return testOverride >= 0 ? testOverride : cachedOnePercentLowFps;
    }

    public double getAverageFrameTimeMs() {
        int testOverride = overrideFpsForTest;
        if (testOverride > 0) {
            return 1000.0 / testOverride;
        }
        return cachedAvgFrameTimeMs;
    }

    /**
     * Allows deterministic testing of low-FPS / high-FPS thresholds. Pass -1 to clear.
     */
    public void setTestFpsOverride(int fps) {
        this.overrideFpsForTest = fps;
    }

    public synchronized void reset() {
        head = 0;
        tail = 0;
        activeCount = 0;
        lastFrameNanos = 0L;
        deltaHead = 0;
        deltaCount = 0;
        cachedFps = 60;
        cachedOnePercentLowFps = 60;
        cachedAvgFrameTimeMs = 16.67;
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
