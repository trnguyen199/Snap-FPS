package com.snapfps.bridge;

import com.snapfps.core.SnapFpsConfig;
import com.snapfps.core.SnapFpsRuntime;
import net.minecraft.client.render.Frustum;
import net.minecraft.client.world.ClientWorld;

import java.util.concurrent.atomic.AtomicLong;

/**
 * Holds lightweight per-client-render-state references (active Frustum, world tracking,
 * frame id counter, particle/sound clear callbacks) and coordinates cleanups on transitions.
 */
public final class ClientRenderState {
    private static volatile Frustum activeFrustum;
    private static final AtomicLong frameIdCounter = new AtomicLong(1L);
    private static volatile int activeParticleCount;
    private static volatile int lastWorldIdentity = 0;
    private static volatile String lastDimensionKey = "";
    private static volatile Runnable particleClearHook;
    private static volatile Runnable soundStopAllHook;
    private static final ThreadLocal<Boolean> SKIP_DISTANT_GLINT = ThreadLocal.withInitial(() -> Boolean.FALSE);
    private static final ThreadLocal<Boolean> SKIP_BANNER_PATTERNS = ThreadLocal.withInitial(() -> Boolean.FALSE);

    static {
        SnapFpsRuntime.get().memoryCleanup.registerGlobalClearHook(() -> {
            activeFrustum = null;
            activeParticleCount = 0;
            RaycastOcclusionChecker.clearCache();
        });
        SnapFpsRuntime.get().memoryCleanup.registerParticleAndAudioClearHook(() -> {
            Runnable p = particleClearHook;
            if (p != null) {
                p.run();
            }
            Runnable s = soundStopAllHook;
            if (s != null) {
                s.run();
            }
        });
    }

    private ClientRenderState() {}

    public static long incrementFrameId() {
        return frameIdCounter.incrementAndGet();
    }

    public static long getFrameId() {
        return frameIdCounter.get();
    }

    public static void setActiveFrustum(Frustum frustum) {
        activeFrustum = frustum;
    }

    public static Frustum getActiveFrustum() {
        return activeFrustum;
    }

    public static void setActiveParticleCount(int count) {
        activeParticleCount = Math.max(0, count);
    }

    public static int getActiveParticleCount() {
        return activeParticleCount;
    }

    public static void setParticleClearHook(Runnable hook) {
        particleClearHook = hook;
    }

    public static void setSoundStopAllHook(Runnable hook) {
        soundStopAllHook = hook;
    }

    public static void setSkipDistantGlint(boolean skip) {
        SKIP_DISTANT_GLINT.set(skip);
    }

    public static boolean isSkipDistantGlint() {
        return Boolean.TRUE.equals(SKIP_DISTANT_GLINT.get());
    }

    public static void setSkipBannerPatterns(boolean skip) {
        SKIP_BANNER_PATTERNS.set(skip);
    }

    public static boolean isSkipBannerPatterns() {
        return Boolean.TRUE.equals(SKIP_BANNER_PATTERNS.get());
    }

    public static void onWorldJoined(ClientWorld world) {
        if (world == null) {
            return;
        }
        int id = System.identityHashCode(world);
        String dimKey = world.getRegistryKey().getValue().toString();
        if (lastWorldIdentity != 0 && (lastWorldIdentity != id || !dimKey.equals(lastDimensionKey))) {
            SnapFpsRuntime.get().memoryCleanup.onDimensionSwitch(SnapFpsConfig.get());
        }
        lastWorldIdentity = id;
        lastDimensionKey = dimKey;
    }

    public static void onWorldExited() {
        if (lastWorldIdentity != 0) {
            SnapFpsRuntime.get().memoryCleanup.onFastWorldExit(SnapFpsConfig.get());
        }
        lastWorldIdentity = 0;
        lastDimensionKey = "";
        activeFrustum = null;
    }
}
