package com.snapfps.bench;

import com.snapfps.SnapFpsMod;
import com.snapfps.client.gui.ConfigScreenFactory;
import com.snapfps.client.gui.SnapFpsHudEditorScreen;
import com.snapfps.core.SnapFpsConfig;
import com.snapfps.core.SnapFpsPreset;
import com.snapfps.core.SnapFpsRuntime;
import com.snapfps.core.SnapFpsStats;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents;
import net.minecraft.block.Blocks;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.block.entity.SignBlockEntity;
import net.minecraft.block.entity.SignText;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.AccessibilityOnboardingScreen;
import net.minecraft.client.gui.screen.TitleScreen;
import net.minecraft.client.util.ScreenshotRecorder;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.ItemEntity;
import net.minecraft.entity.decoration.ArmorStandEntity;
import net.minecraft.entity.decoration.ItemFrameEntity;
import net.minecraft.entity.mob.ZombieEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.resource.DataConfiguration;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.Text;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.world.Difficulty;
import net.minecraft.world.GameMode;
import net.minecraft.world.GameRules;
import net.minecraft.world.gen.GeneratorOptions;
import net.minecraft.world.gen.WorldPresets;
import net.minecraft.world.level.LevelInfo;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * Automated real-client FPS benchmark comparing Vanilla (all SnapFPS optimizations disabled)
 * vs SnapFPS BALANCED vs SnapFPS POTATO in both Normal Terrain and Heavy Stress scenes.
 * Activated only when -Dsnapfps.benchmark=true is passed via runClientBenchmark.
 */
public class SnapFpsClientBenchmark implements ClientModInitializer {

    private enum Stage {
        WAITING_TITLE,
        CREATING_WORLD,
        SETTLING_NORMAL,
        NORMAL_RUN,
        BUILDING_STRESS,
        SETTLING_STRESS,
        STRESS_RUN,
        CAPTURING_SHOWCASE,
        DONE
    }

    private enum Mode {
        VANILLA_OFF("Vanilla (No Opt)"),
        SNAPFPS_BALANCED("SnapFPS Balanced"),
        SNAPFPS_POTATO("SnapFPS Potato");

        final String label;
        Mode(String label) { this.label = label; }
    }

    private static final long WARMUP_MS = 1500L;
    private static final long MEASURE_MS = 4000L;

    private Stage stage = Stage.WAITING_TITLE;
    private long stageStartMs = 0L;
    private int phaseIndex = 0;
    private boolean inMeasureWindow = false;
    private long lastFrameNanos = 0L;
    private final List<Double> currentFrameTimesMs = new ArrayList<>(4096);
    private final List<String> reportLines = new ArrayList<>();

    private final Mode[] normalModes = { Mode.VANILLA_OFF, Mode.SNAPFPS_BALANCED, Mode.VANILLA_OFF, Mode.SNAPFPS_BALANCED };
    private final Mode[] stressModes = { Mode.VANILLA_OFF, Mode.SNAPFPS_BALANCED, Mode.SNAPFPS_POTATO, Mode.VANILLA_OFF, Mode.SNAPFPS_BALANCED, Mode.SNAPFPS_POTATO };

    private final List<Double> normalVanillaFps = new ArrayList<>();
    private final List<Double> normalBalancedFps = new ArrayList<>();
    private final List<Double> stressVanillaFps = new ArrayList<>();
    private final List<Double> stressBalancedFps = new ArrayList<>();
    private final List<Double> stressPotatoFps = new ArrayList<>();
    private final List<Double> stressVanilla1Pct = new ArrayList<>();
    private final List<Double> stressBalanced1Pct = new ArrayList<>();
    private final List<Double> stressPotato1Pct = new ArrayList<>();

    private int stressOriginX, stressOriginY, stressOriginZ;
    private int showcaseTick = 0;

