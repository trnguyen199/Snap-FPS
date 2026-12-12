package com.snapfps;

import com.mojang.brigadier.arguments.StringArgumentType;
import com.snapfps.client.SnapFpsClientActions;
import com.snapfps.client.gui.SnapFpsFallbackConfigScreen;
import com.snapfps.platform.Services;
import net.minecraft.client.Minecraft;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.event.RegisterClientCommandsEvent;
import net.neoforged.neoforge.client.gui.IConfigScreenFactory;
import net.neoforged.neoforge.common.NeoForge;

@Mod(Constants.MOD_ID)
public class SnapFpsNeoForge {
    public SnapFpsNeoForge(IEventBus modEventBus, ModContainer modContainer) {
        SnapFpsCommon.init();
        if (Services.PLATFORM.isClientEnvironment()) {
            ClientInit.init(modContainer);
        }
    }

    private static final class ClientInit {
        private static void init(ModContainer modContainer) {
            modContainer.registerExtensionPoint(
                    IConfigScreenFactory.class,
                    (mc, parent) -> new SnapFpsFallbackConfigScreen(parent));

            NeoForge.EVENT_BUS.addListener((RegisterClientCommandsEvent event) ->
                    event.getDispatcher().register(Commands.literal("snapfps")
                            .then(Commands.literal("hud")
                                    .executes(ctx -> {
                                        boolean on = SnapFpsClientActions.toggleHud();
                                        ctx.getSource().sendSuccess(() -> Component.translatable(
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
                                                ctx.getSource().sendSuccess(() -> Component.translatable(
                                                        "command.snapfps.preset_applied", id), false);
                                                return 1;
                                            })))
                            .then(Commands.literal("stats")
                                    .executes(ctx -> {
                                        ctx.getSource().sendSuccess(
                                                () -> Component.literal(SnapFpsClientActions.formatStatsLine()), false);
                                        return 1;
                                    }))
                            .then(Commands.literal("cleanup")
                                    .executes(ctx -> {
                                        SnapFpsClientActions.runCleanup();
                                        ctx.getSource().sendSuccess(
                                                () -> Component.translatable("command.snapfps.cleanup_done"), false);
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
