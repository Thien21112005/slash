# SLASH.exe — Implementation Plan (Android native)

> Kế hoạch triển khai chi tiết cho [ROADMAP.md](ROADMAP.md). Roadmap trả lời câu hỏi **làm gì, theo thứ tự nào**; file này trả lời **làm như thế nào**: kiến trúc, hợp đồng giữa các module, thuật toán, danh sách file, từng bước nhỏ kèm commit và cách kiểm tra.
>
> Thứ tự ưu tiên: [ADR 0001](adr/0001-native-android.md) > [Docs](../SLASH.exe-All-Docs.md) > ROADMAP > PLAN.

---

## 1. Quyết định đã chốt

| Chủ đề | Quyết định |
|---|---|
| Nền tảng | Android native, `minSdk 24` (MediaPipe yêu cầu), `targetSdk`/`compileSdk 36`, chỉ màn hình dọc ([ADR 0002](adr/0002-portrait-orientation.md)) |
| Ngôn ngữ | Kotlin 2.3, JVM target 17 |
| Build | Gradle 8.14.9 (wrapper, đã pin SHA-256), Kotlin DSL, version catalog `gradle/libs.versions.toml`, AGP 8.13.2 |
| Module | `:core` (Kotlin/JVM thuần) và `:app` (Android) |
| Render | Engine tự viết: `SurfaceView` + thread riêng, vẽ vào bitmap **360x640** (dọc; M0–M2 dùng 640x360 ngang), scale số nguyên bằng nearest-neighbor |
| Camera | CameraX 1.5 (`ImageAnalysis`, `STRATEGY_KEEP_ONLY_LATEST`) |
| Hand tracking | MediaPipe Tasks Vision `HandLandmarker`, chế độ `LIVE_STREAM`, model đóng gói trong `assets/` |
| UI ngoài game | Android View thuần (không dùng Compose) để APK nhẹ và ít phụ thuộc |
| Lưu trữ | `SharedPreferences` (best score, settings) |
| Âm thanh | `SoundPool`; rung bằng `Vibrator`/`VibrationEffect` |
| Test | JUnit 5 cho `:core`; Android lint; test thủ công theo test gate |
| Package | `io.github.thien21112005.slash` |
| Phân phối | APK đã ký trên GitHub Releases; Google Play sau MVP |
| License | MIT (model MediaPipe: Apache 2.0) |
| Git | Nhánh `main`, Conventional Commits, không có trailer `Co-Authored-By` |

**Vì sao chưa lên AGP 9:** AGP 9.x thay đổi DSL và cách tích hợp Kotlin. Hiện dự án dùng nhánh 8.13 ổn định; nâng cấp thành một bước riêng (`build(deps)`) khi có lý do cụ thể.

---

## 2. Kiến trúc

### 2.1 Module, package và quy tắc phụ thuộc

```text
:core  (Kotlin/JVM, KHÔNG có Android)
  io.github.thien21112005.slash.core
    Model, GameConfig, Geometry, RingBuffer, Viewport          (M0)
    entity/, system/ (spawn, collision, score, lives, combo,    (M1, M4)
      difficulty, run-state)
    hand/ (CoordinateMapper, HandSmoother, SlashDetector)       (M2, M3)

:app   (Android)
  io.github.thien21112005.slash
    MainActivity             nối mọi thứ lại với nhau
    game/                    GameView, GameLoop, GameRenderer, renderers, HUD
    input/                   TouchSlashInput (MotionEvent → SlashEvent)
    hand/                    CameraController, HandTracker (CameraX + MediaPipe)
    ui/                      màn hình camera setup, menu, settings (Android View)
    data/                    PreferencesStore
```

Quy tắc bắt buộc:

1. `:core` không phụ thuộc Android. Module là JVM thuần nên trình biên dịch tự chặn.
2. `app/.../game/**` **không** import `app/.../hand/**`, `com.google.mediapipe.*` hay `androidx.camera.*`.
3. `app/.../hand/**` **không** import `app/.../game/**`.
4. Chỉ `MainActivity` (hoặc một lớp `GameSession` do nó tạo ra) nối `hand` và `input` vào game.

Quy tắc 2 và 3 được kiểm bằng task `./gradlew checkArchitecture` (đã chạy trong CI).

