package com.snapfps.mixin.client;

import com.snapfps.bridge.ClientRenderState;
import com.snapfps.bridge.McVersionBridge;
import com.snapfps.core.ParticleBudgetEngine.ParticlePriority;
import com.snapfps.core.SnapFpsConfig;
import com.snapfps.core.SnapFpsRuntime;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleEngine;
import net.minecraft.client.particle.ParticleGroup;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.core.particles.ParticleOptions;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.Map;

@Mixin(ParticleEngine.class)
public abstract class ParticleEngineMixin {

    @Shadow @Final private Map<ParticleRenderType, ParticleGroup<?>> particles;

    @Shadow
    private void clearParticles() {}

    @Inject(method = "<init>", at = @At("TAIL"))
    private void snapfps$registerClearHook(CallbackInfo ci) {
        ClientRenderState.setParticleClearHook(this::clearParticles);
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
        for (ParticleGroup<?> group : this.particles.values()) {
            total += group.size();
        }
        return total;
    }
}
