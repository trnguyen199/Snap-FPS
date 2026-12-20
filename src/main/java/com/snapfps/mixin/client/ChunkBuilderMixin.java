package com.snapfps.mixin.client;

import com.snapfps.core.SnapFpsConfig;
import com.snapfps.core.SnapFpsStats;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.render.chunk.ChunkBuilder;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.Queue;

/**
 * SnapFPS v2.1: Caps per-frame vanilla chunk mesh uploads to smooth 1% Low frame-time spikes
 * during fast movement or Elytra flight. Automatically yields if Sodium is installed.
 */
@Mixin(ChunkBuilder.class)
public abstract class ChunkBuilderMixin {

    @Unique
    private static final boolean SNAPFPS_SODIUM_LOADED = FabricLoader.getInstance().isModLoaded("sodium");

    @Shadow
    @Final
    private Queue<Runnable> uploadQueue;

    @Inject(method = "upload", at = @At("HEAD"), cancellable = true)
    private void snapfps$budgetChunkUploads(CallbackInfo ci) {
        if (SNAPFPS_SODIUM_LOADED) {
            return;
        }
        SnapFpsConfig cfg = SnapFpsConfig.get();
        if (!cfg.enableChunkUploadBudget) {
            return;
        }
        int budget = Math.max(1, cfg.maxChunkUploadsPerFrame);
        int uploaded = 0;
        Runnable task;
        while (uploaded < budget && (task = this.uploadQueue.poll()) != null) {
            task.run();
            uploaded++;
        }
        if (!this.uploadQueue.isEmpty()) {
            SnapFpsStats.get().cappedChunkUploads.incrementAndGet();
        }
        ci.cancel();
    }
}
