# SLASH.exe — Project Documentation

> **Lưu ý (2026-12-14):** Dự án đã chuyển sang **app Android native (Kotlin + CameraX + MediaPipe)**. Các phần nói về web, Vite, Phaser, PWA và trình duyệt đã được thay thế theo [ADR 0001](doc/adr/0001-native-android.md); bảng trong ADR ghi rõ những mục nào thay đổi. Các phần còn lại vẫn giữ nguyên giá trị.


---

# 01 — Vision & Concept

## Tên dự án

**SLASH.exe**

Tagline: **Your hand is the weapon.**

## High concept

Một game arcade pixel-art trong thế giới kỹ thuật số bị nhiễm mã độc. Người chơi trở thành một thực thể bảo vệ hệ thống, sử dụng bàn tay trước webcam để điều khiển một lưỡi kiếm năng lượng. Những virus, dữ liệu lỗi và vật thể nguy hiểm liên tục bay vào màn hình.

SLASH.exe lấy cảm hứng từ cảm giác dễ tiếp cận của game chém vật thể arcade, nhưng tạo bản sắc bằng điều khiển chuyển động bàn tay và thế giới cyber-glitch.

## Pillars

1. **Instant fun:** vào game nhanh, luật dễ hiểu, mỗi cú chém có phản hồi rõ.
2. **Hand-first interaction:** bàn tay là vũ khí, không chỉ là con trỏ.
3. **Juicy pixel feedback:** trail, hit flash, particles, screen shake và âm thanh đồng bộ.
4. **Readable chaos:** màn hình có thể hỗn loạn nhưng mục tiêu và nguy hiểm vẫn phân biệt được.
5. **Privacy by design:** camera xử lý cục bộ, không ghi hình hay upload.

## Tông thẩm mỹ

- Pixel art 16-bit hiện đại.
- Nền cyberspace tối, có lưới, terminal và lớp parallax.
- Cyan / magenta / tím neon làm màu nhấn.
- Glitch dùng có tiết chế; không làm chữ và vật thể khó đọc.
- UI gọn, tương phản cao, ưu tiên màn hình điện thoại nằm ngang.

## Fantasy người chơi

"Tôi đưa tay lên, vung một đường và thế giới dữ liệu bị cắt đôi."

## Không phải mục tiêu

- Không phải game cốt truyện dài ở MVP.
- Không phải game 3D.
- Không yêu cầu đăng nhập, tài khoản hoặc server gameplay.
- Không thu thập video, ảnh hoặc dữ liệu sinh trắc học.
- Không cần phát hành APK/Android native trong phiên bản đầu.


---

# 02 — Game Design Document

## 1. Game overview

- Genre: 2D arcade / reflex / score attack.
- Camera: side view, màn hình landscape được khuyến nghị.
- Session: 1–3 phút mỗi lượt ở MVP.
- Input chính: hand tracking qua webcam.
- Input dự phòng: chuột và touch.

## 2. Core loop

1. Người chơi vào menu và chọn bật camera.
2. Game hiển thị hướng dẫn căn bàn tay vào vùng nhận diện.
3. Bắt đầu lượt chơi.
4. Các thực thể dữ liệu xuất hiện từ cạnh dưới hoặc hai bên màn hình theo pattern.
5. Người chơi vung tay để tạo đường kiếm.
6. Đường kiếm giao với mục tiêu thì mục tiêu bị chém; giao với vật nguy hiểm thì bị trừ mạng.
7. Tốc độ và mật độ spawn tăng dần.
8. Hết mạng hoặc hết thời gian thì kết thúc lượt.
9. Hiển thị điểm, combo, accuracy và best score lưu cục bộ.

## 3. MVP game modes

### Classic — chế độ chính

- Người chơi có 3 mạng.
- Virus thường cho điểm.
- Bomb / corrupted core là vật nguy hiểm.
- Bỏ lỡ một số virus không trừ mạng trong MVP.
- Chém trúng vật nguy hiểm làm mất 1 mạng.
- Lượt chơi kết thúc khi hết mạng.

