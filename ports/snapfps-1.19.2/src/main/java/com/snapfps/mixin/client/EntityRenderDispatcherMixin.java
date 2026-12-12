package com.snapfps.mixin.client;

import com.snapfps.bridge.McVersionBridge;
import com.snapfps.bridge.RaycastOcclusionChecker;
import com.snapfps.core.CullingMath;
import com.snapfps.core.ModCompatState;
import com.snapfps.core.SnapFpsConfig;
import com.snapfps.core.SnapFpsStats;
import net.minecraft.client.render.Frustum;
import net.minecraft.client.render.entity.EntityRenderDispatcher;
import net.minecraft.entity.Entity;
import net.minecraft.entity.boss.WitherEntity;
import net.minecraft.entity.boss.dragon.EnderDragonEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Module 1: Distance culling for static decorative entities (Item Frames, Armor Stands, Paintings)
 * and safe Raycast Occlusion culling for small entities (dropped items, arrows, boats, minecarts).
 */
@Mixin(EntityRenderDispatcher.class)
public abstract class EntityRenderDispatcherMixin {

    @Inject(method = "shouldRender", at = @At("HEAD"), cancellable = true)
    private <E extends Entity> void snapfps$cullStaticAndOccludedEntities(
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
            int maxDist = cfg.staticEntityCullDistance;
            if (maxDist < 128 && distSq > (double) maxDist * maxDist) {
                SnapFpsStats.get().culledStaticEntities.incrementAndGet();
                cir.setReturnValue(false);
                return;
            }
        }

        // 2. Raycast Occlusion Culling for small entities (yields if EntityCulling mod is present)
        if (!cfg.enableRaycastOcclusionCulling
                || ModCompatState.get().shouldYieldOcclusionToEntityCulling(cfg)) {
            return;
        }
        if (!McVersionBridge.isSmallOcclusionCullableEntity(entity)) {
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
}
