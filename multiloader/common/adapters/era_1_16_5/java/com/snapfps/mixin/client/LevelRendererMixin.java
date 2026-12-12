package com.snapfps.mixin.client;

import com.snapfps.bridge.ClientRenderState;
import net.minecraft.client.renderer.ActiveRenderInfo;
import net.minecraft.client.renderer.WorldRenderer;
import net.minecraft.client.renderer.culling.ClippingHelper;
import net.minecraft.client.world.ClientWorld;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(WorldRenderer.class)
public abstract class LevelRendererMixin {

    @Inject(method = "setupRender", at = @At("HEAD"))
    private void snapfps$captureFrustum(
            ActiveRenderInfo camera, ClippingHelper frustum,
            boolean hasCapturedFrustum, int frameCount, boolean isSpectator, CallbackInfo ci) {
        ClientRenderState.setActiveFrustum(frustum);
    }

    @Inject(method = "setLevel", at = @At("HEAD"))
    private void snapfps$onSetLevel(ClientWorld level, CallbackInfo ci) {
        if (level == null) {
            ClientRenderState.setActiveFrustum(null);
        }
    }
}
