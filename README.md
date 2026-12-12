# SnapFPS

[![Minecraft](https://img.shields.io/badge/Minecraft-1.21.1-4caf50?logo=minecraft&logoColor=white)](https://www.minecraft.net/)
[![Mod Loader](https://img.shields.io/badge/Mod%20Loader-Fabric-dbd0b4?logo=fabric&logoColor=black)](https://fabricmc.net/)
[![License: MIT](https://img.shields.io/badge/License-MIT-blue.svg)](LICENSE)
[![CurseForge Downloads](https://img.shields.io/curseforge/dt/%5BCURSEFORGE_SLUG%5D?logo=curseforge&label=CurseForge%20downloads)](https://www.curseforge.com/minecraft/mc-mods/%5BCURSEFORGE_SLUG%5D)
[![Discord](https://img.shields.io/badge/Discord-Join%20the%20community-5865F2?logo=discord&logoColor=white)](https://discord.gg/REPLACE_WITH_INVITE)

Before publishing, replace `[CURSEFORGE_SLUG]` in the CurseForge badge/link and `REPLACE_WITH_INVITE` with your Discord server invite.

**SnapFPS** is a safety-focused, client-side performance mod for Fabric. It combines smart visibility culling, adaptive particle and sound controls, and lightweight cache optimizations to help reduce rendering work and frame-time spikes while keeping important gameplay elements visible.

Highlights include Safe, Balanced, and Potato PC presets; a configurable FPS HUD with 1% low and frame-time readings; and compatibility checks for popular rendering and optimization mods.

## Showcase

Replace or add images and GIFs in `showcase/` as your showcase evolves.

| In-game HUD | Vanilla vs. SnapFPS |
| --- | --- |
| ![SnapFPS in-game HUD](showcase/01_snapfps_normal_world_hud.png) | ![Vanilla vs. SnapFPS comparison](showcase/02_vanilla_vs_snapfps_comparison.png) |

<!-- Add a GIF showcase here, for example: ![SnapFPS showcase](showcase/showcase.gif) -->

## Installation

1. Install **Minecraft 1.21.1** and **Fabric Loader 0.16.0 or newer**.
2. Install **Fabric API** for Minecraft 1.21.1 (required).
3. Put the SnapFPS JAR in your Minecraft `mods` folder.
4. Launch the game with the Fabric profile.

**Optional:** Install **Mod Menu** and **Cloth Config API** for the integrated configuration screen. SnapFPS also provides a built-in fallback configuration screen.

SnapFPS targets **Java 21**. It is designed primarily for client performance; the mod metadata also allows it to load in shared client/server mod installations.

## Build from source

Requirements: JDK 21.

```bash
./gradlew build
```

On Windows, run `gradlew.bat build`. The distributable JAR is written to `build/libs/`.

## Configuration and commands

Use the in-game configuration screen or the `/snapfps` commands:

- `/snapfps hud` — toggle the FPS HUD.
- `/snapfps preset <safe|balanced|potato>` — select an optimization preset.
- `/snapfps stats` — view runtime optimization statistics.
- `/snapfps cleanup` — clear SnapFPS caches and buffers.
- `/snapfps config` — open configuration.

## Compatibility and support

SnapFPS includes a compatibility guard for overlapping features in popular mods such as Sodium, Iris, EntityCulling, ImmediatelyFast, MoreCulling, and FerriteCore. See [COMPATIBILITY.md](COMPATIBILITY.md) for additional notes.

To report a bug, [open a bug report](https://github.com/trnguyen199/Snap-FPS/issues/new?template=bug_report.yml). For feature ideas, [open a feature request](https://github.com/trnguyen199/Snap-FPS/issues/new?template=feature_request.yml).

## License

SnapFPS is distributed under the [MIT License](LICENSE).

## Release publishing setup

The GitHub Actions release workflow publishes tagged builds to GitHub Releases and CurseForge. Add the CurseForge API token as the repository secret `CURSEFORGE_TOKEN` and the numeric CurseForge project ID as the repository variable `CURSEFORGE_PROJECT_ID`.
