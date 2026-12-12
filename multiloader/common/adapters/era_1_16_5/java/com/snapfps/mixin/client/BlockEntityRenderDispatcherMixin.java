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
import net.minecraft.client.renderer.ActiveRenderInfo;
import net.minecraft.client.renderer.IRenderTypeBuffer;
import net.minecraft.client.renderer.culling.ClippingHelper;
import net.minecraft.client.renderer.tileentity.TileEntityRendererDispatcher;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.vector.Vector3d;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(TileEntityRendererDispatcher.class)
public abstract class BlockEntityRenderDispatcherMixin {

    @Shadow public ActiveRenderInfo camera;
    @Shadow public World level;

    @Inject(method = "render(Lnet/minecraft/tileentity/TileEntity;FLcom/mojang/blaze3d/matrix/MatrixStack;Lnet/minecraft/client/renderer/IRenderTypeBuffer;)V",
            at = @At("HEAD"), cancellable = true)
    private <E extends TileEntity> void snapfps$cullBlockEntity(
            E blockEntity, float partialTick, MatrixStack poseStack, IRenderTypeBuffer bufferSource,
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

        Vector3d camPos = this.camera.getPosition();
        double distSq = CullingMath.squaredDistance(camPos.x, camPos.y, camPos.z, cx, cy, cz);

        int maxDist = SnapFpsRuntime.get().dynamicQuality.scaledDistance(cfg.blockEntityCullDistance, cfg);
        if (cfg.blockEntityCullDistance < 128 && distSq > (double) maxDist * maxDist) {
            SnapFpsStats.get().culledBlockEntities.incrementAndGet();
            ci.cancel();
            return;
        }

        if (cfg.enableFrustumCheckForBlockEntities
                && !ModCompatState.get().shouldUseConservativeFrustumForShaders(cfg)) {
            ClippingHelper frustum = ClientRenderState.getActiveFrustum();
            if (frustum != null && !((FrustumAccessor) frustum).snapfps$cubeInFrustum(
                    bx - 0.5, by - 0.5, bz - 0.5,
                    bx + 1.5, by + 1.5, bz + 1.5)) {
                SnapFpsStats.get().culledBlockEntities.incrementAndGet();
                ci.cancel();
                return;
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