    @Override
    public void onInitializeClient() {
        if (!Boolean.getBoolean("snapfps.benchmark")) {
            return;
        }
        SnapFpsMod.LOGGER.info("[SnapFPS Benchmark] Harness active.");

        WorldRenderEvents.END.register(ctx -> {
            if (!inMeasureWindow) {
                lastFrameNanos = System.nanoTime();
                return;
            }
            long now = System.nanoTime();
            if (lastFrameNanos != 0L) {
                double ms = (now - lastFrameNanos) / 1_000_000.0;
                if (ms > 0.05 && ms < 2000.0) {
                    currentFrameTimesMs.add(ms);
                }
            }
            lastFrameNanos = now;
        });

        ClientTickEvents.END_CLIENT_TICK.register(this::onClientTick);
    }

    private void onClientTick(MinecraftClient mc) {
        long now = System.currentTimeMillis();

        switch (stage) {
            case WAITING_TITLE -> {
                if (mc.currentScreen instanceof AccessibilityOnboardingScreen) {
                    mc.options.onboardAccessibility = false;
                    mc.options.write();
                    mc.setScreen(new TitleScreen());
                    return;
                }
                if (mc.currentScreen instanceof TitleScreen) {
                    mc.options.getEnableVsync().setValue(false);
                    mc.options.getMaxFps().setValue(260);
                    mc.options.getViewDistance().setValue(10);
                    mc.options.getSimulationDistance().setValue(8);
                    mc.options.pauseOnLostFocus = false;
                    mc.options.write();

                    stage = Stage.CREATING_WORLD;
                    String levelName = "snapfps_bench_" + System.currentTimeMillis();
                    LevelInfo levelInfo = new LevelInfo(
                            levelName, GameMode.CREATIVE, false, Difficulty.PEACEFUL,
                            true, new GameRules(), DataConfiguration.SAFE_MODE);
                    mc.createIntegratedServerLoader().createAndStart(
                            levelName,
                            levelInfo,
                            new GeneratorOptions(424242L, false, false),
                            drm -> drm.get(RegistryKeys.WORLD_PRESET).entryOf(WorldPresets.DEFAULT).value().createDimensionsRegistryHolder(),
                            mc.currentScreen);
                    SnapFpsMod.LOGGER.info("[SnapFPS Benchmark] Creating Overworld benchmark world: {}", levelName);
                }
            }
            case CREATING_WORLD -> {
                if (mc.world != null && mc.player != null && mc.getServer() != null) {
                    mc.setScreen(null);
                    stage = Stage.SETTLING_NORMAL;
                    stageStartMs = now;
                }
            }
            case SETTLING_NORMAL -> {
                if (mc.player != null) {
                    mc.player.setYaw(0.0f);
                    mc.player.setPitch(8.0f);
                }
                if (now - stageStartMs >= 5000L) {
                    phaseIndex = 0;
                    beginPhase(normalModes[0]);
                    stage = Stage.NORMAL_RUN;
                }
            }
            case NORMAL_RUN -> {
                runPhaseStep(mc, now, normalModes, true, () -> {
                    stage = Stage.BUILDING_STRESS;
                    stageStartMs = now;
                });
            }
            case BUILDING_STRESS -> {
                if (mc.getServer() != null && mc.player != null) {
                    buildStressScene(mc);
                    stage = Stage.SETTLING_STRESS;
                    stageStartMs = now;
                }
            }
            case SETTLING_STRESS -> {
                spawnStressParticles(mc);
                if (mc.player != null) {
                    mc.player.setYaw(0.0f);
                    mc.player.setPitch(4.0f);
                }
                if (now - stageStartMs >= 3000L) {
                    phaseIndex = 0;
                    beginPhase(stressModes[0]);
                    stage = Stage.STRESS_RUN;
                }
            }
            case STRESS_RUN -> {
                spawnStressParticles(mc);
                runPhaseStep(mc, now, stressModes, false, () -> {
                    finishAndWriteReport(mc);
                    SnapFpsConfig cfg = SnapFpsConfig.get();
                    cfg.applyPreset(SnapFpsPreset.BALANCED);
                    cfg.showFpsHud = true;
                    cfg.showFpsInHud = true;
                    cfg.showOnePercentLowInHud = true;
                    cfg.showFrameTimeInHud = true;
                    cfg.hudScale = 1.15f;
                    cfg.hudBackgroundOpacity = 70;
                    cfg.clamp();
                    mc.getToastManager().clear();
                    mc.options.tutorialStep = net.minecraft.client.tutorial.TutorialStep.NONE;
                    mc.setScreen(null);
                    showcaseTick = 0;
                    stage = Stage.CAPTURING_SHOWCASE;
                });
            }
            case CAPTURING_SHOWCASE -> {
                showcaseTick++;
                if (showcaseTick == 15) {
                    ScreenshotRecorder.saveScreenshot(mc.runDirectory, "snapfps_v21_hud_ingame.png", mc.getFramebuffer(), msg -> {});
                    SnapFpsMod.LOGGER.info("[SnapFPS Benchmark] Saved screenshot snapfps_v21_hud_ingame.png");
                    mc.setScreen(new SnapFpsHudEditorScreen(null));
                } else if (showcaseTick == 30) {
                    ScreenshotRecorder.saveScreenshot(mc.runDirectory, "snapfps_v21_hud_editor.png", mc.getFramebuffer(), msg -> {});
                    SnapFpsMod.LOGGER.info("[SnapFPS Benchmark] Saved screenshot snapfps_v21_hud_editor.png");
                    mc.setScreen(ConfigScreenFactory.create(null));
                } else if (showcaseTick == 45) {
                    ScreenshotRecorder.saveScreenshot(mc.runDirectory, "snapfps_v21_config_ui.png", mc.getFramebuffer(), msg -> {});
                    SnapFpsMod.LOGGER.info("[SnapFPS Benchmark] Saved screenshot snapfps_v21_config_ui.png");
                    mc.setScreen(null);
                    stage = Stage.DONE;
                }
            }
            case DONE -> mc.scheduleStop();
        }
    }

