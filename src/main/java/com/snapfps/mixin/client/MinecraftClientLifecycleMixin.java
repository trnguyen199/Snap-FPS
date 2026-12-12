package com.snapfps.mixin.client;

import com.snapfps.bridge.ClientRenderState;
import com.snapfps.core.SnapFpsConfig;
import com.snapfps.core.SnapFpsRuntime;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.DownloadingTerrainScreen;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.world.ClientWorld;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Module 2, 3 & 4: Records O(1) frame timestamps, updates dynamic quality scaling,
 * caps FPS when unfocused/minimized, and triggers fast cache cleanup on world transitions.
 */
@Mixin(MinecraftClient.class)
public abstract class MinecraftClientLifecycleMixin {

    @Inject(method = "render", at = @At("HEAD"))
    private void snapfps$recordFrameTimestamp(boolean tick, CallbackInfo ci) {
        ClientRenderState.incrementFrameId();
        SnapFpsRuntime rt = SnapFpsRuntime.get();
        rt.fpsTracker.recordFrame(System.nanoTime());
        rt.dynamicQuality.updateAndGetScale(
                rt.fpsTracker.getAverageFps(),
                System.currentTimeMillis(),
                SnapFpsConfig.get());
    }

    @Inject(method = "getFramerateLimit", at = @At("RETURN"), cancellable = true)
    private void snapfps$capUnfocusedFps(CallbackInfoReturnable<Integer> cir) {
        SnapFpsConfig cfg = SnapFpsConfig.get();
        if (!cfg.enableUnfocusedFpsLimit) {
            return;
        }
        MinecraftClient self = (MinecraftClient) (Object) this;
        if (!self.isWindowFocused()) {
            int current = cir.getReturnValue();
            if (current > cfg.unfocusedMaxFps) {
                cir.setReturnValue(cfg.unfocusedMaxFps);
            }
        }
    }

    @Inject(method = "joinWorld", at = @At("TAIL"))
    private void snapfps$onJoinWorld(
            ClientWorld world, DownloadingTerrainScreen.WorldEntryReason worldEntryReason, CallbackInfo ci) {
        ClientRenderState.onWorldJoined(world);
    }

    @Inject(method = "disconnect(Lnet/minecraft/client/gui/screen/Screen;Z)V", at = @At("TAIL"))
    private void snapfps$onDisconnect(Screen disconnectionScreen, boolean transferring, CallbackInfo ci) {
        ClientRenderState.onWorldExited();
    }
}
