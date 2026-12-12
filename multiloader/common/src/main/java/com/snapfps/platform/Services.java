package com.snapfps.platform;

import com.snapfps.Constants;
import com.snapfps.platform.services.IPlatformHelper;

import java.util.Iterator;
import java.util.ServiceLoader;

public final class Services {
    public static final IPlatformHelper PLATFORM = load(IPlatformHelper.class);

    private Services() {}

    public static <T> T load(Class<T> clazz) {
        Iterator<T> it = ServiceLoader.load(clazz, clazz.getClassLoader()).iterator();
        if (!it.hasNext()) {
            throw new NullPointerException("Failed to load service for " + clazz.getName());
        }
        final T loadedService = it.next();
        Constants.LOG.debug("Loaded {} for service {}", loadedService, clazz);
        return loadedService;
    }
}
