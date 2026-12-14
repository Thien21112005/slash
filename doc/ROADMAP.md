# SLASH.exe — Roadmap

> Lộ trình phát triển từ thư mục rỗng đến bản MVP phát hành dưới dạng **app Android native (APK)**. Nguồn: [SLASH.exe-All-Docs.md](../SLASH.exe-All-Docs.md) (gọi tắt là **Docs**, các số §01–§10 ứng với từng phần) và [ADR 0001](adr/0001-native-android.md), là quyết định chuyển từ web sang native.
> Thứ tự ưu tiên: **ADR > Docs > ROADMAP > [PLAN](PLAN.md)**. Khi có mâu thuẫn, sửa file đứng sau cho khớp.

**Trạng thái:** `[ ]` chưa làm · `[~]` đang làm · `[x]` xong · `[-]` bỏ / dời sang sau MVP

---

## 0. Tổng quan

| # | Giai đoạn | Mục tiêu một câu | Phụ thuộc | Trạng thái |
|---|---|---|---|---|
| P | Chuẩn bị | Chốt quyết định, có repo, công cụ và quy ước | — | `[~]` |
| M0 | Project scaffold | App mở được trên máy thật, canvas 640x360 scale đúng | P | `[x]` |
| M1 | Gameplay bằng cảm ứng | Core loop chơi được bằng ngón tay, chưa cần camera | M0 | `[x]` |
| M2 | Hand tracking | Thấy được bàn tay qua camera, theo dõi ổn định | M0 (nên xong M1) | `[x]` |
| M3 | Slash detection | Vung tay thì chém, đứng yên thì không | M1, M2 | `[~]` |
| M4 | Game feel | Lượt chơi hoàn chỉnh, phản hồi thuyết phục | M3 | `[~]` |
| M5 | Thiết bị & release build | Chạy ổn trên nhiều máy, có APK release đã ký | M4 | `[ ]` |
| M6 | Polish | Settings, tối ưu, kiểm thử thiết bị và ánh sáng | M5 | `[ ]` |
| R | MVP release | Qua checklist §10.5 (bản Android), APK lên GitHub Releases | M6 | `[ ]` |
| — | Sau MVP | Backlog mở rộng (có Google Play) | R | — |

Hai track chạy song song (xem mục 10):
- **Art & audio:** placeholder ngay từ M1, thay asset thật ở M4–M6.
- **Test:** mỗi milestone phải qua bộ test của mình (gate) mới được sang milestone sau.

### Thứ tự ưu tiên tuyệt đối (§08), không được đảo

1. Chơi được bằng cảm ứng.
2. Hand tracking nhìn thấy được.
3. Một cú chém thật sự cắt được mục tiêu.
4. Game loop hoàn chỉnh.
5. Art, âm thanh và polish.
6. Tối ưu thiết bị và phát hành.

---

## P. Chuẩn bị

- [x] `git init`, `.gitignore` cho Android/Gradle.
- [x] Chốt hướng native Android ([ADR 0001](adr/0001-native-android.md)).
- [x] Chốt các câu hỏi còn mở ở mục 12 (Q1–Q3 đã chốt; Q6 để đến M4).
- [x] Quy ước commit: Conventional Commits, không có trailer `Co-Authored-By`.
- [ ] **Cài Android Studio** (có sẵn Android SDK và JDK 17/21). Nó tự tạo `local.properties` khi mở dự án.
- [x] Chuẩn bị ít nhất một điện thoại Android thật: Galaxy A71 (Android 13), cài qua Wireless debugging.
- [-] Tách Docs thành nhiều file: không cần nữa, ADR đã ghi lại phần thay đổi.

**Done khi:** mở dự án bằng Android Studio, Gradle sync thành công.

---

## M0. Project scaffold

**Mục tiêu:** khung dự án Android chạy được, đúng cấu trúc ở PLAN mục 3.

