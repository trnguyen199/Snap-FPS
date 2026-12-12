package com.snapfps.mixin.client;

import com.snapfps.core.CullingMath;
import com.snapfps.core.SnapFpsConfig;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.Camera;
import net.minecraft.client.render.entity.LivingEntityRenderer;
import net.minecraft.entity.LivingEntity;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.math.Vec3f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/**
 * Quantizes animation progress tickDelta for distant/off-screen entities without
 * affecting their actual rendered movement position or rotation interpolation.
 */
@Mixin(LivingEntityRenderer.class)
public abstract class LivingEntityRendererMixin<T extends LivingEntity> {

    @ModifyVariable(method = "getAnimationProgress", at = @At("HEAD"), argsOnly = true, ordinal = 0)
    private float snapfps$quantizeFarAnimationDelta(float tickDelta, T entity) {
        SnapFpsConfig cfg = SnapFpsConfig.get();
        if (!cfg.enableFarAnimationThrottle) {
            return tickDelta;
        }
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc == null || mc.player == entity || mc.gameRenderer == null) {
            return tickDelta;
        }
        Camera camera = mc.gameRenderer.getCamera();
        if (camera == null) {
            return tickDelta;
        }
        Vec3d camPos = camera.getPos();
        double distSq = CullingMath.squaredDistance(
                camPos.x, camPos.y, camPos.z,
                entity.getX(), entity.getY(), entity.getZ());
        Vec3f look = camera.getHorizontalPlane();
        boolean inViewCone = CullingMath.isWithinViewCone(
                camPos.x, camPos.y, camPos.z,
                look.getX(), look.getY(), look.getZ(),
                entity.getX(), entity.getY(), entity.getZ(),
                0.20);
        return CullingMath.effectiveAnimationTickDelta(distSq, inViewCone, tickDelta, cfg);
    }
}
