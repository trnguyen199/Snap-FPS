package com.snapfps;

import com.mojang.brigadier.arguments.StringArgumentType;
import com.snapfps.client.gui.SnapFpsFallbackConfigScreen;
import com.snapfps.client.gui.SnapFpsHud;
import com.snapfps.compat.ModCompatDetector;
import com.snapfps.core.ModCompatState;
import com.snapfps.core.SnapFpsConfig;
import com.snapfps.core.SnapFpsPreset;
import com.snapfps.core.SnapFpsRuntime;
import com.snapfps.core.SnapFpsStats;
import net.minecraft.client.Minecraft;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.ConfigScreenHandler;
import net.minecraftforge.client.event.RegisterClientCommandsEvent;
import net.minecraftforge.client.event.RenderGuiOverlayEvent;
import net.minecraftforge.client.gui.overlay.VanillaGuiOverlay;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.loading.FMLEnvironment;
import net.minecraftforge.fml.loading.FMLPaths;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Forge entrypoint for SnapFPS (compatible with Minecraft 1.20.1).
 * Safely isolates all client-only hooks behind FMLEnvironment.dist == Dist.CLIENT.
 */
@Mod(SnapFpsMod.MOD_ID)
public class SnapFpsMod {
    public static final String MOD_ID = "snapfps";
    public static final Logger LOGGER = LoggerFactory.getLogger("SnapFPS");

    public SnapFpsMod() {
        SnapFpsConfig.init(FMLPaths.CONFIGDIR.get());
        LOGGER.info("SnapFPS (Forge 1.20.1) initialized (preset: {}).", SnapFpsConfig.get().preset.id());

        if (FMLEnvironment.dist == Dist.CLIENT) {
            ClientInit.init();
        }
    }

    private static final class ClientInit {
        private static void init() {
            ModCompatDetector.detectAndLog();
            ModLoadingContext.get().registerExtensionPoint(
                    ConfigScreenHandler.ConfigScreenFactory.class,
                    () -> new ConfigScreenHandler.ConfigScreenFactory(
                            (mc, parent) -> new SnapFpsFallbackConfigScreen(parent)));

            MinecraftForge.EVENT_BUS.addListener((RenderGuiOverlayEvent.Post event) -> {
                if (event.getOverlay() == VanillaGuiOverlay.HOTBAR.type()) {
                    SnapFpsHud.render(event.getGuiGraphics(), event.getPartialTick());
                }
            });

            MinecraftForge.EVENT_BUS.addListener((RegisterClientCommandsEvent event) ->
                    event.getDispatcher().register(Commands.literal("snapfps")
                            .then(Commands.literal("hud")
                                    .executes(ctx -> {
                                        SnapFpsConfig cfg = SnapFpsConfig.get();
                                        cfg.showFpsHud = !cfg.showFpsHud;
                                        SnapFpsConfig.save();
                                        ctx.getSource().sendSuccess(() -> Component.translatable(
                                                cfg.showFpsHud ? "command.snapfps.hud_on" : "command.snapfps.hud_off"), false);
                                        return 1;
                                    }))
                            .then(Commands.literal("preset")
                                    .then(Commands.argument("name", StringArgumentType.word())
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
                                                ctx.getSource().sendSuccess(() -> Component.translatable(
                                                        "command.snapfps.preset_applied", preset.id()), false);
                                                return 1;
                                            })))
                            .then(Commands.literal("stats")
                                    .executes(ctx -> {
                                        SnapFpsStats s = SnapFpsStats.get();
                                        int fps = SnapFpsRuntime.get().fpsTracker.getAverageFps();
                                        ctx.getSource().sendSuccess(() -> Component.literal(String.format(
                                                "[SnapFPS] Preset=%s | 1sAvgFPS=%d | Compat=[%s] | CulledBE=%d OccBE=%d | CulledEnt=%d OccEnt=%d | AnimThrottle=%d | DropParticles=%d | DedupSound=%d | BiomeHits=%d LightHits=%d | PushSkip=%d | TextCull=%d | Cleanups=%d",
                                                SnapFpsConfig.get().preset.id(),
                                                fps,
                                                ModCompatState.get().summaryLine(),
                                                s.culledBlockEntities.get(),
                                                s.occludedBlockEntities.get(),
                                                s.culledStaticEntities.get(),
                                                s.occludedEntities.get(),
                                                s.throttledAnimations.get(),
                                                s.droppedParticles.get(),
                                                s.deduplicatedSounds.get(),
                                                s.biomeCacheHits.get(),
                                                s.lightCacheHits.get(),
                                                s.skippedClientPushChecks.get(),
                                                s.culledSignTexts.get() + s.culledNametags.get(),
                                                s.cleanupEvents.get())), false);
                                        return 1;
                                    }))
                            .then(Commands.literal("cleanup")
                                    .executes(ctx -> {
                                        SnapFpsRuntime.get().memoryCleanup.runManualCleanup(SnapFpsConfig.get());
                                        ctx.getSource().sendSuccess(() -> Component.translatable("command.snapfps.cleanup_done"), false);
                                        return 1;
                                    }))
                            .then(Commands.literal("config")
                                    .executes(ctx -> {
                                        Minecraft mc = Minecraft.getInstance();
                                        mc.execute(() -> mc.setScreen(new SnapFpsFallbackConfigScreen(mc.screen)));
                                        return 1;
                                    }))));
        }
    }
}
