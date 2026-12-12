package com.snapfps.mixin.client;

import com.snapfps.core.CullingMath;
import com.snapfps.core.SnapFpsConfig;
import com.snapfps.core.SnapFpsStats;
import net.minecraft.block.entity.SignText;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.Camera;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.block.entity.AbstractSignBlockEntityRenderer;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Module 3: Culls sign and hanging-sign text glyph rendering beyond the configured
 * readable distance (24-32 blocks) while keeping the sign board geometry intact (1.21.4+).
 */
@Mixin(AbstractSignBlockEntityRenderer.class)
public abstract class SignBlockEntityRendererMixin {

    @Inject(method = "renderText", at = @At("HEAD"), cancellable = true)
    private void snapfps$cullDistantSignText(
            BlockPos pos, SignText signText, MatrixStack matrices,
            VertexConsumerProvider vertexConsumers, int light, int lineHeight, int lineWidth,
            boolean front, CallbackInfo ci) {
        SnapFpsConfig cfg = SnapFpsConfig.get();
        if (!cfg.enableSignTextCulling) {
            return;
        }
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc == null || mc.gameRenderer == null) {
            return;
        }
        Camera camera = mc.gameRenderer.getCamera();
        if (camera == null) {
            return;
        }
        Vec3d cam = camera.getPos();
        if (CullingMath.exceedsDistance(
                cam.x, cam.y, cam.z,
                pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5,
                cfg.signTextCullDistance)) {
            SnapFpsStats.get().culledSignTexts.incrementAndGet();
            ci.cancel();
        }
    }
}
