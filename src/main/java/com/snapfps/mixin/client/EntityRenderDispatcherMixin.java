package com.snapfps.mixin.client;

import com.snapfps.bridge.ClientRenderState;
import com.snapfps.bridge.McVersionBridge;
import com.snapfps.bridge.RaycastOcclusionChecker;
import com.snapfps.core.CullingMath;
import com.snapfps.core.ModCompatState;
import com.snapfps.core.SnapFpsConfig;
import com.snapfps.core.SnapFpsRuntime;
import com.snapfps.core.SnapFpsStats;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.Camera;
import net.minecraft.client.render.Frustum;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.entity.EntityRenderDispatcher;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.Entity;
import net.minecraft.entity.ItemEntity;
import net.minecraft.entity.boss.WitherEntity;
import net.minecraft.entity.boss.dragon.EnderDragonEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import net.minecraft.world.WorldView;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Module 1 (SnapFPS v2): Distance culling for static decorative entities, visual item-cluster
 * capping, mob + small-entity raycast occlusion behind thick walls, and distant shadow culling.
 */
@Mixin(EntityRenderDispatcher.class)
public abstract class EntityRenderDispatcherMixin {

    @Inject(method = "shouldRender", at = @At("HEAD"), cancellable = true)
    private <E extends Entity> void snapfps$cullStaticClusterAndOccludedEntities(
            E entity, Frustum frustum, double x, double y, double z,
            CallbackInfoReturnable<Boolean> cir) {
        if (entity instanceof PlayerEntity
                || entity instanceof EnderDragonEntity
                || entity instanceof WitherEntity) {
            return;
        }

        SnapFpsConfig cfg = SnapFpsConfig.get();
        double distSq = entity.squaredDistanceTo(x, y, z);

        // 1. Static decorative entities (Item Frames, Armor Stands, Paintings) distance culling
        if (cfg.enableStaticDecorativeEntityCulling && McVersionBridge.isStaticDecorativeEntity(entity)) {
            int maxDist = SnapFpsRuntime.get().dynamicQuality.scaledDistance(cfg.staticEntityCullDistance, cfg);
            if (maxDist < 128 && distSq > (double) maxDist * maxDist) {
                SnapFpsStats.get().culledStaticEntities.incrementAndGet();
                cir.setReturnValue(false);
                return;
            }
        }

        // 2. Visual item drop cluster capping (prevents massive farm drop stalls)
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

        // 3. Raycast Occlusion Culling (small entities + optional farm/villager/distant mobs)
        if (!cfg.enableRaycastOcclusionCulling
                || ModCompatState.get().shouldYieldOcclusionToEntityCulling(cfg)) {
            return;
        }
        boolean smallEligible = McVersionBridge.isSmallOcclusionCullableEntity(entity);
        boolean mobEligible = cfg.enableMobOcclusionCulling && McVersionBridge.isMobOcclusionCullable(entity);
        if (!smallEligible && !mobEligible) {
            return;
        }

        // Hostile mob safety: never occlusion-cull hostile mobs within safety radius (default 16 blocks)
        if (McVersionBridge.isHostileMob(entity)
                && distSq <= (double) cfg.hostileMobSafetyRadius * cfg.hostileMobSafetyRadius) {
            return;
        }
        if (distSq > (double) cfg.occlusionMaxDistance * cfg.occlusionMaxDistance) {
            return;
        }

        World world = entity.getWorld();
        if (world == null) {
            return;
        }
        BlockPos entityPos = entity.getBlockPos();
        if (RaycastOcclusionChecker.isOccludedCached(
                world,
                x, y, z,
                entity.getX(), entity.getY() + entity.getHeight() * 0.5, entity.getZ(),
                entityPos.getX(), entityPos.getY(), entityPos.getZ(),
                world.getTime(),
                cfg)) {
            SnapFpsStats.get().occludedEntities.incrementAndGet();
            cir.setReturnValue(false);
        }
    }

    @Inject(method = "renderShadow", at = @At("HEAD"), cancellable = true)
    private static void snapfps$cullDistantEntityShadow(
            MatrixStack matrices, VertexConsumerProvider vertexConsumers, Entity entity,
            float opacity, float tickDelta, WorldView world, float radius, CallbackInfo ci) {
        if (entity instanceof PlayerEntity) {
            return;
        }
        SnapFpsConfig cfg = SnapFpsConfig.get();
        if (!cfg.enableEntityShadowCulling) {
            return;
        }
        MinecraftClient client = MinecraftClient.getInstance();
        if (client == null || client.gameRenderer == null) {
            return;
        }
        Camera camera = client.gameRenderer.getCamera();
        if (camera == null) {
            return;
        }
        Vec3d camPos = camera.getPos();
        int maxDist = SnapFpsRuntime.get().dynamicQuality.scaledDistance(cfg.entityShadowCullDistance, cfg);
        if (CullingMath.exceedsDistance(camPos.x, camPos.y, camPos.z, entity.getX(), entity.getY(), entity.getZ(), maxDist)) {
            SnapFpsStats.get().culledEntityShadows.incrementAndGet();
            ci.cancel();
        }
    }
}
