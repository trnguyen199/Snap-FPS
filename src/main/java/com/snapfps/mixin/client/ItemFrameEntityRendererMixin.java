package com.snapfps.mixin.client;

import com.snapfps.core.CullingMath;
import com.snapfps.core.SnapFpsConfig;
import com.snapfps.core.SnapFpsRuntime;
import com.snapfps.core.SnapFpsStats;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.Camera;
import net.minecraft.client.render.MapRenderer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.entity.ItemFrameEntityRenderer;
import net.minecraft.client.render.item.ItemRenderer;
import net.minecraft.client.render.model.json.ModelTransformationMode;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.component.type.MapIdComponent;
import net.minecraft.entity.decoration.ItemFrameEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.map.MapState;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * SnapFPS v2.1: Keeps the empty Item Frame shell visible at distance while skipping
 * expensive inner 3D item or map rendering beyond distantDetailCullDistance.
 */
@Mixin(ItemFrameEntityRenderer.class)
public abstract class ItemFrameEntityRendererMixin<T extends ItemFrameEntity> {

    @Unique
    private boolean snapfps$skipInnerItem;

    @Inject(
            method = "render(Lnet/minecraft/entity/decoration/ItemFrameEntity;FFLnet/minecraft/client/util/math/MatrixStack;Lnet/minecraft/client/render/VertexConsumerProvider;I)V",
            at = @At("HEAD"))
    private void snapfps$checkDistance(
            T entity, float yaw, float tickDelta, MatrixStack matrices,
            VertexConsumerProvider vertexConsumers, int light, CallbackInfo ci) {
        this.snapfps$skipInnerItem = false;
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
        int maxDist = SnapFpsRuntime.get().dynamicQuality.scaledDistance(cfg.distantDetailCullDistance, cfg);
        if (CullingMath.exceedsDistance(camPos.x, camPos.y, camPos.z, entity.getX(), entity.getY(), entity.getZ(), maxDist)) {
            this.snapfps$skipInnerItem = true;
        }
    }

    @Redirect(
            method = "render(Lnet/minecraft/entity/decoration/ItemFrameEntity;FFLnet/minecraft/client/util/math/MatrixStack;Lnet/minecraft/client/render/VertexConsumerProvider;I)V",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/client/render/item/ItemRenderer;renderItem(Lnet/minecraft/item/ItemStack;Lnet/minecraft/client/render/model/json/ModelTransformationMode;IILnet/minecraft/client/util/math/MatrixStack;Lnet/minecraft/client/render/VertexConsumerProvider;Lnet/minecraft/world/World;I)V"))
    private void snapfps$skipDistantFrameItem(
            ItemRenderer renderer, ItemStack stack, ModelTransformationMode mode,
            int light, int overlay, MatrixStack matrices, VertexConsumerProvider vertexConsumers,
            World world, int seed) {
        if (this.snapfps$skipInnerItem) {
            SnapFpsStats.get().culledDistantDetails.incrementAndGet();
            return;
        }
        renderer.renderItem(stack, mode, light, overlay, matrices, vertexConsumers, world, seed);
    }

    @Redirect(
            method = "render(Lnet/minecraft/entity/decoration/ItemFrameEntity;FFLnet/minecraft/client/util/math/MatrixStack;Lnet/minecraft/client/render/VertexConsumerProvider;I)V",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/client/render/MapRenderer;draw(Lnet/minecraft/client/util/math/MatrixStack;Lnet/minecraft/client/render/VertexConsumerProvider;Lnet/minecraft/component/type/MapIdComponent;Lnet/minecraft/item/map/MapState;ZI)V"))
    private void snapfps$skipDistantFrameMap(
            MapRenderer mapRenderer, MatrixStack matrices, VertexConsumerProvider vertexConsumers,
            MapIdComponent mapId, MapState mapState, boolean hidePlayerIcons, int light) {
        if (this.snapfps$skipInnerItem) {
            SnapFpsStats.get().culledDistantDetails.incrementAndGet();
            return;
        }
        mapRenderer.draw(matrices, vertexConsumers, mapId, mapState, hidePlayerIcons, light);
    }
}
