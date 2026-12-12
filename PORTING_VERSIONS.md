# Hướng dẫn Thêm & Port Nhiều Phiên Bản Minecraft (Multi-Version Guide)

SnapFPS được thiết kế tách biệt rõ ràng để bạn có thể nhân bản sang nhiều phiên bản Minecraft (1.16.5, 1.18.2, 1.19.2, 1.20.1, 1.20.4, 1.21.1, 1.21.4+) với công sức tối thiểu:

## 1. Kiến trúc 3 tầng

1. **`com.snapfps.core.*` (100% Pure Java — KHÔNG sửa khi đổi phiên bản!)**
   - `SnapFpsConfig`, `SnapFpsPreset`, `ModCompatState`, `SnapFpsStats`, `SnapFpsRuntime`
   - `FpsTracker`, `ParticleBudgetEngine`, `SoundDeduplicatorEngine`
   - `CullingMath`, `BiomeColorCacheEngine`, `LightLookupCacheEngine`, `MemoryCleanupEngine`
   - **Chiếm ~70% logic mod, copy nguyên xi cho mọi phiên bản Fabric/Forge/NeoForge.**

2. **`com.snapfps.bridge.*` (Lớp chuyển đổi phiên bản duy nhất)**
   - `McVersionBridge.java`: nơi duy nhất chứa các block/entity/particle class mới theo từng bản MC.
   - `RaycastOcclusionChecker.java` & `ClientRenderState.java`.

3. **`com.snapfps.mixin.*` & `com.snapfps.client.gui.*`**
   - Các Mixin nhỏ, mỗi file phụ trách đúng 1 hook.

---

## 2. Cách tạo nhánh / thư mục cho phiên bản mới

Bạn có sẵn các mẫu `gradle.properties` trong thư mục `versions/` (`1.16.5`, `1.19.2`, `1.20.1`, `1.21.1`).
Có thể chạy nhanh:
```powershell
.\scripts\switch-version.ps1 -Version 1.20.1
```
Hoặc copy cả thư mục dự án sang `mod13-snapfps-1.20.1` rồi thay `gradle.properties` bằng `versions/1.20.1.properties`.

---

## 3. Bảng điểm khác biệt nhỏ giữa các bản Minecraft

| Điểm khác biệt | 1.21.1 (Mặc định) | 1.20.1 / 1.20.4 | 1.19.2 | 1.16.5 |
| :--- | :--- | :--- | :--- | :--- |
| **Java (`snapfps.mixins.json`)** | `JAVA_21` | `JAVA_17` | `JAVA_17` | `JAVA_8` (đổi `switch` / `record` nếu có) |
| **`TrialSpawnerBlockEntity`** | Có trong 1.21+ | Xóa dòng check `TrialSpawnerBlockEntity` trong `McVersionBridge` | Xóa dòng check | Xóa dòng check |
| **`ParticleTypes.CHERRY_LEAVES` / `ENTITY_EFFECT`** | Có | `CHERRY_LEAVES` có từ 1.20 | Bỏ `CHERRY_LEAVES` | Bỏ `CHERRY_LEAVES`, `SMALL_FLAME`, `GLOW`, `ELECTRIC_SPARK` |
| **`SignBlockEntityRenderer.renderText`** | Có (1.20+) | Có | `render` trực tiếp text trong `SignBlockEntityRenderer` | `render` trực tiếp text trong `SignBlockEntityRenderer` |
| **`EntityRenderer.renderLabelIfPresent`** | Tham số cuối `float tickDelta` (1.20.5+) | Không có `float tickDelta` ở cuối (`int light`) | Không có `float tickDelta` | Không có `float tickDelta` (`MatrixStack, VertexConsumerProvider, int`) |
| **`MinecraftClient.joinWorld`** | `(ClientWorld, DownloadingTerrainScreen$WorldEntryReason)` | `(ClientWorld)` | `(ClientWorld)` | `(ClientWorld)` |
| **`MinecraftClient.disconnect`** | `(Screen, boolean)` | `(Screen)` | `(Screen)` | `(Screen)` |
| **`ClientChunkManager.unload`** | `(ChunkPos)` | `(int chunkX, int chunkZ)` | `(int chunkX, int chunkZ)` | `(int chunkX, int chunkZ)` |
| **`LivingEntityRenderer.getAnimationProgress`** | `LivingEntityAnimMixin` + `getAnimationProgress` | Giống 1.21.1 | Giống 1.21.1 | `LivingEntity.limbDistance` / `updateLimbs` khác tên (`method_29242`) |
| **Lên 1.21.2 – 1.21.4** | `state.isOpaqueFullCube(world, pos)` | — | — | Đổi thành `state.isOpaqueFullCube()` và `EntityRenderState` cho `EntityRenderer` |