### 2.2 Hợp đồng dữ liệu (`core/Model.kt`, đã có)

```kotlin
data class Vec2(val x: Float, val y: Float)
data class HandSample(val x: Float, val y: Float, val timestampMs: Long, val confidence: Float) // 0..1, đã mirror + smooth
data class SlashEvent(val id: Long, val from: Vec2, val to: Vec2, val speed: Float,
                      val timestampMs: Long, val source: SlashSource)                       // tọa độ game 360x640
enum class SlashSource { HAND, TOUCH }
enum class TrackingStatus { OFF, LOADING, SEARCHING, TRACKING, LOW_CONFIDENCE, ERROR }
```

### 2.3 Luồng dữ liệu giữa các thread

```text
[CameraX analyzer thread] ImageProxy ─► HandLandmarker.detectAsync(mpImage, frameTsMs)
[MediaPipe result thread]  result ─► CoordinateMapper ─► HandSmoother ─► SlashDetector
                                         │                                   │
                              latestSample (AtomicReference)     slashQueue (ConcurrentLinkedQueue)
[UI thread]  MotionEvent ─► TouchSlashInput ───────────────────────────────►│
[game-loop thread] mỗi tick: đọc latestSample, drain slashQueue ─► CollisionSystem ─► systems ─► render
```

- Game loop **không bao giờ chờ** inference: nó chỉ đọc giá trị mới nhất đang có (§04.6).
- `STRATEGY_KEEP_ONLY_LATEST` tự bỏ frame cũ, nên không bao giờ infer hai lần cùng một frame.
- Timestamp gửi vào MediaPipe phải tăng dần: dùng `imageProxy.imageInfo.timestamp` (ns) đổi sang ms; frame nào không tăng thì bỏ.
- `ImageProxy.close()` luôn được gọi trong `finally`, nếu không CameraX sẽ dừng cấp frame.

### 2.4 Vòng đời

| Sự kiện | Hành động |
|---|---|
| `surfaceCreated` | Tạo và chạy `GameLoop` |
| `surfaceDestroyed` (app xuống nền, khóa màn hình) | `stopAndJoin()` game loop |
| `onPause` | Đặt game vào trạng thái `paused`; CameraX tự unbind theo lifecycle |
| `onResume` | Hiện màn Pause, **không** tự chơi tiếp |
| Người chơi bấm "Tắt camera" | `cameraProvider.unbindAll()`, `handLandmarker.close()` |
| Back | Mở Pause; bấm back lần nữa ở menu thì thoát |

### 2.5 State của một lượt chơi (`core/system/RunState`)

```text
READY ──start──► PLAYING ──pause──► PAUSED ──resume──► PLAYING
                    └── lives == 0 ──► OVER   (ngừng spawn, bỏ qua slash)
```

---

## 3. Cấu trúc thư mục

```text
slash/
├── .github/            CI, dependabot, issue/PR templates
├── doc/
│   ├── ROADMAP.md, PLAN.md
│   ├── adr/0001-native-android.md
│   └── assets/         SVG cho README
├── gradle/
│   ├── libs.versions.toml
│   └── wrapper/
├── core/
│   └── src/{main,test}/kotlin/io/github/thien21112005/slash/core/
├── app/
│   ├── build.gradle.kts, proguard-rules.pro
│   └── src/main/
│       ├── AndroidManifest.xml
│       ├── assets/      hand_landmarker.task*, sprites/*, sfx/*
│       ├── java/io/github/thien21112005/slash/
│       │   ├── MainActivity.kt
│       │   ├── game/    GameView, GameLoop, GameRenderer, Palette, …
│       │   ├── input/*  hand/*  ui/*  data/*
│       └── res/         values (en), values-vi, drawable (icon)
├── build.gradle.kts     (có task checkArchitecture)
├── settings.gradle.kts, gradle.properties, gradlew, gradlew.bat
└── README.md, LICENSE, CONTRIBUTING.md, CODE_OF_CONDUCT.md, SECURITY.md, CHANGELOG.md
```

`*` = tạo ở milestone sau.

---

## 4. Thuật toán cốt lõi

### 4.1 Hiển thị (`Viewport`, đã có)

