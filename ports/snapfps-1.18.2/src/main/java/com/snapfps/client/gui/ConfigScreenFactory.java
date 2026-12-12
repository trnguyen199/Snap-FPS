package com.snapfps.client.gui;

import com.snapfps.core.ModCompatState;
import net.minecraft.client.gui.screen.Screen;

/**
 * Selects Cloth Config UI when available, or SnapFPS's built-in dependency-free
 * fallback settings screen otherwise (supporting live Preset switching).
 */
public final class ConfigScreenFactory {
    private ConfigScreenFactory() {}

    public static Screen create(Screen parent) {
        if (ModCompatState.get().clothConfig) {
            return ClothConfigScreenBuilder.build(parent);
        }
        return new SnapFpsFallbackConfigScreen(parent);
    }
}
