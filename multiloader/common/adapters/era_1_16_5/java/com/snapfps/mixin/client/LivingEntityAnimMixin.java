package com.snapfps.mixin.client;

import com.snapfps.core.CullingMath;
import com.snapfps.core.SnapFpsConfig;
import com.snapfps.core.SnapFpsStats;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.ActiveRenderInfo;
import net.minecraft.entity.LivingEntity;
import net.minecraft.util.math.vector.Vector3d;
import net.minecraft.util.math.vector.Vector3f;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LivingEntity.class)
public abstract class LivingEntityAnimMixin {

    @Inject(method = "calculateEntityAnimation(Lnet/minecraft/entity/LivingEntity;Z)V", at = @At("HEAD"), cancellable = true)
    private void snapfps$throttleFarOrOffscreenLimbs(LivingEntity entity, boolean includeHeight, CallbackInfo ci) {
        LivingEntity self = (LivingEntity) (Object) this;
        World level = self.level;
        if (!level.isClientSide) {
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
        ActiveRenderInfo camera = mc.gameRenderer.getMainCamera();
        if (camera == null) {
            return;
        }
        Vector3d camPos = camera.getPosition();
        double distSq = CullingMath.squaredDistance(
                camPos.x, camPos.y, camPos.z,
                self.getX(), self.getY() + self.getBbHeight() * 0.5, self.getZ());
        if (cfg.enableSecondaryAnimSkip && distSq > (double) cfg.secondaryAnimSkipDistance * cfg.secondaryAnimSkipDistance) {
            SnapFpsStats.get().throttledAnimations.incrementAndGet();
            ci.cancel();
            return;
        }
        if (!cfg.enableFarAnimationThrottle) { return; }

        Vector3f look = camera.getLookVector();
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