### Practice — chế độ luyện tay (nếu còn thời gian)

- Không có game over.
- Vật thể xuất hiện thưa hơn.
- Dùng để kiểm tra camera, tracking và độ trễ.

## 4. Entity catalogue

| Entity | Vai trò | Hành vi | Kết quả khi chém |
|---|---|---|---|
| Byte Bug | Mục tiêu cơ bản | Bay theo cung đơn giản | +10 điểm |
| Data Core | Mục tiêu giá trị cao | Bay chậm, kích thước lớn | +25 điểm |
| Glitch Swarm | Nhóm mục tiêu | Xuất hiện thành cụm | +5 mỗi con |
| Corrupted Bomb | Vật nguy hiểm | Bay theo quỹ đạo dễ đọc | -1 mạng nếu chém |
| Firewall Orb | Chướng ngại đặc biệt (sau MVP) | Có thể chặn đường kiếm | Không tính điểm |

MVP chỉ cần Byte Bug, Data Core và Corrupted Bomb. Không tạo quá nhiều loại entity trước khi core loop ổn định.

## 5. Scoring & combo

- Byte Bug: 10 điểm.
- Data Core: 25 điểm.
- Glitch Swarm: 5 điểm mỗi mục tiêu.
- Combo tăng khi chém liên tiếp trong khoảng thời gian cấu hình được.
- Combo multiplier ở MVP có thể đơn giản: x1, x2, x3, tối đa x5.
- Combo reset khi hết thời gian combo window.
- Accuracy = số mục tiêu thường bị chém / số mục tiêu thường xuất hiện. Chỉ hiển thị tham khảo, không dùng để phạt người mới.

## 6. Difficulty ramp

Tăng độ khó theo thời gian sống sót:
- Tăng nhẹ tốc độ bay.
- Tăng mật độ spawn.
- Tăng số pattern xuất hiện đồng thời.
- Giữ thời gian phản ứng đủ để người chơi nhận ra bomb.
- Không tăng tốc độ và mật độ cùng lúc quá đột ngột.

Dùng difficulty director có giới hạn min/max, không tăng vô hạn.

## 7. Sword interaction

- Vị trí bàn tay được map sang tọa độ game.
- Khi chuyển động đủ nhanh, hệ thống tạo slash segment.
- Trail tồn tại ngắn để tạo cảm giác lưỡi kiếm.
- Collision dựa trên segment và hitbox mục tiêu, không chỉ kiểm tra điểm cuối.
- Mỗi entity chỉ được tính hit một lần.
- Có cooldown / debounce ngắn để tránh một đường kiếm gây nhiều hit ngoài ý muốn.

## 8. Feedback

Khi chém trúng:
- Sprite flash trong vài frame.
- Particle pixel bắn ra theo hướng chém.
- Âm thanh hit ngắn.
- Điểm nổi gần vị trí mục tiêu.
- Combo HUD nhấn mạnh khi đạt mốc.

Khi chém bomb:
- Flash cảnh báo.
- Screen shake rất nhẹ.
- Mất một mạng.
- Tránh hiệu ứng quá mạnh gây khó chịu.

## 9. Game over

Hiển thị:
- Score.
- Best score.
- Highest combo.
- Accuracy.
- Nút chơi lại.
- Nút về menu.

Lưu best score bằng localStorage. Không cần backend.


---

# 03 — Product Requirements Document

## 1. Mục tiêu sản phẩm

Xây dựng một web game arcade pixel-art có thể chơi bằng hand tracking trên desktop và điện thoại có camera tương thích. Người chơi có thể mở URL và chơi mà không cài Android Studio hoặc ứng dụng native.

## 2. Đối tượng người chơi

- Người thích game arcade ngắn, dễ tiếp cận.
- Người muốn thử tương tác điều khiển bằng webcam.
- Người chơi trên laptop hoặc điện thoại có trình duyệt hiện đại.

## 3. MVP scope

### Must have

