# M2 — Hand tracking: kế hoạch chi tiết

> Thuộc [ROADMAP](../ROADMAP.md) mục M2 và [PLAN](../PLAN.md) mục 5. Plan này ghi kết quả khảo sát thực tế (version, API, quyền) và chia việc thành các bước nhỏ, mỗi bước một commit.

## 1. Mục tiêu và điều kiện xong

**Mục tiêu:** bấm nút thì camera trước bật lên, app theo dõi được bàn tay và vẽ một con trỏ tại vị trí tay trong game. Chưa chém bằng tay (để M3).

**Done khi** (kiểm trên Galaxy A71, Android 13):
- Camera chỉ bật sau khi bấm nút và đồng ý; từ chối thì vẫn chơi bằng cảm ứng.
- Con trỏ tay đi theo tay mượt, đúng chiều (tay sang trái thì con trỏ sang trái), ở cả hai hướng xoay ngang.
- Tay ra khỏi khung thì HUD báo "đang tìm tay", con trỏ biến mất.
- Tắt camera hoặc thoát app thì đèn báo camera tắt.
- APK **không có** quyền `INTERNET` hay `ACCESS_NETWORK_STATE`.

## 2. Kết quả khảo sát và quyết định

| Chủ đề | Phát hiện | Quyết định |
|---|---|---|
| Version MediaPipe | `tasks-vision` 1.3.0 yêu cầu `minSdk 28`; bản 0.10.26.1 hỗ trợ `minSdk 24` | Dùng **0.10.26.1**, giữ `minSdk 24` |
| Telemetry của MediaPipe | `tasks-core` luôn ghi thống kê sử dụng (tên task, độ trễ; **không có hình ảnh**) qua `RemoteLoggingClient` → Firebase Data Transport (CCT), không có cờ để tắt. `transport-backend-cct` khai báo `INTERNET` và `ACCESS_NETWORK_STATE`, manifest merger tự chèn hai quyền này vào app | Gỡ hai quyền bằng `tools:node="remove"`; thêm task Gradle kiểm tra manifest đã merge, CI fail nếu quyền mạng lọt vào. Không có quyền mạng thì mọi lần gửi đều thất bại ở tầng hệ điều hành |
| Model | `hand_landmarker.task` float16, 7 819 105 byte; bản `float16/1` trùng MD5 với `latest` | Tải lúc build bằng task Gradle từ URL có version, **pin SHA-256** `fbc2a300…07cde1`, không commit file nhị phân vào git |
| CameraX 1.5.1 | `minCompileSdk 35`, AGP ≥ 8.6 | Tương thích (compileSdk 36, AGP 8.13.2) |
| Activity 1.11.0 | `minCompileSdk 36`, AGP ≥ 8.9.1 | Tương thích; chuyển `MainActivity` sang `ComponentActivity` để có `LifecycleOwner` (CameraX cần) và `registerForActivityResult` |
| Xoay ảnh | Ảnh từ cảm biến chưa xoay; camera trước chưa lật gương | Xoay theo `rotationDegrees` và lật gương **trong app** trước khi đưa vào MediaPipe (giống sample chính thức), nên landmark trả về đã đúng hướng màn hình. `:core` chỉ còn bỏ lề + clamp |
| Đồng hồ | Timestamp cảm biến có thể khác gốc với `uptimeMillis` mà vệt chém đang dùng | Dùng `SystemClock.uptimeMillis()` lúc nhận frame làm timestamp (ép tăng nghiêm ngặt) cho cả MediaPipe lẫn `HandSample` |
| Số tay | Chọn tay ổn định khi có hai tay là việc của M3 | M2 dùng `numHands = 1` |
| Điểm điều khiển | Docs §06.2: MVP dùng cổ tay | Landmark 0 (wrist) |
| Delegate | GPU nhanh hơn nhưng có máy lỗi driver | Thử GPU, lỗi thì tạo lại bằng CPU |

## 3. Kiến trúc M2

```text
:core   hand/CoordinateMapper   (bỏ lề, clamp; thuần, có test)
        hand/HandSmoother       (EMA, reset khi mất tay; thuần, có test)
        hand/HandFeed           (interface: latestSample(), status())  ← game chỉ biết cái này

:app    hand/CameraController   CameraX: Preview + ImageAnalysis (RGBA_8888, KEEP_ONLY_LATEST, ~640x480)
        hand/HandTracker        MediaPipe LIVE_STREAM, xoay/lật bitmap, implements HandFeed
        ui/CameraPermission     luồng xin quyền + hộp thoại giải thích
        ui/OverlayViews         nút BẬT/TẮT CAMERA, khung preview nhỏ
        game/HandCursorRenderer vẽ con trỏ; HudRenderer thêm dòng trạng thái tracking
        MainActivity            ComponentActivity, nối HandTracker → GameView qua HandFeed
```

Luồng thread:

```text
[analyzer thread]  ImageProxy → toBitmap → xoay/lật → detectAsync(mpImage, tMs) → close()
[MediaPipe thread] result → wrist → CoordinateMapper → HandSmoother → AtomicReference<HandSample?>
[game thread]      mỗi tick: feed.latestSample() → vẽ con trỏ (không bao giờ chờ)
```

Quy tắc kiến trúc vẫn giữ: `game` không import `hand`, CameraX hay MediaPipe; nó chỉ nhận `HandFeed` (khai báo trong `:core`).

