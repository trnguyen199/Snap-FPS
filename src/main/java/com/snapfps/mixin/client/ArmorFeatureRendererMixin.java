package com.snapfps.mixin.client;

import com.snapfps.bridge.ClientRenderState;
import com.snapfps.core.CullingMath;
import com.snapfps.core.SnapFpsConfig;
import com.snapfps.core.SnapFpsRuntime;
import com.snapfps.core.SnapFpsStats;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.Camera;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.entity.feature.ArmorFeatureRenderer;
import net.minecraft.client.render.entity.model.BipedEntityModel;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.math.Vec3d;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * SnapFPS v2/v2.1: Skips rendering expensive armor layers on distant non-player mobs
 * and skips distant enchantment glint passes before full armor culling kicks in.
 */
@Mixin(ArmorFeatureRenderer.class)
public abstract class ArmorFeatureRendererMixin<T extends LivingEntity, M extends BipedEntityModel<T>, A extends BipedEntityModel<T>> {

    @Unique
    private boolean snapfps$prevGlintState;

    @Inject(
            method = "render(Lnet/minecraft/client/util/math/MatrixStack;Lnet/minecraft/client/render/VertexConsumerProvider;ILnet/minecraft/entity/LivingEntity;FFFFFF)V",
            at = @At("HEAD"),
            cancellable = true)
    private void snapfps$cullDistantArmor(
            MatrixStack matrices, VertexConsumerProvider vertexConsumers, int light,
            T entity, float limbAngle, float limbDistance, float tickDelta,
            float animationProgress, float headYaw, float headPitch, CallbackInfo ci) {
        SnapFpsConfig cfg = SnapFpsConfig.get();
        MinecraftClient client = MinecraftClient.getInstance();
        if (client == null || client.gameRenderer == null) {
            return;
        }
        Camera camera = client.gameRenderer.getCamera();
        if (camera == null) {
            return;
        }
        Vec3d camPos = camera.getPos();

        if (!(entity instanceof PlayerEntity) && cfg.enableDistantFeatureCulling) {
            int maxDist = SnapFpsRuntime.get().dynamicQuality.scaledDistance(cfg.distantFeatureCullDistance, cfg);
            if (CullingMath.exceedsDistance(camPos.x, camPos.y, camPos.z, entity.getX(), entity.getY(), entity.getZ(), maxDist)) {
                SnapFpsStats.get().culledDistantFeatures.incrementAndGet();
                ci.cancel();
                return;
            }
        }

        this.snapfps$prevGlintState = ClientRenderState.isSkipDistantGlint();
        if (cfg.enableDistantGlintCulling && entity != client.player) {
            int glintDist = SnapFpsRuntime.get().dynamicQuality.scaledDistance(cfg.distantGlintCullDistance, cfg);
            if (CullingMath.exceedsDistance(camPos.x, camPos.y, camPos.z, entity.getX(), entity.getY(), entity.getZ(), glintDist)) {
                ClientRenderState.setSkipDistantGlint(true);
            }
        }
    }

    @Inject(
            method = "render(Lnet/minecraft/client/util/math/MatrixStack;Lnet/minecraft/client/render/VertexConsumerProvider;ILnet/minecraft/entity/LivingEntity;FFFFFF)V",
            at = @At("RETURN"))
    private void snapfps$restoreGlintState(
            MatrixStack matrices, VertexConsumerProvider vertexConsumers, int light,
            T entity, float limbAngle, float limbDistance, float tickDelta,
            float animationProgress, float headYaw, float headPitch, CallbackInfo ci) {
        ClientRenderState.setSkipDistantGlint(this.snapfps$prevGlintState);
    }

    @Inject(method = "renderGlint", at = @At("HEAD"), cancellable = true)
    private void snapfps$skipDistantArmorGlint(
            MatrixStack matrices, VertexConsumerProvider vertexConsumers, int light, A model, CallbackInfo ci) {
        if (ClientRenderState.isSkipDistantGlint()) {
            SnapFpsStats.get().culledDistantGlints.incrementAndGet();
            ci.cancel();
        }
    }
}
