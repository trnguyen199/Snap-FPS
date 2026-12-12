package com.snapfps.mixin.client;

import com.snapfps.bridge.ClientRenderState;
import com.snapfps.bridge.McVersionBridge;
import com.snapfps.core.CullingMath;
import com.snapfps.core.ParticleBudgetEngine.ParticlePriority;
import com.snapfps.core.SnapFpsConfig;
import com.snapfps.core.SnapFpsRuntime;
import com.snapfps.core.SnapFpsStats;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleManager;
import net.minecraft.client.particle.ParticleTextureSheet;
import net.minecraft.client.render.Camera;
import net.minecraft.particle.ParticleEffect;
import net.minecraft.util.math.Vec3d;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.Map;
import java.util.Queue;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Module 2 & 4 (SnapFPS v2): O(1) particle counter, far non-priority particle distance cutoff,
 * FPS-adaptive particle throttling with dynamic cap (1500-2000), and instant cleanup hook.
 */
@Mixin(ParticleManager.class)
public abstract class ParticleManagerMixin {

    @Shadow @Final private Map<ParticleTextureSheet, Queue<Particle>> particles;

    @Unique
    private final AtomicInteger snapfps$cachedCount = new AtomicInteger(0);

    @Shadow
    private void clearParticles() {}

    @Inject(method = "<init>", at = @At("TAIL"))
    private void snapfps$registerClearHook(CallbackInfo ci) {
        ClientRenderState.setParticleClearHook(() -> {
            this.clearParticles();
            this.snapfps$cachedCount.set(0);
            ClientRenderState.setActiveParticleCount(0);
        });
    }

    @Inject(method = "addParticle(Lnet/minecraft/particle/ParticleEffect;DDDDDD)Lnet/minecraft/client/particle/Particle;",
            at = @At("HEAD"), cancellable = true)
    private void snapfps$adaptiveParticleLimit(
            ParticleEffect parameters, double x, double y, double z,
            double velocityX, double velocityY, double velocityZ,
            CallbackInfoReturnable<Particle> cir) {
        SnapFpsConfig cfg = SnapFpsConfig.get();
        if (!cfg.enableAdaptiveParticleLimiter) {
            return;
        }

        ParticlePriority priority = McVersionBridge.classifyParticle(parameters);

        // v2: Far non-priority particle distance culling at spawn
        if (priority != ParticlePriority.PRIORITY && cfg.particleMaxDistance < 96) {
            MinecraftClient client = MinecraftClient.getInstance();
            Camera camera = (client != null && client.gameRenderer != null) ? client.gameRenderer.getCamera() : null;
            if (camera != null) {
                Vec3d cam = camera.getPos();
                int effMaxDist = SnapFpsRuntime.get().dynamicQuality.scaledDistance(cfg.particleMaxDistance, cfg);
                if (CullingMath.exceedsDistance(cam.x, cam.y, cam.z, x, y, z, effMaxDist)) {
                    SnapFpsStats.get().culledFarParticles.incrementAndGet();
                    cir.setReturnValue(null);
                    return;
                }
            }
        }

        int activeCount = this.snapfps$cachedCount.get();
        ClientRenderState.setActiveParticleCount(activeCount);

        int avgFps = SnapFpsRuntime.get().fpsTracker.getAverageFps();
        if (!SnapFpsRuntime.get().particleBudget.shouldSpawnParticle(priority, activeCount, avgFps, cfg)) {
            cir.setReturnValue(null);
        }
    }

    @Inject(method = "addParticle(Lnet/minecraft/particle/ParticleEffect;DDDDDD)Lnet/minecraft/client/particle/Particle;",
            at = @At("RETURN"))
    private void snapfps$onParticleCreated(
            ParticleEffect parameters, double x, double y, double z,
            double velocityX, double velocityY, double velocityZ,
            CallbackInfoReturnable<Particle> cir) {
        if (cir.getReturnValue() != null) {
            int next = this.snapfps$cachedCount.incrementAndGet();
            ClientRenderState.setActiveParticleCount(next);
        }
    }

    @Inject(method = "tick", at = @At("TAIL"))
    private void snapfps$updateActiveParticleCount(CallbackInfo ci) {
        int total = snapfps$countParticles();
        this.snapfps$cachedCount.set(total);
        ClientRenderState.setActiveParticleCount(total);
    }

    @Unique
    private int snapfps$countParticles() {
        int total = 0;
        for (Queue<Particle> queue : this.particles.values()) {
            total += queue.size();
        }
        return total;
    }
}
