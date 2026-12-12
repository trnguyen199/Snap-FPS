package com.snapfps.bridge;

import com.snapfps.core.SnapFpsConfig;
import com.snapfps.core.SnapFpsRuntime;
import net.minecraft.client.renderer.culling.ClippingHelper;
import net.minecraft.client.world.ClientWorld;

import java.util.concurrent.atomic.AtomicLong;

public final class ClientRenderState {
    private static volatile ClippingHelper activeFrustum;
    private static final AtomicLong frameIdCounter = new AtomicLong(1L);
    private static volatile int activeParticleCount;
    private static volatile int lastLevelIdentity = 0;
    private static volatile String lastDimensionKey = "";
    private static volatile Runnable particleClearHook;
    private static volatile Runnable soundStopAllHook;

    static {
        SnapFpsRuntime.get().memoryCleanup.registerGlobalClearHook(new Runnable() {
            @Override
            public void run() {
                activeFrustum = null;
                activeParticleCount = 0;
                RaycastOcclusionChecker.clearCache();
            }
        });
        SnapFpsRuntime.get().memoryCleanup.registerParticleAndAudioClearHook(new Runnable() {
            @Override
            public void run() {
                Runnable p = particleClearHook;
                if (p != null) {
                    p.run();
                }
                Runnable s = soundStopAllHook;
                if (s != null) {
                    s.run();
                }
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

    public static void setActiveFrustum(ClippingHelper frustum) {
        activeFrustum = frustum;
    }

    public static ClippingHelper getActiveFrustum() {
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

    public static void onLevelJoined(ClientWorld level) {
        if (level == null) {
            return;
        }
        int id = System.identityHashCode(level);
        String dimKey = level.dimension().location().toString();
        if (lastLevelIdentity != 0 && (lastLevelIdentity != id || !dimKey.equals(lastDimensionKey))) {
            SnapFpsRuntime.get().memoryCleanup.onDimensionSwitch(SnapFpsConfig.get());
        }
        lastLevelIdentity = id;
        lastDimensionKey = dimKey;
    }

    public static void onLevelExited() {
        if (lastLevelIdentity != 0) {
            SnapFpsRuntime.get().memoryCleanup.onFastWorldExit(SnapFpsConfig.get());
        }
        lastLevelIdentity = 0;
        lastDimensionKey = "";
        activeFrustum = null;
    }
}
