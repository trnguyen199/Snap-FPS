package com.snapfps.mixin.client;

import com.snapfps.core.SnapFpsConfig;
import com.snapfps.core.SnapFpsRuntime;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockAndLightGetter;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(LevelRenderer.class)
public abstract class LevelRendererLightMixin {

    @Inject(
            method = "getLightCoords(Lnet/minecraft/client/renderer/LevelRenderer$BrightnessGetter;Lnet/minecraft/world/level/BlockAndLightGetter;Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/core/BlockPos;)I",
            at = @At("HEAD"),
            cancellable = true)
    private static void snapfps$getCachedLight(
            LevelRenderer.BrightnessGetter brightnessGetter,
            BlockAndLightGetter level,
            BlockState state,
            BlockPos pos,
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
            method = "getLightCoords(Lnet/minecraft/client/renderer/LevelRenderer$BrightnessGetter;Lnet/minecraft/world/level/BlockAndLightGetter;Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/core/BlockPos;)I",
            at = @At("RETURN"))
    private static void snapfps$putCachedLight(
            LevelRenderer.BrightnessGetter brightnessGetter,
            BlockAndLightGetter level,
            BlockState state,
            BlockPos pos,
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
