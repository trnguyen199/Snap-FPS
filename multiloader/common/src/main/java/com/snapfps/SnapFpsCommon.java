package com.snapfps;

import com.snapfps.core.ModCompatState;
import com.snapfps.core.SnapFpsConfig;
import com.snapfps.platform.Services;
import com.snapfps.platform.services.IPlatformHelper;

public final class SnapFpsCommon {
    private SnapFpsCommon() {}

    public static void init() {
        SnapFpsConfig.init(Services.PLATFORM.getConfigDirectory());
        Constants.LOG.info("Initializing {} v{} on {} (preset: {})",
                Constants.MOD_NAME,
                Constants.MOD_VERSION,
                Services.PLATFORM.getPlatformName(),
                SnapFpsConfig.get().preset.id());

        ModCompatState state = detectCompat();
        ModCompatState.set(state);
        if (Services.PLATFORM.isClientEnvironment()) {
            Constants.LOG.info("SnapFPS Compatibility Guard detected mods: {}", state.summaryLine());
        }
    }

    public static ModCompatState detectCompat() {
        IPlatformHelper p = Services.PLATFORM;
        boolean sodium = p.isModLoaded("sodium") || p.isModLoaded("embeddium") || p.isModLoaded("rubidium");
        boolean iris = p.isModLoaded("iris") || p.isModLoaded("oculus");
        boolean immFast = p.isModLoaded("immediatelyfast");
        boolean entCull = p.isModLoaded("entityculling");
        boolean moreCull = p.isModLoaded("moreculling");
        boolean ferrite = p.isModLoaded("ferritecore");
        boolean cloth = p.isModLoaded("cloth-config") || p.isModLoaded("cloth_config");
        boolean yacl = p.isModLoaded("yet_another_config_lib_v3");
        boolean modMenu = p.isModLoaded("modmenu");
        return new ModCompatState(sodium, iris, immFast, entCull, moreCull, ferrite, cloth, yacl, modMenu);
    }
}
