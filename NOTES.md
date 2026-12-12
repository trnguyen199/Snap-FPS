# SnapFPS — Mod Tối Ưu FPS Thông Minh (Fabric 1.21.1)

SnapFPS tích hợp đầy đủ 5 nhóm module tối ưu hiệu năng Client-side an toàn, không làm tàng hình quái/block quan trọng và tự động nhường quyền khi dùng chung Sodium / Iris / EntityCulling.

---

## 1. Tổng hợp 5 Module đã triển khai

### Module 1: Tối Ưu Render & Culling
- **Frustum & Distance Culling thông minh cho BlockEntity & Entity tĩnh**:
  - Ẩn `BlockEntity` tĩnh (rương, biển báo, đầu lâu, banner, v.v.) và Entity trang trí tĩnh (khung vật phẩm, giá giáp, tranh) khi ngoài Frustum camera hoặc vượt quá khoảng cách (mặc định `48` blocks).
  - **Whitelist an toàn**: Không bao giờ ẩn `Beacon` (tia sáng), `End Portal`, `End Gateway`, `Conduit`, `Enchanting Table`, `Spawner`, hoặc bất kỳ BlockEntity phát sáng mạnh (`luminance >= 8`).
- **Raycast Occlusion Culling nhẹ (Zero-Allocation DDA)**:
  - Dùng `ThreadLocal<BlockPos.Mutable>` bắn tia kiểm tra từ mắt người chơi tới BlockEntity / Entity nhỏ (`ItemEntity`, mũi tên/projectile, thuyền, xe mỏ, XP orb) với cache 2 tick.
  - Chỉ ẩn khi bị che bởi ít nhất **2 lớp block đặc (`isOpaqueFullCube`)**.
  - **Ngoại lệ an toàn**: Tự động hủy culling nếu tia nhìn đi qua **kính, nước/chất lỏng, lá cây, hàng rào/tường**, và **không bao giờ** ẩn quái vật (`Hostile Mob` / `SpawnGroup.MONSTER`) trong bán kính `16` blocks.
- **Giảm tần suất Animation ở xa & ngoài góc nhìn**:
  - Thực thể ở xa (`32–64` blocks) hoặc ngoài góc nhìn chính diện giảm nhịp cập nhật `updateLimbs` & `getAnimationProgress` từ 20Hz xuống 5–10Hz, trong khi vị trí di chuyển (`x, y, z, yaw`) giữ nguyên 100%.

### Module 2: Kiểm Soát Hạt & Âm Thanh Thích Ứng
- **Adaptive Particle Limiter**:
  - `FpsTracker` đo FPS trung bình 1 giây gần nhất theo từng frame.
  - Khi `FPS >= ngưỡng mục tiêu` (mặc định 60): giữ 100% hạt.
  - Khi `FPS < ngưỡng`: giảm tỷ lệ sinh hạt khói, lửa, nước văng, mưa, tro xuống `30%–50%` và giới hạn tổng hạt hoạt động tối đa (`1500–2000` thay vì `16384`).
  - **Luôn giữ lại**: Hạt `CRIT`, `ENCHANTED_HIT`, `EFFECT`, `ENTITY_EFFECT`, `END_ROD`, `GLOW`, `HEART`, `TOTEM_OF_UNDYING`...
- **Duplicate Sound Deduplicator**:
  - Giới hạn tối đa `2–4` âm thanh cùng ID phát đồng thời trong bán kính gần trong cùng 1 tick (chống rè tiếng & tụt FPS ở máy farm quái). Không bao giờ chặn âm thanh UI hoặc nhạc nền.

### Module 3: Tối Ưu Vòng Lặp & Toán Học Vanilla
- **Biome Color & Light Lookup Cache**: Cache nguyên thủy lock-free (`BiomeColorCacheEngine`, `LightLookupCacheEngine`) không tạo rác Heap, tự hủy theo TTL ngắn và theo chunk unload.
- **Skip Va Chạm Đẩy Nhau (Client Push Skip)**: Bỏ qua `LivingEntity#tickCramming` và `Entity#pushAwayFrom` ở phía Client cho entity đứng yên hoặc ở xa người chơi.
- **Sign & Nametag Text Culling**: Ẩn chữ trên biển báo (thường & treo) và bảng tên `Nametag` khi đứng xa hơn `24–32` blocks.

### Module 4: Quản Lý Bộ Nhớ & Dọn Dẹp Cache
- Tự động xóa cache tạm, particle buffer, audio deduplicator khi **chuyển chiều không gian (Nether/End)**, **thoát World nhanh**, hoặc **Chunk Unload**.
- Không cấp phát `new BlockPos()` trong các vòng lặp raycast/cache.

### Module 5: Cấu Hình Động & Tương Thích
- Lưu cấu hình tại `config/snapfps.json`, chỉnh trực tiếp trong game qua **ModMenu + Cloth Config** (hoặc màn hình tích hợp sẵn không cần phụ thuộc).
- **3 Preset có sẵn**: `Safe`, `Balanced`, `Potato PC` — đổi nhanh qua GUI hoặc lệnh `/snapfps preset <safe|balanced|potato>`.
- Lệnh hỗ trợ trong game: `/snapfps stats`, `/snapfps cleanup`, `/snapfps config`.
- **Mod Compatibility Guard**: Tự phát hiện `sodium`, `iris`, `immediatelyfast`, `entityculling`, `moreculling`, `ferritecore` và tự nhường phần trùng lặp.
