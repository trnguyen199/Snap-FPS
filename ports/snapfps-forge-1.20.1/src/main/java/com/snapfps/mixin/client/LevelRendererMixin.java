package com.snapfps.mixin.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.snapfps.bridge.ClientRenderState;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LevelRenderer.class)
public abstract class LevelRendererMixin {

    @Shadow private Frustum cullingFrustum;

    @Inject(method = "prepareCullFrustum", at = @At("TAIL"))
    private void snapfps$captureFrustum(PoseStack poseStack, Vec3 pos, Matrix4f frustumMatrix, Matrix4f projectionMatrix, CallbackInfo ci) {
        ClientRenderState.setActiveFrustum(this.cullingFrustum);
    }

    @Inject(method = "setLevel", at = @At("HEAD"))
    private void snapfps$onSetLevel(ClientLevel level, CallbackInfo ci) {
        if (level == null) {
            ClientRenderState.setActiveFrustum(null);
        }
    }
}
