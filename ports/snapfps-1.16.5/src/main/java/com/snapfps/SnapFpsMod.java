package com.snapfps;

import com.snapfps.core.SnapFpsConfig;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.loader.api.FabricLoader;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

/**
 * Common entrypoint for SnapFPS. Loads config early and works safely on both
 * dedicated servers (without crashing on client-only classes) and clients.
 */
public class SnapFpsMod implements ModInitializer {
    public static final String MOD_ID = "snapfps";
    public static final Logger LOGGER = LogManager.getLogger("SnapFPS");

    @Override
    public void onInitialize() {
        SnapFpsConfig.init(FabricLoader.getInstance().getConfigDir());
        LOGGER.info("SnapFPS initialized (preset: {}).", SnapFpsConfig.get().preset.id());
    }
}
