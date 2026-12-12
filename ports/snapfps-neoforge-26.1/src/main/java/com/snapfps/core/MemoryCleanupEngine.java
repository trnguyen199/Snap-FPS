package com.snapfps.core;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * Centralized memory lifecycle & cache cleanup coordinator (Module 4).
 * Prevents long-session memory bloat by flushing temporary caches, audio/particle buffers,
 * and occlusion caches cleanly on dimension switches, world exits, and chunk unloads.
 */
public final class MemoryCleanupEngine {
    public enum CleanupReason {
        DIMENSION_SWITCH,
        WORLD_EXIT,
        MANUAL_COMMAND
    }

    @FunctionalInterface
    public interface ChunkInvalidationListener {
        void onChunkUnloaded(int chunkX, int chunkZ);
    }

    private static final long GC_HINT_COOLDOWN_MS = 30_000L;

    private final List<Runnable> globalClearHooks = new CopyOnWriteArrayList<>();
    private final List<Runnable> particleAndAudioClearHooks = new CopyOnWriteArrayList<>();
    private final List<ChunkInvalidationListener> chunkUnloadHooks = new CopyOnWriteArrayList<>();
    private volatile long lastGcHintMs = 0L;

    public void registerGlobalClearHook(Runnable hook) {
        if (hook != null) {
            globalClearHooks.add(hook);
        }
    }

    public void registerParticleAndAudioClearHook(Runnable hook) {
        if (hook != null) {
            particleAndAudioClearHooks.add(hook);
        }
    }

    public void registerChunkUnloadHook(ChunkInvalidationListener listener) {
        if (listener != null) {
            chunkUnloadHooks.add(listener);
        }
    }

    public void onDimensionSwitch(SnapFpsConfig cfg) {
        if (!cfg.enableDimensionSwitchCleanup) {
            return;
        }
        runGlobalCleanup(cfg, true);
    }

    public void onFastWorldExit(SnapFpsConfig cfg) {
        if (!cfg.enableFastWorldExitCleanup) {
            return;
        }
        runGlobalCleanup(cfg, true);
    }

    public void onChunkUnloaded(int chunkX, int chunkZ, SnapFpsConfig cfg) {
        if (!cfg.enableChunkUnloadCacheCleanup) {
            return;
        }
        for (ChunkInvalidationListener listener : chunkUnloadHooks) {
            try {
                listener.onChunkUnloaded(chunkX, chunkZ);
            } catch (Throwable ignored) {
            }
        }
    }

    public void runManualCleanup(SnapFpsConfig cfg) {
        runGlobalCleanup(cfg, true);
    }

    private void runGlobalCleanup(SnapFpsConfig cfg, boolean clearAudioAndParticles) {
        for (Runnable hook : globalClearHooks) {
            try {
                hook.run();
            } catch (Throwable ignored) {
            }
        }
        if (clearAudioAndParticles) {
            for (Runnable hook : particleAndAudioClearHooks) {
                try {
                    hook.run();
                } catch (Throwable ignored) {
                }
            }
        }
        SnapFpsStats.get().cleanupEvents.incrementAndGet();

        if (cfg.enableGcHintOnWorldChange) {
            long now = System.currentTimeMillis();
            if (now - lastGcHintMs >= GC_HINT_COOLDOWN_MS) {
                lastGcHintMs = now;
                System.gc();
            }
        }
    }
}
