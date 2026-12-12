package com.snapfps.mixin.client;

import com.snapfps.bridge.ClientRenderState;
import net.minecraft.client.render.Frustum;
import net.minecraft.client.render.WorldRenderer;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.util.math.Matrix4f;
import net.minecraft.util.math.Vec3d;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Captures the live camera Frustum for BlockEntity frustum culling and clears
 * render state when unloading the world.
 */
@Mixin(WorldRenderer.class)
public abstract class WorldRendererMixin {

    @Shadow private Frustum frustum;

    @Inject(method = "setupFrustum", at = @At("TAIL"))
    private void snapfps$captureFrustum(MatrixStack matrices, Vec3d pos, Matrix4f projectionMatrix, CallbackInfo ci) {
        ClientRenderState.setActiveFrustum(this.frustum);
    }

    @Inject(method = "setWorld", at = @At("HEAD"))
    private void snapfps$onSetWorld(ClientWorld world, CallbackInfo ci) {
        if (world == null) {
            ClientRenderState.setActiveFrustum(null);
        }
    }
}