- Màn hình menu.
- Màn hình hướng dẫn và xin quyền camera theo thao tác người dùng.
- Hand tracking hiển thị vị trí bàn tay.
- Smoothing và mapping tọa độ.
- Nhận diện cú chém dựa trên vận tốc.
- Sword trail.
- Ba entity: Byte Bug, Data Core, Corrupted Bomb.
- Spawn system và difficulty ramp.
- Collision và scoring.
- 3 mạng, game over, restart.
- HUD: score, combo, lives, trạng thái camera.
- Chuột/touch fallback.
- Responsive layout, ưu tiên landscape.
- PWA manifest và icon cơ bản.
- Best score lưu cục bộ.

### Should have

- Âm thanh và bật/tắt âm thanh.
- Practice mode.
- Calibration đơn giản.
- Hướng dẫn cách đặt điện thoại/laptop.
- Tạm dừng khi tab bị ẩn hoặc camera mất tracking.

### Won't have in MVP

- Tài khoản, cloud save, multiplayer.
- Shop, skin inventory, battle pass.
- Cốt truyện nhiều chapter.
- Boss phức tạp.
- APK / native Android.
- Thu thập hoặc lưu video camera.

## 4. User stories

- Là người chơi, tôi muốn biết camera đã nhận diện tay chưa trước khi bắt đầu.
- Là người chơi, tôi muốn thấy một dấu hiệu trực quan ở vị trí tay để căn chỉnh.
- Là người chơi, tôi muốn vung tay và thấy đường kiếm theo sát chuyển động.
- Là người chơi, tôi muốn chém mục tiêu và nhận phản hồi tức thì.
- Là người chơi, tôi muốn tránh bomb và hiểu vì sao mình mất mạng.
- Là người chơi, tôi muốn chơi bằng chuột/touch nếu camera không hoạt động.
- Là người chơi, tôi muốn xem điểm cao nhất sau mỗi lượt.

## 5. Acceptance criteria

- Game tải được trên trình duyệt desktop và mobile hiện đại.
- Camera chỉ được bật sau thao tác đồng ý của người dùng.
- Nếu không có camera hoặc permission bị từ chối, game vẫn có fallback input.
- Khi bàn tay đứng yên, không tự tạo cú chém liên tục.
- Một cú chém nhanh có thể cắt mục tiêu nằm giữa hai vị trí tracking liên tiếp.
- Một mục tiêu không bị tính điểm nhiều lần.
- Chém bomb trừ đúng một mạng.
- Game over không tiếp tục spawn entity.
- Restart đưa game về trạng thái sạch, không nhân đôi event listener.
- Best score tồn tại sau khi reload trang.
- Không có luồng upload video hoặc ảnh camera.

## 6. Non-functional requirements

- Ưu tiên 60 FPS trên laptop phổ thông; mobile có thể giảm hiệu ứng để giữ ổn định.
- Hand tracking không được chặn game loop.
- Có giới hạn số particle và entity đang tồn tại.
- UI có vùng bấm đủ lớn trên điện thoại.
- Không phụ thuộc backend để chơi.
- Không ghi log hình ảnh hoặc landmark nhạy cảm ra console trong bản release.


---

# 04 — Technical Design

## 1. Kiến trúc đề xuất

**Vite + TypeScript + Phaser 3 + MediaPipe Tasks Vision + PWA**

Lý do:
- Web stack chạy trực tiếp trong VS Code.
- Phaser phù hợp game 2D, sprite, scene, animation và collision.
- MediaPipe Tasks Vision có thể chạy hand landmark detection trong browser.
- PWA cho phép thêm shortcut/cài lên home screen; không biến game thành native app.

## 2. High-level modules

```text
Browser
├── App Shell (HTML/CSS)
│   ├── Main Menu
│   ├── Camera Permission / Calibration
│   └── Settings
├── Phaser Game
│   ├── Boot Scene
│   ├── Menu Scene
│   ├── Game Scene
│   └── Result Scene
├── Hand Tracking Service
│   ├── Camera Controller
│   ├── MediaPipe Adapter
│   ├── Coordinate Mapper
│   ├── Smoother
│   └── Slash Detector
├── Gameplay Systems
│   ├── Spawn Director
│   ├── Entity Factory
│   ├── Collision System
│   ├── Score / Combo
│   └── Difficulty Director
└── Local Persistence
    └── Best Score / Settings
```