`scale = min(screenW/640, screenH/360)`. Nếu `scale ≥ 1` thì làm tròn xuống số nguyên để mọi pixel game có cùng kích thước. Ví dụ máy 2400x1080 cho scale 3, vùng game 1920x1080, mỗi bên có viền 240px. Chạm màn hình được đổi sang tọa độ game bằng `Viewport.toGame`.

### 4.2 Coordinate mapping (`core/hand/CoordinateMapper`, M2)

Landmark của MediaPipe là normalized theo **ảnh đầu vào**. Ảnh từ CameraX còn ở hướng cảm biến, nên phải xoay trước:

```kotlin
// (u, v) = landmark normalized; r = imageInfo.rotationDegrees
when (r) {
    0   -> (u, v)
    90  -> (1 - v, u)
    180 -> (1 - u, 1 - v)
    270 -> (v, 1 - u)
}
if (frontCamera) x = 1 - x            // để người chơi thấy như nhìn gương
x = clamp((x - m) / (1 - 2m), 0, 1)   // m = Mapping.EDGE_MARGIN
y = clamp((y - m) / (1 - 2m), 0, 1)
```

**Mỗi tổ hợp (0/90/180/270) × (trước/sau) có một unit test.** Sau đó vẫn phải xác nhận trên máy thật: đưa tay sang trái của người chơi thì cursor sang trái.

### 4.3 Smoothing (`OneEuroFilter`, từ M4a)

M2 dùng EMA `s = α·cur + (1-α)·prev`, nhưng trễ cả một frame camera kể cả khi vung nhanh. Từ M4a dùng **One Euro filter**: cutoff = `MIN_CUTOFF + BETA·|v|`, nên tay đứng yên được lọc mạnh, tay di nhanh gần như không trễ. Reset khi mất tracking quá `RESET_AFTER_MS`.

### 4.4 Slash detection (`SlashDetector`, M3): máy trạng thái

```text
IDLE ──speed > threshold trong MIN_SAMPLES mẫu liên tiếp──► SLASHING
SLASHING ──mỗi mẫu mới──► emit SlashEvent(prev → cur)
SLASHING ──speed < threshold × RELEASE_RATIO──► COOLDOWN(COOLDOWN_MS) ──► IDLE
bất kỳ ──confidence thấp / dt ≤ 0 / dt > MAX_DT_MS / mất tay──► IDLE (xóa prev)
```

Speed tính bằng play-width/giây, nên không phụ thuộc độ phân giải. Hàm thuần `update(sample): SlashEvent?`, test bằng chuỗi sample tổng hợp.

### 4.5 Collision (`Geometry.segmentIntersectsCircle`, đã có)

Tìm điểm gần nhất trên đoạn AB tới tâm C (tham số `t` bị clamp vào [0,1]), rồi so khoảng cách với `r`. `CollisionSystem.process(slash)` chỉ xét entity `ACTIVE`; trúng thì chuyển sang `HIT` ngay, nên không bao giờ bị tính hai lần.

### 4.6 Spawn & quỹ đạo (M1)

Ném xiên: spawn ở dưới đáy, `x` ngẫu nhiên trong [15%, 85%], `vy` đủ để đạt đỉnh ở 25–55% chiều cao, `vx` hướng vào giữa, trọng lực cố định. Bộ sinh số ngẫu nhiên được inject (`Random(seed)`) để test có thể lặp lại.

### 4.7 Difficulty (M4)

`level = min(1, survivedSec / RAMP_SEC)`:
- `spawnInterval = lerp(max, min, easeIn(level))`
- `speedScale = lerp(1, maxSpeed, 0.7·level)`, tăng chậm hơn mật độ
- `bombChance = lerp(0.10, 0.25, level)`

Mọi giá trị đều bị clamp trong khoảng min/max lấy từ `GameConfig`.

### 4.8 Combo (M4)

Trúng mục tiêu thì `combo++`. Quá `WINDOW_MS` không trúng thì `combo = 0`. `multiplier = min(MAX, 1 + combo / STEP)`. Chém trúng bomb thì reset combo.

### 4.9 Trail (M1)

`RingBuffer` 32 điểm `{x, y, tMs}`. Mỗi frame bỏ các điểm cũ hơn `MAX_AGE_MS`, rồi vẽ polyline hai lớp: glow magenta (rộng, alpha thấp) và lõi trắng/cyan (hẹp). Độ dày giảm dần theo tuổi của điểm.

