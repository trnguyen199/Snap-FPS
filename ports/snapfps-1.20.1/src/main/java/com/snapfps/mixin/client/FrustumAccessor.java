package com.snapfps.mixin.client;

import net.minecraft.client.render.Frustum;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

/**
 * Zero-allocation access to Frustum's coordinate-based AABB visibility check.
 */
@Mixin(Frustum.class)
public interface FrustumAccessor {
    @Invoker("isVisible")
    boolean snapfps$isVisible(double minX, double minY, double minZ, double maxX, double maxY, double maxZ);
}
