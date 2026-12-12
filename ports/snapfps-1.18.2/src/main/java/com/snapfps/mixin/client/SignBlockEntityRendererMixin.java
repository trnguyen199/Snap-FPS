package com.snapfps.mixin.client;

import com.snapfps.core.CullingMath;
import com.snapfps.core.SnapFpsConfig;
import com.snapfps.core.SnapFpsStats;
import net.minecraft.block.entity.SignBlockEntity;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.render.Camera;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.block.entity.SignBlockEntityRenderer;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.text.OrderedText;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Matrix4f;
import net.minecraft.util.math.Vec3d;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Module 3: Culls sign text glyph rendering beyond the configured readable distance
 * in 1.19.2 while keeping the sign board geometry intact.
 */
@Mixin(SignBlockEntityRenderer.class)
public abstract class SignBlockEntityRendererMixin {

    @Unique
    private boolean snapfps$skipCurrentSignText = false;

    @Inject(method = "render(Lnet/minecraft/block/entity/SignBlockEntity;FLnet/minecraft/client/util/math/MatrixStack;Lnet/minecraft/client/render/VertexConsumerProvider;II)V",
            at = @At("HEAD"))
    private void snapfps$checkSignDistance(
            SignBlockEntity sign, float tickDelta, MatrixStack matrices,
            VertexConsumerProvider vertexConsumers, int light, int overlay, CallbackInfo ci) {
        snapfps$skipCurrentSignText = false;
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
        BlockPos pos = sign.getPos();
        Vec3d cam = camera.getPos();
        if (CullingMath.exceedsDistance(
                cam.x, cam.y, cam.z,
                pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5,
                cfg.signTextCullDistance)) {
            snapfps$skipCurrentSignText = true;
            SnapFpsStats.get().culledSignTexts.incrementAndGet();
        }
    }

    @Redirect(
            method = "render(Lnet/minecraft/block/entity/SignBlockEntity;FLnet/minecraft/client/util/math/MatrixStack;Lnet/minecraft/client/render/VertexConsumerProvider;II)V",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/client/font/TextRenderer;draw(Lnet/minecraft/text/OrderedText;FFIZLnet/minecraft/util/math/Matrix4f;Lnet/minecraft/client/render/VertexConsumerProvider;ZII)I"))
    private int snapfps$skipDraw(
            TextRenderer renderer, OrderedText text, float x, float y, int color,
            boolean shadow, Matrix4f matrix, VertexConsumerProvider vertexConsumers,
            boolean seeThrough, int backgroundColor, int light) {
        if (snapfps$skipCurrentSignText) {
            return 0;
        }
        return renderer.draw(text, x, y, color, shadow, matrix, vertexConsumers, seeThrough, backgroundColor, light);
    }

    @Redirect(
            method = "render(Lnet/minecraft/block/entity/SignBlockEntity;FLnet/minecraft/client/util/math/MatrixStack;Lnet/minecraft/client/render/VertexConsumerProvider;II)V",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/client/font/TextRenderer;drawWithOutline(Lnet/minecraft/text/OrderedText;FFIILnet/minecraft/util/math/Matrix4f;Lnet/minecraft/client/render/VertexConsumerProvider;I)V"))
    private void snapfps$skipDrawOutline(
            TextRenderer renderer, OrderedText text, float x, float y, int color,
            int outlineColor, Matrix4f matrix, VertexConsumerProvider vertexConsumers, int light) {
        if (snapfps$skipCurrentSignText) {
            return;
        }
        renderer.drawWithOutline(text, x, y, color, outlineColor, matrix, vertexConsumers, light);
    }
}
