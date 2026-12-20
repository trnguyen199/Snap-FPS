package com.snapfps;

import com.mojang.brigadier.arguments.StringArgumentType;
import com.snapfps.client.gui.ConfigScreenFactory;
import com.snapfps.client.gui.SnapFpsHud;
import com.snapfps.client.gui.SnapFpsHudEditorScreen;
import com.snapfps.compat.ModCompatDetector;
import com.snapfps.core.ModCompatState;
import com.snapfps.core.SnapFpsConfig;
import com.snapfps.core.SnapFpsPreset;
import com.snapfps.core.SnapFpsRuntime;
import com.snapfps.core.SnapFpsStats;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandManager;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.minecraft.client.MinecraftClient;
import net.minecraft.text.Text;

/**
 * Client entrypoint for SnapFPS: runs Mod Compatibility Guard detection, registers
 * the top-right FPS HUD, and registers /snapfps client commands.
 */
public class SnapFpsClient implements ClientModInitializer {

    @Override
    public void onInitializeClient() {
        ModCompatDetector.detectAndLog();
        HudRenderCallback.EVENT.register(SnapFpsHud::render);

        ClientCommandRegistrationCallback.EVENT.register((dispatcher, registryAccess) ->
                dispatcher.register(ClientCommandManager.literal("snapfps")
                        .then(ClientCommandManager.literal("hud")
                                .then(ClientCommandManager.literal("edit")
                                        .executes(ctx -> {
                                            MinecraftClient mc = MinecraftClient.getInstance();
                                            mc.send(() -> mc.setScreen(new SnapFpsHudEditorScreen(mc.currentScreen)));
                                            return 1;
                                        }))
                                .executes(ctx -> {
                                    SnapFpsConfig cfg = SnapFpsConfig.get();
                                    cfg.showFpsHud = !cfg.showFpsHud;
                                    SnapFpsConfig.save();
                                    ctx.getSource().sendFeedback(Text.translatable(
                                            cfg.showFpsHud ? "command.snapfps.hud_on" : "command.snapfps.hud_off"));
                                    return 1;
                                }))
                        .then(ClientCommandManager.literal("preset")
                                .then(ClientCommandManager.argument("name", StringArgumentType.word())
                                        .suggests((ctx, builder) -> {
                                            builder.suggest("safe");
                                            builder.suggest("balanced");
                                            builder.suggest("potato");
                                            return builder.buildFuture();
                                        })
                                        .executes(ctx -> {
                                            String raw = StringArgumentType.getString(ctx, "name");
                                            SnapFpsPreset preset = SnapFpsPreset.fromId(raw);
                                            SnapFpsConfig.get().applyPreset(preset);
                                            SnapFpsConfig.save();
                                            ctx.getSource().sendFeedback(Text.translatable(
                                                    "command.snapfps.preset_applied", preset.id()));
                                            return 1;
                                        })))
                        .then(ClientCommandManager.literal("stats")
                                .executes(ctx -> {
                                    SnapFpsStats s = SnapFpsStats.get();
                                    var rt = SnapFpsRuntime.get();
                                    int fps = rt.fpsTracker.getAverageFps();
                                    int lowFps = rt.fpsTracker.getOnePercentLowFps();
                                    double frameMs = rt.fpsTracker.getAverageFrameTimeMs();
                                    ctx.getSource().sendFeedback(Text.literal(String.format(
                                            java.util.Locale.ROOT,
                                            "[SnapFPS v2.1] Preset=%s Scale=%.2f | Avg=%d FPS (1%%Low=%d, %.1fms) | Compat=[%s] | CulledBE=%d OccBE=%d | CulledEnt=%d OccEnt=%d | Shadows=%d ItemCap=%d Feat=%d Glint=%d Detail=%d | Anim=%d BETick=%d | Particles=%d FarP=%d | DedupSnd=%d | Cache=%d/%d | Push=%d Text=%d Blur=%d Weather=%d Clouds=%d Chunks=%d",
                                            SnapFpsConfig.get().preset.id(),
                                            rt.dynamicQuality.getScale(SnapFpsConfig.get()),
                                            fps,
                                            lowFps,
                                            frameMs,
                                            ModCompatState.get().summaryLine(),
                                            s.culledBlockEntities.get(),
                                            s.occludedBlockEntities.get(),
                                            s.culledStaticEntities.get(),
                                            s.occludedEntities.get(),
                                            s.culledEntityShadows.get(),
                                            s.culledItemClusters.get(),
                                            s.culledDistantFeatures.get(),
                                            s.culledDistantGlints.get(),
                                            s.culledDistantDetails.get(),
                                            s.throttledAnimations.get(),
                                            s.throttledBlockEntityTicks.get(),
                                            s.droppedParticles.get(),
                                            s.culledFarParticles.get(),
                                            s.deduplicatedSounds.get(),
                                            s.biomeCacheHits.get(),
                                            s.lightCacheHits.get(),
                                            s.skippedClientPushChecks.get(),
                                            s.culledSignTexts.get() + s.culledNametags.get(),
                                            s.blockedGuiBlurFrames.get(),
                                            s.throttledWeatherFrames.get(),
                                            s.skippedCloudFrames.get(),
                                            s.cappedChunkUploads.get())));
                                    return 1;
                                }))
                        .then(ClientCommandManager.literal("cleanup")
                                .executes(ctx -> {
                                    SnapFpsRuntime.get().memoryCleanup.runManualCleanup(SnapFpsConfig.get());
                                    ctx.getSource().sendFeedback(Text.translatable("command.snapfps.cleanup_done"));
                                    return 1;
                                }))
                        .then(ClientCommandManager.literal("config")
                                .executes(ctx -> {
                                    MinecraftClient mc = MinecraftClient.getInstance();
                                    mc.send(() -> mc.setScreen(ConfigScreenFactory.create(mc.currentScreen)));
                                    return 1;
                                }))));
    }
}