## 4. Trải nghiệm người dùng

- Góc dưới bên trái: nút **BẬT CAMERA** / **TẮT CAMERA**.
- Khi camera bật: khung preview nhỏ ở góc dưới bên phải (chỉ hiển thị trên máy, giúp người chơi căn tay).
- HUD giữa cạnh dưới: `CAMERA: ĐANG TẢI` / `ĐANG TÌM TAY` / `ĐÃ THẤY TAY` / `TAY MỜ` / `LỖI`.
- Luồng xin quyền:
  1. Bấm nút → hộp thoại của app giải thích: camera chỉ dùng để nhận diện tay ngay trên máy, không ghi hình, không gửi đi đâu. Có nút **Tiếp tục** và **Để sau**.
  2. Tiếp tục → hộp thoại hệ thống.
  3. Đồng ý → bật camera. Từ chối → thông báo vẫn chơi được bằng cảm ứng.
  4. Đã từ chối vĩnh viễn → hộp thoại có nút **Mở cài đặt**.
- Xoay máy 180° → cập nhật `targetRotation` qua `DisplayListener`, tay vẫn đúng chiều.

## 5. Các bước (mỗi bước một commit)

| # | Bước | File chính | Kiểm tra | Commit |
|---|---|---|---|---|
| 2.1 | Thêm CameraX, Activity, MediaPipe vào catalog và `:app` | `libs.versions.toml`, `app/build.gradle.kts` | CI build | `build(deps): add camerax, activity and mediapipe tasks-vision` |
| 2.2 | Gỡ quyền mạng merge từ telemetry | `AndroidManifest.xml` | manifest merge | `fix(app): strip network permissions merged from mediapipe telemetry` |
| 2.3 | Task kiểm tra quyền trong manifest đã merge, chạy trong CI | `app/build.gradle.kts`, `ci.yml` | CI fail nếu có `INTERNET` | `ci: fail the build if the app gains network permissions` |
| 2.4 | Task tải model, pin SHA-256, đưa vào assets | `app/build.gradle.kts` | APK có `hand_landmarker.task` | `build(app): download and verify the hand landmarker model` |
| 2.5 | `CoordinateMapper` + test | `core/hand/` | `:core:test` | `feat(core): add hand coordinate mapper` |
| 2.6 | `HandSmoother` + test | `core/hand/` | `:core:test` | `feat(core): add ema hand smoother` |
| 2.7 | `HandFeed` interface | `core/hand/` | build | `feat(core): add hand feed contract for gameplay` |
| 2.8 | `CameraController` | `app/hand/` | build | `feat(hand): add camerax controller` |
| 2.9 | `HandTracker` (LIVE_STREAM, GPU→CPU, xoay/lật) | `app/hand/` | build | `feat(hand): run hand landmarker in live stream mode` |
| 2.10 | `ComponentActivity` + layout overlay (nút, preview) | `MainActivity`, `res/layout`, `res/drawable` | build | `feat(app): add camera toggle and preview overlay` |
| 2.11 | Luồng xin quyền + hộp thoại | `ui/`, strings | build | `feat(app): add camera permission flow with privacy rationale` |
| 2.12 | Con trỏ tay + trạng thái tracking trong HUD | `game/` | build | `feat(game): show hand cursor and tracking status` |
| 2.13 | Cập nhật target rotation khi xoay 180° | `hand/CameraController` | thử trên máy | `fix(hand): follow display rotation for camera analysis` |
| 2.14 | Thử trên máy, ghi kết quả | `doc/ROADMAP.md` | test gate | `docs(roadmap): record m2 progress` |

## 6. Kiểm thử

- **Unit (`:core`):** mapper (bỏ lề, clamp, giá trị biên), smoother (EMA, reset sau khoảng mất tay, không nhảy khi tay xuất hiện lại).
- **CI:** build, lint, kiểm tra quyền mạng.
- **Trên máy thật (A71):**
  - [ ] Bấm "Để sau" thì không có hộp thoại hệ thống, camera không bật.
  - [ ] Từ chối quyền: app không crash, vẫn chơi bằng cảm ứng.
  - [ ] Cho phép: preview hiện, HUD chuyển từ ĐANG TẢI sang ĐANG TÌM TAY, rồi ĐÃ THẤY TAY khi đưa tay vào.
  - [ ] Tay sang trái thì con trỏ sang trái; lên thì lên.
  - [ ] Xoay máy 180°: vẫn đúng chiều.
  - [ ] Tắt camera / về màn hình chính: chấm xanh báo camera của Android tắt.
  - [ ] `aapt dump permissions`: chỉ có `CAMERA` (và các quyền nội bộ của thư viện, không có quyền mạng).
  - [ ] Logcat không in landmark.

## 7. Rủi ro

| Rủi ro | Giảm thiểu |
|---|---|
| GPU delegate lỗi trên một số máy | Fallback CPU, log lỗi khi debug |
| Cấp phát bitmap mỗi frame gây giật | Đo trước; nếu cần thì tái sử dụng bitmap ở M5/M6 |
| `PreviewView` chồng `SurfaceView` bị lỗi thứ tự vẽ | Dùng `ImplementationMode.COMPATIBLE` (TextureView) |
| APK to lên (~25 MB vì native lib MediaPipe) | Chấp nhận cho debug; tách ABI ở M5 |
