# SnapFPS v2.0.0 — MultiLoader Project

Kiến trúc đa nền tảng theo chuẩn `my-multiloader-mod-template` với mã nguồn lõi v2 dùng chung trong `common/` (`Services.PLATFORM` qua `ServiceLoader`) và các module loader `fabric/`, `forge/`, `neoforge/`.

## Cấu trúc thư mục
- `common/`: Toàn bộ engine tối ưu thuần Java v2 (`core/`), `Services`, `IPlatformHelper`, tài nguyên `assets/snapfps/` và Mojmap adapters theo từng era Minecraft (`common/adapters/`).
- `fabric/`: Entrypoint & `FabricPlatformHelper` (`ServiceLoader`), `fabric.mod.json`.
- `forge/`: Entrypoint & `ForgePlatformHelper` (`ServiceLoader`), `META-INF/mods.toml`.
- `neoforge/`: Entrypoint & `NeoForgePlatformHelper` (`ServiceLoader`), `META-INF/neoforge.mods.toml`.
- `releases/`: Chứa toàn bộ file `.jar` phát hành theo định dạng `snapfps-<loader>-<version>-2.0.0.jar`.
- `test/`: Kết quả test GameTest / Client Benchmark và ảnh chụp kiểm thử.
