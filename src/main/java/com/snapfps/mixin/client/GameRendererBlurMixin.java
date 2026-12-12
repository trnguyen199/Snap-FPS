package com.snapfps.mixin.client;

import com.snapfps.core.SnapFpsConfig;
import com.snapfps.core.SnapFpsStats;
import net.minecraft.client.render.GameRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * SnapFPS v2: Optional toggle to disable heavy menu Gaussian background blur in 1.21+.
 */
@Mixin(GameRenderer.class)
public abstract class GameRendererBlurMixin {

    @Inject(method = "renderBlur", at = @At("HEAD"), cancellable = true)
    private void snapfps$skipMenuBlur(float delta, CallbackInfo ci) {
        if (SnapFpsConfig.get().disableGuiBackgroundBlur) {
            SnapFpsStats.get().blockedGuiBlurFrames.incrementAndGet();
            ci.cancel();
        }
    }
}
