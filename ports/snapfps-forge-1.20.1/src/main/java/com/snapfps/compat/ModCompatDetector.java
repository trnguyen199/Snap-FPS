package com.snapfps.compat;

import com.snapfps.SnapFpsMod;
import com.snapfps.core.ModCompatState;
import net.minecraftforge.fml.ModList;

/**
 * Detects installed rendering/culling/config mods at startup on Forge 1.20.1 (including
 * Embeddium/Sodium/Rubidium and Oculus/Iris) so SnapFPS yields overlapping features automatically.
 */
public final class ModCompatDetector {
    private ModCompatDetector() {}

    public static ModCompatState detectAndLog() {
        ModList mods = ModList.get();
        boolean sodiumOrEmbeddium = mods.isLoaded("sodium")
                || mods.isLoaded("embeddium")
                || mods.isLoaded("rubidium");
        boolean irisOrOculus = mods.isLoaded("iris") || mods.isLoaded("oculus");
        ModCompatState state = new ModCompatState(
                sodiumOrEmbeddium,
                irisOrOculus,
                mods.isLoaded("immediatelyfast"),
                mods.isLoaded("entityculling"),
                mods.isLoaded("moreculling"),
                mods.isLoaded("ferritecore"),
                mods.isLoaded("cloth_config"),
                mods.isLoaded("yet_another_config_lib_v3"),
                false
        );
        ModCompatState.set(state);
        SnapFpsMod.LOGGER.info("SnapFPS Compatibility Guard detected mods: {}", state.summaryLine());
        if (state.entityCulling) {
            SnapFpsMod.LOGGER.info("SnapFPS detected EntityCulling -> yielding raycast occlusion culling.");
        }
        if (state.sodium) {
            SnapFpsMod.LOGGER.info("SnapFPS detected Sodium/Embeddium -> yielding biome color cache.");
        }
        if (state.iris) {
            SnapFpsMod.LOGGER.info("SnapFPS detected Iris/Oculus -> using conservative frustum mode.");
        }
        return state;
    }
}
