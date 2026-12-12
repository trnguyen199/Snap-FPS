package com.snapfps.mixin.client;

import com.snapfps.core.SnapFpsConfig;
import com.snapfps.core.SnapFpsRuntime;
import net.minecraft.block.BlockState;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.WorldRenderer;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.BlockRenderView;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Short-TTL zero-allocation cache for WorldRenderer#getLightmapCoordinates.
 */
@Mixin(WorldRenderer.class)
public abstract class WorldRendererLightMixin {

    @Inject(
            method = "getLightmapCoordinates(Lnet/minecraft/world/BlockRenderView;Lnet/minecraft/block/BlockState;Lnet/minecraft/util/math/BlockPos;)I",
            at = @At("HEAD"),
            cancellable = true)
    private static void snapfps$getCachedLight(
            BlockRenderView world, BlockState state, BlockPos pos,
            CallbackInfoReturnable<Integer> cir) {
        SnapFpsConfig cfg = SnapFpsConfig.get();
        if (!cfg.enableLightLookupCache) {
            return;
        }
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc == null || mc.world == null || world != mc.world) {
            return;
        }
        int cached = SnapFpsRuntime.get().lightLookupCache.getIfPresent(
                pos.getX(), pos.getY(), pos.getZ(), mc.world.getTime());
        if (cached >= 0) {
            cir.setReturnValue(cached);
        }
    }

    @Inject(
            method = "getLightmapCoordinates(Lnet/minecraft/world/BlockRenderView;Lnet/minecraft/block/BlockState;Lnet/minecraft/util/math/BlockPos;)I",
            at = @At("RETURN"))
    private static void snapfps$putCachedLight(
            BlockRenderView world, BlockState state, BlockPos pos,
            CallbackInfoReturnable<Integer> cir) {
        SnapFpsConfig cfg = SnapFpsConfig.get();
        if (!cfg.enableLightLookupCache) {
            return;
        }
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc == null || mc.world == null || world != mc.world) {
            return;
        }
        SnapFpsRuntime.get().lightLookupCache.put(
                pos.getX(), pos.getY(), pos.getZ(),
                cir.getReturnValue(), mc.world.getTime(), cfg.lightCacheTtlTicks);
    }
}
