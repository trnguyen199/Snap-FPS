package com.snapfps.compat;

import com.snapfps.SnapFpsMod;
import com.snapfps.core.ModCompatState;
import net.fabricmc.loader.api.FabricLoader;

/**
 * Detects installed rendering/culling/config mods at startup so SnapFPS yields
 * overlapping features automatically and never conflicts or crashes.
 */
public final class ModCompatDetector {
    private ModCompatDetector() {}

    public static ModCompatState detectAndLog() {
        FabricLoader loader = FabricLoader.getInstance();
        ModCompatState state = new ModCompatState(
                loader.isModLoaded("sodium"),
                loader.isModLoaded("iris"),
                loader.isModLoaded("immediatelyfast"),
                loader.isModLoaded("entityculling"),
                loader.isModLoaded("moreculling"),
                loader.isModLoaded("ferritecore"),
                loader.isModLoaded("cloth-config") || loader.isModLoaded("cloth-config2"),
                loader.isModLoaded("yet_another_config_lib_v3"),
                loader.isModLoaded("modmenu")
        );
        ModCompatState.set(state);
        SnapFpsMod.LOGGER.info("SnapFPS Compatibility Guard detected mods: {}", state.summaryLine());
        if (state.entityCulling) {
            SnapFpsMod.LOGGER.info("SnapFPS detected EntityCulling -> yielding raycast occlusion culling to EntityCulling.");
        }
        if (state.sodium) {
            SnapFpsMod.LOGGER.info("SnapFPS detected Sodium -> yielding biome color cache to Sodium chunk meshing.");
        }
        if (state.iris) {
            SnapFpsMod.LOGGER.info("SnapFPS detected Iris -> using conservative frustum mode for shader compatibility.");
        }
        return state;
    }
}
