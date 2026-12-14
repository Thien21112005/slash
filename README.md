<p align="center">
  <img src="doc/assets/banner.svg" alt="SLASH.exe - Your hand is the weapon" width="100%">
</p>

<p align="center">
  <a href="#english">English</a> | <a href="#tiếng-việt">Tiếng Việt</a>
</p>

---

## English

**SLASH.exe** is a native Android pixel-art arcade game set in a malware-infected digital world. Prop up your phone, raise your hand in front of the camera and swing: an energy blade cuts through the viruses flying across the screen.

> **Status:** early development. The project scaffold (milestone M0) is in place; gameplay is being built. Progress is tracked in [doc/ROADMAP.md](doc/ROADMAP.md).

### Planned MVP features

- Real-time hand tracking with the phone camera, processed entirely on the device.
- Velocity-based slash detection with a short glowing trail.
- Three entity types: Byte Bug (+10), Data Core (+25) and Corrupted Bomb (lose a life).
- Combo multiplier up to x5 and a bounded difficulty ramp.
- Three lives, results screen and a locally saved best score.
- Touch controls as a fallback when the camera is off.
- Crisp pixel art: the game renders a portrait 360x640 frame and scales it by whole numbers.

### How it works

<p align="center">
  <img src="doc/assets/pipeline.svg" alt="Camera (CameraX), MediaPipe hand landmarker, coordinate mapper, smoother, slash detector, gameplay loop" width="100%">
</p>

Hand tracking produces `HandSample` values; the slash detector turns fast movements into `SlashEvent` segments. Gameplay only receives `SlashEvent`, so touch and hand input share the same collision code. Collision tests the whole segment against each hitbox, so a fast swing still hits a target lying between two tracking samples.

### Tech stack

| Layer | Technology |
|---|---|
| Language | Kotlin |
| Build | Gradle (Kotlin DSL, version catalog), Android Gradle Plugin |
| Rendering | Custom game loop on `SurfaceView`, nearest-neighbor scaling |
| Camera | CameraX |
| Hand tracking | MediaPipe Tasks Vision for Android (Hand Landmarker) |
| Tests | JUnit 5 for the platform-independent `:core` module |
| Minimum Android | 7.0 (API 24) |

### Getting started

