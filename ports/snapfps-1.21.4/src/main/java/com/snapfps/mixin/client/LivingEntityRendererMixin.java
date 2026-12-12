package com.snapfps.mixin.client;

import com.snapfps.core.CullingMath;
import com.snapfps.core.SnapFpsConfig;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.Camera;
import net.minecraft.client.render.entity.LivingEntityRenderer;
import net.minecraft.client.render.entity.state.LivingEntityRenderState;
import net.minecraft.entity.LivingEntity;
import net.minecraft.util.math.Vec3d;
import org.joml.Vector3f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Quantizes animation age for distant/off-screen entities in 1.21.4+ RenderState
 * without affecting actual entity position or rotation interpolation.
 */
@Mixin(LivingEntityRenderer.class)
public abstract class LivingEntityRendererMixin<T extends LivingEntity, S extends LivingEntityRenderState> {

    @Inject(method = "updateRenderState(Lnet/minecraft/entity/LivingEntity;Lnet/minecraft/client/render/entity/state/LivingEntityRenderState;F)V",
            at = @At("TAIL"))
    private void snapfps$quantizeFarAnimationAge(T entity, S state, float tickDelta, CallbackInfo ci) {
        SnapFpsConfig cfg = SnapFpsConfig.get();
        if (!cfg.enableFarAnimationThrottle) {
            return;
        }
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc == null || mc.player == entity || mc.gameRenderer == null) {
            return;
        }
        Camera camera = mc.gameRenderer.getCamera();
        if (camera == null) {
            return;
        }
        Vec3d camPos = camera.getPos();
        double distSq = CullingMath.squaredDistance(
                camPos.x, camPos.y, camPos.z,
                entity.getX(), entity.getY(), entity.getZ());
        Vector3f look = camera.getHorizontalPlane();
        boolean inViewCone = CullingMath.isWithinViewCone(
                camPos.x, camPos.y, camPos.z,
                look.x, look.y, look.z,
                entity.getX(), entity.getY(), entity.getZ(),
                0.20);
        double startSq = (double) cfg.animationThrottleStartDistance * cfg.animationThrottleStartDistance;
        if (distSq >= startSq || (cfg.throttleOffscreenAnimations && !inViewCone && distSq >= 64.0)) {
            state.age = (float) (Math.floor(state.age * 2.0f) * 0.5f);
        }
    }
}
