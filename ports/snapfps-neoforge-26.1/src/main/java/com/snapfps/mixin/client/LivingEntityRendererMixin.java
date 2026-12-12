package com.snapfps.mixin.client;

import com.snapfps.core.CullingMath;
import com.snapfps.core.SnapFpsConfig;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3fc;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(LivingEntityRenderer.class)
public abstract class LivingEntityRendererMixin<
        T extends LivingEntity,
        S extends LivingEntityRenderState,
        M extends EntityModel<? super S>> {

    @ModifyVariable(
            method = "extractRenderState(Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/client/renderer/entity/state/LivingEntityRenderState;F)V",
            at = @At("HEAD"),
            argsOnly = true,
            ordinal = 0)
    private float snapfps$quantizeFarAnimationDelta(float partialTick, T entity, S renderState) {
        SnapFpsConfig cfg = SnapFpsConfig.get();
        if (!cfg.enableFarAnimationThrottle) {
            return partialTick;
        }
        Minecraft mc = Minecraft.getInstance();
        if (mc == null || mc.player == entity || mc.gameRenderer == null) {
            return partialTick;
        }
        Camera camera = mc.gameRenderer.getMainCamera();
        if (camera == null) {
            return partialTick;
        }
        Vec3 camPos = camera.position();
        double distSq = CullingMath.squaredDistance(
                camPos.x, camPos.y, camPos.z,
                entity.getX(), entity.getY(), entity.getZ());
        Vector3fc look = camera.forwardVector();
        boolean inViewCone = CullingMath.isWithinViewCone(
                camPos.x, camPos.y, camPos.z,
                look.x(), look.y(), look.z(),
                entity.getX(), entity.getY(), entity.getZ(),
                0.20);
        return CullingMath.effectiveAnimationTickDelta(distSq, inViewCone, partialTick, cfg);
    }
}