## 3. Separation of concerns

- Hand tracking chỉ trả về trạng thái bàn tay và slash event; không trực tiếp sửa sprite.
- Phaser quản lý game objects, physics/collision, scene và rendering.
- UI shell quản lý permission, onboarding, settings.
- Game state quản lý score, lives, combo và trạng thái lượt chơi.
- Persistence chỉ lưu settings và best score.

## 4. Suggested project structure

```text
slash-exe/
├── public/
│   ├── assets/
│   │   ├── sprites/
│   │   ├── backgrounds/
│   │   ├── effects/
│   │   └── audio/
│   ├── icons/
│   └── models/
├── src/
│   ├── app/
│   ├── game/
│   │   ├── scenes/
│   │   ├── entities/
│   │   ├── systems/
│   │   └── ui/
│   ├── hand/
│   │   ├── camera-controller.ts
│   │   ├── hand-tracker.ts
│   │   ├── coordinate-mapper.ts
│   │   ├── hand-smoother.ts
│   │   └── slash-detector.ts
│   ├── shared/
│   ├── styles/
│   └── main.ts
├── docs/
├── index.html
├── package.json
└── vite.config.ts
```

## 5. Runtime data flow

1. Người chơi bấm Enable Camera.
2. Browser xin permission.
3. Camera stream được truyền vào MediaPipe.
4. Hand Landmarker trả về landmarks.
5. Coordinate Mapper chuyển tọa độ camera thành tọa độ game, xử lý mirror.
6. Smoother giảm rung.
7. Slash Detector tính vận tốc và phát slash event.
8. Phaser nhận slash event, vẽ trail và kiểm tra collision.
9. Gameplay System cập nhật điểm, combo và mạng.

## 6. Camera & performance

- Dùng `getUserMedia` sau user gesture.
- Ưu tiên camera resolution vừa phải; không cần 4K.
- Không chạy inference ở mọi frame nếu thiết bị yếu; có thể giới hạn tần suất inference.
- Game render loop và inference loop cần tách biệt.
- Dùng `requestVideoFrameCallback` nếu phù hợp, có fallback bằng animation frame.
- Khi tab hidden, tạm dừng inference/game hoặc giảm hoạt động.
- Dừng MediaStream tracks khi người chơi tắt camera hoặc rời game.

## 7. Deployment

- Local development: Vite.
- Desktop test: localhost thường được xem là secure context.
- Mobile camera: deploy lên HTTPS.
- Có thể dùng static hosting hỗ trợ HTTPS.
- Không yêu cầu server runtime hoặc database cho MVP.

## 8. Security & privacy

- Camera permission phải do người dùng chủ động cấp.
- Không upload video hoặc ảnh.
- Không lưu video.
- Có nút tắt camera rõ ràng.
- Khi camera tắt, dừng tất cả media tracks.
- Giải thích ngắn gọn camera chỉ dùng để nhận diện chuyển động trong thiết bị.


---

# 05 — UX / UI Specification

## 1. Orientation

- Desktop: landscape.
- Mobile: landscape được khuyến nghị; nếu portrait, hiển thị lời nhắc xoay ngang.
- Không khóa orientation bằng API nếu trình duyệt không hỗ trợ hoặc không được phép.

## 2. Screen map

### A. Main Menu

- Logo SLASH.exe.
- Tagline: YOUR HAND IS THE WEAPON.
- Play.
- How to Play.
- Settings.
- Camera status chưa bật.

### B. Camera Setup

- Preview camera (chỉ hiển thị local).
- Hướng dẫn đưa bàn tay vào khung.
- Landmark/hand cursor debug ở chế độ setup.
- Nút Enable Camera / Continue.
- Nút Play with Mouse/Touch.
- Nút tắt camera.

### C. Gameplay HUD

