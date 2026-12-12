package com.snapfps.mixin.client;

import com.snapfps.bridge.ClientRenderState;
import com.snapfps.bridge.McVersionBridge;
import com.snapfps.core.ModCompatState;
import com.snapfps.core.SnapFpsConfig;
import com.snapfps.core.SnapFpsRuntime;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraft.world.biome.ColorResolver;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Module 3 & 4: Lock-free short-lived biome color cache (yields automatically to Sodium
 * when Compatibility Guard is active) plus world disconnect cleanup.
 */
@Mixin(ClientWorld.class)
public abstract class ClientWorldCacheMixin {

    @Inject(method = "calculateColor", at = @At("HEAD"), cancellable = true)
    private void snapfps$getCachedBiomeColor(
            BlockPos pos, ColorResolver colorResolver, CallbackInfoReturnable<Integer> cir) {
        SnapFpsConfig cfg = SnapFpsConfig.get();
        if (!cfg.enableBiomeColorCache || ModCompatState.get().shouldYieldBiomeCacheToSodium(cfg)) {
            return;
        }
        int kind = McVersionBridge.getResolverKind(colorResolver);
        long time = ((World) (Object) this).getTime();
        int cached = SnapFpsRuntime.get().biomeColorCache.getIfPresent(
                pos.getX(), pos.getZ(), kind, time);
        if (cached != Integer.MIN_VALUE) {
            cir.setReturnValue(cached);
        }
    }

    @Inject(method = "calculateColor", at = @At("RETURN"))
    private void snapfps$putCachedBiomeColor(
            BlockPos pos, ColorResolver colorResolver, CallbackInfoReturnable<Integer> cir) {
        SnapFpsConfig cfg = SnapFpsConfig.get();
        if (!cfg.enableBiomeColorCache || ModCompatState.get().shouldYieldBiomeCacheToSodium(cfg)) {
            return;
        }
        int kind = McVersionBridge.getResolverKind(colorResolver);
        long time = ((World) (Object) this).getTime();
        SnapFpsRuntime.get().biomeColorCache.put(
                pos.getX(), pos.getZ(), kind, cir.getReturnValue(),
                time, cfg.biomeCacheTtlTicks);
    }

    @Inject(method = "disconnect", at = @At("TAIL"))
    private void snapfps$cleanupOnWorldDisconnect(CallbackInfo ci) {
        ClientRenderState.onWorldExited();
    }
}
