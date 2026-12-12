package com.snapfps.mixin.client;

import com.snapfps.core.CullingMath;
import com.snapfps.core.SnapFpsConfig;
import com.snapfps.core.SnapFpsStats;
import net.minecraft.client.render.entity.EntityRenderDispatcher;
import net.minecraft.client.render.entity.EntityRenderer;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.entity.Entity;
import net.minecraft.text.Text;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Module 3: Culls entity nametag text rendering beyond the configured readable distance
 * (24-32 blocks) to save glyph layout & draw calls.
 */
@Mixin(EntityRenderer.class)
public abstract class EntityRendererLabelMixin<T extends Entity> {

    @Shadow @Final protected EntityRenderDispatcher dispatcher;

    @Inject(method = "renderLabelIfPresent", at = @At("HEAD"), cancellable = true)
    private void snapfps$cullDistantNametags(
            T entity, Text text, MatrixStack matrices, VertexConsumerProvider vertexConsumers,
            int light, float tickDelta, CallbackInfo ci) {
        SnapFpsConfig cfg = SnapFpsConfig.get();
        if (!cfg.enableNametagCulling || this.dispatcher == null) {
            return;
        }
        int maxDist = cfg.nametagCullDistance;
        if (maxDist >= 64) {
            return;
        }
        double distSq = this.dispatcher.getSquaredDistanceToCamera(entity);
        if (distSq > (double) maxDist * maxDist) {
            SnapFpsStats.get().culledNametags.incrementAndGet();
            ci.cancel();
        }
    }
}
