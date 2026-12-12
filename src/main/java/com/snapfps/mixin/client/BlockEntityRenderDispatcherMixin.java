package com.snapfps.mixin.client;

import com.snapfps.bridge.ClientRenderState;
import com.snapfps.bridge.McVersionBridge;
import com.snapfps.bridge.RaycastOcclusionChecker;
import com.snapfps.core.CullingMath;
import com.snapfps.core.ModCompatState;
import com.snapfps.core.SnapFpsConfig;
import com.snapfps.core.SnapFpsRuntime;
import com.snapfps.core.SnapFpsStats;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.client.render.Camera;
import net.minecraft.client.render.Frustum;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.block.entity.BlockEntityRenderDispatcher;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Module 1: Smart Frustum, Distance, Whitelist, and Raycast Occlusion Culling for BlockEntities
 * (chests, signs, skulls, banners, etc.) while keeping Beacons, End Portals, and bright blocks visible.
 */
@Mixin(BlockEntityRenderDispatcher.class)
public abstract class BlockEntityRenderDispatcherMixin {

    @Shadow public Camera camera;
    @Shadow public World world;

    @Inject(method = "render(Lnet/minecraft/block/entity/BlockEntity;FLnet/minecraft/client/util/math/MatrixStack;Lnet/minecraft/client/render/VertexConsumerProvider;)V",
            at = @At("HEAD"), cancellable = true)
    private <E extends BlockEntity> void snapfps$cullBlockEntity(
            E blockEntity, float tickDelta, MatrixStack matrices, VertexConsumerProvider vertexConsumers,
            CallbackInfo ci) {
        SnapFpsConfig cfg = SnapFpsConfig.get();
        if (!cfg.enableBlockEntityCulling || this.camera == null) {
            return;
        }
        // Whitelist: never hide Beacons, End Portals, Conduits, Spawners, or glowing blocks
        if (McVersionBridge.isWhitelistedBlockEntity(blockEntity, cfg)) {
            return;
        }

        BlockPos pos = blockEntity.getPos();
        int bx = pos.getX();
        int by = pos.getY();
        int bz = pos.getZ();
        double cx = bx + 0.5;
        double cy = by + 0.5;
        double cz = bz + 0.5;

        Vec3d camPos = this.camera.getPos();
        double distSq = CullingMath.squaredDistance(camPos.x, camPos.y, camPos.z, cx, cy, cz);

        // 1. Distance culling (with v2 dynamic quality scaling)
        int maxDist = SnapFpsRuntime.get().dynamicQuality.scaledDistance(cfg.blockEntityCullDistance, cfg);
        if (cfg.blockEntityCullDistance < 128 && distSq > (double) maxDist * maxDist) {
            SnapFpsStats.get().culledBlockEntities.incrementAndGet();
            ci.cancel();
            return;
        }

        // 2. Frustum culling (zero-allocation AABB check with generous margin)
        if (cfg.enableFrustumCheckForBlockEntities
                && !ModCompatState.get().shouldUseConservativeFrustumForShaders(cfg)) {
            Frustum frustum = ClientRenderState.getActiveFrustum();
            if (frustum != null && !((FrustumAccessor) frustum).snapfps$isVisible(
                    bx - 0.5, by - 0.5, bz - 0.5,
                    bx + 1.5, by + 1.5, bz + 1.5)) {
                SnapFpsStats.get().culledBlockEntities.incrementAndGet();
                ci.cancel();
                return;
            }
        }

        // 3. Light raycast occlusion culling (yields automatically if EntityCulling mod is active)
        if (cfg.enableRaycastOcclusionCulling
                && !ModCompatState.get().shouldYieldOcclusionToEntityCulling(cfg)
                && this.world != null
                && distSq <= (double) cfg.occlusionMaxDistance * cfg.occlusionMaxDistance) {
            if (RaycastOcclusionChecker.isOccludedCached(
                    this.world,
                    camPos.x, camPos.y, camPos.z,
                    cx, cy, cz,
                    bx, by, bz,
                    this.world.getTime(),
                    cfg)) {
                SnapFpsStats.get().occludedBlockEntities.incrementAndGet();
                ci.cancel();
            }
        }
    }
}
