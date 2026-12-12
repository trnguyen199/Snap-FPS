package com.snapfps.test;

import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.event.RegisterGameTestsEvent;

@Mod("snapfps_test")
public class SnapFpsNeoForgeTestMod {
    public SnapFpsNeoForgeTestMod(IEventBus modEventBus) {
        modEventBus.addListener((RegisterGameTestsEvent event) ->
                event.register(SnapFpsGameTests.class));
    }
}