- Top-left: score.
- Top-center: combo.
- Top-right: lives.
- Góc dưới: camera/tracking status nhỏ gọn.
- Không đặt HUD vào vùng trung tâm nơi vật thể bay và đường kiếm hoạt động.

### D. Pause

- Resume.
- Restart.
- Camera off / input mode.
- Main menu.

### E. Result

- Final score.
- Best score.
- Highest combo.
- Accuracy.
- Play Again.
- Main Menu.

## 3. Visual direction

- Nền tối, có chiều sâu nhưng ít chi tiết.
- Pixel font dễ đọc; không dùng font pixel quá rối cho số điểm.
- Cyan cho trạng thái tốt, magenta cho hiệu ứng slash, đỏ/cam cho hazard.
- Mỗi loại entity có silhouette khác nhau, không chỉ đổi màu.
- Đường kiếm phải tương phản với nền.

## 4. Mobile ergonomics

- Nút menu và pause lớn, tránh sát mép.
- Hướng dẫn đặt điện thoại ở vị trí cố định, camera nhìn thấy tay.
- Không yêu cầu người chơi đưa tay quá gần camera.
- Có thể chọn camera trước/sau nếu thiết bị hỗ trợ; mặc định chọn camera thuận tiện.
- Tránh UI nhỏ cần chạm chính xác.
- Kiểm tra safe area trên thiết bị có tai thỏ/camera cutout.

## 5. Accessibility & comfort

- Không dùng nhấp nháy toàn màn hình liên tục.
- Screen shake nhẹ và có thể tắt.
- Âm thanh có nút mute.
- Có fallback không cần camera.
- Hướng dẫn bằng chữ và biểu tượng, không chỉ dựa vào màu.


---

# 06 — Hand Tracking & Slash Detection

## 1. Mục tiêu

Biến chuyển động bàn tay thành đường kiếm có độ trễ thấp, ít rung và dễ kiểm soát. Không coi bàn tay đơn thuần là mouse cursor.

## 2. Tracking output

MediaPipe Hand Landmarker cung cấp landmarks của bàn tay. MVP có thể dùng landmark cổ tay (wrist) làm điểm điều khiển ban đầu; sau khi ổn định có thể thử palm center hoặc điểm giữa các landmark lòng bàn tay.

Output nội bộ đề xuất:

```ts
type HandSample = {
  x: number;          // normalized 0..1
  y: number;          // normalized 0..1
  timestamp: number;  // milliseconds
  confidence: number;
};

type SlashEvent = {
  from: { x: number; y: number };
  to: { x: number; y: number };
  speed: number;
  timestamp: number;
};
```

## 3. Coordinate mapping

- Landmark thường có tọa độ normalized.
- Map sang kích thước vùng game.
- Nếu preview camera bị mirror, phải áp dụng cùng quy tắc mirror cho mapping.
- Clamp tọa độ trong play area.
- Không tự giả định trục x đã mirror; kiểm tra bằng test thực tế.

## 4. Smoothing

Dùng exponential moving average hoặc One Euro Filter nếu cần.

EMA cơ bản:

```ts
smoothed = alpha * current + (1 - alpha) * previous;
```

- Alpha cao: bám nhanh nhưng rung hơn.
- Alpha thấp: mượt hơn nhưng trễ hơn.
- Tuning bằng thiết bị thật, không chọn một giá trị cố định cho mọi thiết bị.

## 5. Slash detection

Dùng khoảng cách theo thời gian để tính vận tốc:

```ts
dx = current.x - previous.x;
dy = current.y - previous.y;
distance = Math.sqrt(dx * dx + dy * dy);
dt = current.timestamp - previous.timestamp;
speed = dt > 0 ? distance / dt : 0;
```

Phát slash khi:
- Tracking confidence đủ tốt.
- `dt` hợp lệ.
- Speed vượt ngưỡng cấu hình.
- Có đủ mẫu liên tiếp hoặc xác nhận chuyển động để tránh nhiễu.
- Không ở trạng thái cooldown.

