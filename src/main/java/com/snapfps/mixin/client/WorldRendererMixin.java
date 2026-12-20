package com.snapfps.mixin.client;

import com.snapfps.bridge.ClientRenderState;
import com.snapfps.core.SnapFpsConfig;
import com.snapfps.core.SnapFpsRuntime;
import com.snapfps.core.SnapFpsStats;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.Frustum;
import net.minecraft.client.render.LightmapTextureManager;
import net.minecraft.client.render.WorldRenderer;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.util.math.Vec3d;
import org.joml.Matrix4f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Captures the live camera Frustum for BlockEntity frustum culling, clears
 * render state when unloading the world, and applies v2.1 weather/cloud optimizations.
 */
@Mixin(WorldRenderer.class)
public abstract class WorldRendererMixin {

    @Shadow private Frustum frustum;

    @Inject(method = "setupFrustum", at = @At("TAIL"))
    private void snapfps$captureFrustum(Vec3d pos, Matrix4f positionMatrix, Matrix4f projectionMatrix, CallbackInfo ci) {
        ClientRenderState.setActiveFrustum(this.frustum);
    }

    @Inject(method = "setWorld", at = @At("HEAD"))
    private void snapfps$onSetWorld(ClientWorld world, CallbackInfo ci) {
        if (world == null) {
            ClientRenderState.setActiveFrustum(null);
        }
    }

    @Inject(method = "renderWeather", at = @At("HEAD"), cancellable = true)
    private void snapfps$skipWeatherOnLowFps(
            LightmapTextureManager manager, float tickDelta,
            double cameraX, double cameraY, double cameraZ, CallbackInfo ci) {
        SnapFpsConfig cfg = SnapFpsConfig.get();
        if (cfg.enableWeatherOptimization && cfg.disableWeatherOnLowFps
                && SnapFpsRuntime.get().dynamicQuality.getScale(cfg) <= 0.70f) {
            SnapFpsStats.get().throttledWeatherFrames.incrementAndGet();
            ci.cancel();
        }
    }

    @Redirect(
            method = "renderWeather",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/client/MinecraftClient;isFancyGraphicsOrBetter()Z"))
    private boolean snapfps$halveWeatherRadius() {
        SnapFpsConfig cfg = SnapFpsConfig.get();
        if (cfg.enableWeatherOptimization) {
            SnapFpsStats.get().throttledWeatherFrames.incrementAndGet();
            return false; // Uses radius 5 instead of 10 (~75% fewer rain/snow columns)
        }
        return MinecraftClient.isFancyGraphicsOrBetter();
    }

    @Inject(method = "renderClouds", at = @At("HEAD"), cancellable = true)
    private void snapfps$optimizeClouds(
            MatrixStack matrices, Matrix4f matrix4f, Matrix4f matrix4f2,
            float tickDelta, double cameraX, double cameraY, double cameraZ, CallbackInfo ci) {
        SnapFpsConfig cfg = SnapFpsConfig.get();
        if (!cfg.enableCloudOptimization) {
            return;
        }
        if (cfg.disableCloudsOnPotato || SnapFpsRuntime.get().dynamicQuality.getScale(cfg) <= 0.70f) {
            SnapFpsStats.get().skippedCloudFrames.incrementAndGet();
            ci.cancel();
        }
    }
}
