package com.snapfps.mixin.client;

import com.snapfps.core.SnapFpsConfig;
import com.snapfps.core.SnapFpsRuntime;
import net.minecraft.client.multiplayer.ClientChunkProvider;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ClientChunkProvider.class)
public abstract class ClientChunkCacheMixin {

    @Inject(method = "drop", at = @At("TAIL"))
    private void snapfps$onChunkUnload(int x, int z, CallbackInfo ci) {
        SnapFpsRuntime.get().memoryCleanup.onChunkUnloaded(x, z, SnapFpsConfig.get());
    }
}
