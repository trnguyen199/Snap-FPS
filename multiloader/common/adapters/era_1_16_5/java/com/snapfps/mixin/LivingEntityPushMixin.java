package com.snapfps.mixin;

import com.snapfps.core.CullingMath;
import com.snapfps.core.SnapFpsConfig;
import com.snapfps.core.SnapFpsStats;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Skips redundant client-side entity cramming scans for idle or distant entities (1.16.5).
 */
@Mixin(LivingEntity.class)
public abstract class LivingEntityPushMixin {

    @Inject(method = "pushEntities", at = @At("HEAD"), cancellable = true)
    private void snapfps$skipDistantClientCramming(CallbackInfo ci) {
        LivingEntity self = (LivingEntity) (Object) this;
        World level = self.level;
        if (!level.isClientSide || self instanceof PlayerEntity || self.isPassenger() || self.isVehicle()) {
            return;
        }
        SnapFpsConfig cfg = SnapFpsConfig.get();
        if (!cfg.enableClientPushSkip) {
            return;
        }
        if (cfg.skipClientPushForIdleEntities && self.getDeltaMovement().lengthSqr() < 1.0E-5) {
            SnapFpsStats.get().skippedClientPushChecks.incrementAndGet();
            ci.cancel();
            return;
        }
        PlayerEntity nearest = level.getNearestPlayer(self, cfg.clientPushSkipDistance);
        if (nearest == null || CullingMath.exceedsDistance(
                self.getX(), self.getY(), self.getZ(),
                nearest.getX(), nearest.getY(), nearest.getZ(),
                cfg.clientPushSkipDistance)) {
            SnapFpsStats.get().skippedClientPushChecks.incrementAndGet();
            ci.cancel();
        }
    }
}