    private void runPhaseStep(MinecraftClient mc, long now, Mode[] modes, boolean isNormal, Runnable onAllDone) {
        long elapsed = now - stageStartMs;
        if (!inMeasureWindow && elapsed >= WARMUP_MS) {
            currentFrameTimesMs.clear();
            lastFrameNanos = System.nanoTime();
            inMeasureWindow = true;
            stageStartMs = now;
            return;
        }
        if (inMeasureWindow && elapsed >= MEASURE_MS) {
            inMeasureWindow = false;
            Mode m = modes[phaseIndex];
            recordPhaseMetrics(m, isNormal);
            phaseIndex++;
            if (phaseIndex >= modes.length) {
                onAllDone.run();
            } else {
                beginPhase(modes[phaseIndex]);
                stageStartMs = now;
            }
        }
    }

    private void beginPhase(Mode mode) {
        inMeasureWindow = false;
        stageStartMs = System.currentTimeMillis();
        applyMode(mode);
        SnapFpsStats.get().reset();
        SnapFpsRuntime.get().biomeColorCache.clear();
        SnapFpsRuntime.get().lightLookupCache.clear();
        SnapFpsRuntime.get().soundDeduplicator.clear();
    }

    private void recordPhaseMetrics(Mode mode, boolean isNormal) {
        if (currentFrameTimesMs.isEmpty()) {
            return;
        }
        double sumMs = 0.0;
        for (double ms : currentFrameTimesMs) {
            sumMs += ms;
        }
        double avgMs = sumMs / currentFrameTimesMs.size();
        double avgFps = 1000.0 / avgMs;

        double[] sorted = new double[currentFrameTimesMs.size()];
        for (int i = 0; i < sorted.length; i++) {
            sorted[i] = currentFrameTimesMs.get(i);
        }
        Arrays.sort(sorted);
        int tailStart = Math.max(0, (int) (sorted.length * 0.99));
        double p99Sum = 0.0;
        for (int i = tailStart; i < sorted.length; i++) {
            p99Sum += sorted[i];
        }
        double onePctLowMs = p99Sum / Math.max(1, sorted.length - tailStart);
        double onePctLowFps = 1000.0 / onePctLowMs;

        SnapFpsStats s = SnapFpsStats.get();
        String line = String.format("[%s] %-16s | Frames=%4d | Avg=%.1f FPS (%.2f ms) | 1%%Low=%.1f FPS | CulledBE=%d OccBE=%d OccEnt=%d AnimThr=%d DropPart=%d BiomeHits=%d LightHits=%d TextCull=%d",
                isNormal ? "NORMAL" : "STRESS",
                mode.label,
                currentFrameTimesMs.size(),
                avgFps, avgMs, onePctLowFps,
                s.culledBlockEntities.get(), s.occludedBlockEntities.get(), s.occludedEntities.get(),
                s.throttledAnimations.get(), s.droppedParticles.get(),
                s.biomeCacheHits.get(), s.lightCacheHits.get(),
                s.culledSignTexts.get() + s.culledNametags.get());
        reportLines.add(line);
        SnapFpsMod.LOGGER.info(line);

        if (isNormal) {
            if (mode == Mode.VANILLA_OFF) normalVanillaFps.add(avgFps);
            else if (mode == Mode.SNAPFPS_BALANCED) normalBalancedFps.add(avgFps);
        } else {
            if (mode == Mode.VANILLA_OFF) {
                stressVanillaFps.add(avgFps);
                stressVanilla1Pct.add(onePctLowFps);
            } else if (mode == Mode.SNAPFPS_BALANCED) {
                stressBalancedFps.add(avgFps);
                stressBalanced1Pct.add(onePctLowFps);
            } else if (mode == Mode.SNAPFPS_POTATO) {
                stressPotatoFps.add(avgFps);
                stressPotato1Pct.add(onePctLowFps);
            }
        }
    }

