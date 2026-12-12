package com.snapfps.mixin.client;

import com.snapfps.bridge.ClientRenderState;
import com.snapfps.core.SnapFpsRuntime;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.DownloadingTerrainScreen;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.world.ClientWorld;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Module 2 & 4: Records 1-second rolling frame timestamps for adaptive particle control
 * and triggers fast cache/buffer cleanup on dimension switches and world exits.
 */
@Mixin(MinecraftClient.class)
public abstract class MinecraftClientLifecycleMixin {

    @Inject(method = "render", at = @At("HEAD"))
    private void snapfps$recordFrameTimestamp(boolean tick, CallbackInfo ci) {
        SnapFpsRuntime.get().fpsTracker.recordFrame(System.nanoTime());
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
