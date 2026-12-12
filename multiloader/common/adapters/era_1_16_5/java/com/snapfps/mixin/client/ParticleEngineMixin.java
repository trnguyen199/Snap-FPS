package com.snapfps.mixin.client;

import com.snapfps.bridge.ClientRenderState;
import com.snapfps.bridge.McVersionBridge;
import com.snapfps.core.CullingMath;
import com.snapfps.core.ParticleBudgetEngine.ParticlePriority;
import com.snapfps.core.SnapFpsConfig;
import com.snapfps.core.SnapFpsRuntime;
import com.snapfps.core.SnapFpsStats;
import net.minecraft.client.Minecraft;
import net.minecraft.client.particle.IParticleRenderType;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleManager;
import net.minecraft.client.renderer.ActiveRenderInfo;
import net.minecraft.particles.IParticleData;
import net.minecraft.util.math.vector.Vector3d;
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

@Mixin(ParticleManager.class)
public abstract class ParticleEngineMixin {

    @Shadow @Final private Map<IParticleRenderType, Queue<Particle>> particles;
    @Shadow @Final private Queue<Particle> particlesToAdd;

    @Unique
    private final AtomicInteger snapfps$cachedCount = new AtomicInteger(0);

    @Inject(method = "<init>", at = @At("TAIL"))
    private void snapfps$registerClearHook(CallbackInfo ci) {
        ClientRenderState.setParticleClearHook(new Runnable() {
            @Override
            public void run() {
                particles.clear();
                particlesToAdd.clear();
                snapfps$cachedCount.set(0);
                ClientRenderState.setActiveParticleCount(0);
            }
        });
    }

    @Inject(method = "createParticle(Lnet/minecraft/particles/IParticleData;DDDDDD)Lnet/minecraft/client/particle/Particle;",
            at = @At("HEAD"), cancellable = true)
    private void snapfps$adaptiveParticleLimit(
            IParticleData parameters, double x, double y, double z,
            double velocityX, double velocityY, double velocityZ,
            CallbackInfoReturnable<Particle> cir) {
        SnapFpsConfig cfg = SnapFpsConfig.get();
        if (!cfg.enableAdaptiveParticleLimiter) {
            return;
        }

        ParticlePriority priority = McVersionBridge.classifyParticle(parameters);

        if (priority != ParticlePriority.PRIORITY && cfg.particleMaxDistance < 96) {
            Minecraft mc = Minecraft.getInstance();
            ActiveRenderInfo camera = (mc != null && mc.gameRenderer != null) ? mc.gameRenderer.getMainCamera() : null;
            if (camera != null) {
                Vector3d cam = camera.getPosition();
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

    @Inject(method = "createParticle(Lnet/minecraft/particles/IParticleData;DDDDDD)Lnet/minecraft/client/particle/Particle;",
            at = @At("RETURN"))
    private void snapfps$onParticleCreated(
            IParticleData parameters, double x, double y, double z,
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