---

## 5. Kế hoạch theo bước

Định dạng: **bước → file chính → kiểm tra → commit**.

### P + M0: khởi tạo (lần init đầu tiên)

| # | Bước | Kiểm tra | Commit |
|---|---|---|---|
| 0.1 | Tài liệu, ADR, roadmap, plan | đọc được trên GitHub | `docs: add project documentation, adr, roadmap and plan` |
| 0.2 | File cộng đồng GitHub, README song ngữ, SVG | README render đúng | `docs: add readme, license and community files` |
| 0.3 | Gradle wrapper, version catalog, module `:core` + test | `:core:test` pass | `build: set up gradle with core module` |
| 0.4 | Module `:app`: activity, game loop, renderer, icon | `:app:assembleDebug` (CI) | `feat(app): add landscape activity with pixel-perfect game loop` |
| 0.5 | CI + Dependabot + `checkArchitecture` | Action xanh | `ci: add build, test and lint workflow` |
| 0.6 | Cài APK lên máy thật | thấy lưới 640x360 sắc nét | (đánh dấu trong ROADMAP) |

### M1: gameplay bằng cảm ứng

| # | Bước | File | Commit |
|---|---|---|---|
| 1.1 | Entity + lifecycle | `core/entity/Entity.kt` + test | `feat(core): add entity lifecycle` |
| 1.2 | ByteBug + SpawnDirector (inject Random) | `core/entity/ByteBug.kt`, `core/system/SpawnDirector.kt` | `feat(core): spawn byte bugs on projectile arcs` |
| 1.3 | Vẽ entity placeholder | `app/game/EntityRenderer.kt` | `feat(game): render placeholder entities` |
| 1.4 | Touch → SlashEvent | `app/input/TouchSlashInput.kt` | `feat(input): emit slash events from touch` |
| 1.5 | Trail | `app/game/TrailRenderer.kt` | `feat(game): render two-layer slash trail` |
| 1.6 | Collision + Score (test) | `core/system/CollisionSystem.kt`, `ScoreSystem.kt` | `feat(core): segment collision and scoring` |
| 1.7 | Bomb + Lives + RunState + restart (test) | `core/...` | `feat(core): add lives, bomb hazard and run state` |
| 1.8 | HUD tối thiểu | `app/game/HudRenderer.kt` | `feat(game): add minimal hud` |
| 1.9 | Cập nhật roadmap | `doc/ROADMAP.md` | `docs(roadmap): mark M1 complete` |

### M2: hand tracking

| # | Bước | Commit |
|---|---|---|
| 2.1 | Thêm CameraX + MediaPipe, model vào `assets/`, keep rules R8 | `build(deps): add camerax and mediapipe tasks-vision` |
| 2.2 | Quyền CAMERA theo thao tác người dùng + màn setup | `feat(ui): add camera setup screen with permission flow` |
| 2.3 | `CameraController` (ImageAnalysis, lifecycle) | `feat(hand): add camerax controller` |
| 2.4 | `HandTracker` LIVE_STREAM, GPU → CPU fallback | `feat(hand): run hand landmarker in live stream mode` |
| 2.5 | `CoordinateMapper` + `HandSmoother` (test mọi tổ hợp xoay) | `feat(core): map and smooth hand samples` |
| 2.6 | Cursor tay + trạng thái tracking | `feat(game): show hand cursor and tracking status` |

### M3: slash detection

| # | Bước | Commit |
|---|---|---|
| 3.1 | `SlashDetector` + test | `feat(core): detect slashes from hand velocity` |
| 3.2 | Nối vào game qua `slashQueue` | `feat(app): route hand slashes into gameplay` |
| 3.3 | Debug overlay (bản debug) | `feat(game): add tracking debug overlay` |
| 3.4 | Giữ tay ổn định khi có hai tay | `fix(hand): keep tracking the same hand` |
| 3.5 | Tune thông số | `perf(core): tune slash thresholds on real devices` |

### M4: game feel

