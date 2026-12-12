package com.snapfps.mixin.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.snapfps.core.SnapFpsConfig;
import com.snapfps.core.SnapFpsStats;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(EntityRenderer.class)
public abstract class EntityRendererLabelMixin<T extends Entity, S extends EntityRenderState> {

    @Inject(method = "renderNameTag", at = @At("HEAD"), cancellable = true)
    private void snapfps$cullDistantNametags(
            S state, Component displayName, PoseStack poseStack, MultiBufferSource bufferSource,
            int packedLight, CallbackInfo ci) {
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
