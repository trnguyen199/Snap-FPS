package com.snapfps.mixin.client;

import com.snapfps.core.SnapFpsConfig;
import com.snapfps.core.SnapFpsRuntime;
import com.snapfps.core.SnapFpsStats;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(EntityRenderer.class)
public abstract class EntityShadowMixin<S extends EntityRenderState> {

    @Inject(
            method = "extractShadow(Lnet/minecraft/client/renderer/entity/state/EntityRenderState;Lnet/minecraft/client/Minecraft;Lnet/minecraft/world/level/Level;)V",
            at = @At("HEAD"),
            cancellable = true)
    private void snapfps$cullDistantShadow(S state, Minecraft mc, Level level, CallbackInfo ci) {
        if (state == null || state.entityType == EntityType.PLAYER) {
            return;
        }
        SnapFpsConfig cfg = SnapFpsConfig.get();
        if (!cfg.enableEntityShadowCulling) {
            return;
        }
        int maxDist = SnapFpsRuntime.get().dynamicQuality.scaledDistance(cfg.entityShadowCullDistance, cfg);
        if (state.distanceToCameraSq > (double) maxDist * maxDist) {
            state.shadowRadius = 0.0f;
            SnapFpsStats.get().culledEntityShadows.incrementAndGet();
            ci.cancel();
        }
    }
}
