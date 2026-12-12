package com.snapfps.mixin.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.snapfps.bridge.ClientRenderState;
import com.snapfps.bridge.McVersionBridge;
import com.snapfps.bridge.RaycastOcclusionChecker;
import com.snapfps.core.CullingMath;
import com.snapfps.core.ModCompatState;
import com.snapfps.core.SnapFpsConfig;
import com.snapfps.core.SnapFpsRuntime;
import com.snapfps.core.SnapFpsStats;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.entity.boss.wither.WitherBoss;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(EntityRenderDispatcher.class)
public abstract class EntityRenderDispatcherMixin {

    @Inject(method = "shouldRender", at = @At("HEAD"), cancellable = true)
    private <E extends Entity> void snapfps$cullStaticClusterAndOccludedEntities(
            E entity, Frustum frustum, double x, double y, double z,
            CallbackInfoReturnable<Boolean> cir) {
        if (entity instanceof Player
                || entity instanceof EnderDragon
                || entity instanceof WitherBoss) {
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

        if (cfg.enableItemClusterCulling && entity instanceof ItemEntity item) {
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

        Level level = entity.level();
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
            PoseStack poseStack, MultiBufferSource buffer, Entity entity,
            float weight, float partialTick, LevelReader level, float size, CallbackInfo ci) {
        if (entity instanceof Player) {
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
        Camera camera = mc.gameRenderer.getMainCamera();
        if (camera == null) {
            return;
        }
        Vec3 camPos = camera.getPosition();
        int maxDist = SnapFpsRuntime.get().dynamicQuality.scaledDistance(cfg.entityShadowCullDistance, cfg);
        if (CullingMath.exceedsDistance(camPos.x, camPos.y, camPos.z, entity.getX(), entity.getY(), entity.getZ(), maxDist)) {
            SnapFpsStats.get().culledEntityShadows.incrementAndGet();
            ci.cancel();
        }
    }
}
