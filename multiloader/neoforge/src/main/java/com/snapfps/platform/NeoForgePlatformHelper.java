package com.snapfps.platform;

import com.snapfps.platform.services.IPlatformHelper;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.ModList;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.fml.loading.FMLLoader;
import net.neoforged.fml.loading.FMLPaths;

import java.lang.reflect.Method;
import java.nio.file.Path;

public class NeoForgePlatformHelper implements IPlatformHelper {

    @Override
    public String getPlatformName() {
        return "NeoForge";
    }

    @Override
    public boolean isModLoaded(String modId) {
        return ModList.get().isLoaded(modId);
    }

    @Override
    public boolean isDevelopmentEnvironment() {
        try {
            Method m = FMLEnvironment.class.getMethod("isProduction");
            return !((Boolean) m.invoke(null));
        } catch (Throwable ignored) {
            try {
                Method m2 = FMLLoader.class.getMethod("isProduction");
                if (java.lang.reflect.Modifier.isStatic(m2.getModifiers())) {
                    return !((Boolean) m2.invoke(null));
                }
            } catch (Throwable ignored2) {
            }
            return false;
        }
    }

    @Override
    public Path getConfigDirectory() {
        return FMLPaths.CONFIGDIR.get();
    }

    @Override
    public boolean isClientEnvironment() {
        try {
            return (Dist) FMLEnvironment.class.getMethod("getDist").invoke(null) == Dist.CLIENT;
        } catch (Throwable ignored) {
            try {
                return (Dist) FMLEnvironment.class.getField("dist").get(null) == Dist.CLIENT;
            } catch (Throwable ignored2) {
                return true;
            }
        }
    }
}
