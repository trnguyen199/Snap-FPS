package com.snapfps.mixin.client;

import com.snapfps.core.SnapFpsConfig;
import com.snapfps.core.SnapFpsRuntime;
import net.minecraft.client.multiplayer.ClientChunkCache;
import net.minecraft.world.level.ChunkPos;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ClientChunkCache.class)
public abstract class ClientChunkCacheMixin {

    @Inject(method = "drop", at = @At("TAIL"))
    private void snapfps$onChunkUnload(ChunkPos pos, CallbackInfo ci) {
        SnapFpsRuntime.get().memoryCleanup.onChunkUnloaded(pos.x(), pos.z(), SnapFpsConfig.get());
    }
}
