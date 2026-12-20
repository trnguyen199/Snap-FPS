package com.snapfps.mixin.client;

import com.snapfps.bridge.ClientRenderState;
import com.snapfps.core.CullingMath;
import com.snapfps.core.SnapFpsConfig;
import com.snapfps.core.SnapFpsRuntime;
import com.snapfps.core.SnapFpsStats;
import net.minecraft.block.entity.BannerBlockEntity;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.model.ModelPart;
import net.minecraft.client.render.Camera;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.block.entity.BannerBlockEntityRenderer;
import net.minecraft.client.util.SpriteIdentifier;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.component.type.BannerPatternsComponent;
import net.minecraft.util.DyeColor;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * SnapFPS v2.1: Simplifies distant banners to their base color (skipping extra pattern layers).
 */
@Mixin(BannerBlockEntityRenderer.class)
public abstract class BannerBlockEntityRendererMixin {

    @Unique
    private boolean snapfps$prevSkipPatterns;

    @Inject(
            method = "render(Lnet/minecraft/block/entity/BannerBlockEntity;FLnet/minecraft/client/util/math/MatrixStack;Lnet/minecraft/client/render/VertexConsumerProvider;II)V",
            at = @At("HEAD"))
    private void snapfps$checkDistantBanner(
            BannerBlockEntity banner, float tickDelta, MatrixStack matrices,
            VertexConsumerProvider vertexConsumers, int light, int overlay, CallbackInfo ci) {
        this.snapfps$prevSkipPatterns = ClientRenderState.isSkipBannerPatterns();
        SnapFpsConfig cfg = SnapFpsConfig.get();
        if (!cfg.enableDistantDetailCulling) {
            return;
        }
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc == null || mc.gameRenderer == null) {
            return;
        }
        Camera cam = mc.gameRenderer.getCamera();
        if (cam == null) {
            return;
        }
        Vec3d camPos = cam.getPos();
        BlockPos pos = banner.getPos();
        int maxDist = SnapFpsRuntime.get().dynamicQuality.scaledDistance(cfg.distantDetailCullDistance, cfg);
        if (CullingMath.exceedsDistance(camPos.x, camPos.y, camPos.z, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, maxDist)) {
            ClientRenderState.setSkipBannerPatterns(true);
            SnapFpsStats.get().culledDistantDetails.incrementAndGet();
        }
    }

    @Inject(
            method = "render(Lnet/minecraft/block/entity/BannerBlockEntity;FLnet/minecraft/client/util/math/MatrixStack;Lnet/minecraft/client/render/VertexConsumerProvider;II)V",
            at = @At("RETURN"))
    private void snapfps$restoreBannerState(
            BannerBlockEntity banner, float tickDelta, MatrixStack matrices,
            VertexConsumerProvider vertexConsumers, int light, int overlay, CallbackInfo ci) {
        ClientRenderState.setSkipBannerPatterns(this.snapfps$prevSkipPatterns);
    }

    @ModifyVariable(
            method = "renderCanvas(Lnet/minecraft/client/util/math/MatrixStack;Lnet/minecraft/client/render/VertexConsumerProvider;IILnet/minecraft/client/model/ModelPart;Lnet/minecraft/client/util/SpriteIdentifier;ZLnet/minecraft/util/DyeColor;Lnet/minecraft/component/type/BannerPatternsComponent;Z)V",
            at = @At("HEAD"),
            argsOnly = true)
    private static BannerPatternsComponent snapfps$stripDistantPatterns(BannerPatternsComponent patterns) {
        if (ClientRenderState.isSkipBannerPatterns()) {
            return BannerPatternsComponent.DEFAULT;
        }
        return patterns;
    }
}
