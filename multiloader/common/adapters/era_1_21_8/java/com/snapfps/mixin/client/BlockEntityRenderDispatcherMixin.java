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
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderDispatcher;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(BlockEntityRenderDispatcher.class)
public abstract class BlockEntityRenderDispatcherMixin {

    @Shadow public Camera camera;
    @Shadow public Level level;

    @Inject(method = "render(Lnet/minecraft/world/level/block/entity/BlockEntity;FLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;)V",
            at = @At("HEAD"), cancellable = true)
    private <E extends BlockEntity> void snapfps$cullBlockEntity(
            E blockEntity, float partialTick, PoseStack poseStack, MultiBufferSource bufferSource,
            CallbackInfo ci) {
        SnapFpsConfig cfg = SnapFpsConfig.get();
        if (!cfg.enableBlockEntityCulling || this.camera == null) {
            return;
        }
        if (McVersionBridge.isWhitelistedBlockEntity(blockEntity, cfg)) {
            return;
        }

        BlockPos pos = blockEntity.getBlockPos();
        int bx = pos.getX();
        int by = pos.getY();
        int bz = pos.getZ();
        double cx = bx + 0.5;
        double cy = by + 0.5;
        double cz = bz + 0.5;

        Vec3 camPos = this.camera.getPosition();
        double distSq = CullingMath.squaredDistance(camPos.x, camPos.y, camPos.z, cx, cy, cz);

        int maxDist = SnapFpsRuntime.get().dynamicQuality.scaledDistance(cfg.blockEntityCullDistance, cfg);
        if (cfg.blockEntityCullDistance < 128 && distSq > (double) maxDist * maxDist) {
            SnapFpsStats.get().culledBlockEntities.incrementAndGet();
            ci.cancel();
            return;
        }

        if (cfg.enableFrustumCheckForBlockEntities
                && !ModCompatState.get().shouldUseConservativeFrustumForShaders(cfg)) {
            Frustum frustum = ClientRenderState.getActiveFrustum();
            if (frustum != null) {
                int inFrustum = ((FrustumAccessor) frustum).snapfps$cubeInFrustum(
                        bx - 0.5, by - 0.5, bz - 0.5,
                        bx + 1.5, by + 1.5, bz + 1.5);
                if (inFrustum != -2 && inFrustum != -1) {
                    SnapFpsStats.get().culledBlockEntities.incrementAndGet();
                    ci.cancel();
                    return;
                }
            }
        }

        if (cfg.enableRaycastOcclusionCulling
                && !ModCompatState.get().shouldYieldOcclusionToEntityCulling(cfg)
                && this.level != null
                && distSq <= (double) cfg.occlusionMaxDistance * cfg.occlusionMaxDistance) {
            if (RaycastOcclusionChecker.isOccludedCached(
                    this.level,
                    camPos.x, camPos.y, camPos.z,
                    cx, cy, cz,
                    bx, by, bz,
                    this.level.getGameTime(),
                    cfg)) {
                SnapFpsStats.get().occludedBlockEntities.incrementAndGet();
                ci.cancel();
            }
        }
    }
}
