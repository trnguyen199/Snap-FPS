package com.snapfps.core;

/**
 * Version-independent geometric & scheduling math for distance culling, view-cone checks,
 * animation throttling, and sign/nametag text culling.
 */
public final class CullingMath {
    private CullingMath() {}

    public static double squaredDistance(
            double x1, double y1, double z1,
            double x2, double y2, double z2) {
        double dx = x1 - x2;
        double dy = y1 - y2;
        double dz = z1 - z2;
        return dx * dx + dy * dy + dz * dz;
    }

    public static boolean exceedsDistance(
            double x1, double y1, double z1,
            double x2, double y2, double z2,
            int maxDistanceBlocks) {
        if (maxDistanceBlocks >= 128) {
            return false;
        }
        double limitSq = (double) maxDistanceBlocks * (double) maxDistanceBlocks;
        return squaredDistance(x1, y1, z1, x2, y2, z2) > limitSq;
    }

    /**
     * Checks whether the vector from camera to target lies within the forward cone
     * defined by cosHalfAngle (e.g., ~0.25 for ~75 deg half-cone).
     */
    public static boolean isWithinViewCone(
            double camX, double camY, double camZ,
            double lookX, double lookY, double lookZ,
            double targetX, double targetY, double targetZ,
            double minDot) {
        double dx = targetX - camX;
        double dy = targetY - camY;
        double dz = targetZ - camZ;
        double lenSq = dx * dx + dy * dy + dz * dz;
        if (lenSq < 4.0) {
            return true;
        }
        double invLen = 1.0 / Math.sqrt(lenSq);
        double dot = (dx * lookX + dy * lookY + dz * lookZ) * invLen;
        return dot >= minDot;
    }

    /**
     * Determines whether an entity's limb/wing animation should update on this client tick.
     * Near & in-view entities update every tick (20Hz). Medium/far (32-64 blocks) or
     * off-screen entities update at 5-10Hz (every 2-4 ticks) while position stays smooth.
     */
    public static boolean shouldUpdateAnimationThisTick(
            int entityId,
            long worldTick,
            double distSq,
            boolean inViewCone,
            SnapFpsConfig cfg) {
        if (!cfg.enableFarAnimationThrottle) {
            return true;
        }
        double startSq = (double) cfg.animationThrottleStartDistance * cfg.animationThrottleStartDistance;
        boolean far = distSq >= startSq;
        boolean offscreen = cfg.throttleOffscreenAnimations && !inViewCone && distSq >= 64.0;
        if (!far && !offscreen) {
            return true;
        }
        int divisor = Math.max(2, cfg.animationThrottleTickDivisor);
        // Stagger entity IDs across ticks to avoid frame spikes on divisor ticks
        return Math.floorMod(worldTick + entityId, divisor) == 0;
    }

    /**
     * Quantizes frame tickDelta for throttled animations so limb/wing visuals step cleanly
     * without high-frequency per-frame interpolation cost.
     */
    public static float effectiveAnimationTickDelta(
            double distSq,
            boolean inViewCone,
            float tickDelta,
            SnapFpsConfig cfg) {
        if (!cfg.enableFarAnimationThrottle) {
            return tickDelta;
        }
        double startSq = (double) cfg.animationThrottleStartDistance * cfg.animationThrottleStartDistance;
        if (distSq >= startSq || (cfg.throttleOffscreenAnimations && !inViewCone && distSq >= 64.0)) {
            return tickDelta < 0.5f ? 0.0f : 0.5f;
        }
        return tickDelta;
    }
}
