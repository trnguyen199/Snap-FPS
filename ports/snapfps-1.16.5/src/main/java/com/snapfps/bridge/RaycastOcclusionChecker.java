package com.snapfps.bridge;

import com.snapfps.core.SnapFpsConfig;
import net.minecraft.block.BlockState;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.BlockView;

/**
 * Lightweight zero-allocation voxel DDA raymarcher for occlusion culling behind thick walls.
 * Reuses a ThreadLocal BlockPos.Mutable (never calls new BlockPos() inside the loop) and caches
 * results for 2 client ticks to keep CPU overhead near zero.
 */
public final class RaycastOcclusionChecker {
    private static final int MAX_STEPS = 64;
    private static final int CACHE_SIZE = 1024;
    private static final int CACHE_MASK = CACHE_SIZE - 1;

    private static final ThreadLocal<BlockPos.Mutable> MUTABLE_POS =
            ThreadLocal.withInitial(BlockPos.Mutable::new);

    private static final long[] CACHE_KEYS = new long[CACHE_SIZE];
    private static final byte[] CACHE_RESULTS = new byte[CACHE_SIZE];
    private static final long[] CACHE_EXPIRY = new long[CACHE_SIZE];

    private RaycastOcclusionChecker() {}

    public static void clearCache() {
        for (int i = 0; i < CACHE_SIZE; i++) {
            CACHE_RESULTS[i] = 0;
            CACHE_EXPIRY[i] = 0L;
        }
    }

    /**
     * Checks whether the sightline from camera (camX, camY, camZ) to target center (tx, ty, tz)
     * is blocked by at least {@code cfg.occlusionMinOpaqueLayers} opaque full-cube blocks,
     * with safety bailouts for glass, water, leaves, fences, and close distances.
     */
    public static boolean isOccludedCached(
            BlockView world,
            double camX, double camY, double camZ,
            double tx, double ty, double tz,
            int targetBlockX, int targetBlockY, int targetBlockZ,
            long worldTick,
            SnapFpsConfig cfg) {
        if (world == null || !cfg.enableRaycastOcclusionCulling) {
            return false;
        }

        int camBx = (int) Math.floor(camX);
        int camBy = (int) Math.floor(camY);
        int camBz = (int) Math.floor(camZ);
        if (camBx == targetBlockX && camBy == targetBlockY && camBz == targetBlockZ) {
            return false;
        }

        long key = mixKey(camBx, camBy, camBz, targetBlockX, targetBlockY, targetBlockZ);
        int slot = ((int) (key ^ (key >>> 32))) & CACHE_MASK;
        if (CACHE_RESULTS[slot] != 0 && CACHE_KEYS[slot] == key && worldTick <= CACHE_EXPIRY[slot]) {
            return CACHE_RESULTS[slot] == 2;
        }

        boolean occluded = raymarchOpaqueLayers(
                world, camX, camY, camZ, tx, ty, tz,
                camBx, camBy, camBz,
                targetBlockX, targetBlockY, targetBlockZ,
                cfg.occlusionMinOpaqueLayers);

        CACHE_KEYS[slot] = key;
        CACHE_RESULTS[slot] = (byte) (occluded ? 2 : 1);
        CACHE_EXPIRY[slot] = worldTick + 2L;
        return occluded;
    }

    private static boolean raymarchOpaqueLayers(
            BlockView world,
            double x0, double y0, double z0,
            double x1, double y1, double z1,
            int startX, int startY, int startZ,
            int endX, int endY, int endZ,
            int minOpaqueLayers) {
        double dx = x1 - x0;
        double dy = y1 - y0;
        double dz = z1 - z0;
        double distSq = dx * dx + dy * dy + dz * dz;
        if (distSq < 9.0) {
            return false;
        }

        int x = startX;
        int y = startY;
        int z = startZ;

        int stepX = dx > 0 ? 1 : (dx < 0 ? -1 : 0);
        int stepY = dy > 0 ? 1 : (dy < 0 ? -1 : 0);
        int stepZ = dz > 0 ? 1 : (dz < 0 ? -1 : 0);

        double tDeltaX = stepX != 0 ? Math.abs(1.0 / dx) : Double.MAX_VALUE;
        double tDeltaY = stepY != 0 ? Math.abs(1.0 / dy) : Double.MAX_VALUE;
        double tDeltaZ = stepZ != 0 ? Math.abs(1.0 / dz) : Double.MAX_VALUE;

        double tMaxX = stepX > 0 ? (Math.floor(x0) + 1.0 - x0) * tDeltaX : (stepX < 0 ? (x0 - Math.floor(x0)) * tDeltaX : Double.MAX_VALUE);
        double tMaxY = stepY > 0 ? (Math.floor(y0) + 1.0 - y0) * tDeltaY : (stepY < 0 ? (y0 - Math.floor(y0)) * tDeltaY : Double.MAX_VALUE);
        double tMaxZ = stepZ > 0 ? (Math.floor(z0) + 1.0 - z0) * tDeltaZ : (stepZ < 0 ? (z0 - Math.floor(z0)) * tDeltaZ : Double.MAX_VALUE);

        BlockPos.Mutable pos = MUTABLE_POS.get();
        double rayLength = Math.sqrt(distSq);
        double minOpaqueDepth = Math.max(0.75, minOpaqueLayers - 0.35);
        double opaqueDepth = 0.0;
        double tCurrent = 0.0;
        int opaqueCount = 0;

        for (int step = 0; step < MAX_STEPS; step++) {
            if (tMaxX < tMaxY) {
                if (tMaxX < tMaxZ) {
                    x += stepX;
                    tCurrent = tMaxX;
                    tMaxX += tDeltaX;
                } else {
                    z += stepZ;
                    tCurrent = tMaxZ;
                    tMaxZ += tDeltaZ;
                }
            } else {
                if (tMaxY < tMaxZ) {
                    y += stepY;
                    tCurrent = tMaxY;
                    tMaxY += tDeltaY;
                } else {
                    z += stepZ;
                    tCurrent = tMaxZ;
                    tMaxZ += tDeltaZ;
                }
            }

            if (x == endX && y == endY && z == endZ) {
                return false;
            }
            if (tCurrent >= 1.0) {
                return false;
            }

            double tNext = Math.min(1.0, Math.min(tMaxX, Math.min(tMaxY, tMaxZ)));
            pos.set(x, y, z);
            BlockState state = world.getBlockState(pos);
            if (state.isAir()) {
                continue;
            }
            // Safety exception: glass, water, leaves, fences/walls -> never cull!
            if (McVersionBridge.isSeeThroughSafetyBlock(state)) {
                return false;
            }
            if (McVersionBridge.isOpaqueFullCube(world, pos, state)) {
                opaqueCount++;
                opaqueDepth += Math.max(0.0, tNext - tCurrent) * rayLength;
                if (opaqueCount >= minOpaqueLayers && opaqueDepth >= minOpaqueDepth) {
                    return true;
                }
            }
        }
        return false;
    }

    private static long mixKey(int cx, int cy, int cz, int tx, int ty, int tz) {
        long h = 0x9E3779B97F4A7C15L;
        h = (h ^ cx) * 0xBF58476D1CE4E5B9L;
        h = (h ^ cy) * 0x94D049BB133111EBL;
        h = (h ^ cz) * 0xBF58476D1CE4E5B9L;
        h = (h ^ tx) * 0x94D049BB133111EBL;
        h = (h ^ ty) * 0xBF58476D1CE4E5B9L;
        h = (h ^ tz) * 0x94D049BB133111EBL;
        return h ^ (h >>> 31);
    }
}
