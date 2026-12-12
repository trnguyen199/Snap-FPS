# SnapFPS v2.0.0 Multiloader Test & Verification Report

## 1. Live Minecraft GameTests & Client Benchmark (Base Fabric `1.21.1`)
- **GameTests (`./gradlew runGametest --no-daemon`)**: **6/6 passed** in 1.914 s (`defaultBatch:0`).
  - Log archived at: [1.21.1-fabric-gametest.log](file:///e:/MinecraftProjects/mod13-snapfps/multiloader/test/1.21.1-fabric-gametest.log)
- **Automated Client Benchmark (`./gradlew runClientBenchmark --no-daemon`)**:
  - Normal Scene: Vanilla `388.7 FPS` vs SnapFPS Balanced `432.8 FPS` (`+44.1 FPS`, `+11.3%`)
  - Stress Scene: Vanilla `127.1 FPS` (`1% Low 64.3`) vs SnapFPS Balanced `356.5 FPS` (`1% Low 125.3`, `+180.6%`) vs SnapFPS Potato `395.2 FPS` (`1% Low 133.2`, `+211.0%`)
  - Results & showcase images archived at: [1.21.1-fabric-benchmark-results.txt](file:///e:/MinecraftProjects/mod13-snapfps/multiloader/test/1.21.1-fabric-benchmark-results.txt) and `screenshots/`

## 2. All 32 Release Jars Structural, Bytecode, Mixin & ServiceLoader Audit
Verified every `.jar` in `multiloader/releases/` (`32 / 32 PASSED`):
- Service descriptor `META-INF/services/com.snapfps.platform.services.IPlatformHelper` resolves to a compiled helper class inside the jar
- `snapfps.mixins.json` references only compiled mixin classes present inside the jar; SRG Forge jars (`1.16.5`, `1.20.1`, `1.20.2`, `1.20.4`) include `snapfps.mixins.refmap.json` + `MANIFEST.MF` `MixinConfigs`, Fabric jars have Intermediary bytecode-remapped targets, and NeoForge / Forge `1.20.6+` jars target Mojmap natively
- Mod metadata (`fabric.mod.json`, `META-INF/mods.toml`, `META-INF/neoforge.mods.toml`) has `2.0.0` version and zero unresolved `${...}` variables
- Classfile major version matches target Java requirement (`52`=Java 8, `61`=Java 17, `65`=Java 21, `69`=Java 25)
- Full audit table saved at: [release-matrix-verification.json](file:///e:/MinecraftProjects/mod13-snapfps/multiloader/test/release-matrix-verification.json)

## 3. Live JVM Runtime Engine Smoke Test Across Target JREs (`32 / 32 PASSED`)
Dynamically loaded each of the 32 `.jar` files via `URLClassLoader` on its target JRE (`1.8.0_512` for `1.16.5`, `17.0.21` for `1.20.1–1.20.4`, `21.0.7` for `1.20.6–1.21.11`, `25.0.3` for `26.1–26.1.2`) and verified:
- `FpsTracker` (`avgFps=60`, `low1%=60`)
- `SoundDeduplicatorEngine` (`dedup=3/10`)
- `ItemClusterLimiterEngine` (`itemCap=8/20`)
- `DynamicQualityEngine` (`dynScale=0.9`)
- Log archived at: [all-32-jars-jvm-runtime-smoke.log](file:///e:/MinecraftProjects/mod13-snapfps/multiloader/test/all-32-jars-jvm-runtime-smoke.log)

> **Scope Note:** Full Minecraft server GameTests + rendering Client Benchmark were executed on the base `1.21.1` Fabric build; all 32 exported multiloader jars were verified by clean per-target Gradle builds, automated bytecode/Mixin/ServiceLoader/refmap/metadata inspection, and live target-JRE `URLClassLoader` core-engine execution. Launch-client live smoke tests for Forge/NeoForge across all 13 MC versions were not individually opened in GUI.