### Tasks
- [x] Gradle Kotlin DSL, version catalog, Gradle wrapper 8.14.9 (đã pin checksum).
- [x] Module `:core` (Kotlin/JVM thuần, JUnit 5) và `:app` (Android, `minSdk 24`, `targetSdk 36`).
- [x] `:core`: model (`HandSample`, `SlashEvent`…), `GameConfig`, `Geometry` (segment–circle), `RingBuffer`, `Viewport` (scale số nguyên + letterbox), kèm unit test (17 test).
- [x] `MainActivity` toàn màn hình, khóa `sensorLandscape`, giữ màn hình sáng, ẩn system bars.
- [x] `GameView` (SurfaceView) + `GameLoop` (fixed timestep 60 Hz, thread riêng) + `GameRenderer` (bitmap 640x360, nearest-neighbor).
- [x] Launcher icon (adaptive icon dạng vector), chuỗi tiếng Anh và tiếng Việt.
- [x] Task `checkArchitecture` kiểm tra quy tắc phụ thuộc.
- [x] CI: kiểm tra kiến trúc, test `:core`, lint, build APK debug và upload artifact.
- [x] CI build được APK debug, lint không có lỗi (2026-12-14).
- [x] Build và cài lên máy thật: thấy lưới, tiêu đề, tỉ lệ đúng, không méo (Galaxy A71, Android 13, scale x3, 2026-12-14).

### Done khi
- `./gradlew :core:test :app:assembleDebug` pass (trên máy local và trên CI).
- Cài APK debug lên điện thoại: màn hình ngang, lưới pixel sắc nét, có viền đen hai bên nếu tỉ lệ màn hình không khớp.

### Rủi ro
- Màn hình có tai thỏ: đã bật `shortEdges`, HUD ở M4 phải tránh vùng cutout theo `WindowInsets`.

---

## M1. Gameplay bằng cảm ứng

**Mục tiêu:** core loop §02.2 chơi được hoàn toàn bằng ngón tay. Đây là nền để test mọi thứ về sau.

### Tasks
- [x] `Entity` + lifecycle spawn → active → hit/destroyed → cleanup (§09.4) trong `:core`.
- [x] `ByteBug` placeholder (khối pixel), `SpawnDirector` bản đơn giản: ném xiên từ cạnh dưới.
- [x] Dọn entity khi rơi khỏi màn hình; bỏ lỡ không trừ mạng (§02.3).
- [x] `TouchSlashInput`: `MotionEvent` đổi qua `Viewport.toGame`, sinh ra `SlashEvent`. **Gameplay chỉ biết đến `SlashEvent`.**
- [x] `TrailRenderer`: ring buffer, hai lớp (glow + lõi).
- [x] `CollisionSystem` dùng `Geometry.segmentIntersectsCircle`; mỗi entity chỉ bị tính hit một lần, slash có ID.
- [x] `ScoreSystem` (+10 cho mỗi Byte Bug).
- [x] `CorruptedBomb` placeholder + `LivesSystem` (3 mạng) + `RunState` (ready/playing/paused/over) + restart (quyết định Q2).
- [x] HUD tối thiểu: score, lives.

### Done khi
- Chơi được core loop bằng cảm ứng, chưa cần camera.

### Test gate
- [x] Unit test: collision giữa hai sample, không tính hit trùng, bomb trừ đúng 1 mạng, game over thì ngừng spawn, restart reset state (52 test trong `:core`).
- [x] Chơi thử trên máy thật (A71, 2026-12-14): chém bằng ngón tay, vệt chém bám tay, chạm để bắt đầu, tạm dừng khi ra màn hình chính.
- [-] Restart ≥ 10 lần không tăng bộ nhớ (Profiler): dời sang test gate M6, cần Android Studio.

---

## M2. Hand tracking

> Plan chi tiết: [plans/M2-hand-tracking.md](plans/M2-hand-tracking.md).

**Mục tiêu:** bàn tay được theo dõi ổn định trong vùng chơi. Chưa cần chém.

