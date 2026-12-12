package com.snapfps.test;

import net.minecraftforge.event.RegisterGameTestsEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;

@Mod("snapfps_test")
public class SnapFpsNeoForgeTestMod {
    public SnapFpsNeoForgeTestMod() {
        FMLJavaModLoadingContext.get().getModEventBus().addListener(
                (RegisterGameTestsEvent event) -> event.register(SnapFpsGameTests.class));
    }
}
