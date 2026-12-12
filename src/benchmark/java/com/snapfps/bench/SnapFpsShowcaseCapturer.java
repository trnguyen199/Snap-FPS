package com.snapfps.bench;

import com.snapfps.SnapFpsMod;
import com.snapfps.client.gui.ConfigScreenFactory;
import com.snapfps.core.SnapFpsConfig;
import com.snapfps.core.SnapFpsPreset;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.block.Blocks;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.block.entity.SignBlockEntity;
import net.minecraft.block.entity.SignText;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.AccessibilityOnboardingScreen;
import net.minecraft.client.gui.screen.TitleScreen;
import net.minecraft.client.tutorial.TutorialStep;
import net.minecraft.client.util.ScreenshotRecorder;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.decoration.ArmorStandEntity;
import net.minecraft.entity.mob.ZombieEntity;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.resource.DataConfiguration;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.Text;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.Difficulty;
import net.minecraft.world.GameMode;
import net.minecraft.world.GameRules;
import net.minecraft.world.gen.GeneratorOptions;
import net.minecraft.world.gen.WorldPresets;
import net.minecraft.world.level.LevelInfo;

import java.io.File;

/**
 * Automated real in-game screenshot capturer for CurseForge gallery images.
 * Activated via -Dsnapfps.showcase=true (runClientShowcase).
 */
public class SnapFpsShowcaseCapturer implements ClientModInitializer {
    private enum Step {
        WAIT_TITLE,
        CREATING_WORLD,
        CAPTURE_NORMAL,
        BUILD_STRESS,
        CAPTURE_STRESS_VANILLA,
        CAPTURE_STRESS_SNAPFPS,
        BUILD_SAFETY_GLASS,
        CAPTURE_SAFETY_GLASS,
        OPEN_CONFIG_UI,
        CAPTURE_CONFIG_UI,
        WAIT_FLUSH,
        DONE
    }

    private Step step = Step.WAIT_TITLE;
    private long stepStartMs = 0L;
    private int ox, oy, oz;

    @Override
    public void onInitializeClient() {
        if (!Boolean.getBoolean("snapfps.showcase")) {
            return;
        }
        SnapFpsMod.LOGGER.info("[SnapFPS Showcase] Capturer active.");
        ClientTickEvents.END_CLIENT_TICK.register(this::onTick);
    }

    private void takeShot(MinecraftClient mc, String name) {
        ScreenshotRecorder.saveScreenshot(
                mc.runDirectory,
                name,
                mc.getFramebuffer(),
                msg -> SnapFpsMod.LOGGER.info("[SnapFPS Showcase] Saved {}", name));
    }