### Tasks
- [x] Thêm dependency CameraX + MediaPipe `tasks-vision` 0.10.26.1 (bản 1.x cần `minSdk 28`); task Gradle tải `hand_landmarker.task` (pin SHA-256) vào assets; gỡ quyền mạng do telemetry của MediaPipe kéo vào, CI kiểm tra.
- [x] Khai báo `CAMERA` trong manifest; **chỉ xin quyền sau khi người chơi bấm nút** (§03.5); xử lý cả trường hợp từ chối và "không hỏi lại".
- [x] Overlay trên màn chơi: nút Bật/Tắt camera, preview cục bộ nhỏ (`PreviewView`), hộp thoại giải thích quyền riêng tư trước khi xin quyền; cảm ứng luôn dùng được.
- [x] `CameraController`: bind CameraX theo lifecycle, `ImageAnalysis` với `STRATEGY_KEEP_ONLY_LATEST` (không bao giờ infer hai lần cùng một frame), độ phân giải khoảng 640x480.
- [x] `HandTracker`: `HandLandmarker` ở chế độ `LIVE_STREAM`, `numHands = 1` (chọn tay ổn định khi có hai tay để M3), thử GPU delegate rồi fallback về CPU.
- [x] Xoay ảnh theo `rotationDegrees` và lật gương camera trước trong `HandTracker`; `CoordinateMapper` (bỏ lề, clamp) nằm trong `:core`, có unit test.
- [x] `HandSmoother` (EMA) trong `:core`, có unit test.
- [x] Đưa sample mới nhất sang game thread (lock-free), vẽ cursor tay, chỉ báo trạng thái tracking.
- [x] App xuống nền thì camera dừng (CameraX bind theo lifecycle), lên lại thì chạy tiếp.

### Done khi
- Bàn tay được theo dõi ổn định; tắt camera hoặc thoát app thì đèn báo camera tắt thật.

### Test gate
- [x] Camera chỉ bật sau khi bấm nút; hộp thoại giải thích hiện trước hộp thoại hệ thống.
- [x] Từ chối quyền không làm app crash, có đường quay về chơi bằng cảm ứng.
- [x] Đưa tay sang trái (của người chơi) thì cursor sang trái màn hình, ở cả hai hướng ngang của máy.
- [x] Tay ra khỏi khung thì hiện trạng thái mất tracking ("ĐANG TÌM TAY").
- [x] Không có log landmark hay frame: `HandTracker` chỉ log cảnh báo khi lỗi (không kèm dữ liệu tay).

### Kết quả thử trên máy (A71, Android 13, 2026-12-14)
- Model chạy bằng GPU delegate; HUD chuyển ĐANG TÌM TAY sang ĐÃ THẤY TAY, con trỏ hiện tại vị trí cổ tay.
- Bấm TẮT CAMERA thì camera trước ngắt kết nối ngay (`dumpsys media.camera`), không crash.
- APK chỉ xin `CAMERA`; model nằm trong APK dạng không nén.
- Người chơi đã thử và xác nhận: hướng trái/phải, xoay máy 180°, từ chối quyền, "Để sau", về màn hình chính.
- Phản hồi: cầm máy ngang thì camera khó thấy tay; chuyển sang màn hình dọc ở M3 (ADR 0002).
- Ghi chú cho M3: neo con trỏ ở cổ tay nên khi giơ cả bàn tay, cổ tay hay nằm sát mép dưới khung; cân nhắc dùng tâm lòng bàn tay hoặc đầu ngón trỏ.

### Rủi ro
- Xoay và lật ảnh camera trước dễ sai: làm bằng `Matrix` trong `HandTracker` (app), nên kiểm tra trên máy thật ở cả hai hướng ngang.
- Máy yếu chậm: hạ độ phân giải phân tích ảnh, dùng GPU delegate nếu có.

---

## M3. Slash detection

> Plan chi tiết: [plans/M3-slash-detection.md](plans/M3-slash-detection.md). M3 cũng chuyển game sang màn hình dọc 360x640 ([ADR 0002](adr/0002-portrait-orientation.md)).

**Mục tiêu:** vung tay tạo một cú chém rõ ràng; tay đứng yên không tự chém.

### Tasks
- [x] Chuyển sang màn hình dọc: khung 360x640, trọng lực 570, preview 3:4, ảnh phân tích 480x640.
- [x] Điểm điều khiển là tâm lòng bàn tay (landmark 0, 5, 9, 13, 17) thay cho cổ tay.
- [x] `SlashDetector` (máy trạng thái ở PLAN mục 4.4) trong `:core`, unit test bằng chuỗi sample tổng hợp.
- [x] Điều kiện phát slash: confidence ≥ ngưỡng, `dt` hợp lệ, speed > threshold, đủ N mẫu, không đang cooldown; bỏ qua timestamp không tăng.
- [x] Mất tracking thì ẩn trail và không phát slash.
- [x] Slash từ tay đi qua cùng `CollisionSystem` của M1. Không viết collision thứ hai.
- [x] Debug overlay (bật trong bản debug): speed, threshold, FPS inference, độ trễ ước lượng.
- [x] Hai tay trong khung: bám theo tay đang theo trước đó.
- [ ] Tune thông số trên máy thật, ghi vào mục 11.

