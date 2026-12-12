package com.snapfps.mixin.client;

import com.snapfps.bridge.ClientRenderState;
import com.snapfps.core.SnapFpsConfig;
import com.snapfps.core.SnapFpsRuntime;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.sound.SoundInstance;
import net.minecraft.client.sound.SoundSystem;
import net.minecraft.util.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Module 2 & 4: Deduplicates identical sound effects triggered simultaneously in close proximity
 * (e.g. mob farms, rapid footsteps, item drops) and exposes stopAll cleanup on world exit.
 */
@Mixin(SoundSystem.class)
public abstract class SoundSystemMixin {

    @Shadow
    public abstract void stopAll();

    @Inject(method = "<init>", at = @At("TAIL"))
    private void snapfps$registerSoundStopHook(CallbackInfo ci) {
        ClientRenderState.setSoundStopAllHook(this::stopAll);
    }

    @Inject(method = "play(Lnet/minecraft/client/sound/SoundInstance;)V", at = @At("HEAD"), cancellable = true)
    private void snapfps$deduplicateSounds(SoundInstance sound, CallbackInfo ci) {
        if (sound == null) {
            return;
        }
        SnapFpsConfig cfg = SnapFpsConfig.get();
        if (!cfg.enableSoundDeduplicator) {
            return;
        }
        Identifier id = sound.getId();
        if (id == null) {
            return;
        }
        MinecraftClient mc = MinecraftClient.getInstance();
        long tick = (mc != null && mc.world != null) ? mc.world.getTime() : (System.currentTimeMillis() / 50L);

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
