package com.snapfps;

import com.mojang.brigadier.arguments.StringArgumentType;
import com.snapfps.client.SnapFpsClientActions;
import com.snapfps.client.gui.SnapFpsFallbackConfigScreen;
import com.snapfps.platform.Services;
import net.minecraft.client.Minecraft;
import net.minecraft.command.Commands;
import net.minecraft.util.text.StringTextComponent;
import net.minecraft.util.text.TranslationTextComponent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.fml.ExtensionPoint;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.common.Mod;

@Mod(Constants.MOD_ID)
public class SnapFpsForge {
    public SnapFpsForge() {
        SnapFpsCommon.init();
        if (Services.PLATFORM.isClientEnvironment()) {
            ClientInit.init();
        }
    }

    private static final class ClientInit {
        private static void init() {
            ModLoadingContext.get().registerExtensionPoint(
                    ExtensionPoint.CONFIGGUIFACTORY,
                    () -> (mc, parent) -> new SnapFpsFallbackConfigScreen(parent));

            MinecraftForge.EVENT_BUS.addListener((RegisterCommandsEvent event) ->
                    event.getDispatcher().register(Commands.literal("snapfps")
                            .then(Commands.literal("hud")
                                    .executes(ctx -> {
                                        boolean on = SnapFpsClientActions.toggleHud();
                                        ctx.getSource().sendSuccess(new TranslationTextComponent(
                                                on ? "command.snapfps.hud_on" : "command.snapfps.hud_off"), false);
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
                                                String id = SnapFpsClientActions.applyPreset(
                                                        StringArgumentType.getString(ctx, "name"));
                                                ctx.getSource().sendSuccess(new TranslationTextComponent(
                                                        "command.snapfps.preset_applied", id), false);
                                                return 1;
                                            })))
                            .then(Commands.literal("stats")
                                    .executes(ctx -> {
                                        ctx.getSource().sendSuccess(
                                                new StringTextComponent(SnapFpsClientActions.formatStatsLine()), false);
                                        return 1;
                                    }))
                            .then(Commands.literal("cleanup")
                                    .executes(ctx -> {
                                        SnapFpsClientActions.runCleanup();
                                        ctx.getSource().sendSuccess(
                                                new TranslationTextComponent("command.snapfps.cleanup_done"), false);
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
