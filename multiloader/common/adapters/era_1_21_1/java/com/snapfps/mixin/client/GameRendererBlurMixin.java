package com.snapfps.mixin.client;

import com.snapfps.core.SnapFpsConfig;
import com.snapfps.core.SnapFpsStats;
import net.minecraft.client.renderer.GameRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(GameRenderer.class)
public abstract class GameRendererBlurMixin {

    @Inject(method = "processBlurEffect", at = @At("HEAD"), cancellable = true)
    private void snapfps$skipMenuBlur(float partialTick, CallbackInfo ci) {
        if (SnapFpsConfig.get().disableGuiBackgroundBlur) {
            SnapFpsStats.get().blockedGuiBlurFrames.incrementAndGet();
            ci.cancel();
        }
    }
}
