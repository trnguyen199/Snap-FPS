package com.snapfps.core;

/**
 * Built-in optimization presets for SnapFPS.
 * Pure Java — zero Minecraft or loader dependencies for easy multi-version porting.
 */
public enum SnapFpsPreset {
    SAFE("safe"),
    BALANCED("balanced"),
    POTATO("potato");

    private final String id;

    SnapFpsPreset(String id) {
        this.id = id;
    }

    public String id() {
        return id;
    }

    public static SnapFpsPreset fromId(String id) {
        if (id == null) {
            return BALANCED;
        }
        for (SnapFpsPreset preset : values()) {
            if (preset.id.equalsIgnoreCase(id.trim())) {
                return preset;
            }
        }
        return BALANCED;
    }
}
