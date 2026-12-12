# Changelog

All notable changes to SnapFPS are documented in this file.

The format is based on [Keep a Changelog](https://keepachangelog.com/en/1.1.0/),
and this project adheres to [Semantic Versioning](https://semver.org/spec/v2.0.0.html).

## [Unreleased]

### Added
- Add upcoming changes here.

## [2.0.0] - 2026-12-12

### Added
- Add smart frustum and cached raycast occlusion culling with safety checks.
- Add adaptive particle limiting, duplicate sound control, and distant animation/render reductions.
- Add Safe, Balanced, and Potato PC presets, plus dynamic quality scaling.
- Add an FPS HUD with 1% low and frame-time readings, optimization statistics, and configuration commands.
- Add biome color and light lookup caches, cache cleanup, and a mod compatibility guard.

### Changed
- Rework core FPS, sound deduplication, and item-cluster tracking to use fixed primitive buffers.
