package com.snapfps.core;

/**
 * Holds detected companion optimization/rendering mods and computes safe delegation rules
 * so SnapFPS never conflicts or double-renders/double-culls alongside Sodium, Iris,
 * ImmediatelyFast, or EntityCulling.
 */
public final class ModCompatState {
    private static volatile ModCompatState current = new ModCompatState(
            false, false, false, false, false, false, false, false, false);

    public final boolean sodium;
    public final boolean iris;
    public final boolean immediatelyFast;
    public final boolean entityCulling;
    public final boolean moreCulling;
    public final boolean ferriteCore;
    public final boolean clothConfig;
    public final boolean yacl;
    public final boolean modMenu;

    public ModCompatState(
            boolean sodium,
            boolean iris,
            boolean immediatelyFast,
            boolean entityCulling,
            boolean moreCulling,
            boolean ferriteCore,
            boolean clothConfig,
            boolean yacl,
            boolean modMenu) {
        this.sodium = sodium;
        this.iris = iris;
        this.immediatelyFast = immediatelyFast;
        this.entityCulling = entityCulling;
        this.moreCulling = moreCulling;
        this.ferriteCore = ferriteCore;
        this.clothConfig = clothConfig;
        this.yacl = yacl;
        this.modMenu = modMenu;
    }

    public static ModCompatState get() {
        return current;
    }

    public static void set(ModCompatState state) {
        current = state != null ? state : current;
    }

    /**
     * When EntityCulling is installed and the Compatibility Guard is enabled,
     * yield raycast occlusion culling to EntityCulling to avoid duplicate raytracing.
     */
    public boolean shouldYieldOcclusionToEntityCulling(SnapFpsConfig cfg) {
        return cfg.enableModCompatibilityGuard && entityCulling;
    }

    /**
     * When Sodium is installed and the Compatibility Guard is enabled,
     * yield biome color chunk caching to Sodium's own chunk biome blending cache
     * while keeping SnapFPS light-lookup & render-dispatcher culling active.
     */
    public boolean shouldYieldBiomeCacheToSodium(SnapFpsConfig cfg) {
        return cfg.enableModCompatibilityGuard && sodium;
    }

    /**
     * When Iris shaders are active, keep shadow-pass safety (e.g. avoid aggressive
     * frustum culling when Iris is rendering shadow maps if needed, or yield BE frustum).
     */
    public boolean shouldUseConservativeFrustumForShaders(SnapFpsConfig cfg) {
        return cfg.enableModCompatibilityGuard && iris;
    }

    public String summaryLine() {
        StringBuilder sb = new StringBuilder();
        appendIf(sb, sodium, "Sodium");
        appendIf(sb, iris, "Iris");
        appendIf(sb, immediatelyFast, "ImmediatelyFast");
        appendIf(sb, entityCulling, "EntityCulling");
        appendIf(sb, moreCulling, "MoreCulling");
        appendIf(sb, ferriteCore, "FerriteCore");
        return sb.length() == 0 ? "None" : sb.toString();
    }

    private static void appendIf(StringBuilder sb, boolean flag, String name) {
        if (flag) {
            if (sb.length() > 0) sb.append(", ");
            sb.append(name);
        }
    }
}
