package com.snapfps.mixin.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.snapfps.core.SnapFpsConfig;
import com.snapfps.core.SnapFpsRuntime;
import com.snapfps.core.SnapFpsStats;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.layers.ItemInHandLayer;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.renderer.entity.state.PlayerRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ItemInHandLayer.class)
public abstract class HeldItemFeatureRendererMixin<S extends LivingEntityRenderState> {

    @Inject(
            method = "render(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;ILnet/minecraft/client/renderer/entity/state/LivingEntityRenderState;FF)V",
            at = @At("HEAD"),
            cancellable = true)
    private void snapfps$cullDistantHeldItem(
            PoseStack poseStack, MultiBufferSource buffer, int packedLight,
            S state, float yRot, float xRot, CallbackInfo ci) {
        if (state == null || state instanceof PlayerRenderState) {
            return;
        }
        SnapFpsConfig cfg = SnapFpsConfig.get();
        if (!cfg.enableDistantFeatureCulling) {
            return;
        }
        int maxDist = SnapFpsRuntime.get().dynamicQuality.scaledDistance(cfg.distantFeatureCullDistance, cfg);
        if (state.distanceToCameraSq > (double) maxDist * maxDist) {
            SnapFpsStats.get().culledDistantFeatures.incrementAndGet();
            ci.cancel();
        }
    }
}
