package com.snapfps.mixin.client;

import com.snapfps.core.CullingMath;
import com.snapfps.core.SnapFpsConfig;
import com.snapfps.core.SnapFpsStats;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3fc;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LivingEntity.class)
public abstract class LivingEntityAnimMixin {

    @Inject(method = "calculateEntityAnimation(Z)V", at = @At("HEAD"), cancellable = true)
    private void snapfps$throttleFarOrOffscreenLimbs(boolean includeHeight, CallbackInfo ci) {
        LivingEntity self = (LivingEntity) (Object) this;
        Level level = self.level();
        if (!level.isClientSide()) {
            return;
        }
        SnapFpsConfig cfg = SnapFpsConfig.get();
        if (!cfg.enableFarAnimationThrottle && !cfg.enableSecondaryAnimSkip) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        if (mc == null || mc.player == self || mc.gameRenderer == null) {
            return;
        }
        Camera camera = mc.gameRenderer.getMainCamera();
        if (camera == null) {
            return;
        }
        Vec3 camPos = camera.position();
        double distSq = CullingMath.squaredDistance(
                camPos.x, camPos.y, camPos.z,
                self.getX(), self.getY() + self.getBbHeight() * 0.5, self.getZ());
        if (cfg.enableSecondaryAnimSkip && distSq > (double) cfg.secondaryAnimSkipDistance * cfg.secondaryAnimSkipDistance) {
            SnapFpsStats.get().throttledAnimations.incrementAndGet();
            ci.cancel();
            return;
        }
        if (!cfg.enableFarAnimationThrottle) { return; }

        Vector3fc look = camera.forwardVector();
        boolean inViewCone = CullingMath.isWithinViewCone(
                camPos.x, camPos.y, camPos.z,
                look.x(), look.y(), look.z(),
                self.getX(), self.getY() + self.getBbHeight() * 0.5, self.getZ(),
                0.20);

        if (!CullingMath.shouldUpdateAnimationThisTick(self.getId(), level.getGameTime(), distSq, inViewCone, cfg)) {
            SnapFpsStats.get().throttledAnimations.incrementAndGet();
            ci.cancel();
        }
    }
}

