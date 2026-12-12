package com.snapfps.mixin.client;

import com.snapfps.bridge.ClientRenderState;
import com.snapfps.bridge.McVersionBridge;
import com.snapfps.core.CullingMath;
import com.snapfps.core.ParticleBudgetEngine.ParticlePriority;
import com.snapfps.core.SnapFpsConfig;
import com.snapfps.core.SnapFpsRuntime;
import com.snapfps.core.SnapFpsStats;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleEngine;
import net.minecraft.client.particle.ParticleGroup;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;

@Mixin(ParticleEngine.class)
public abstract class ParticleEngineMixin {

    @Shadow @Final private Map<ParticleRenderType, ParticleGroup<?>> particles;

    @Unique
    private final AtomicInteger snapfps$cachedCount = new AtomicInteger(0);

    @Shadow
    public abstract void clearParticles();

    @Inject(method = "<init>", at = @At("TAIL"))
    private void snapfps$registerClearHook(CallbackInfo ci) {
        ClientRenderState.setParticleClearHook(() -> {
            this.clearParticles();
            this.snapfps$cachedCount.set(0);
            ClientRenderState.setActiveParticleCount(0);
        });
    }

    @Inject(method = "createParticle(Lnet/minecraft/core/particles/ParticleOptions;DDDDDD)Lnet/minecraft/client/particle/Particle;",
            at = @At("HEAD"), cancellable = true)
    private void snapfps$adaptiveParticleLimit(
            ParticleOptions parameters, double x, double y, double z,
            double velocityX, double velocityY, double velocityZ,
            CallbackInfoReturnable<Particle> cir) {
        SnapFpsConfig cfg = SnapFpsConfig.get();
        if (!cfg.enableAdaptiveParticleLimiter) {
            return;
        }

        ParticlePriority priority = McVersionBridge.classifyParticle(parameters);

        if (priority != ParticlePriority.PRIORITY && cfg.particleMaxDistance < 96) {
            Minecraft mc = Minecraft.getInstance();
            Camera camera = (mc != null && mc.gameRenderer != null) ? mc.gameRenderer.getMainCamera() : null;
            if (camera != null) {
                Vec3 cam = camera.getPosition();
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

    @Inject(method = "createParticle(Lnet/minecraft/core/particles/ParticleOptions;DDDDDD)Lnet/minecraft/client/particle/Particle;",
            at = @At("RETURN"))
    private void snapfps$onParticleCreated(
            ParticleOptions parameters, double x, double y, double z,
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
        for (ParticleGroup<?> group : this.particles.values()) {
            total += group.size();
        }
        return total;
    }
}