Ngưỡng phải được tune theo đơn vị tọa độ, tốc độ inference và thiết bị. Không hard-code một ngưỡng tùy tiện rồi coi là chuẩn.

## 6. Trail

- Lưu ring buffer các điểm gần nhất.
- Chỉ thêm điểm khi vị trí thay đổi đủ lớn.
- Xóa điểm cũ theo tuổi.
- Vẽ bằng Phaser Graphics hoặc texture phù hợp.
- Có thể tạo nhiều lớp: lõi sáng + glow mềm + pixel particles.
- Giảm số điểm trail khi FPS thấp.

## 7. Collision

Không chỉ kiểm tra điểm cuối của tay. Dùng segment từ vị trí trước đến vị trí hiện tại để kiểm tra giao cắt với hitbox mục tiêu.

MVP có thể dùng:
- Circle / rectangle hitbox cho entity.
- Segment-circle hoặc line-rectangle intersection.
- Một entity chỉ nhận hit một lần.
- Mỗi slash event có ID hoặc timestamp để chống duplicate.

## 8. Calibration

- Hiển thị bàn tay/cursor.
- Cho người chơi di chuyển tay trái-phải, lên-xuống.
- Kiểm tra mapping có bị đảo chiều.
- Cung cấp sensitivity: Low / Normal / High ở phiên bản sau.
- Nếu mất tracking, tạm ẩn trail và không phát slash.

## 9. Edge cases

- Không thấy tay.
- Thấy hai bàn tay.
- Bàn tay ra khỏi khung.
- Ánh sáng yếu.
- Camera bị browser thu hồi.
- Người chơi xoay điện thoại.
- Tracking confidence thấp.
- Frame timestamp không tăng.
- Người chơi đưa tay quá nhanh khiến tracking miss.

## 10. Privacy

Xử lý frame và landmarks tại client. Không ghi hình, upload hoặc lưu landmarks. Chỉ lưu các thiết lập gameplay không nhạy cảm.


---

# 07 — Pixel Art Asset Guide

## 1. Art direction

- Pixel art 16-bit hiện đại.
- Ưu tiên silhouette rõ khi vật thể nhỏ.
- Màu neon là điểm nhấn, không phủ toàn bộ sprite.
- Dùng palette giới hạn để asset đồng nhất.
- Tránh anti-aliasing làm mất cảm giác pixel.

## 2. Suggested canvas sizes

Đây là kích thước khởi đầu để thử nghiệm, không phải quy chuẩn bắt buộc:

| Asset | Kích thước gợi ý |
|---|---:|
| Small enemy | 32×32 |
| Medium enemy | 48×48 hoặc 64×64 |
| Bomb / hazard | 32×32 hoặc 48×48 |
| Pickup / particle | 8×8 đến 16×16 |
| UI icon | 16×16 hoặc 24×24 |
| Background tile | 16×16 hoặc 32×32 |

Có thể render sprite ở kích thước gốc và scale bằng nearest-neighbor.

## 3. Required MVP assets

### Background
- `bg-cyberspace.png`
- `bg-grid-overlay.png`
- `bg-vignette.png` (optional)

### Entities
- `byte-bug.png`
- `data-core.png`
- `corrupted-bomb.png`

### Effects
- `slash-core.png` hoặc procedural trail.
- `pixel-burst.png`
- `hit-flash.png`
- `glitch-particles.png`

### UI
- `heart-full.png`
- `heart-empty.png`
- `icon-camera.png`
- `icon-pause.png`
- `logo-slash-exe.png`

## 4. Animation

- Idle: 2–4 frames.
- Fly: 4–6 frames.
- Hit: 1–2 frames hoặc flash shader/tint.
- Destroy: 4–8 frames.
- Effects ngắn, không làm người chơi mất dấu mục tiêu.

## 5. Asset naming

Dùng kebab-case, tên mô tả rõ vai trò. Không đặt tên kiểu `final-final-2.png`.

## 6. Placeholder policy

Có thể dùng hình khối/vector placeholder trong giai đoạn prototype. Không chờ đủ art mới làm gameplay. Khi core loop ổn định mới thay bằng sprite hoàn chỉnh.