### Tiến độ (2026-12-14)
- Bản dọc 360x640 đã chạy trên A71: scale x3, nút camera nằm trong dải dưới khung, overlay debug hiện FPS ~57.
- Chém bằng tay đã nối vào game; chờ người chơi thử và tune ngưỡng bằng overlay.

### Test gate (§10.2)
- [ ] Tay đứng yên trong 10 giây: 0 slash.
- [ ] Vung nhanh: một slash hợp lý. Vung chậm: không nhất thiết phát slash.
- [ ] Vung nhanh qua mục tiêu nằm giữa hai sample: vẫn trúng.
- [ ] Hai tay trong khung không làm cursor nhảy qua lại.

### Rủi ro
- **Đây là rủi ro lớn nhất của dự án.** Nếu chém bằng tay không thấy đã, mọi thứ phía sau mất giá trị. Hãy tune ở đây trước khi làm art.

---

## M4. Game feel

> Một phần M4 (Data Core, feedback, HUD) và track art được làm sớm trong [plans/M4a-visual-overhaul.md](plans/M4a-visual-overhaul.md): camera toàn màn hình, tracking mượt, art pixel nhiều frame.
> Tiếp theo là [plans/M4b-weapon-and-juice.md](plans/M4b-weapon-and-juice.md) (bước 1–16 xong): chém bằng đầu ngón tay với thanh đao pixel, đếm ngược, độ khó tăng dần, streak/combo, virus to hơn và hiệu ứng pixel.

### Tasks: gameplay
- [x] `DataCore` (+25, hitbox lớn, bay chậm hơn) và `CorruptedBomb` bản thật, mỗi loại có silhouette riêng (§05.3).
- [x] `ComboSystem` (streak, x1→x5, thưởng chém nhiều con một nhát), accuracy, `DifficultyDirector` có giới hạn (§02.5, §02.6), spawn theo nhóm 1–3 con.
- [x] Đếm ngược 3-2-1 trước mỗi lượt (`Phase.COUNTDOWN`).

### Tasks: feedback (§02.8)
- [~] Hit: flash, particle theo hướng chém, floating score, âm thanh (`SoundPool`), **rung nhẹ (haptics)**. Đã có flash, vệt chém xoay theo hướng, đường chém pixel, tia lửa, particle, điểm bằng chữ số pixel, sóng xung kích, hit stop, banner DOUBLE/TRIPLE/MULTI/COMBO/MISS; còn âm thanh và rung.
- [~] Bomb: flash cảnh báo, screen shake nhẹ, rung mạnh hơn một chút. Đã có nổ, chớp trắng, viền đỏ khi mất mạng, screen shake và hit stop; còn rung.
- [x] Giới hạn số particle và entity cùng lúc (`MAX_PARTICLES`, `MAX_ENTITIES`).

### Tasks: UI
- [~] HUD: score trên trái, combo giữa trên, lives trên phải, trạng thái camera góc dưới; tránh vùng cutout. Đã có score (chữ số pixel), streak + hệ số nhân giữa trên, tim (animation vỡ), hàng nút dưới (camera, đổi camera trước/sau, pause) và trạng thái tracking; còn cutout theo `WindowInsets`.
- [~] Menu chính, Pause (nút back cũng mở Pause), Result (score, best, highest combo, accuracy). Đã có màn tiêu đề (logo động), Pause và Game over (score, accuracy, chuỗi dài nhất); còn nút back và best score.
- [ ] Best score lưu bằng `SharedPreferences`.

### Test gate
- [ ] Chém bomb trừ đúng 1 mạng; hết mạng thì game over, không spawn thêm.
- [ ] Restart reset đủ; best score còn sau khi tắt hẳn app.
- [ ] Chơi thử 5 lượt liên tiếp mà không thấy bất công.

