package com.snapfps;

import com.snapfps.client.SnapFpsClientActions;
import com.snapfps.client.gui.SnapFpsFallbackConfigScreen;
import com.snapfps.platform.Services;
import net.minecraft.client.Minecraft;
import net.minecraft.util.text.StringTextComponent;
import net.minecraft.util.text.TranslationTextComponent;
import net.minecraftforge.client.event.ClientChatEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.ExtensionPoint;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.common.Mod;

import java.util.Locale;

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

            MinecraftForge.EVENT_BUS.addListener((ClientChatEvent event) -> {
                String msg = event.getMessage();
                if (msg == null) {
                    return;
                }
                String trimmed = msg.trim();
                if (!trimmed.equals("/snapfps") && !trimmed.startsWith("/snapfps ")) {
                    return;
                }
                event.setCanceled(true);
                Minecraft mc = Minecraft.getInstance();
                if (mc == null || mc.player == null) {
                    return;
                }
                String[] parts = trimmed.split("\\s+");
                String sub = parts.length > 1 ? parts[1].toLowerCase(Locale.ROOT) : "stats";
                if ("hud".equals(sub)) {
                    boolean on = SnapFpsClientActions.toggleHud();
                    mc.player.sendMessage(new TranslationTextComponent(
                            on ? "command.snapfps.hud_on" : "command.snapfps.hud_off"), mc.player.getUUID());
                } else if ("preset".equals(sub) && parts.length > 2) {
                    String id = SnapFpsClientActions.applyPreset(parts[2]);
                    mc.player.sendMessage(new TranslationTextComponent(
                            "command.snapfps.preset_applied", id), mc.player.getUUID());
                } else if ("cleanup".equals(sub)) {
                    SnapFpsClientActions.runCleanup();
                    mc.player.sendMessage(new TranslationTextComponent(
                            "command.snapfps.cleanup_done"), mc.player.getUUID());
                } else if ("config".equals(sub)) {
                    mc.tell(() -> mc.setScreen(new SnapFpsFallbackConfigScreen(mc.screen)));
                } else {
                    mc.player.sendMessage(new StringTextComponent(
                            SnapFpsClientActions.formatStatsLine()), mc.player.getUUID());
                }
            });
        }
    }
}
