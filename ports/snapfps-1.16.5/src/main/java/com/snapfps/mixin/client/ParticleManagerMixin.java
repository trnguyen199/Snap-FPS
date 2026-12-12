package com.snapfps.mixin.client;

import com.snapfps.bridge.ClientRenderState;
import com.snapfps.bridge.McVersionBridge;
import com.snapfps.core.ParticleBudgetEngine.ParticlePriority;
import com.snapfps.core.SnapFpsConfig;
import com.snapfps.core.SnapFpsRuntime;
import net.minecraft.client.particle.EmitterParticle;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleManager;
import net.minecraft.client.particle.ParticleTextureSheet;
import net.minecraft.particle.ParticleEffect;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.Map;
import java.util.Queue;

/**
 * Module 2 & 4: FPS-adaptive particle throttling with global particle cap (1500-2000),
 * priority particle preservation (crit, potion, quest), and instant clear hook on world exit.
 */
@Mixin(ParticleManager.class)
public abstract class ParticleManagerMixin {

    @Shadow @Final private Map<ParticleTextureSheet, Queue<Particle>> particles;
    @Shadow @Final private Queue<EmitterParticle> newEmitterParticles;
    @Shadow @Final private Queue<Particle> newParticles;

    @Inject(method = "<init>", at = @At("TAIL"))
    private void snapfps$registerClearHook(CallbackInfo ci) {
        ClientRenderState.setParticleClearHook(() -> {
            this.particles.clear();
            this.newParticles.clear();
            this.newEmitterParticles.clear();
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
        int activeCount = snapfps$countParticles();
        ClientRenderState.setActiveParticleCount(activeCount);

        ParticlePriority priority = McVersionBridge.classifyParticle(parameters);
        int avgFps = SnapFpsRuntime.get().fpsTracker.getAverageFps();
        if (!SnapFpsRuntime.get().particleBudget.shouldSpawnParticle(priority, activeCount, avgFps, cfg)) {
            cir.setReturnValue(null);
        }
    }

    @Inject(method = "tick", at = @At("TAIL"))
    private void snapfps$updateActiveParticleCount(CallbackInfo ci) {
        ClientRenderState.setActiveParticleCount(snapfps$countParticles());
    }

    private int snapfps$countParticles() {
        int total = 0;
        for (Queue<Particle> queue : this.particles.values()) {
            total += queue.size();
        }
        return total;
    }
}
