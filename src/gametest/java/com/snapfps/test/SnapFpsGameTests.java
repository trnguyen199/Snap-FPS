package com.snapfps.test;

import com.snapfps.bridge.McVersionBridge;
import com.snapfps.bridge.RaycastOcclusionChecker;
import com.snapfps.core.CullingMath;
import com.snapfps.core.FpsTracker;
import com.snapfps.core.ModCompatState;
import com.snapfps.core.ParticleBudgetEngine.ParticlePriority;
import com.snapfps.core.SnapFpsConfig;
import com.snapfps.core.SnapFpsPreset;
import com.snapfps.core.SnapFpsRuntime;
import com.snapfps.core.SnapFpsStats;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Blocks;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.mob.ZombieEntity;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.concurrent.atomic.AtomicBoolean;

public class SnapFpsGameTests implements FabricGameTest {

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void testPresetsAndJsonRoundTrip(TestContext context) throws Exception {
        Path tmpDir = Files.createTempDirectory("snapfps-config-test");
        SnapFpsConfig.init(tmpDir);
        SnapFpsConfig cfg = SnapFpsConfig.get();

        cfg.applyPreset(SnapFpsPreset.SAFE);
        context.assertTrue(cfg.blockEntityCullDistance == 64, "Safe preset BE distance should be 64");
        context.assertTrue(cfg.maxActiveParticles == 2000, "Safe preset max particles should be 2000");

        cfg.applyPreset(SnapFpsPreset.POTATO);
        context.assertTrue(cfg.blockEntityCullDistance == 32, "Potato preset BE distance should be 32");
        context.assertTrue(cfg.lowFpsParticlePercent == 30, "Potato preset low FPS particle % should be 30");
        context.assertTrue(cfg.maxActiveParticles == 1500, "Potato preset max particles should be 1500");

        cfg.applyPreset(SnapFpsPreset.BALANCED);
        SnapFpsConfig.save();
        SnapFpsConfig.load();
        context.assertTrue(SnapFpsConfig.get().preset == SnapFpsPreset.BALANCED, "Reloaded preset must be BALANCED");
        context.assertTrue(SnapFpsConfig.get().blockEntityCullDistance == 48, "Balanced BE distance should be 48");
        context.complete();
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void testAdaptiveParticleLimiterAndPriorityBypass(TestContext context) {
        SnapFpsConfig cfg = new SnapFpsConfig();
        cfg.applyPreset(SnapFpsPreset.BALANCED);
        SnapFpsRuntime rt = SnapFpsRuntime.get();

        try {
            // High FPS (> 60): 100% ambient particles spawn below cap
            rt.fpsTracker.setTestFpsOverride(75);
            int allowedHighFps = 0;
            for (int i = 0; i < 100; i++) {
                if (rt.particleBudget.shouldSpawnParticle(ParticlePriority.AMBIENT_REDUCIBLE, 200, 75, cfg)) {
                    allowedHighFps++;
                }
            }
            context.assertTrue(allowedHighFps == 100, "At 75 FPS all ambient particles must spawn");

            // Low FPS (< 60): ambient particles throttled around 40%
            rt.fpsTracker.setTestFpsOverride(28);
            int allowedLowFps = 0;
            for (int i = 0; i < 200; i++) {
                if (rt.particleBudget.shouldSpawnParticle(ParticlePriority.AMBIENT_REDUCIBLE, 200, 28, cfg)) {
                    allowedLowFps++;
                }
            }
            context.assertTrue(allowedLowFps > 40 && allowedLowFps < 120,
                    "At 28 FPS ambient particles should throttle around 40% (got " + allowedLowFps + "/200)");

            // Priority particles (crit, potion, guide) always spawn even at low FPS & above soft cap
            context.assertTrue(McVersionBridge.classifyParticle(ParticleTypes.CRIT) == ParticlePriority.PRIORITY,
                    "CRIT must be PRIORITY");
            context.assertTrue(McVersionBridge.classifyParticle(ParticleTypes.SMOKE) == ParticlePriority.AMBIENT_REDUCIBLE,
                    "SMOKE must be AMBIENT_REDUCIBLE");
            int allowedCrit = 0;
            for (int i = 0; i < 50; i++) {
                if (rt.particleBudget.shouldSpawnParticle(ParticlePriority.PRIORITY, cfg.maxActiveParticles + 50, 20, cfg)) {
                    allowedCrit++;
                }
            }
            context.assertTrue(allowedCrit == 50, "Priority particles must bypass throttling and soft cap");

            // Normal/Ambient blocked once active count reaches maxActiveParticles
            context.assertFalse(
                    rt.particleBudget.shouldSpawnParticle(ParticlePriority.AMBIENT_REDUCIBLE, cfg.maxActiveParticles, 75, cfg),
                    "Ambient particle must be blocked at maxActiveParticles cap");
        } finally {
            rt.fpsTracker.setTestFpsOverride(-1);
        }
        context.complete();
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void testSoundDeduplicatorAndMemoryCleanup(TestContext context) {
        SnapFpsConfig cfg = new SnapFpsConfig();
        cfg.applyPreset(SnapFpsPreset.BALANCED);
        SnapFpsRuntime rt = SnapFpsRuntime.get();
        rt.soundDeduplicator.clear();

        int played = 0;
        for (int i = 0; i < 10; i++) {
            if (rt.soundDeduplicator.shouldPlaySound("minecraft:entity.zombie.ambient", 10, 64, 10, false, 100L, cfg)) {
                played++;
            }
        }
        context.assertTrue(played == cfg.maxSameSoundPerTick,
                "Expected max " + cfg.maxSameSoundPerTick + " zombie sounds per tick, got " + played);

        // UI sounds are never blocked
        for (int i = 0; i < 5; i++) {
            context.assertTrue(
                    rt.soundDeduplicator.shouldPlaySound("minecraft:ui.button.click", 0, 0, 0, true, 100L, cfg),
                    "UI sound must never be deduplicated");
        }

        // Next tick resets allowance
        context.assertTrue(
                rt.soundDeduplicator.shouldPlaySound("minecraft:entity.zombie.ambient", 10, 64, 10, false, 101L, cfg),
                "Sound must be allowed again on next tick");

        // Cache + MemoryCleanupEngine hooks
        rt.biomeColorCache.put(32, 64, 1, 0x3F76E4, 100L, 20);
        rt.lightLookupCache.put(32, 64, 64, 0xF000F0, 100L, 2);
        context.assertTrue(rt.biomeColorCache.getIfPresent(32, 64, 1, 105L) == 0x3F76E4, "Biome cache hit expected");
        context.assertTrue(rt.lightLookupCache.getIfPresent(32, 64, 64, 101L) == 0xF000F0, "Light cache hit expected");

        // Chunk unload invalidation
        rt.memoryCleanup.onChunkUnloaded(32 >> 4, 64 >> 4, cfg);
        context.assertTrue(rt.biomeColorCache.getIfPresent(32, 64, 1, 105L) == Integer.MIN_VALUE,
                "Chunk unload must invalidate biome cache");

        // Dimension switch cleanup hook
        AtomicBoolean hookCalled = new AtomicBoolean(false);
        rt.memoryCleanup.registerParticleAndAudioClearHook(() -> hookCalled.set(true));
        rt.memoryCleanup.onDimensionSwitch(cfg);
        context.assertTrue(hookCalled.get(), "Dimension switch must trigger particle/audio cleanup hooks");

        context.complete();
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void testRaycastOcclusionAndSafetyExceptions(TestContext context) {
        ServerWorld world = context.getWorld();
        SnapFpsConfig cfg = new SnapFpsConfig();
        cfg.applyPreset(SnapFpsPreset.BALANCED);
        RaycastOcclusionChecker.clearCache();

        // Place target chest at (1, 2, 7) and camera at (1, 3, 1)
        context.setBlockState(1, 2, 7, Blocks.CHEST);
        BlockPos chestAbs = context.getAbsolutePos(new BlockPos(1, 2, 7));
        BlockPos camAbs = context.getAbsolutePos(new BlockPos(1, 3, 1));

        // 1-layer stone wall at z=4 -> NOT occluded (requires >= 2 opaque layers)
        context.setBlockState(1, 2, 4, Blocks.STONE);
        context.setBlockState(1, 3, 4, Blocks.STONE);
        boolean oneLayerOccluded = RaycastOcclusionChecker.isOccludedCached(
                world,
                camAbs.getX() + 0.5, camAbs.getY() + 0.5, camAbs.getZ() + 0.5,
                chestAbs.getX() + 0.5, chestAbs.getY() + 0.5, chestAbs.getZ() + 0.5,
                chestAbs.getX(), chestAbs.getY(), chestAbs.getZ(),
                10L, cfg);
        context.assertFalse(oneLayerOccluded, "1-layer stone wall must NOT occlude (minOpaqueLayers=2)");

        // Add 2nd opaque stone layer at z=5 -> OCCLUDED
        context.setBlockState(1, 2, 5, Blocks.STONE);
        context.setBlockState(1, 3, 5, Blocks.STONE);
        RaycastOcclusionChecker.clearCache();
        boolean twoLayerOccluded = RaycastOcclusionChecker.isOccludedCached(
                world,
                camAbs.getX() + 0.5, camAbs.getY() + 0.5, camAbs.getZ() + 0.5,
                chestAbs.getX() + 0.5, chestAbs.getY() + 0.5, chestAbs.getZ() + 0.5,
                chestAbs.getX(), chestAbs.getY(), chestAbs.getZ(),
                11L, cfg);
        context.assertTrue(twoLayerOccluded, "2-layer stone wall MUST occlude BlockEntity");

        // Safety exception: glass in front of wall at z=3 -> NOT occluded!
        context.setBlockState(1, 2, 3, Blocks.GLASS);
        context.setBlockState(1, 3, 3, Blocks.GLASS);
        RaycastOcclusionChecker.clearCache();
        boolean glassBypassed = RaycastOcclusionChecker.isOccludedCached(
                world,
                camAbs.getX() + 0.5, camAbs.getY() + 0.5, camAbs.getZ() + 0.5,
                chestAbs.getX() + 0.5, chestAbs.getY() + 0.5, chestAbs.getZ() + 0.5,
                chestAbs.getX(), chestAbs.getY(), chestAbs.getZ(),
                12L, cfg);
        context.assertFalse(glassBypassed, "Looking through glass must abort occlusion culling");

        // Whitelist test: Beacon must never be hidden
        context.setBlockState(2, 2, 7, Blocks.BEACON);
        BlockEntity beaconBe = world.getBlockEntity(context.getAbsolutePos(new BlockPos(2, 2, 7)));
        context.assertTrue(beaconBe != null && McVersionBridge.isWhitelistedBlockEntity(beaconBe, cfg),
                "BeaconBlockEntity must be whitelisted");

        // Hostile mob detection
        ZombieEntity zombie = context.spawnMob(EntityType.ZOMBIE, 2, 2, 2);
        context.assertTrue(McVersionBridge.isHostileMob(zombie), "Zombie must be recognized as hostile mob");

        context.complete();
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void testAnimationThrottleAndModCompatGuard(TestContext context) {
        SnapFpsConfig cfg = new SnapFpsConfig();
        cfg.applyPreset(SnapFpsPreset.BALANCED);

        // Near & in-view entity updates every tick (20Hz)
        for (long t = 0; t < 8; t++) {
            context.assertTrue(
                    CullingMath.shouldUpdateAnimationThisTick(1, t, 100.0, true, cfg),
                    "Near in-view entity must animate every tick");
        }

        // Far entity (40 blocks -> distSq = 1600) updates only every 4 ticks (5Hz)
        int farUpdates = 0;
        for (long t = 0; t < 20; t++) {
            if (CullingMath.shouldUpdateAnimationThisTick(1, t, 1600.0, true, cfg)) {
                farUpdates++;
            }
        }
        context.assertTrue(farUpdates == 5, "Far entity with divisor=4 must update 5 times in 20 ticks, got " + farUpdates);

        // Sign & Nametag culling beyond threshold
        context.assertTrue(CullingMath.exceedsDistance(0, 64, 0, 35, 64, 0, cfg.signTextCullDistance),
                "35 blocks must exceed 28-block sign text cull distance");
        context.assertFalse(CullingMath.exceedsDistance(0, 64, 0, 20, 64, 0, cfg.signTextCullDistance),
                "20 blocks must keep sign text visible");

        // ModCompatState yields cleanly when Sodium + EntityCulling + Iris are present
        ModCompatState compat = new ModCompatState(true, true, true, true, false, false, true, false, true);
        context.assertTrue(compat.shouldYieldOcclusionToEntityCulling(cfg),
                "Must yield occlusion to EntityCulling when installed");
        context.assertTrue(compat.shouldYieldBiomeCacheToSodium(cfg),
                "Must yield biome cache to Sodium when installed");
        context.assertTrue(compat.shouldUseConservativeFrustumForShaders(cfg),
                "Must use conservative frustum when Iris is installed");

        // FPS HUD color gradient: low=dark red (R>G,B), mid=orange (R>G>B), high=green (G>R)
        int lowRgb = FpsTracker.colorForFps(15);
        int midRgb = FpsTracker.colorForFps(45);
        int highRgb = FpsTracker.colorForFps(140);
        context.assertTrue(((lowRgb >> 16) & 0xFF) > ((lowRgb >> 8) & 0xFF) * 3,
                "Low FPS color must be deep red");
        context.assertTrue(((midRgb >> 16) & 0xFF) > ((midRgb >> 8) & 0xFF)
                && ((midRgb >> 8) & 0xFF) > (midRgb & 0xFF),
                "Medium FPS color must be orange");
        context.assertTrue(((highRgb >> 8) & 0xFF) > ((highRgb >> 16) & 0xFF) * 3,
                "High FPS color must be green");

        SnapFpsStats.get().reset();
        context.complete();
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void testV2EnginesRingBufferItemClusterDynamicQualityAndMobOcclusion(TestContext context) {
        SnapFpsConfig cfg = new SnapFpsConfig();
        cfg.applyPreset(SnapFpsPreset.BALANCED);
        SnapFpsRuntime rt = SnapFpsRuntime.get();

        // 1. O(1) Ring-Buffer FpsTracker + 1% Low FPS
        rt.fpsTracker.reset();
        long t = 1_000_000_000L;
        for (int i = 0; i < 60; i++) {
            t += 16_666_667L; // ~60 FPS
            rt.fpsTracker.recordFrame(t);
        }
        // Inject 1 spike (~20 FPS frame = 50ms)
        t += 50_000_000L;
        rt.fpsTracker.recordFrame(t);
        int avg = rt.fpsTracker.getAverageFps();
        int onePctLow = rt.fpsTracker.getOnePercentLowFps();
        context.assertTrue(avg >= 55 && avg <= 65, "Ring buffer FPS should stay near 60 (got " + avg + ")");
        context.assertTrue(onePctLow <= 30, "1% Low FPS must capture the 50ms spike (got " + onePctLow + ")");

        // 2. Item Cluster Limiter (cap 8 per 2x2x2 cell per frame)
        rt.itemClusterLimiter.clear();
        int rendered = 0;
        for (int i = 0; i < 20; i++) {
            if (rt.itemClusterLimiter.shouldRenderItem(101L, 10.5, 64.2, 10.5, 4242, cfg.maxRenderedItemsPerCluster)) {
                rendered++;
            }
        }
        context.assertTrue(rendered == cfg.maxRenderedItemsPerCluster,
                "Expected max " + cfg.maxRenderedItemsPerCluster + " items in cluster, got " + rendered);
        context.assertTrue(rt.itemClusterLimiter.shouldRenderItem(102L, 10.5, 64.2, 10.5, 4242, cfg.maxRenderedItemsPerCluster),
                "New frame ID must reset item cluster quota");

        // 3. Dynamic Quality Scaler hysteresis
        rt.dynamicQuality.reset();
        float s1 = rt.dynamicQuality.updateAndGetScale(30, 2000L, cfg);
        context.assertTrue(s1 < 1.0f, "Dynamic scale must drop below 1.0 when FPS is 30 vs target 60");
        float s2 = rt.dynamicQuality.updateAndGetScale(62, 3500L, cfg);
        context.assertTrue(s2 > s1, "Dynamic scale must recover when FPS rises above target");

        // 4. Mob Occlusion eligibility (protects custom-named mobs)
        ZombieEntity unnamedZombie = context.spawnMob(EntityType.ZOMBIE, 2, 2, 2);
        context.assertTrue(McVersionBridge.isMobOcclusionCullable(unnamedZombie), "Unnamed zombie should be occlusion-eligible outside safety radius");
        unnamedZombie.setCustomName(net.minecraft.text.Text.literal("Boss Guard"));
        context.assertFalse(McVersionBridge.isMobOcclusionCullable(unnamedZombie), "Custom-named mob must be protected from occlusion culling");

        SnapFpsStats.get().reset();
        rt.fpsTracker.reset();
        rt.dynamicQuality.reset();
        rt.itemClusterLimiter.clear();
        context.complete();
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void testV21OptimizationsAndHudConfig(TestContext context) {
        SnapFpsConfig cfg = new SnapFpsConfig();
        cfg.applyPreset(SnapFpsPreset.BALANCED);
        context.assertTrue(cfg.enableWeatherOptimization, "Weather optimization should be enabled in BALANCED");
        context.assertTrue(cfg.enableDistantGlintCulling, "Distant glint culling should be enabled in BALANCED");
        context.assertTrue(cfg.enableDistantDetailCulling, "Distant detail culling should be enabled in BALANCED");
        context.assertTrue(cfg.enableChunkUploadBudget, "Chunk upload budget should be enabled in BALANCED");
        context.assertTrue(cfg.enableFarBlockEntityTickThrottle, "Far BE tick throttle should be enabled in BALANCED");

        cfg.applyPreset(SnapFpsPreset.POTATO);
        context.assertTrue(cfg.disableWeatherOnLowFps, "POTATO should disable weather on low FPS");
        context.assertTrue(cfg.disableCloudsOnPotato, "POTATO should disable clouds");
        context.assertTrue(cfg.enableSecondaryAnimSkip, "POTATO should enable secondary anim skip");

        cfg.hudCustomX = 5.0f;
        cfg.hudCustomY = -1.0f;
        cfg.hudScale = 9.0f;
        cfg.hudBackgroundOpacity = 200;
        cfg.clamp();
        context.assertTrue(cfg.hudCustomX <= 1.0f && cfg.hudCustomY >= 0.0f, "HUD custom position must clamp to [0,1]");
        context.assertTrue(cfg.hudScale <= 2.0f, "HUD scale must clamp to <= 2.0");
        context.assertTrue(cfg.hudBackgroundOpacity == 100, "HUD opacity must clamp to <= 100");

        SnapFpsStats stats = SnapFpsStats.get();
        stats.throttledWeatherFrames.incrementAndGet();
        stats.culledDistantGlints.incrementAndGet();
        stats.culledDistantDetails.incrementAndGet();
        stats.cappedChunkUploads.incrementAndGet();
        stats.throttledBlockEntityTicks.incrementAndGet();
        stats.skippedCloudFrames.incrementAndGet();
        stats.reset();
        context.assertTrue(stats.throttledWeatherFrames.get() == 0, "v2.1 stats must reset cleanly");
        context.complete();
    }
}
