package com.snapfps;

import net.fabricmc.api.ModInitializer;

public class SnapFpsFabric implements ModInitializer {
    @Override
    public void onInitialize() {
        SnapFpsCommon.init();
    }
}
