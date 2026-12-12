package com.snapfps.mixin.client;

import com.snapfps.bridge.ClientRenderState;
import net.minecraft.client.Camera;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.culling.Frustum;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LevelRenderer.class)
public abstract class LevelRendererMixin {

    @Inject(method = "cullTerrain", at = @At("HEAD"))
    private void snapfps$captureFrustum(Camera camera, Frustum frustum, boolean isSpectator, CallbackInfo ci) {
        ClientRenderState.setActiveFrustum(frustum);
    }

    @Inject(method = "setLevel", at = @At("HEAD"))
    private void snapfps$onSetLevel(ClientLevel level, CallbackInfo ci) {
        if (level == null) {
            ClientRenderState.setActiveFrustum(null);
        }
    }
}