---

## M5. Thiết bị & release build

**Mục tiêu:** chạy ổn trên nhiều máy và có APK release đã ký.

### Tasks
- [ ] Test ma trận thiết bị: ít nhất một máy yếu (RAM 3–4 GB), một máy tầm trung, một máy mạnh; Android 8 → bản mới nhất.
- [ ] Tự động giảm hiệu ứng (low FX) khi FPS thấp.
- [ ] Xử lý vòng đời: cuộc gọi đến, xoay ngang 180°, chia đôi màn hình, khóa màn hình rồi mở lại.
- [ ] Keystore release (không commit), cấu hình `signingConfigs` đọc từ `keystore.properties` hoặc biến môi trường CI.
- [ ] R8 bật cho release, kiểm tra MediaPipe vẫn chạy sau khi minify.
- [ ] Workflow release: tag `v*` thì build APK đã ký và đính kèm vào GitHub Release.

### Test gate
- [ ] Bản release chạy được trên máy thật, hand tracking vẫn hoạt động sau R8.
- [ ] Kiểm tra quyền trong APK: chỉ có `CAMERA` (và `VIBRATE`), **không có `INTERNET`**.

---

## M6. Polish

- [ ] Settings: tắt âm, tắt shake, tắt rung, chế độ điều khiển, độ nhạy Low/Normal/High.
- [ ] Practice mode, calibration đơn giản.
- [ ] Tạm dừng khi mất tracking quá X giây.
- [ ] Thay toàn bộ placeholder bằng pixel art thật (mục 10). Splash screen.
- [ ] Profiling: object pool nếu cần, giảm điểm trail khi FPS thấp.

### Test gate (§10.4)
- [ ] FPS ổn định ~60 trên máy tầm trung; đo độ trễ từ lúc vung tay đến lúc trail hiện ra.
- [ ] Memory không tăng sau 20 lần restart; camera dừng hẳn khi thoát.

---

## R. MVP release

- [ ] Chơi được từ menu đến game over.
- [ ] Có chế độ chơi bằng cảm ứng.
- [ ] Hand tracking hoạt động; slash collision đáng tin cậy.
- [ ] Score/combo/lives chính xác.
- [ ] Xin quyền camera và tắt camera rõ ràng.
- [ ] Không upload hay lưu video (không có quyền `INTERNET`).
- [ ] APK release đã ký, đính kèm trên GitHub Releases.
- [ ] README có hướng dẫn cài và build.
- [ ] Ghi credit và license cho asset, font, âm thanh, model MediaPipe (Apache 2.0).
- [ ] Tag `v0.1.0`.

---

## 9. Sau MVP (backlog)

1. Phát hành trên Google Play (internal testing → closed → production).
2. Glitch Swarm (+5 mỗi con, theo cụm).
3. One Euro Filter thay EMA.
4. Điểm điều khiển là tâm lòng bàn tay thay cho cổ tay.
5. Firewall Orb.
6. Chế độ Time Attack.

**Won't have** (§03.3): tài khoản, cloud save, multiplayer, shop, skin, battle pass, cốt truyện nhiều chapter, boss phức tạp, thu thập video. iOS nằm ngoài phạm vi (ADR 0001).

---

## 10. Track song song: art & audio

Theo §07. Asset thay sau khi gameplay của entity đó đã ổn định. Sprite đặt trong `app/src/main/assets/sprites/` (không dùng `res/drawable`, để Android không tự scale theo density).

Bản thật được vẽ bằng code trong `tools/art` (M4a), xuất `.aseprite` vào `art/` và PNG + JSON vào `assets/sprites/`.

