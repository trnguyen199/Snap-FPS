package com.snapfps.compat;

import com.terraformersmc.modmenu.api.ConfigScreenFactory;
import com.terraformersmc.modmenu.api.ModMenuApi;

/**
 * Integrates SnapFPS settings screen into ModMenu.
 */
public class SnapFpsModMenuIntegration implements ModMenuApi {
    @Override
    public ConfigScreenFactory<?> getModConfigScreenFactory() {
        return com.snapfps.client.gui.ConfigScreenFactory::create;
    }
}
