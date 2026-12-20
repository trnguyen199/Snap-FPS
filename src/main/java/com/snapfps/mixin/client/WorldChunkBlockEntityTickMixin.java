package com.snapfps.mixin.client;

import com.snapfps.core.CullingMath;
import com.snapfps.core.SnapFpsConfig;
import com.snapfps.core.SnapFpsRuntime;
import com.snapfps.core.SnapFpsStats;
import net.minecraft.block.entity.BeaconBlockEntity;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.block.entity.EndGatewayBlockEntity;
import net.minecraft.block.entity.EndPortalBlockEntity;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.Camera;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import net.minecraft.world.chunk.WorldChunk;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * SnapFPS v2.1: Throttles client-only BlockEntity visual/particle ticks at long distance
 * (e.g., distant chests, campfires, enchantment tables) while leaving server logic untouched.
 */
@Mixin(targets = "net.minecraft.world.chunk.WorldChunk$DirectBlockEntityTickInvoker")
public abstract class WorldChunkBlockEntityTickMixin<T extends BlockEntity> {

    @Shadow
    @Final
    private T blockEntity;

    @Shadow
    @Final
    WorldChunk worldChunk;

    @Inject(method = "tick", at = @At("HEAD"), cancellable = true)
    private void snapfps$throttleFarClientBlockEntityTick(CallbackInfo ci) {
        World world = this.worldChunk.getWorld();
        if (world == null || !world.isClient()) {
            return;
        }
        SnapFpsConfig cfg = SnapFpsConfig.get();
        if (!cfg.enableFarBlockEntityTickThrottle) {
            return;
        }
        if (this.blockEntity instanceof BeaconBlockEntity
                || this.blockEntity instanceof EndPortalBlockEntity
                || this.blockEntity instanceof EndGatewayBlockEntity) {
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
        BlockPos pos = this.blockEntity.getPos();
        int maxDist = SnapFpsRuntime.get().dynamicQuality.scaledDistance(cfg.blockEntityTickThrottleDistance, cfg);
        if (CullingMath.exceedsDistance(camPos.x, camPos.y, camPos.z, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, maxDist)) {
            int hash = Math.abs(pos.hashCode());
            if (((world.getTime() + hash) & 3L) != 0L) {
                SnapFpsStats.get().throttledBlockEntityTicks.incrementAndGet();
                ci.cancel();
            }
        }
    }
}