| Asset | Cần từ | Placeholder | Bản thật |
|---|---|---|---|
| `byte-bug` 48 px (fly 6, hit 2, destroy 8 frame) | M1 | `[x]` | `[x]` |
| `data-core` 64 px (fly 8, hit 2, destroy 8) | M4 | `[x]` | `[x]` |
| `corrupted-bomb` 48 px (fly 6, hit 2) | M1 | `[x]` | `[x]` |
| `bg-cyberspace` (grid và vignette vẽ chung một ảnh) | M4 | `[x]` | `[x]` |
| `blade` (đao 16 hướng, ánh sáng chạy, bản mờ) và `trail` (cọ đường chém) | M1 | `[x]` | `[x]` |
| `slash-hit`, `spark`, `explosion` 96 px, `shockwave` + particle vẽ bằng code | M4 | `[x]` | `[x]` |
| `digits`, `digits-big`, `countdown`, `banners` | M4 | `[x]` | `[x]` |
| `heart` (full 4, break 5, empty) | M1 | `[x]` | `[x]` |
| `icons` (camera bật/tắt, đổi camera, pause, play) | M2/M4 | `[x]` | `[x]` |
| `logo` (glitch 6) | M4 | `[x]` | `[x]` |
| Launcher icon | M0 | `[x]` | `[ ]` |
| SFX: hit, bomb, combo, game over, UI | M4 | `[ ]` | `[ ]` |
| Font pixel (VT323, OFL) | M4 | `[x]` | `[x]` |

---

## 11. Thông số cần tune (`core/.../GameConfig.kt`)

| Key | Ý nghĩa | Khởi đầu | Đã tune (máy / giá trị) |
|---|---|---|---|
| `Smoothing.MIN_CUTOFF` / `BETA` / `D_CUTOFF` | One Euro filter (Hz, hệ số, Hz) | 1.0 / 5.0 / 1.0 | |
| `Slash.SPEED_THRESHOLD` | play-width/giây | 1.5 | |
| `Slash.MIN_SAMPLES` | Số mẫu liên tiếp | 2 | |
| `Slash.COOLDOWN_MS` | Cooldown | 80 | |
| `Slash.MIN_CONFIDENCE` | Ngưỡng confidence | 0.6 | |
| `Slash.MAX_DT_MS` | Bỏ mẫu khi `dt` lớn hơn | 150 | |
| `Trail.MAX_AGE_MS` | Tuổi tối đa điểm trail | 120 | |
| `Combo.WINDOW_MS` | Combo window | 800 | |
| `Caps.MAX_ENTITIES` / `MAX_PARTICLES` | Giới hạn | 30 / 300 | |

---

## 12. Câu hỏi còn mở

| # | Câu hỏi | Quyết định |
|---|---|---|
| Q1 | Thư mục tài liệu `doc/` hay `docs/`? | `doc/` |
| Q2 | Game over ở M1? | Làm luôn bomb placeholder và 3 mạng ở M1 |
| Q3 | Classic có giới hạn thời gian? | Không; Time Attack để sau MVP |
| Q4 | Model MediaPipe? | Đóng gói trong `assets/` (app không có quyền mạng) |
| Q5 | Phân phối? | GitHub Releases; Google Play sau MVP |
| Q6 | Nguồn âm thanh và font? | Chưa chốt; chốt trước M4, cần license rõ ràng |
| Q7 | Camera mặc định? | Camera trước |
| Q8 | Có cần iOS? | Không (ADR 0001) |

---

## 13. Rủi ro tổng

| Rủi ro | Mức | Giảm thiểu |
|---|---|---|
| Chém bằng tay không "đã" | Cao | Làm M3 sớm, có overlay debug, tune trên máy thật |
| Hiệu năng inference trên máy yếu | Cao | GPU delegate, độ phân giải phân tích thấp, low FX |
| Xoay/lật ảnh camera sai | Trung bình | Unit test mọi tổ hợp xoay × camera trong `:core` |
| R8 làm hỏng MediaPipe | Trung bình | Test bản release ngay từ M2, thêm keep rules |
| Phân mảnh thiết bị Android | Trung bình | Ma trận thiết bị ở M5 |
| Scope creep | Trung bình | Mọi ý tưởng mới đưa vào mục 9 |

---

## 14. Quy trình mỗi milestone (§09.7)

1. Nêu mục tiêu và các file dự kiến thay đổi.
2. Chia task nhỏ (các checkbox ở trên).
3. Làm từng phần, mỗi phần đều chạy được.
4. Chạy `./gradlew checkArchitecture :core:test :app:lintDebug :app:assembleDebug` và test gate.
5. Báo cáo kết quả, cập nhật trạng thái trong roadmap.

**Không tuyên bố hoàn thành nếu chưa chạy kiểm tra.**
