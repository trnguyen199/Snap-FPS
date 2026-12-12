package com.snapfps.mixin.client;

import com.snapfps.core.SnapFpsConfig;
import com.snapfps.core.SnapFpsRuntime;
import net.minecraft.block.BlockState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.WorldRenderer;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.IBlockDisplayReader;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(WorldRenderer.class)
public abstract class LevelRendererLightMixin {

    @Inject(
            method = "getLightColor(Lnet/minecraft/world/IBlockDisplayReader;Lnet/minecraft/block/BlockState;Lnet/minecraft/util/math/BlockPos;)I",
            at = @At("HEAD"),
            cancellable = true)
    private static void snapfps$getCachedLight(
            IBlockDisplayReader level, BlockState state, BlockPos pos,
            CallbackInfoReturnable<Integer> cir) {
        SnapFpsConfig cfg = SnapFpsConfig.get();
        if (!cfg.enableLightLookupCache) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        if (mc == null || mc.level == null || level != mc.level) {
            return;
        }
        int cached = SnapFpsRuntime.get().lightLookupCache.getIfPresent(
                pos.getX(), pos.getY(), pos.getZ(), mc.level.getGameTime());
        if (cached >= 0) {
            cir.setReturnValue(cached);
        }
    }

    @Inject(
            method = "getLightColor(Lnet/minecraft/world/IBlockDisplayReader;Lnet/minecraft/block/BlockState;Lnet/minecraft/util/math/BlockPos;)I",
            at = @At("RETURN"))
    private static void snapfps$putCachedLight(
            IBlockDisplayReader level, BlockState state, BlockPos pos,
            CallbackInfoReturnable<Integer> cir) {
        SnapFpsConfig cfg = SnapFpsConfig.get();
        if (!cfg.enableLightLookupCache) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        if (mc == null || mc.level == null || level != mc.level) {
            return;
        }
        SnapFpsRuntime.get().lightLookupCache.put(
                pos.getX(), pos.getY(), pos.getZ(),
                cir.getReturnValue(), mc.level.getGameTime(), cfg.lightCacheTtlTicks);
    }
}
