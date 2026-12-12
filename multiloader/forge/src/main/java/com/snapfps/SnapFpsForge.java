package com.snapfps;

import com.mojang.brigadier.arguments.StringArgumentType;
import com.snapfps.client.SnapFpsClientActions;
import com.snapfps.client.gui.SnapFpsFallbackConfigScreen;
import com.snapfps.platform.Services;
import net.minecraft.client.Minecraft;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraftforge.client.ConfigScreenHandler;
import net.minecraftforge.client.event.RegisterClientCommandsEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.common.Mod;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.function.Consumer;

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
                    ConfigScreenHandler.ConfigScreenFactory.class,
                    () -> new ConfigScreenHandler.ConfigScreenFactory(
                            (mc, parent) -> new SnapFpsFallbackConfigScreen(parent)));

            Consumer<RegisterClientCommandsEvent> listener = event ->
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
                                    })));

            registerClientCommandListener(listener);
        }

        private static void registerClientCommandListener(Consumer<RegisterClientCommandsEvent> listener) {
            try {
                // Forge 58+ (EventBus 7): RegisterClientCommandsEvent.BUS.addListener(Consumer)
                Field busField = RegisterClientCommandsEvent.class.getField("BUS");
                Object bus = busField.get(null);
                Method addListener = bus.getClass().getMethod("addListener", Consumer.class);
                addListener.invoke(bus, listener);
                return;
            } catch (NoSuchFieldException ignored) {
                // Fall back to legacy MinecraftForge.EVENT_BUS
            } catch (Throwable t) {
                Constants.LOG.warn("Failed to register client commands via EventBus 7 BUS field", t);
            }
            try {
                Field eventBusField = MinecraftForge.class.getField("EVENT_BUS");
                Object eventBus = eventBusField.get(null);
                Method addListener = eventBus.getClass().getMethod("addListener", Consumer.class);
                addListener.invoke(eventBus, listener);
            } catch (Throwable t) {
                Constants.LOG.warn("Failed to register SnapFPS Forge client commands", t);
            }
        }
    }
}