    private void onTick(MinecraftClient mc) {
        long now = System.currentTimeMillis();
        switch (step) {
            case WAIT_TITLE -> {
                if (mc.currentScreen instanceof AccessibilityOnboardingScreen) {
                    mc.options.onboardAccessibility = false;
                    mc.options.write();
                    mc.setScreen(new TitleScreen());
                    return;
                }
                if (mc.currentScreen instanceof TitleScreen) {
                    mc.getWindow().setWindowedSize(1280, 720);
                    mc.options.getGuiScale().setValue(2);
                    mc.options.getEnableVsync().setValue(false);
                    mc.options.getMaxFps().setValue(260);
                    mc.options.getViewDistance().setValue(10);
                    mc.options.pauseOnLostFocus = false;
                    mc.options.tutorialStep = TutorialStep.NONE;
                    mc.options.write();
                    mc.getToastManager().clear();
                    SnapFpsConfig.get().applyPreset(SnapFpsPreset.BALANCED);
                    SnapFpsConfig.get().showFpsHud = true;
                    SnapFpsConfig.get().fpsHudUpdateIntervalMs = 150;

                    step = Step.CREATING_WORLD;
                    String name = "snapfps_showcase_" + now;
                    LevelInfo info = new LevelInfo(
                            name, GameMode.CREATIVE, false, Difficulty.PEACEFUL,
                            true, new GameRules(), DataConfiguration.SAFE_MODE);
                    mc.createIntegratedServerLoader().createAndStart(
                            name, info, new GeneratorOptions(424242L, false, false),
                            drm -> drm.get(RegistryKeys.WORLD_PRESET).entryOf(WorldPresets.DEFAULT).value().createDimensionsRegistryHolder(),
                            mc.currentScreen);
                }
            }
            case CREATING_WORLD -> {
                if (mc.world != null && mc.player != null && mc.getServer() != null) {
                    mc.setScreen(null);
                    step = Step.CAPTURE_NORMAL;
                    stepStartMs = now;
                }
            }
            case CAPTURE_NORMAL -> {
                mc.getToastManager().clear();
                if (mc.player != null) {
                    mc.player.setYaw(25.0f);
                    mc.player.setPitch(6.0f);
                }
                if (now - stepStartMs >= 3500L) {
                    takeShot(mc, "01_normal_world.png");
                    step = Step.BUILD_STRESS;
                    stepStartMs = now;
                }
            }
            case BUILD_STRESS -> {
                if (now - stepStartMs >= 500L && mc.getServer() != null && mc.player != null) {
                    buildStressAndSafety(mc);
                    // Disable optimizations first for Vanilla comparison shot
                    setAllOpt(false);
                    SnapFpsConfig.get().showFpsHud = true;
                    step = Step.CAPTURE_STRESS_VANILLA;
                    stepStartMs = now;
                }
            }
            case CAPTURE_STRESS_VANILLA -> {
                mc.getToastManager().clear();
                if (mc.player != null) {
                    mc.player.setYaw(0.0f);
                    mc.player.setPitch(4.0f);
                }
                if (now - stepStartMs >= 2500L) {
                    takeShot(mc, "02_stress_vanilla.png");
                    step = Step.CAPTURE_STRESS_SNAPFPS;
                    stepStartMs = now;
                }
            }
            case CAPTURE_STRESS_SNAPFPS -> {
                mc.getToastManager().clear();
                if (now - stepStartMs >= 300L && !SnapFpsConfig.get().enableBlockEntityCulling) {
                    SnapFpsConfig.get().applyPreset(SnapFpsPreset.BALANCED);
                    SnapFpsConfig.get().showFpsHud = true;
                    SnapFpsConfig.get().fpsHudUpdateIntervalMs = 150;
                }
                if (now - stepStartMs >= 2200L) {
                    takeShot(mc, "03_stress_snapfps.png");
                    step = Step.BUILD_SAFETY_GLASS;
                    stepStartMs = now;
                }
            }
            case BUILD_SAFETY_GLASS -> {
                if (now - stepStartMs >= 400L && mc.getServer() != null) {
                    ServerWorld sw = mc.getServer().getOverworld();
                    mc.getServer().execute(() -> {
                        ServerPlayerEntity sp = mc.getServer().getPlayerManager().getPlayerList().get(0);
                        sp.requestTeleport(ox + 0.5, oy + 1.0, oz + 0.5);
                        // Replace middle wall section with Glass + Beacon visible!
                        for (int dx = -4; dx <= 4; dx++) {
                            for (int dy = 1; dy <= 5; dy++) {
                                sw.setBlockState(new BlockPos(ox + dx, oy + dy, oz + 5), Blocks.GLASS.getDefaultState());
                                sw.setBlockState(new BlockPos(ox + dx, oy + dy, oz + 6), Blocks.GLASS.getDefaultState());
                            }
                        }
                        // Build Beacon pyramid so beam renders clearly!
                        for (int bx = -1; bx <= 1; bx++) {
                            for (int bz = -1; bz <= 1; bz++) {
                                sw.setBlockState(new BlockPos(ox + bx, oy + 1, oz + 26 + bz), Blocks.IRON_BLOCK.getDefaultState());
                            }
                        }
                        sw.setBlockState(new BlockPos(ox, oy + 2, oz + 26), Blocks.BEACON.getDefaultState());
                    });
                    step = Step.CAPTURE_SAFETY_GLASS;
                    stepStartMs = now;
                }
            }
            case CAPTURE_SAFETY_GLASS -> {
                mc.getToastManager().clear();
                if (mc.player != null) {
                    mc.player.setYaw(0.0f);
                    mc.player.setPitch(-2.0f);
                }
                if (now - stepStartMs >= 2200L) {
                    takeShot(mc, "04_safety_glass_beacon.png");
                    step = Step.OPEN_CONFIG_UI;
                    stepStartMs = now;
                }
            }
            case OPEN_CONFIG_UI -> {
                if (now - stepStartMs >= 500L) {
                    mc.getToastManager().clear();
                    mc.setScreen(ConfigScreenFactory.create(null));
                    step = Step.CAPTURE_CONFIG_UI;
                    stepStartMs = now;
                }
            }
            case CAPTURE_CONFIG_UI -> {
                mc.getToastManager().clear();
                if (now - stepStartMs >= 1000L) {
                    takeShot(mc, "05_config_ui.png");
                    step = Step.WAIT_FLUSH;
                    stepStartMs = now;
                }
            }
            case WAIT_FLUSH -> {
                if (now - stepStartMs >= 1200L) {
                    step = Step.DONE;
                }
            }
            case DONE -> mc.scheduleStop();
        }
    }

