package com.snapfps.mixin.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.snapfps.core.CullingMath;
import com.snapfps.core.SnapFpsConfig;
import com.snapfps.core.SnapFpsStats;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.AbstractSignRenderer;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.SignText;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(AbstractSignRenderer.class)
public abstract class SignRendererMixin {

    @Inject(method = "renderSignText", at = @At("HEAD"), cancellable = true)
    private void snapfps$cullDistantSignText(
            BlockPos pos, SignText signText, PoseStack poseStack,
            MultiBufferSource bufferSource, int packedLight, int lineHeight, int lineWidth,
            boolean front, CallbackInfo ci) {
        SnapFpsConfig cfg = SnapFpsConfig.get();
        if (!cfg.enableSignTextCulling) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        if (mc == null || mc.gameRenderer == null) {
            return;
        }
        Camera camera = mc.gameRenderer.getMainCamera();
        if (camera == null) {
            return;
        }
        Vec3 cam = camera.getPosition();
        if (CullingMath.exceedsDistance(
                cam.x, cam.y, cam.z,
                pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5,
                cfg.signTextCullDistance)) {
            SnapFpsStats.get().culledSignTexts.incrementAndGet();
            ci.cancel();
        }
    }
}