| # | Bước | Commit |
|---|---|---|
| 4.1 | DataCore, silhouette | `feat(core): add data core target` |
| 4.2 | Combo + Difficulty (test) | `feat(core): add combo and bounded difficulty` |
| 4.3 | Particle, flash, shake, haptics | `feat(game): add hit and bomb feedback` |
| 4.4 | SoundPool + tắt âm | `feat(audio): add sound effects with mute` |
| 4.5 | Menu, Pause, Result, best score | `feat(ui): add menu, pause and result screens` |
| 4.6 | Giới hạn số entity/particle | `perf(game): cap entities and particles` |

### M5: thiết bị & release

| # | Bước | Commit |
|---|---|---|
| 5.1 | Low FX tự động | `perf(game): auto-reduce effects on low fps` |
| 5.2 | Signing config (đọc từ env/properties) | `build(app): add release signing from environment` |
| 5.3 | Workflow release theo tag | `ci: build signed apk on version tags` |
| 5.4 | Sửa lỗi theo ma trận thiết bị | `fix(...): ...` |

### M6 → R

Settings, practice, calibration, art thật, profiling; `CHANGELOG.md`, `chore(release): v0.1.0`, `git tag v0.1.0`.

---

## 6. Chiến lược kiểm thử

| Lớp | Công cụ | Phạm vi |
|---|---|---|
| Unit | JUnit 5 (`:core:test`) | geometry, viewport, mapper, smoother, slash detector, mọi system |
| Kiến trúc | `checkArchitecture` | quy tắc 2.1 |
| Tĩnh | Android lint (`:app:lintDebug`) | manifest, tài nguyên, API level |
| Thủ công | test gate trong roadmap | camera, cảm giác chém, vòng đời |
| Hiệu năng | Android Studio Profiler, debug overlay | FPS, độ trễ, bộ nhớ, rò thread |

Nguyên tắc: logic nào tách được khỏi Android thì đưa vào `:core` để test. `:app` chỉ làm phần "dán": nối input, camera và render.

---

## 7. Quy trình Git

- Nhánh `main`. Việc lớn làm trên nhánh `feat/<milestone>-<tên>`.
- **Conventional Commits:** `type(scope): subject` viết tiếng Anh, thể mệnh lệnh, chữ thường, không có dấu chấm cuối.
  - Type: `feat`, `fix`, `docs`, `style`, `refactor`, `perf`, `test`, `build`, `ci`, `chore`, `revert`.
  - Scope: `core`, `app`, `game`, `hand`, `input`, `ui`, `audio`, `data`, `assets`, `deps`, `roadmap`, `readme`.
- **Không** thêm trailer `Co-Authored-By`.
- Mỗi commit đều build được; CI xanh mới đánh dấu milestone xong.
- SemVer: `versionName` = tag (`0.1.0` là MVP); `versionCode` tăng ở mỗi lần release.

---

## 8. Thiết lập GitHub

- Remote: `https://github.com/Thien21112005/slash.git`.
- Description: *Native Android pixel-art arcade game where your hand is the weapon: slash cyber-viruses with camera hand tracking (Kotlin + MediaPipe).*
- Topics: `android`, `android-game`, `kotlin`, `game`, `arcade`, `pixel-art`, `mediapipe`, `hand-tracking`, `computer-vision`, `camerax`, `gesture-control`, `gradle`.
- File cộng đồng: README (EN + VI), LICENSE, CONTRIBUTING, CODE_OF_CONDUCT, SECURITY, CHANGELOG, issue form, PR template, Dependabot (Gradle + Actions).
- Secrets cho release (M5): `SIGNING_KEYSTORE_BASE64`, `SIGNING_STORE_PASSWORD`, `SIGNING_KEY_ALIAS`, `SIGNING_KEY_PASSWORD`.

---

## 9. Definition of Done (áp dụng cho mọi bước)

- [ ] `./gradlew checkArchitecture :core:test :app:lintDebug :app:assembleDebug` pass.
- [ ] Logic mới nằm trong `:core` có unit test.
- [ ] Không có `Log` chứa landmark hay frame ngoài `BuildConfig.DEBUG`.
- [ ] Thread, camera, `HandLandmarker` được giải phóng đúng vòng đời.
- [ ] Cập nhật checkbox trong `doc/ROADMAP.md`.
- [ ] Commit đúng Conventional Commits, không có trailer `Co-Authored-By`.
