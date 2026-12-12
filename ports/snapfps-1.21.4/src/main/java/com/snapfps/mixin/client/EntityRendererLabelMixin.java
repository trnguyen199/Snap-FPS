package com.snapfps.mixin.client;

import com.snapfps.core.SnapFpsConfig;
import com.snapfps.core.SnapFpsStats;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.entity.EntityRenderer;
import net.minecraft.client.render.entity.state.EntityRenderState;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.Entity;
import net.minecraft.text.Text;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Module 3: Culls entity nametag text rendering beyond the configured readable distance
 * (24-32 blocks) using EntityRenderState#squaredDistanceToCamera in 1.21.4+.
 */
@Mixin(EntityRenderer.class)
public abstract class EntityRendererLabelMixin<T extends Entity, S extends EntityRenderState> {

    @Inject(method = "renderLabelIfPresent", at = @At("HEAD"), cancellable = true)
    private void snapfps$cullDistantNametags(
            S state, Text text, MatrixStack matrices, VertexConsumerProvider vertexConsumers,
            int light, CallbackInfo ci) {
        SnapFpsConfig cfg = SnapFpsConfig.get();
        if (!cfg.enableNametagCulling || state == null) {
            return;
        }
        int maxDist = cfg.nametagCullDistance;
        if (maxDist >= 64) {
            return;
        }
        if (state.squaredDistanceToCamera > (double) maxDist * maxDist) {
            SnapFpsStats.get().culledNametags.incrementAndGet();
            ci.cancel();
        }
    }
}