    private void applyMode(Mode mode) {
        SnapFpsConfig cfg = SnapFpsConfig.get();
        switch (mode) {
            case VANILLA_OFF -> {
                cfg.enableBlockEntityCulling = false;
                cfg.enableFrustumCheckForBlockEntities = false;
                cfg.enableStaticDecorativeEntityCulling = false;
                cfg.enableRaycastOcclusionCulling = false;
                cfg.enableFarAnimationThrottle = false;
                cfg.enableAdaptiveParticleLimiter = false;
                cfg.enableSoundDeduplicator = false;
                cfg.enableBiomeColorCache = false;
                cfg.enableLightLookupCache = false;
                cfg.enableClientPushSkip = false;
                cfg.enableSignTextCulling = false;
                cfg.enableNametagCulling = false;
            }
            case SNAPFPS_BALANCED -> cfg.applyPreset(SnapFpsPreset.BALANCED);
            case SNAPFPS_POTATO -> cfg.applyPreset(SnapFpsPreset.POTATO);
        }
    }

    private void buildStressScene(MinecraftClient mc) {
        MinecraftServer server = mc.getServer();
        if (server == null || mc.player == null) return;

        int px = (int) Math.floor(mc.player.getX());
        int py = (int) Math.floor(mc.player.getY());
        int pz = (int) Math.floor(mc.player.getZ());
        stressOriginX = px;
        stressOriginY = py;
        stressOriginZ = pz;

        server.execute(() -> {
            ServerWorld sw = server.getOverworld();
            ServerPlayerEntity sp = server.getPlayerManager().getPlayerList().get(0);
            sp.requestTeleport(px + 0.5, py + 1.0, pz + 0.5);

            // Clear flat platform ahead (z+1 .. z+58, x-16 .. x+16)
            for (int dx = -16; dx <= 16; dx++) {
                for (int dz = 0; dz <= 58; dz++) {
                    sw.setBlockState(new BlockPos(px + dx, py, pz + dz), Blocks.STONE.getDefaultState());
                    for (int dy = 1; dy <= 7; dy++) {
                        sw.setBlockState(new BlockPos(px + dx, py + dy, pz + dz), Blocks.AIR.getDefaultState());
                    }
                }
            }

            // 2-layer stone wall at z+5..z+6 hiding storage & items
            for (int dx = -14; dx <= 14; dx++) {
                for (int dy = 1; dy <= 6; dy++) {
                    sw.setBlockState(new BlockPos(px + dx, py + dy, pz + 5), Blocks.STONE_BRICKS.getDefaultState());
                    sw.setBlockState(new BlockPos(px + dx, py + dy, pz + 6), Blocks.STONE_BRICKS.getDefaultState());
                }
            }

            // Hidden storage behind wall (z+8..z+16): 348 Chests + 96 Signs + 40 Item Frames + 60 Dropped Items
            for (int dz = 8; dz <= 16; dz += 2) {
                for (int dx = -14; dx <= 14; dx++) {
                    for (int dy = 1; dy <= 3; dy++) {
                        BlockPos cPos = new BlockPos(px + dx, py + dy, pz + dz);
                        sw.setBlockState(cPos, Blocks.CHEST.getDefaultState());
                    }
                }
            }
            for (int dx = -12; dx <= 12; dx++) {
                for (int dy = 1; dy <= 4; dy++) {
                    BlockPos sPos = new BlockPos(px + dx, py + dy, pz + 18);
                    sw.setBlockState(sPos, Blocks.OAK_SIGN.getDefaultState());
                    BlockEntity be = sw.getBlockEntity(sPos);
                    if (be instanceof SignBlockEntity sign) {
                        SignText txt = new SignText()
                                .withMessage(0, Text.literal("Chest Row " + dx))
                                .withMessage(1, Text.literal("Storage Area"))
                                .withMessage(2, Text.literal("Hidden Wall"))
                                .withMessage(3, Text.literal("SnapFPS Test"));
                        sign.setText(txt, true);
                    }
                }
            }
            for (int i = 0; i < 60; i++) {
                ItemEntity item = new ItemEntity(sw, px - 10 + (i % 20), py + 1.5, pz + 19.5, new ItemStack(Items.DIAMOND));
                item.setNeverDespawn();
                sw.spawnEntity(item);
            }
            for (int i = -12; i <= 12; i += 2) {
                for (int dy = 2; dy <= 4; dy++) {
                    ItemFrameEntity frame = new ItemFrameEntity(sw, new BlockPos(px + i, py + dy, pz + 7), Direction.SOUTH);
                    frame.setHeldItemStack(new ItemStack(Items.GOLDEN_APPLE), false);
                    sw.spawnEntity(frame);
                }
            }

            // Visible mid/far yard (z+30..z+52): Signs with text + Armor Stands + Mobs with nametags + Beacons
            for (int dx = -12; dx <= 12; dx++) {
                for (int dy = 1; dy <= 3; dy++) {
                    BlockPos sPos = new BlockPos(px + dx, py + dy, pz + 32);
                    sw.setBlockState(sPos, Blocks.OAK_SIGN.getDefaultState());
                    BlockEntity be = sw.getBlockEntity(sPos);
                    if (be instanceof SignBlockEntity sign) {
                        SignText txt = new SignText()
                                .withMessage(0, Text.literal("Sign #" + dx))
                                .withMessage(1, Text.literal("Distance Test"))
                                .withMessage(2, Text.literal("Line 3 Text"))
                                .withMessage(3, Text.literal("Line 4 Text"));
                        sign.setText(txt, true);
                    }
                }
            }
            for (int i = 0; i < 64; i++) {
                ArmorStandEntity stand = new ArmorStandEntity(sw, px - 15 + (i % 30), py + 1.0, pz + 49 + (i / 30));
                sw.spawnEntity(stand);
            }
            for (int i = 0; i < 40; i++) {
                ZombieEntity z = EntityType.ZOMBIE.create(sw);
                if (z != null) {
                    z.refreshPositionAndAngles(px - 10 + (i % 20), py + 1.0, pz + 38 + (i / 20) * 2.0, 0, 0);
                    z.setCustomName(Text.literal("FarmMob #" + i));
                    z.setCustomNameVisible(true);
                    z.setPersistent();
                    sw.spawnEntity(z);
                }
            }
            sw.setBlockState(new BlockPos(px - 4, py + 1, pz + 54), Blocks.BEACON.getDefaultState());
            sw.setBlockState(new BlockPos(px + 4, py + 1, pz + 54), Blocks.BEACON.getDefaultState());
        });
    }

