package com.snapfps.mixin.client;

import com.snapfps.core.SnapFpsConfig;
import com.snapfps.core.SnapFpsRuntime;
import net.minecraft.client.world.ClientChunkManager;
import net.minecraft.util.math.ChunkPos;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Module 4: Immediately invalidates per-chunk biome and light cache entries when chunks unload.
 */
@Mixin(ClientChunkManager.class)
public abstract class ClientChunkManagerMixin {

    @Inject(method = "unload", at = @At("TAIL"))
    private void snapfps$onChunkUnload(ChunkPos pos, CallbackInfo ci) {
        SnapFpsRuntime.get().memoryCleanup.onChunkUnloaded(pos.x, pos.z, SnapFpsConfig.get());
    }
}
