package com.snapfps.mixin.client;

import net.minecraft.client.render.Frustum;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

/**
 * Zero-allocation access to Frustum's coordinate-based AABB visibility check (1.21.4+).
 * Returns -2 (INSIDE) or -1 (INTERSECT) when visible.
 */
@Mixin(Frustum.class)
public interface FrustumAccessor {
    @Invoker("intersectAab")
    int snapfps$intersectAab(double minX, double minY, double minZ, double maxX, double maxY, double maxZ);
}
