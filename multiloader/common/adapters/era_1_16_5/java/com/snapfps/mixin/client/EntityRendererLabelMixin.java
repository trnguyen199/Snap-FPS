package com.snapfps.mixin.client;

import com.mojang.blaze3d.matrix.MatrixStack;
import com.snapfps.core.CullingMath;
import com.snapfps.core.SnapFpsConfig;
import com.snapfps.core.SnapFpsStats;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.ActiveRenderInfo;
import net.minecraft.client.renderer.IRenderTypeBuffer;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.entity.Entity;
import net.minecraft.util.math.vector.Vector3d;
import net.minecraft.util.text.ITextComponent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(EntityRenderer.class)
public abstract class EntityRendererLabelMixin<T extends Entity> {

    @Inject(method = "renderNameTag", at = @At("HEAD"), cancellable = true)
    private void snapfps$cullDistantNametags(
            T entity, ITextComponent displayName, MatrixStack poseStack, IRenderTypeBuffer bufferSource,
            int packedLight, CallbackInfo ci) {
        SnapFpsConfig cfg = SnapFpsConfig.get();
        if (!cfg.enableNametagCulling) {
            return;
        }
        int maxDist = cfg.nametagCullDistance;
        if (maxDist >= 64) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        if (mc == null || mc.gameRenderer == null) {
            return;
        }
        ActiveRenderInfo camera = mc.gameRenderer.getMainCamera();
        if (camera == null) {
            return;
        }
        Vector3d camPos = camera.getPosition();
        if (CullingMath.exceedsDistance(camPos.x, camPos.y, camPos.z, entity.getX(), entity.getY(), entity.getZ(), maxDist)) {
            SnapFpsStats.get().culledNametags.incrementAndGet();
            ci.cancel();
        }
    }
}
