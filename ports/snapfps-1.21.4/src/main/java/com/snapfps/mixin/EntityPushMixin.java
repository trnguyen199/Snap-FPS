package com.snapfps.mixin;

import com.snapfps.core.CullingMath;
import com.snapfps.core.SnapFpsConfig;
import com.snapfps.core.SnapFpsStats;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Skips redundant client-side Entity#pushAwayFrom physics checks for idle or distant entities.
 */
@Mixin(Entity.class)
public abstract class EntityPushMixin {

    @Inject(method = "pushAwayFrom(Lnet/minecraft/entity/Entity;)V", at = @At("HEAD"), cancellable = true)
    private void snapfps$skipClientPushAway(Entity other, CallbackInfo ci) {
        Entity self = (Entity) (Object) this;
        World world = self.getWorld();
        if (!world.isClient() || self instanceof PlayerEntity || other instanceof PlayerEntity) {
            return;
        }
        SnapFpsConfig cfg = SnapFpsConfig.get();
        if (!cfg.enableClientPushSkip) {
            return;
        }
        if (cfg.skipClientPushForIdleEntities
                && self.getVelocity().lengthSquared() < 1.0E-5
                && other.getVelocity().lengthSquared() < 1.0E-5) {
            SnapFpsStats.get().skippedClientPushChecks.incrementAndGet();
            ci.cancel();
            return;
        }
        PlayerEntity nearest = world.getClosestPlayer(self, cfg.clientPushSkipDistance);
        if (nearest == null || CullingMath.exceedsDistance(
                self.getX(), self.getY(), self.getZ(),
                nearest.getX(), nearest.getY(), nearest.getZ(),
                cfg.clientPushSkipDistance)) {
            SnapFpsStats.get().skippedClientPushChecks.incrementAndGet();
            ci.cancel();
        }
    }
}
