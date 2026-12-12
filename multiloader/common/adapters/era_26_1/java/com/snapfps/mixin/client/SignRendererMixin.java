package com.snapfps.mixin.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.snapfps.core.CullingMath;
import com.snapfps.core.SnapFpsConfig;
import com.snapfps.core.SnapFpsStats;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.AbstractSignRenderer;
import net.minecraft.client.renderer.blockentity.state.SignRenderState;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.SignText;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(AbstractSignRenderer.class)
public abstract class SignRendererMixin<S extends SignRenderState> {

    @Inject(method = "submitSignText", at = @At("HEAD"), cancellable = true)
    private void snapfps$cullDistantSignText(
            S state, PoseStack poseStack, SubmitNodeCollector collector, SignText signText,
            CallbackInfo ci) {
        SnapFpsConfig cfg = SnapFpsConfig.get();
        if (!cfg.enableSignTextCulling || state == null || state.blockPos == null) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        if (mc == null || mc.gameRenderer == null) {
            return;
        }
        Camera camera = mc.gameRenderer.getMainCamera();
        if (camera == null) {
            return;
        }
        Vec3 cam = camera.position();
        BlockPos pos = state.blockPos;
        if (CullingMath.exceedsDistance(
                cam.x, cam.y, cam.z,
                pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5,
                cfg.signTextCullDistance)) {
            SnapFpsStats.get().culledSignTexts.incrementAndGet();
            ci.cancel();
        }
    }
}
