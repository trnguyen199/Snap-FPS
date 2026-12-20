package com.snapfps.mixin.client;

import com.snapfps.core.CullingMath;
import com.snapfps.core.SnapFpsConfig;
import com.snapfps.core.SnapFpsStats;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.Camera;
import net.minecraft.entity.LivingEntity;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import org.joml.Vector3f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Module 1: Throttles limb/wing animation updates from 20Hz down to 5-10Hz for distant
 * (32-64 blocks) or off-screen entities on the client while keeping movement position untouched.
 */
@Mixin(LivingEntity.class)
public abstract class LivingEntityAnimMixin {

    @Inject(method = "updateLimbs(Z)V", at = @At("HEAD"), cancellable = true)
    private void snapfps$throttleFarOrOffscreenLimbs(boolean flutter, CallbackInfo ci) {
        LivingEntity self = (LivingEntity) (Object) this;
        World world = self.getWorld();
        if (!world.isClient()) {
            return;
        }
        SnapFpsConfig cfg = SnapFpsConfig.get();
        if (!cfg.enableFarAnimationThrottle && !cfg.enableSecondaryAnimSkip) {
            return;
        }
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc == null || mc.player == self || mc.gameRenderer == null) {
            return;
        }
        Camera camera = mc.gameRenderer.getCamera();
        if (camera == null) {
            return;
        }
        Vec3d camPos = camera.getPos();
        double distSq = CullingMath.squaredDistance(
                camPos.x, camPos.y, camPos.z,
                self.getX(), self.getY() + self.getHeight() * 0.5, self.getZ());

        if (cfg.enableSecondaryAnimSkip) {
            double skipSq = (double) cfg.secondaryAnimSkipDistance * cfg.secondaryAnimSkipDistance;
            if (distSq > skipSq) {
                SnapFpsStats.get().throttledAnimations.incrementAndGet();
                ci.cancel();
                return;
            }
        }
        if (!cfg.enableFarAnimationThrottle) {
            return;
        }

        Vector3f look = camera.getHorizontalPlane();
        boolean inViewCone = CullingMath.isWithinViewCone(
                camPos.x, camPos.y, camPos.z,
                look.x, look.y, look.z,
                self.getX(), self.getY() + self.getHeight() * 0.5, self.getZ(),
                0.20);

        if (!CullingMath.shouldUpdateAnimationThisTick(self.getId(), world.getTime(), distSq, inViewCone, cfg)) {
            SnapFpsStats.get().throttledAnimations.incrementAndGet();
            ci.cancel();
        }
    }
}