Requirements: [Android Studio](https://developer.android.com/studio) (bundles the Android SDK and a JDK) and, for camera play, an Android phone with USB debugging enabled.

```bash
git clone https://github.com/Thien21112005/slash.git
```

Open the folder in Android Studio, wait for Gradle sync, then press **Run**. From the command line:

```bash
./gradlew :app:installDebug   # build and install on a connected device
```

Each CI run also uploads a debug APK as a build artifact.

### Common tasks

| Command | Description |
|---|---|
| `./gradlew :app:assembleDebug` | Build the debug APK |
| `./gradlew :app:installDebug` | Install on a connected device |
| `./gradlew :core:test` | Run unit tests |
| `./gradlew :app:lintDebug` | Run Android lint |
| `./gradlew checkArchitecture` | Enforce package dependency rules |

On Windows, use `gradlew.bat` instead of `./gradlew`.

### Project structure

```text
core/   platform-independent game logic (Kotlin/JVM): geometry, systems, slash detection
app/    Android app: activity, game loop and rendering, touch input, camera and hand tracking
doc/    roadmap, implementation plan, architecture decisions, README assets
```

### Privacy

The camera turns on only after you tap a button. Frames are processed on your device and are never uploaded, recorded or stored. The app does not request the `INTERNET` permission at all, so camera data cannot leave the phone. Only your best score and settings are kept, in local app storage.

### Documentation

- [Project documentation](SLASH.exe-All-Docs.md): vision, game design, requirements, UX, hand tracking, art guide, test plan.
- [ADR 0001: native Android](doc/adr/0001-native-android.md): why the game is a native app and what changed from the original web design.
- [Roadmap](doc/ROADMAP.md): milestones and progress.
- [Implementation plan](doc/PLAN.md): architecture, algorithms and step-by-step tasks.

### Contributing

See [CONTRIBUTING.md](CONTRIBUTING.md). Commits follow [Conventional Commits](https://www.conventionalcommits.org/).

### License

[MIT](LICENSE). MediaPipe is licensed under Apache 2.0.

---

## Tiếng Việt

**SLASH.exe** là game arcade pixel-art chạy native trên Android, lấy bối cảnh một thế giới kỹ thuật số bị nhiễm mã độc. Dựng điện thoại lên, đưa bàn tay trước camera rồi vung tay: một lưỡi kiếm năng lượng sẽ chém đứt những con virus đang bay qua màn hình.

> **Trạng thái:** đang ở giai đoạn đầu. Khung dự án (milestone M0) đã xong, phần gameplay đang được xây dựng. Tiến độ được theo dõi trong [doc/ROADMAP.md](doc/ROADMAP.md).

### Tính năng dự kiến của MVP

- Nhận diện bàn tay theo thời gian thực bằng camera điện thoại, xử lý hoàn toàn trên máy.
- Nhận diện cú chém dựa trên vận tốc, kèm vệt sáng ngắn.
- Ba loại thực thể: Byte Bug (+10), Data Core (+25) và Corrupted Bomb (mất một mạng).
- Combo nhân điểm tối đa x5, độ khó tăng dần có giới hạn.
- Ba mạng, màn hình kết quả, điểm cao nhất lưu trên máy.
- Chơi bằng cảm ứng khi tắt camera.
- Pixel art sắc nét: game render khung dọc 360x640 và phóng to theo bội số nguyên.

### Cách hoạt động

Sơ đồ ở phần tiếng Anh phía trên mô tả luồng xử lý: Camera (CameraX) → MediaPipe Hand Landmarker → Mapper (xoay, lật gương) → Smoother (lọc EMA) → Slash Detector (vận tốc, cooldown) → vòng lặp gameplay.

Phần hand tracking tạo ra các `HandSample`; slash detector biến chuyển động nhanh thành các đoạn `SlashEvent`. Gameplay chỉ nhận `SlashEvent`, nhờ vậy cảm ứng và bàn tay dùng chung một đoạn code va chạm. Va chạm được kiểm tra trên cả đoạn chém với từng hitbox, nên dù vung rất nhanh vẫn chém trúng mục tiêu nằm giữa hai lần lấy mẫu.

### Công nghệ

| Lớp | Công nghệ |
|---|---|
| Ngôn ngữ | Kotlin |
| Build | Gradle (Kotlin DSL, version catalog), Android Gradle Plugin |
| Render | Vòng lặp game tự viết trên `SurfaceView`, scale nearest-neighbor |
| Camera | CameraX |
| Nhận diện bàn tay | MediaPipe Tasks Vision cho Android (Hand Landmarker) |
| Kiểm thử | JUnit 5 cho module `:core` (không phụ thuộc Android) |
| Android tối thiểu | 7.0 (API 24) |

### Bắt đầu

Yêu cầu: [Android Studio](https://developer.android.com/studio) (có sẵn Android SDK và JDK) và, nếu muốn chơi bằng camera, một điện thoại Android đã bật USB debugging.

```bash
git clone https://github.com/Thien21112005/slash.git
```

Mở thư mục bằng Android Studio, chờ Gradle sync xong rồi bấm **Run**. Hoặc dùng dòng lệnh:

```bash
./gradlew :app:installDebug   # build và cài lên máy đang kết nối
```

Mỗi lần CI chạy cũng upload một APK debug dưới dạng artifact.

### Các lệnh thường dùng

| Lệnh | Mô tả |
|---|---|
| `./gradlew :app:assembleDebug` | Build APK debug |
| `./gradlew :app:installDebug` | Cài lên máy đang kết nối |
| `./gradlew :core:test` | Chạy unit test |
| `./gradlew :app:lintDebug` | Chạy Android lint |
| `./gradlew checkArchitecture` | Kiểm tra quy tắc phụ thuộc giữa các package |

Trên Windows, dùng `gradlew.bat` thay cho `./gradlew`.

### Cấu trúc dự án

```text
core/   logic game không phụ thuộc nền tảng (Kotlin/JVM): hình học, các hệ thống, nhận diện cú chém
app/    ứng dụng Android: activity, vòng lặp game và render, cảm ứng, camera và hand tracking
doc/    roadmap, kế hoạch triển khai, quyết định kiến trúc, hình cho README
```

### Quyền riêng tư

Camera chỉ bật sau khi bạn bấm nút. Hình ảnh được xử lý ngay trên thiết bị, không bao giờ bị upload, ghi hình hay lưu lại. Ứng dụng hoàn toàn không xin quyền `INTERNET`, nên dữ liệu camera không thể rời khỏi điện thoại. Game chỉ lưu điểm cao nhất và phần cài đặt trong bộ nhớ của ứng dụng.

### Tài liệu

- [Tài liệu dự án](SLASH.exe-All-Docs.md): tầm nhìn, thiết kế game, yêu cầu, UX, hand tracking, hướng dẫn art, kế hoạch kiểm thử.
- [ADR 0001: Android native](doc/adr/0001-native-android.md): vì sao game là app native và những gì đã thay đổi so với thiết kế web ban đầu.
- [Roadmap](doc/ROADMAP.md): các milestone và tiến độ.
- [Kế hoạch triển khai](doc/PLAN.md): kiến trúc, thuật toán và các bước cụ thể.

### Đóng góp

Xem [CONTRIBUTING.md](CONTRIBUTING.md). Commit theo chuẩn [Conventional Commits](https://www.conventionalcommits.org/).

### Giấy phép

[MIT](LICENSE). MediaPipe dùng giấy phép Apache 2.0.
