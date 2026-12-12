# SnapFPS — Ghi chú Phiên bản Java, Client & Server

## 1. Bảng tương thích Java theo từng phiên bản Minecraft

| Phiên bản Minecraft | File `.jar` | Yêu cầu Java tối thiểu | Có chạy được trên Java cao hơn? | Khuyên dùng |
| :--- | :--- | :---: | :--- | :---: |
| **1.16.5** | `snapfps-1.16.5-1.0.0.jar` | **Java 8+** (`>= 8`) | Có (Java 8 / 11 / 17 tùy modpack đi kèm) | **Java 8** *(chuẩn 1.16.5)* |
| **1.18.2** | `snapfps-1.18.2-1.0.0.jar` | **Java 17+** (`>= 17`) | Có (Java 17 / Java 21) | **Java 17** |
| **1.19.2** | `snapfps-1.19.2-1.0.0.jar` | **Java 17+** (`>= 17`) | Có (Java 17 / Java 21) | **Java 17** |
| **1.20.1** *(Fabric)* | `snapfps-1.20.1-1.0.0.jar` | **Java 17+** (`>= 17`) | Có (Java 17 / Java 21) | **Java 17** |
| **1.20.1** *(Forge)* | `snapfps-forge-1.20.1-1.0.0.jar` | **Java 17+** (`>= 17`) | Có (Java 17 / Java 21) | **Java 17** *(Forge `47.x`, `>= 47`)* |
| **1.21 / 1.21.1** *(Fabric)* | `snapfps-1.21.1-1.0.0.jar` | **Java 21+** (`>= 21`) | Có (Java 21+) | **Java 21** *(dùng chung cho cả 1.21 & 1.21.1)* |
| **1.21 / 1.21.1** *(NeoForge)* | `snapfps-neoforge-1.21.1-1.0.0.jar` | **Java 21+** (`>= 21`) | Có (Java 21+) | **Java 21** *(NeoForge `[21.0,21.2)`, dùng chung cả 1.21 & 1.21.1)* |
| **1.21.4** | `snapfps-1.21.4-1.0.0.jar` | **Java 21+** (`>= 21`) | Có (Java 21+) | **Java 21** |
| **26.1 / 26.1.1 / 26.1.2** *(NeoForge)* | `snapfps-neoforge-26.1-1.0.0.jar` | **Java 25+** (`>= 25`) | Có (Java 25+) | **Java 25** *(NeoForge `[26.1.0,26.2)`, dùng chung cả `26.1`, `26.1.1` & `26.1.2`)* |

> **Lưu ý hạ cấp Java:**
> - Không dùng được Java 8 / Java 11 cho `1.18.2`, `1.19.2`, `1.20.1` (bắt buộc từ Java 17).
> - Không dùng được Java 17 cho `1.21.1`, `1.21.4` (bắt buộc từ Java 21).
> - Không dùng được Java 21 cho `26.1 / 26.1.1 / 26.1.2` (bắt buộc từ **Java 25** trở lên).

---

## 2. Hỗ trợ Client và Server

| Môi trường | Trạng thái | Ghi chú chi tiết |
| :--- | :---: | :--- |
| **Client (Máy người chơi)** | **Hoạt động 100% tính năng** | - Chạy độc lập hoàn toàn trên Client, **không cần Server cài mod**.<br>- Dùng được khi chơi Singleplayer, LAN, hoặc vào Server Vanilla/Paper/Fabric bất kỳ.<br>- Bao gồm đầy đủ: Culling (Frustum/Distance/Raycast), giảm Animation xa, Adaptive Particle Limiter, Sound Deduplicator, Biome/Light Cache, Client Push Skip, ẩn chữ Sign/Nametag xa, dọn cache khi đổi thế giới/thoát World, HUD FPS góc phải trên, Config GUI & lệnh `/snapfps`. |
| **Dedicated Server (Máy chủ)** | **An toàn nếu cài chung, không tác động TPS** | - `fabric.mod.json` khai báo `"environment": "*"` nên nếu modpack dùng chung 1 bộ mod cho cả Client & Server thì **Server vẫn khởi động bình thường, không crash**.<br>- Mọi Mixin client được tách riêng trong mục `"client"` của `snapfps.mixins.json`.<br>- `EntityPushMixin` và `LivingEntityPushMixin` tự bỏ qua phía Server (`if (!world.isClient()) return;`) để không làm sai lệch vật lý/va chạm chuẩn của Server.<br>- Server thuần không cần cài SnapFPS; nếu muốn tăng TPS phía Server nên dùng mod server-side chuyên dụng (như Lithium). |
