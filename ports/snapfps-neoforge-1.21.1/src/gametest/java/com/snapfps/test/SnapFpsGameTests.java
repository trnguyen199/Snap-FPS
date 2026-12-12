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
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.concurrent.atomic.AtomicBoolean;

@GameTestHolder("snapfps")
@PrefixGameTestTemplate(false)
public class SnapFpsGameTests {

    @GameTest(template = "empty")
    public static void testPresetsAndJsonRoundTrip(GameTestHelper helper) throws Exception {
        Path tmpDir = Files.createTempDirectory("snapfps-neoforge-config-test");
        SnapFpsConfig.init(tmpDir);
        SnapFpsConfig cfg = SnapFpsConfig.get();

        cfg.applyPreset(SnapFpsPreset.SAFE);
        helper.assertTrue(cfg.blockEntityCullDistance == 64, "Safe preset BE distance should be 64");
        helper.assertTrue(cfg.maxActiveParticles == 2000, "Safe preset max particles should be 2000");

        cfg.applyPreset(SnapFpsPreset.POTATO);
        helper.assertTrue(cfg.blockEntityCullDistance == 32, "Potato preset BE distance should be 32");
        helper.assertTrue(cfg.lowFpsParticlePercent == 30, "Potato preset low FPS particle % should be 30");
        helper.assertTrue(cfg.maxActiveParticles == 1500, "Potato preset max particles should be 1500");

        cfg.applyPreset(SnapFpsPreset.BALANCED);
        SnapFpsConfig.save();
        SnapFpsConfig.load();
        helper.assertTrue(SnapFpsConfig.get().preset == SnapFpsPreset.BALANCED, "Reloaded preset must be BALANCED");
        helper.assertTrue(SnapFpsConfig.get().blockEntityCullDistance == 48, "Balanced BE distance should be 48");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void testAdaptiveParticleLimiterAndPriorityBypass(GameTestHelper helper) {
        SnapFpsConfig cfg = new SnapFpsConfig();
        cfg.applyPreset(SnapFpsPreset.BALANCED);
        SnapFpsRuntime rt = SnapFpsRuntime.get();

        try {
            rt.fpsTracker.setTestFpsOverride(75);
            int allowedHighFps = 0;
            for (int i = 0; i < 100; i++) {
                if (rt.particleBudget.shouldSpawnParticle(ParticlePriority.AMBIENT_REDUCIBLE, 200, 75, cfg)) {
                    allowedHighFps++;
                }
            }
            helper.assertTrue(allowedHighFps == 100, "At 75 FPS all ambient particles must spawn");

            rt.fpsTracker.setTestFpsOverride(28);
            int allowedLowFps = 0;
            for (int i = 0; i < 200; i++) {
                if (rt.particleBudget.shouldSpawnParticle(ParticlePriority.AMBIENT_REDUCIBLE, 200, 28, cfg)) {
                    allowedLowFps++;
                }
            }
            helper.assertTrue(allowedLowFps > 40 && allowedLowFps < 120,
                    "At 28 FPS ambient particles should throttle around 40% (got " + allowedLowFps + "/200)");

            helper.assertTrue(McVersionBridge.classifyParticle(ParticleTypes.CRIT) == ParticlePriority.PRIORITY,
                    "CRIT must be PRIORITY");
            helper.assertTrue(McVersionBridge.classifyParticle(ParticleTypes.SMOKE) == ParticlePriority.AMBIENT_REDUCIBLE,
                    "SMOKE must be AMBIENT_REDUCIBLE");
            int allowedCrit = 0;
            for (int i = 0; i < 50; i++) {
                if (rt.particleBudget.shouldSpawnParticle(ParticlePriority.PRIORITY, cfg.maxActiveParticles + 50, 20, cfg)) {
                    allowedCrit++;
                }
            }
            helper.assertTrue(allowedCrit == 50, "Priority particles must bypass throttling and soft cap");
            helper.assertFalse(
                    rt.particleBudget.shouldSpawnParticle(ParticlePriority.AMBIENT_REDUCIBLE, cfg.maxActiveParticles, 75, cfg),
                    "Ambient particle must be blocked at maxActiveParticles cap");
        } finally {
            rt.fpsTracker.setTestFpsOverride(-1);
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void testSoundDeduplicatorAndMemoryCleanup(GameTestHelper helper) {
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
        helper.assertTrue(played == cfg.maxSameSoundPerTick,
                "Expected max " + cfg.maxSameSoundPerTick + " zombie sounds per tick, got " + played);

        for (int i = 0; i < 5; i++) {
            helper.assertTrue(
                    rt.soundDeduplicator.shouldPlaySound("minecraft:ui.button.click", 0, 0, 0, true, 100L, cfg),
                    "UI sound must never be deduplicated");
        }

        helper.assertTrue(
                rt.soundDeduplicator.shouldPlaySound("minecraft:entity.zombie.ambient", 10, 64, 10, false, 101L, cfg),
                "Sound must be allowed again on next tick");

        rt.biomeColorCache.put(32, 64, 1, 0x3F76E4, 100L, 20);
        rt.lightLookupCache.put(32, 64, 64, 0xF000F0, 100L, 2);
        helper.assertTrue(rt.biomeColorCache.getIfPresent(32, 64, 1, 105L) == 0x3F76E4, "Biome cache hit expected");
        helper.assertTrue(rt.lightLookupCache.getIfPresent(32, 64, 64, 101L) == 0xF000F0, "Light cache hit expected");

        rt.memoryCleanup.onChunkUnloaded(32 >> 4, 64 >> 4, cfg);
        helper.assertTrue(rt.biomeColorCache.getIfPresent(32, 64, 1, 105L) == Integer.MIN_VALUE,
                "Chunk unload must invalidate biome cache");

        AtomicBoolean hookCalled = new AtomicBoolean(false);
        rt.memoryCleanup.registerParticleAndAudioClearHook(() -> hookCalled.set(true));
        rt.memoryCleanup.onDimensionSwitch(cfg);
        helper.assertTrue(hookCalled.get(), "Dimension switch must trigger particle/audio cleanup hooks");

        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void testRaycastOcclusionAndSafetyExceptions(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        SnapFpsConfig cfg = new SnapFpsConfig();
        cfg.applyPreset(SnapFpsPreset.BALANCED);
        RaycastOcclusionChecker.clearCache();

        helper.setBlock(1, 2, 7, Blocks.CHEST);
        BlockPos chestAbs = helper.absolutePos(new BlockPos(1, 2, 7));
        BlockPos camAbs = helper.absolutePos(new BlockPos(1, 3, 1));

        helper.setBlock(1, 2, 4, Blocks.STONE);
        helper.setBlock(1, 3, 4, Blocks.STONE);
        boolean oneLayerOccluded = RaycastOcclusionChecker.isOccludedCached(
                level,
                camAbs.getX() + 0.5, camAbs.getY() + 0.5, camAbs.getZ() + 0.5,
                chestAbs.getX() + 0.5, chestAbs.getY() + 0.5, chestAbs.getZ() + 0.5,
                chestAbs.getX(), chestAbs.getY(), chestAbs.getZ(),
                10L, cfg);
        helper.assertFalse(oneLayerOccluded, "1-layer stone wall must NOT occlude (minOpaqueLayers=2)");

        helper.setBlock(1, 2, 5, Blocks.STONE);
        helper.setBlock(1, 3, 5, Blocks.STONE);
        RaycastOcclusionChecker.clearCache();
        boolean twoLayerOccluded = RaycastOcclusionChecker.isOccludedCached(
                level,
                camAbs.getX() + 0.5, camAbs.getY() + 0.5, camAbs.getZ() + 0.5,
                chestAbs.getX() + 0.5, chestAbs.getY() + 0.5, chestAbs.getZ() + 0.5,
                chestAbs.getX(), chestAbs.getY(), chestAbs.getZ(),
                11L, cfg);
        helper.assertTrue(twoLayerOccluded, "2-layer stone wall MUST occlude BlockEntity");

        helper.setBlock(1, 2, 3, Blocks.GLASS);
        helper.setBlock(1, 3, 3, Blocks.GLASS);
        RaycastOcclusionChecker.clearCache();
        boolean glassBypassed = RaycastOcclusionChecker.isOccludedCached(
                level,
                camAbs.getX() + 0.5, camAbs.getY() + 0.5, camAbs.getZ() + 0.5,
                chestAbs.getX() + 0.5, chestAbs.getY() + 0.5, chestAbs.getZ() + 0.5,
                chestAbs.getX(), chestAbs.getY(), chestAbs.getZ(),
                12L, cfg);
        helper.assertFalse(glassBypassed, "Looking through glass must abort occlusion culling");

        helper.setBlock(2, 2, 7, Blocks.BEACON);
        BlockEntity beaconBe = level.getBlockEntity(helper.absolutePos(new BlockPos(2, 2, 7)));
        helper.assertTrue(beaconBe != null && McVersionBridge.isWhitelistedBlockEntity(beaconBe, cfg),
                "BeaconBlockEntity must be whitelisted");

        Zombie zombie = helper.spawn(EntityType.ZOMBIE, 2, 2, 2);
        helper.assertTrue(McVersionBridge.isHostileMob(zombie), "Zombie must be recognized as hostile mob");

        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void testAnimationThrottleAndModCompatGuard(GameTestHelper helper) {
        SnapFpsConfig cfg = new SnapFpsConfig();
        cfg.applyPreset(SnapFpsPreset.BALANCED);

        for (long t = 0; t < 8; t++) {
            helper.assertTrue(
                    CullingMath.shouldUpdateAnimationThisTick(1, t, 100.0, true, cfg),
                    "Near in-view entity must animate every tick");
        }

        int farUpdates = 0;
        for (long t = 0; t < 20; t++) {
            if (CullingMath.shouldUpdateAnimationThisTick(1, t, 1600.0, true, cfg)) {
                farUpdates++;
            }
        }
        helper.assertTrue(farUpdates == 5, "Far entity with divisor=4 must update 5 times in 20 ticks, got " + farUpdates);

        helper.assertTrue(CullingMath.exceedsDistance(0, 64, 0, 35, 64, 0, cfg.signTextCullDistance),
                "35 blocks must exceed 28-block sign text cull distance");
        helper.assertFalse(CullingMath.exceedsDistance(0, 64, 0, 20, 64, 0, cfg.signTextCullDistance),
                "20 blocks must keep sign text visible");

        ModCompatState compat = new ModCompatState(true, true, true, true, false, false, true, false, true);
        helper.assertTrue(compat.shouldYieldOcclusionToEntityCulling(cfg),
                "Must yield occlusion to EntityCulling when installed");
        helper.assertTrue(compat.shouldYieldBiomeCacheToSodium(cfg),
                "Must yield biome cache to Sodium when installed");
        helper.assertTrue(compat.shouldUseConservativeFrustumForShaders(cfg),
                "Must use conservative frustum when Iris/Oculus is installed");

        int lowRgb = FpsTracker.colorForFps(15);
        int midRgb = FpsTracker.colorForFps(45);
        int highRgb = FpsTracker.colorForFps(140);
        helper.assertTrue(((lowRgb >> 16) & 0xFF) > ((lowRgb >> 8) & 0xFF) * 3,
                "Low FPS color must be deep red");
        helper.assertTrue(((midRgb >> 16) & 0xFF) > ((midRgb >> 8) & 0xFF)
                && ((midRgb >> 8) & 0xFF) > (midRgb & 0xFF),
                "Medium FPS color must be orange");
        helper.assertTrue(((highRgb >> 8) & 0xFF) > ((highRgb >> 16) & 0xFF) * 3,
                "High FPS color must be green");

        SnapFpsStats.get().reset();
        helper.succeed();
    }
}
