package com.snapfps.mixin.client;

import com.mojang.blaze3d.matrix.MatrixStack;
import com.snapfps.bridge.ClientRenderState;
import com.snapfps.bridge.McVersionBridge;
import com.snapfps.bridge.RaycastOcclusionChecker;
import com.snapfps.core.CullingMath;
import com.snapfps.core.ModCompatState;
import com.snapfps.core.SnapFpsConfig;
import com.snapfps.core.SnapFpsRuntime;
import com.snapfps.core.SnapFpsStats;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.ActiveRenderInfo;
import net.minecraft.client.renderer.IRenderTypeBuffer;
import net.minecraft.client.renderer.culling.ClippingHelper;
import net.minecraft.client.renderer.entity.EntityRendererManager;
import net.minecraft.entity.Entity;
import net.minecraft.entity.boss.WitherEntity;
import net.minecraft.entity.boss.dragon.EnderDragonEntity;
import net.minecraft.entity.item.ItemEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.vector.Vector3d;
import net.minecraft.world.IWorldReader;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(EntityRendererManager.class)
public abstract class EntityRenderDispatcherMixin {

    @Inject(method = "shouldRender", at = @At("HEAD"), cancellable = true)
    private <E extends Entity> void snapfps$cullStaticClusterAndOccludedEntities(
            E entity, ClippingHelper frustum, double x, double y, double z,
            CallbackInfoReturnable<Boolean> cir) {
        if (entity instanceof PlayerEntity
                || entity instanceof EnderDragonEntity
                || entity instanceof WitherEntity) {
            return;
        }

        SnapFpsConfig cfg = SnapFpsConfig.get();
        double distSq = entity.distanceToSqr(x, y, z);

        if (cfg.enableStaticDecorativeEntityCulling && McVersionBridge.isStaticDecorativeEntity(entity)) {
            int maxDist = SnapFpsRuntime.get().dynamicQuality.scaledDistance(cfg.staticEntityCullDistance, cfg);
            if (cfg.staticEntityCullDistance < 128 && distSq > (double) maxDist * maxDist) {
                SnapFpsStats.get().culledStaticEntities.incrementAndGet();
                cir.setReturnValue(false);
                return;
            }
        }

        if (cfg.enableItemClusterCulling && entity instanceof ItemEntity) {
            ItemEntity item = (ItemEntity) entity;
            if (!SnapFpsRuntime.get().itemClusterLimiter.shouldRenderItem(
                    ClientRenderState.getFrameId(),
                    item.getX(), item.getY(), item.getZ(),
                    McVersionBridge.itemIdentityHash(item),
                    cfg.maxRenderedItemsPerCluster)) {
                cir.setReturnValue(false);
                return;
            }
        }

        if (!cfg.enableRaycastOcclusionCulling
                || ModCompatState.get().shouldYieldOcclusionToEntityCulling(cfg)) {
            return;
        }
        boolean smallEligible = McVersionBridge.isSmallOcclusionCullableEntity(entity);
        boolean mobEligible = cfg.enableMobOcclusionCulling && McVersionBridge.isMobOcclusionCullable(entity);
        if (!smallEligible && !mobEligible) {
            return;
        }
        if (McVersionBridge.isHostileMob(entity)
                && distSq <= (double) cfg.hostileMobSafetyRadius * cfg.hostileMobSafetyRadius) {
            return;
        }
        if (distSq > (double) cfg.occlusionMaxDistance * cfg.occlusionMaxDistance) {
            return;
        }

        World level = entity.level;
        if (level == null) {
            return;
        }
        BlockPos entityPos = entity.blockPosition();
        if (RaycastOcclusionChecker.isOccludedCached(
                level,
                x, y, z,
                entity.getX(), entity.getY() + entity.getBbHeight() * 0.5, entity.getZ(),
                entityPos.getX(), entityPos.getY(), entityPos.getZ(),
                level.getGameTime(),
                cfg)) {
            SnapFpsStats.get().occludedEntities.incrementAndGet();
            cir.setReturnValue(false);
        }
    }

    @Inject(method = "renderShadow", at = @At("HEAD"), cancellable = true)
    private static void snapfps$cullDistantEntityShadow(
            MatrixStack poseStack, IRenderTypeBuffer buffer, Entity entity,
            float weight, float partialTick, IWorldReader level, float size, CallbackInfo ci) {
        if (entity instanceof PlayerEntity) {
            return;
        }
        SnapFpsConfig cfg = SnapFpsConfig.get();
        if (!cfg.enableEntityShadowCulling) {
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
        int maxDist = SnapFpsRuntime.get().dynamicQuality.scaledDistance(cfg.entityShadowCullDistance, cfg);
        if (CullingMath.exceedsDistance(camPos.x, camPos.y, camPos.z, entity.getX(), entity.getY(), entity.getZ(), maxDist)) {
            SnapFpsStats.get().culledEntityShadows.incrementAndGet();
            ci.cancel();
        }
    }
}
