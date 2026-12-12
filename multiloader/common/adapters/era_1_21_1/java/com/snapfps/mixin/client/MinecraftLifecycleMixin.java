package com.snapfps.mixin.client;

import com.snapfps.bridge.ClientRenderState;
import com.snapfps.core.SnapFpsConfig;
import com.snapfps.core.SnapFpsRuntime;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.ReceivingLevelScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.multiplayer.ClientLevel;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Minecraft.class)
public abstract class MinecraftLifecycleMixin {

    @Inject(method = "runTick", at = @At("HEAD"))
    private void snapfps$recordFrameTimestamp(boolean renderLevel, CallbackInfo ci) {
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
        Minecraft self = (Minecraft) (Object) this;
        if (!self.isWindowActive()) {
            int current = cir.getReturnValue();
            if (current > cfg.unfocusedMaxFps) {
                cir.setReturnValue(cfg.unfocusedMaxFps);
            }
        }
    }

    @Inject(method = "setLevel", at = @At("TAIL"))
    private void snapfps$onSetLevel(
            ClientLevel level, ReceivingLevelScreen.Reason reason, CallbackInfo ci) {
        ClientRenderState.onLevelJoined(level);
    }

    @Inject(method = "disconnect(Lnet/minecraft/client/gui/screens/Screen;Z)V", at = @At("TAIL"))
    private void snapfps$onDisconnect(Screen nextScreen, boolean keepResourcePacks, CallbackInfo ci) {
        ClientRenderState.onLevelExited();
    }
}