    private void spawnStressParticles(MinecraftClient mc) {
        if (mc.world == null) return;
        for (int i = 0; i < 45; i++) {
            double rx = stressOriginX + ((i * 7) % 21) - 10;
            double ry = stressOriginY + 2.0 + (i % 4);
            double rz = stressOriginZ + 22.0 + (i % 14);
            mc.world.addParticle(ParticleTypes.SMOKE, rx, ry, rz, 0.0, 0.02, 0.0);
        }
        for (int i = 0; i < 6; i++) {
            mc.world.addParticle(ParticleTypes.CRIT, stressOriginX + i - 3, stressOriginY + 2.2, stressOriginZ + 12, 0, 0.05, 0);
        }
    }

    private void finishAndWriteReport(MinecraftClient mc) {
        double nVan = avg(normalVanillaFps);
        double nBal = avg(normalBalancedFps);
        double sVan = avg(stressVanillaFps);
        double sBal = avg(stressBalancedFps);
        double sPot = avg(stressPotatoFps);
        double sVan1 = avg(stressVanilla1Pct);
        double sBal1 = avg(stressBalanced1Pct);
        double sPot1 = avg(stressPotato1Pct);

        String summary = String.format(
                "=== SNAPFPS CLIENT BENCHMARK SUMMARY ===\n"
                        + "Normal Scene (Open World): Vanilla = %.1f FPS | SnapFPS Balanced = %.1f FPS (Diff: %+.1f FPS, %+.1f%%)\n"
                        + "Stress Scene (Hidden Chests/Signs/Items + Far Mobs/Stands + Particles):\n"
                        + "  Vanilla (No Opt) : Avg = %.1f FPS | 1%% Low = %.1f FPS\n"
                        + "  SnapFPS Balanced : Avg = %.1f FPS | 1%% Low = %.1f FPS (Gain: %+.1f FPS / %+.1f%%)\n"
                        + "  SnapFPS Potato PC: Avg = %.1f FPS | 1%% Low = %.1f FPS (Gain: %+.1f FPS / %+.1f%%)\n",
                nVan, nBal, (nBal - nVan), pct(nVan, nBal),
                sVan, sVan1,
                sBal, sBal1, (sBal - sVan), pct(sVan, sBal),
                sPot, sPot1, (sPot - sVan), pct(sVan, sPot));

        reportLines.add("");
        reportLines.add(summary);
        SnapFpsMod.LOGGER.info("\n{}", summary);

        try {
            Path out = mc.runDirectory.toPath().resolve("benchmark-results.txt");
            Files.write(out, reportLines);
            SnapFpsMod.LOGGER.info("Saved benchmark report to {}", out.toAbsolutePath());
        } catch (Exception e) {
            SnapFpsMod.LOGGER.error("Failed to write benchmark report", e);
        }
    }

    private static double avg(List<Double> list) {
        if (list.isEmpty()) return 0.0;
        double s = 0.0;
        for (double v : list) s += v;
        return s / list.size();
    }

    private static double pct(double base, double val) {
        if (base <= 0.0) return 0.0;
        return ((val - base) / base) * 100.0;
    }
}
