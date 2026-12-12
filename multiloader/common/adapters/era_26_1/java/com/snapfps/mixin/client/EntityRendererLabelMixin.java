package com.snapfps.mixin.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.snapfps.core.SnapFpsConfig;
import com.snapfps.core.SnapFpsStats;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(EntityRenderer.class)
public abstract class EntityRendererLabelMixin<T extends Entity, S extends EntityRenderState> {

    @Inject(
            method = "submitNameDisplay(Lnet/minecraft/client/renderer/entity/state/EntityRenderState;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;Lnet/minecraft/client/renderer/state/level/CameraRenderState;)V",
            at = @At("HEAD"),
            cancellable = true)
    private void snapfps$cullDistantNametags(
            S state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState cameraRenderState,
            CallbackInfo ci) {
        SnapFpsConfig cfg = SnapFpsConfig.get();
        if (!cfg.enableNametagCulling || state == null) {
            return;
        }
        int maxDist = cfg.nametagCullDistance;
        if (maxDist >= 64) {
            return;
        }
        if (state.distanceToCameraSq > (double) maxDist * maxDist) {
            SnapFpsStats.get().culledNametags.incrementAndGet();
            ci.cancel();
        }
    }
}
