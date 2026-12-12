package com.snapfps.mixin.client;

import com.snapfps.core.CullingMath;
import com.snapfps.core.SnapFpsConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.ActiveRenderInfo;
import net.minecraft.client.renderer.entity.LivingRenderer;
import net.minecraft.entity.LivingEntity;
import net.minecraft.util.math.vector.Vector3d;
import net.minecraft.util.math.vector.Vector3f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(LivingRenderer.class)
public abstract class LivingEntityRendererMixin<T extends LivingEntity> {

    @ModifyVariable(method = "getBob", at = @At("HEAD"), argsOnly = true, ordinal = 0)
    private float snapfps$quantizeFarAnimationDelta(float partialTick, T entity) {
        SnapFpsConfig cfg = SnapFpsConfig.get();
        if (!cfg.enableFarAnimationThrottle) {
            return partialTick;
        }
        Minecraft mc = Minecraft.getInstance();
        if (mc == null || mc.player == entity || mc.gameRenderer == null) {
            return partialTick;
        }
        ActiveRenderInfo camera = mc.gameRenderer.getMainCamera();
        if (camera == null) {
            return partialTick;
        }
        Vector3d camPos = camera.getPosition();
        double distSq = CullingMath.squaredDistance(
                camPos.x, camPos.y, camPos.z,
                entity.getX(), entity.getY(), entity.getZ());
        Vector3f look = camera.getLookVector();
        boolean inViewCone = CullingMath.isWithinViewCone(
                camPos.x, camPos.y, camPos.z,
                look.x(), look.y(), look.z(),
                entity.getX(), entity.getY(), entity.getZ(),
                0.20);
        return CullingMath.effectiveAnimationTickDelta(distSq, inViewCone, partialTick, cfg);
    }
}
