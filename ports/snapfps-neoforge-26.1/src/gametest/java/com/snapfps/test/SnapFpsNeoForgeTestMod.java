package com.snapfps.test;

import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.FunctionGameTestInstance;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.TestData;
import net.minecraft.gametest.framework.TestEnvironmentDefinition;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.event.RegisterGameTestsEvent;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Consumer;

@Mod("snapfps_test")
public class SnapFpsNeoForgeTestMod {
    private static final String NAMESPACE = "snapfps";
    private static final Map<String, Consumer<GameTestHelper>> TESTS = new LinkedHashMap<>();

    static {
        TESTS.put("test_presets_and_json_round_trip", SnapFpsGameTests::testPresetsAndJsonRoundTrip);
        TESTS.put("test_adaptive_particle_limiter", SnapFpsGameTests::testAdaptiveParticleLimiterAndPriorityBypass);
        TESTS.put("test_sound_dedup_and_cleanup", SnapFpsGameTests::testSoundDeduplicatorAndMemoryCleanup);
        TESTS.put("test_raycast_occlusion", SnapFpsGameTests::testRaycastOcclusionAndSafetyExceptions);
        TESTS.put("test_anim_throttle_and_compat", SnapFpsGameTests::testAnimationThrottleAndModCompatGuard);
    }

    public static final DeferredRegister<Consumer<GameTestHelper>> TEST_FUNCTIONS =
            DeferredRegister.create(Registries.TEST_FUNCTION, NAMESPACE);

    public SnapFpsNeoForgeTestMod(IEventBus modEventBus) {
        TESTS.forEach((name, fn) -> TEST_FUNCTIONS.register(name, () -> fn));
        TEST_FUNCTIONS.register(modEventBus);

        modEventBus.addListener((RegisterGameTestsEvent event) -> {
            Holder<TestEnvironmentDefinition<?>> env = event.registerEnvironment(
                    Identifier.fromNamespaceAndPath(NAMESPACE, "default"));
            for (String name : TESTS.keySet()) {
                Identifier id = Identifier.fromNamespaceAndPath(NAMESPACE, name);
                TestData<Holder<TestEnvironmentDefinition<?>>> data = new TestData<>(
                        env,
                        Identifier.fromNamespaceAndPath(NAMESPACE, "empty"),
                        100,
                        0,
                        true);
                event.registerTest(id, new FunctionGameTestInstance(
                        ResourceKey.create(Registries.TEST_FUNCTION, id), data));
            }
        });
    }
}
