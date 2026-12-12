package com.snapfps.mixin.client;

import com.snapfps.bridge.ClientRenderState;
import com.snapfps.core.SnapFpsConfig;
import com.snapfps.core.SnapFpsRuntime;
import net.minecraft.client.Minecraft;
import net.minecraft.client.audio.ISound;
import net.minecraft.client.audio.SoundEngine;
import net.minecraft.util.ResourceLocation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(SoundEngine.class)
public abstract class SoundEngineMixin {

    @Shadow
    public abstract void stopAll();

    @Inject(method = "<init>", at = @At("TAIL"))
    private void snapfps$registerSoundStopHook(CallbackInfo ci) {
        ClientRenderState.setSoundStopAllHook(new Runnable() {
            @Override
            public void run() {
                stopAll();
            }
        });
    }

    @Inject(method = "play(Lnet/minecraft/client/audio/ISound;)V", at = @At("HEAD"), cancellable = true)
    private void snapfps$deduplicateSounds(ISound sound, CallbackInfo ci) {
        if (sound == null) {
            return;
        }
        SnapFpsConfig cfg = SnapFpsConfig.get();
        if (!cfg.enableSoundDeduplicator) {
            return;
        }
        ResourceLocation id = sound.getLocation();
        if (id == null) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        long tick = (mc != null && mc.level != null) ? mc.level.getGameTime() : (System.currentTimeMillis() / 50L);

        boolean allow = SnapFpsRuntime.get().soundDeduplicator.shouldPlaySound(
                id.toString(),
                sound.getX(),
                sound.getY(),
                sound.getZ(),
                sound.isRelative(),
                tick,
                cfg);
        if (!allow) {
            ci.cancel();
        }
    }

    @Inject(method = "stopAll", at = @At("TAIL"))
    private void snapfps$clearDedupOnStopAll(CallbackInfo ci) {
        SnapFpsRuntime.get().soundDeduplicator.clear();
    }
}