---

# 08 — Implementation Plan

## Nguyên tắc

Làm vertical slice sớm: một màn hình, một mục tiêu, một đường chém hoạt động. Không xây menu đẹp hoặc tạo hàng chục asset trước khi chứng minh được hand tracking và collision.

## Milestone 0 — Project scaffold

- Khởi tạo Vite + TypeScript.
- Cài Phaser.
- Tạo game canvas responsive.
- Tạo Boot Scene và Game Scene rỗng.
- Chạy được trên desktop.

**Done khi:** game canvas render ổn định và resize đúng.

## Milestone 1 — Gameplay bằng chuột/touch

- Tạo Byte Bug placeholder.
- Spawn và movement.
- Mouse/touch tạo slash segment.
- Trail cơ bản.
- Collision và score.
- Game over/restart.

**Done khi:** chơi được core loop bằng chuột/touch mà chưa cần camera.

## Milestone 2 — Hand tracking

- Tạo camera controller.
- Tích hợp MediaPipe Hand Landmarker.
- Hiển thị tracking point.
- Mapping và smoothing.
- Tắt camera đúng cách.

**Done khi:** bàn tay được theo dõi ổn định trong vùng chơi.

## Milestone 3 — Slash detection

- Tính vận tốc.
- Slash detector có threshold/cooldown.
- Vẽ trail từ mẫu tracking.
- Segment collision.
- Tune latency và false positives.

**Done khi:** vung tay tạo một cú chém rõ, đứng yên không tự chém.

## Milestone 4 — Game feel

- Thêm Data Core và Corrupted Bomb.
- Combo, lives, difficulty ramp.
- Hit flash, particles, audio.
- HUD và game over screen.

**Done khi:** một lượt chơi hoàn chỉnh có phản hồi thuyết phục.

## Milestone 5 — Mobile & PWA

- Responsive landscape.
- Kiểm tra camera permission trên mobile.
- Deploy HTTPS.
- PWA manifest và icons.
- Kiểm tra cài lên home screen.
- Fallback touch.

**Done khi:** người chơi mở URL trên điện thoại, cấp quyền camera và chơi được.

## Milestone 6 — Polish

- Settings.
- Best score.
- Practice mode nếu cần.
- Tối ưu hiệu năng.
- Test nhiều điều kiện ánh sáng và thiết bị.

## Thứ tự ưu tiên tuyệt đối

1. Chơi được bằng chuột.
2. Hand tracking nhìn thấy được.
3. Một cú chém thật sự cắt được mục tiêu.
4. Game loop hoàn chỉnh.
5. Art, âm thanh và polish.
6. PWA/mobile polish.

Đừng đảo thứ tự.


---

# 09 — AI Coding Rules

Các quy tắc này dành cho AI coding agent khi triển khai SLASH.exe.

## 1. General

- Đọc toàn bộ tài liệu trong `docs/` trước khi sửa kiến trúc.
- Không tự ý mở rộng scope MVP.
- Ưu tiên code rõ ràng, module nhỏ, TypeScript strict.
- Không tạo abstraction phức tạp khi chưa có nhu cầu.
- Không viết toàn bộ game trong một file.
- Không tự ý thay đổi stack đã thống nhất nếu chưa nêu lý do và xin xác nhận.

## 2. Architecture

- Hand tracking không phụ thuộc Phaser.
- Gameplay không phụ thuộc trực tiếp vào MediaPipe.
- Dùng interface/event để truyền `HandSample` và `SlashEvent`.
- UI permission tách khỏi game scene.
- Không để game loop chờ inference hoàn tất.
- Dọn event listener, animation loop, camera stream khi scene/service bị dispose.

## 3. Privacy & permissions

- Chỉ gọi `getUserMedia` sau thao tác người dùng.
- Không upload camera frames.
- Không lưu camera frames.
- Có nút tắt camera.
- Dừng mọi MediaStreamTrack khi camera off.
- Không log raw frames hoặc landmarks trong production.

