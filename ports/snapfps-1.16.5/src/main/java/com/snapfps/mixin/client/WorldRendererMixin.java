package com.snapfps.mixin.client;

import com.snapfps.bridge.ClientRenderState;
import net.minecraft.client.render.Camera;
import net.minecraft.client.render.Frustum;
import net.minecraft.client.render.WorldRenderer;
import net.minecraft.client.world.ClientWorld;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Captures the live camera Frustum from WorldRenderer#setupTerrain in 1.16.5
 * and clears render state when unloading the world.
 */
@Mixin(WorldRenderer.class)
public abstract class WorldRendererMixin {

    @Inject(method = "setupTerrain", at = @At("HEAD"))
    private void snapfps$captureFrustum(
            Camera camera, Frustum frustum, boolean hasForcedFrustum, int frame, boolean spectator, CallbackInfo ci) {
        ClientRenderState.setActiveFrustum(frustum);
    }

    @Inject(method = "setWorld", at = @At("HEAD"))
    private void snapfps$onSetWorld(ClientWorld world, CallbackInfo ci) {
        if (world == null) {
            ClientRenderState.setActiveFrustum(null);
        }
    }
}
