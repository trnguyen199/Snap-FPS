package com.snapfps;

import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.builder.RequiredArgumentBuilder;
import com.snapfps.client.SnapFpsClientActions;
import com.snapfps.client.gui.SnapFpsFallbackConfigScreen;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.command.v2.FabricClientCommandSource;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;

public class SnapFpsFabricClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        ClientCommandRegistrationCallback.EVENT.register((dispatcher, registryAccess) ->
                dispatcher.register(LiteralArgumentBuilder.<FabricClientCommandSource>literal("snapfps")
                        .then(LiteralArgumentBuilder.<FabricClientCommandSource>literal("hud")
                                .executes(ctx -> {
                                    boolean on = SnapFpsClientActions.toggleHud();
                                    ctx.getSource().sendFeedback(Component.translatable(
                                            on ? "command.snapfps.hud_on" : "command.snapfps.hud_off"));
                                    return 1;
                                }))
                        .then(LiteralArgumentBuilder.<FabricClientCommandSource>literal("preset")
                                .then(RequiredArgumentBuilder.<FabricClientCommandSource, String>argument("name", StringArgumentType.word())
                                        .suggests((ctx, builder) -> {
                                            builder.suggest("safe");
                                            builder.suggest("balanced");
                                            builder.suggest("potato");
                                            return builder.buildFuture();
                                        })
                                        .executes(ctx -> {
                                            String id = SnapFpsClientActions.applyPreset(
                                                    StringArgumentType.getString(ctx, "name"));
                                            ctx.getSource().sendFeedback(Component.translatable(
                                                    "command.snapfps.preset_applied", id));
                                            return 1;
                                        })))
                        .then(LiteralArgumentBuilder.<FabricClientCommandSource>literal("stats")
                                .executes(ctx -> {
                                    ctx.getSource().sendFeedback(Component.literal(SnapFpsClientActions.formatStatsLine()));
                                    return 1;
                                }))
                        .then(LiteralArgumentBuilder.<FabricClientCommandSource>literal("cleanup")
                                .executes(ctx -> {
                                    SnapFpsClientActions.runCleanup();
                                    ctx.getSource().sendFeedback(Component.translatable("command.snapfps.cleanup_done"));
                                    return 1;
                                }))
                        .then(LiteralArgumentBuilder.<FabricClientCommandSource>literal("config")
                                .executes(ctx -> {
                                    Minecraft mc = Minecraft.getInstance();
                                    mc.execute(() -> mc.setScreen(new SnapFpsFallbackConfigScreen(mc.screen)));
                                    return 1;
                                }))));
    }
}