## 4. Gameplay

- Tách spawn, scoring, combo, collision và difficulty.
- Entity phải có lifecycle rõ ràng: spawn → active → hit/destroyed → cleanup.
- Mỗi entity chỉ được tính hit một lần.
- Game over phải dừng spawn và gameplay updates phù hợp.
- Restart phải reset state và không nhân đôi listeners.

## 5. Performance

- Giới hạn entity và particles.
- Tái sử dụng object khi có lợi; không tối ưu sớm quá mức.
- Không chạy hand inference nhiều lần cho cùng một video frame.
- Có fallback khi inference chậm hoặc camera mất.
- Không dùng hiệu ứng nặng nếu mobile FPS giảm.

## 6. Asset

- Dùng placeholder nếu asset chưa có.
- Pixel art phải dùng nearest-neighbor khi scale.
- Không tự tạo asset giả bằng emoji trong bản polish.
- Giữ palette và naming nhất quán.

## 7. Workflow

Trước mỗi milestone:
1. Nêu mục tiêu và file dự kiến thay đổi.
2. Chia task thành bước nhỏ.
3. Triển khai từng phần có thể chạy.
4. Chạy typecheck/build/test tương ứng.
5. Báo cáo file đã tạo, cách chạy và phần chưa hoàn thành.

Không tuyên bố hoàn thành nếu chưa chạy kiểm tra.


---

# 10 — Test Plan

## 1. Functional tests

- Menu mở được.
- Camera chỉ bật sau khi người dùng cho phép.
- Từ chối permission không làm game crash.
- Mouse/touch fallback hoạt động.
- Nhận diện được một bàn tay trong điều kiện đủ sáng.
- Tracking mất thì trail dừng.
- Tay đứng yên không tạo slash.
- Chuyển động nhanh tạo slash.
- Slash segment cắt mục tiêu nằm giữa hai sample.
- Một mục tiêu không bị tính hit hai lần.
- Bomb làm mất đúng một mạng.
- Hết mạng thì game over.
- Restart reset score, combo, lives và spawn.
- Best score còn sau reload.

## 2. Hand tracking test matrix

| Tình huống | Kết quả mong đợi |
|---|---|
| Ánh sáng tốt | Tracking ổn định |
| Ánh sáng yếu | Báo tracking yếu hoặc mất tracking |
| Tay đứng yên | Không phát slash |
| Vung tay chậm | Không nhất thiết phát slash |
| Vung tay nhanh | Phát slash một lần hợp lý |
| Tay ra khỏi khung | Dừng slash, hiển thị trạng thái |
| Hai tay trong khung | MVP chọn một tay ổn định hoặc báo chưa hỗ trợ |
| Camera bị tắt | Chuyển sang fallback |
| Permission bị từ chối | Hiện hướng dẫn và fallback |

## 3. Device/browser tests

- Chrome desktop.
- Edge desktop.
- Chrome Android trên thiết bị có camera.
- Safari iOS nếu có thiết bị kiểm thử.
- Kiểm tra landscape và portrait.
- Kiểm tra permission camera và HTTPS.
- Kiểm tra tab background / foreground.

## 4. Performance checks

- Theo dõi FPS game.
- Theo dõi độ trễ từ chuyển động đến trail.
- Kiểm tra memory tăng sau nhiều lần restart.
- Kiểm tra camera stream có dừng sau khi thoát.
- Giới hạn số entity và particles.
- Kiểm tra game vẫn phản hồi khi inference chậm.

## 5. MVP release checklist

- [ ] Có thể chơi từ menu đến game over.
- [ ] Mouse/touch fallback.
- [ ] Hand tracking hoạt động.
- [ ] Slash collision đáng tin cậy.
- [ ] Score/combo/lives chính xác.
- [ ] Camera permission và camera off rõ ràng.
- [ ] Không upload hoặc lưu video.
- [ ] Mobile layout dùng được.
- [ ] Deploy HTTPS.
- [ ] PWA manifest hợp lệ.
- [ ] README có hướng dẫn chạy.
