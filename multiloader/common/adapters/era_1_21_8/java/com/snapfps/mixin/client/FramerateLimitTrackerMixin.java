package com.snapfps.mixin.client;

import com.mojang.blaze3d.platform.FramerateLimitTracker;
import com.snapfps.core.SnapFpsConfig;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(FramerateLimitTracker.class)
public abstract class FramerateLimitTrackerMixin {

    @Inject(method = "getFramerateLimit", at = @At("RETURN"), cancellable = true)
    private void snapfps$capUnfocusedFps(CallbackInfoReturnable<Integer> cir) {
        SnapFpsConfig cfg = SnapFpsConfig.get();
        if (!cfg.enableUnfocusedFpsLimit) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        if (mc != null && !mc.isWindowActive()) {
            int current = cir.getReturnValue();
            if (current > cfg.unfocusedMaxFps) {
                cir.setReturnValue(cfg.unfocusedMaxFps);
            }
        }
    }
}