    private void setAllOpt(boolean on) {
        SnapFpsConfig cfg = SnapFpsConfig.get();
        cfg.enableBlockEntityCulling = on;
        cfg.enableFrustumCheckForBlockEntities = on;
        cfg.enableStaticDecorativeEntityCulling = on;
        cfg.enableRaycastOcclusionCulling = on;
        cfg.enableFarAnimationThrottle = on;
        cfg.enableAdaptiveParticleLimiter = on;
        cfg.enableSoundDeduplicator = on;
        cfg.enableBiomeColorCache = on;
        cfg.enableLightLookupCache = on;
        cfg.enableClientPushSkip = on;
        cfg.enableSignTextCulling = on;
        cfg.enableNametagCulling = on;
    }

    private void buildStressAndSafety(MinecraftClient mc) {
        MinecraftServer server = mc.getServer();
        if (server == null || mc.player == null) return;
        ox = (int) Math.floor(mc.player.getX());
        oy = (int) Math.floor(mc.player.getY());
        oz = (int) Math.floor(mc.player.getZ());

        server.execute(() -> {
            ServerWorld sw = server.getOverworld();
            ServerPlayerEntity sp = server.getPlayerManager().getPlayerList().get(0);
            sp.requestTeleport(ox + 0.5, oy + 1.0, oz + 0.5);

            for (int dx = -14; dx <= 14; dx++) {
                for (int dz = 0; dz <= 42; dz++) {
                    sw.setBlockState(new BlockPos(ox + dx, oy, oz + dz), Blocks.STONE.getDefaultState());
                    for (int dy = 1; dy <= 7; dy++) {
                        sw.setBlockState(new BlockPos(ox + dx, oy + dy, oz + dz), Blocks.AIR.getDefaultState());
                    }
                }
            }
            for (int dx = -14; dx <= 14; dx++) {
                for (int dy = 1; dy <= 6; dy++) {
                    sw.setBlockState(new BlockPos(ox + dx, oy + dy, oz + 5), Blocks.STONE_BRICKS.getDefaultState());
                    sw.setBlockState(new BlockPos(ox + dx, oy + dy, oz + 6), Blocks.STONE_BRICKS.getDefaultState());
                }
            }
            for (int dz = 8; dz <= 16; dz += 2) {
                for (int dx = -12; dx <= 12; dx++) {
                    for (int dy = 1; dy <= 3; dy++) {
                        sw.setBlockState(new BlockPos(ox + dx, oy + dy, oz + dz), Blocks.CHEST.getDefaultState());
                    }
                }
            }
            for (int dx = -10; dx <= 10; dx++) {
                BlockPos sPos = new BlockPos(ox + dx, oy + 1, oz + 18);
                sw.setBlockState(sPos, Blocks.OAK_SIGN.getDefaultState());
                BlockEntity be = sw.getBlockEntity(sPos);
                if (be instanceof SignBlockEntity sign) {
                    sign.setText(new SignText().withMessage(0, Text.literal("Chest #" + dx)), true);
                }
            }
            for (int i = 0; i < 40; i++) {
                ArmorStandEntity stand = new ArmorStandEntity(sw, ox - 10 + (i % 20), oy + 1.0, oz + 12 + (i / 20) * 2.0);
                sw.spawnEntity(stand);
            }
            for (int i = 0; i < 16; i++) {
                ZombieEntity z = EntityType.ZOMBIE.create(sw);
                if (z != null) {
                    z.refreshPositionAndAngles(ox - 4 + (i % 8), oy + 1.0, oz + 9 + (i / 8) * 2.0, 180, 0);
                    z.setCustomName(Text.literal("Mob #" + i));
                    z.setCustomNameVisible(true);
                    z.setPersistent();
                    sw.spawnEntity(z);
                }
            }
        });
    }
}
