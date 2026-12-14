# M3 — Màn hình dọc + chém bằng tay: kế hoạch chi tiết

> Thuộc [ROADMAP](../ROADMAP.md) mục M3 và [PLAN](../PLAN.md) mục 4.4. Việc chuyển sang màn hình dọc theo [ADR 0002](../adr/0002-portrait-orientation.md).

## 1. Mục tiêu và điều kiện xong

**Mục tiêu:** chơi ở màn hình dọc; vung tay nhanh thì tạo cú chém trúng mục tiêu như cảm ứng; tay đứng yên hay di chuyển chậm thì không chém.

**Done khi** (kiểm trên Galaxy A71, Android 13):
- Game khóa màn hình dọc, khung 360x640 scale x3, không méo; nút camera và preview không che HUD.
- Tay đứng yên 10 giây: không có cú chém nào.
- Vung nhanh qua con bọ: trúng, có vệt chém; vung chậm thì không nhất thiết chém.
- Vung nhanh đến mức con bọ nằm giữa hai mẫu liên tiếp: vẫn trúng.
- Có hai tay trong khung: con trỏ không nhảy qua lại giữa hai tay.
- Bản debug có overlay: tốc độ tay, ngưỡng, trạng thái detector, FPS nhận diện, độ trễ.
- Thông số đã tune được ghi vào ROADMAP mục 11.

## 2. Quyết định

| Chủ đề | Quyết định | Lý do |
|---|---|---|
| Hướng màn hình | `portrait`, khung **360x640** | Camera trước nằm giữa cạnh trên, nhìn thẳng người chơi (ADR 0002) |
| Trọng lực | 320 → **570** px/s² | Giữ thời gian bay như cũ khi chiều cao tăng từ 360 lên 640 |
| Ảnh phân tích | Xin **480x640** | CameraX tính kích thước sau khi xoay theo hướng màn hình |
| Preview | 72x96 dp (3:4) | Khung ảnh dọc; nhỏ để ít che vùng chơi |
| Điểm điều khiển | **Tâm lòng bàn tay** = trung bình landmark 0, 5, 9, 13, 17 | Cổ tay hay nằm sát mép dưới khung (ghi chú M2); tâm lòng bàn tay ổn định hơn đầu ngón |
| Đơn vị tốc độ | Bề rộng vùng chơi / giây (như cảm ứng) | Không phụ thuộc độ phân giải; tune lại vì bề rộng giờ là cạnh ngắn |
| Cú chém đầu tiên | Khi vào trạng thái SLASHING, phát một đoạn từ **điểm bắt đầu chuỗi nhanh** đến mẫu hiện tại | Không mất đoạn đầu của cú vung; mục tiêu nằm giữa các mẫu vẫn trúng nhờ va chạm theo đoạn thẳng |
| Mẫu trùng | Game tick 60 Hz, camera ~30 Hz nên cùng một mẫu được đọc nhiều lần: timestamp bằng nhau thì bỏ qua, **không** reset | Tránh vừa chém vừa bị reset liên tục |
| Hai tay | `numHands = 2`, `HandSelector` chọn tay gần vị trí cũ nhất; nhảy quá xa hoặc mất tay thì chọn tay có điểm tin cậy cao nhất | Con trỏ không nhảy qua lại |
| Nơi chạy detector | Game thread, trong `GameScreen.update` | Hàm thuần, không cần khóa; collision dùng lại đường của cảm ứng |
| Overlay debug | Chỉ bản debug (`BuildConfig.DEBUG`, bật `buildFeatures.buildConfig`) | Bản release không lộ số liệu tracking |

### Máy trạng thái `SlashDetector`

```text
mỗi mẫu: null (mất tay) / confidence < MIN_CONFIDENCE / dt < 0  → IDLE, xóa prev
         dt == 0 (mẫu cũ)                                      → bỏ qua
         dt > MAX_DT_MS                                        → IDLE, prev = mẫu này
IDLE      speed > T: đếm chuỗi nhanh (nhớ điểm bắt đầu); đủ MIN_SAMPLES → SLASHING, phát start → cur
          speed ≤ T: chuỗi về 0
SLASHING  speed ≥ T × RELEASE_RATIO: phát prev → cur
          speed <  T × RELEASE_RATIO: COOLDOWN đến ts + COOLDOWN_MS
COOLDOWN  hết hạn → IDLE (xét luôn mẫu hiện tại)
```

## 3. Kiến trúc thêm ở M3

```text
:core   hand/SlashDetector    máy trạng thái trên; update(sample): SlashEvent?, có test
        hand/PalmCenter       trung bình các landmark gốc bàn tay, có test
        hand/HandSelector     chọn tay giữa các ứng viên, có test
        TrackingStats         FPS nhận diện, độ trễ; HandFeed.stats (mặc định rỗng)

:app    hand/HandTracker      numHands = 2 → HandSelector → PalmCenter → mapper → smoother; đo FPS, độ trễ
        game/GameScreen       mẫu mới → SlashDetector → trail + world.onSlash (giống cảm ứng)
        game/DebugOverlay     chỉ bản debug
```

## 4. Các bước (mỗi bước một commit)

| # | Bước | Kiểm tra | Commit |
|---|---|---|---|
| 3.1 | ADR 0002, cập nhật README/PLAN | review | `docs(adr): record the switch to portrait orientation` |
| 3.2 | Plan này + link trong ROADMAP | review | `docs(plan): add detailed m3 plan` |
| 3.3 | `GameConfig` 360x640, trọng lực, sửa test | `:core:test` | `feat(core): switch the play area to portrait 360x640` |
| 3.4 | Manifest `portrait`, preview 3:4, ảnh phân tích 480x640, chú thích | CI | `feat(app): lock the game to portrait` |
| 3.5 | `SlashDetector` + test | `:core:test` | `feat(core): add slash detector` |
| 3.6 | Nối detector vào `GameScreen` | CI | `feat(game): slash with the hand` |
| 3.7 | `PalmCenter` + test | `:core:test` | `feat(core): add palm center anchor` |
| 3.8 | `HandTracker` dùng tâm lòng bàn tay | CI | `feat(hand): anchor the hand position at the palm center` |
| 3.9 | `HandSelector` + test | `:core:test` | `feat(core): add hand selector that keeps the tracked hand` |
| 3.10 | `HandTracker` theo dõi 2 tay, giữ tay cũ | CI | `feat(hand): track two hands and stay on the same one` |
| 3.11 | `TrackingStats` trong `HandFeed` | `:core:test` | `feat(core): expose tracking stats on the hand feed` |
| 3.12 | `HandTracker` đo FPS và độ trễ | CI | `feat(hand): measure inference rate and latency` |
| 3.13 | Overlay debug | CI | `feat(game): add slash debug overlay` |
| 3.14 | Thử trên máy, tune thông số | trên máy | `fix(core): tune slash thresholds on device` |
| 3.15 | Ghi kết quả | review | `docs(roadmap): record m3 progress` |

## 5. Kiểm thử

- **Unit (`:core`):**
  - Detector: tay đứng yên (nhiễu nhỏ) không chém; vung nhanh phát đúng một chuỗi chém, đoạn đầu bắt đầu từ điểm bắt đầu chuỗi nhanh; chỉ một mẫu nhanh thì không chém; tay chậm lại thì vào cooldown và không chém trong lúc cooldown; mẫu trùng timestamp bị bỏ qua; timestamp lùi, khoảng hở quá dài, confidence thấp, mất tay đều reset; id tăng dần.
  - PalmCenter: trung bình đúng; thiếu landmark thì báo lỗi.
  - HandSelector: một tay; hai tay chọn tay gần vị trí cũ; tay cũ biến mất thì chọn tay tin cậy nhất; danh sách rỗng thì reset.
  - Viewport, Spawn với khung dọc.
- **Trên máy (A71):** các mục ở phần 1, cộng với: cảm ứng vẫn chém được; camera tắt thì không có cú chém từ tay.

## 6. Rủi ro

| Rủi ro | Giảm thiểu |
|---|---|
| Chém bằng tay không "đã" (rủi ro lớn nhất dự án) | Tune bằng overlay debug trước khi làm art; ghi thông số |
| Độ trễ cao do EMA + suy luận | Đo độ trễ; nếu cần thì tăng `ALPHA` hoặc chạy detector trên mẫu thô |
| Hai tay làm tốn thời gian suy luận | Đo FPS nhận diện; nếu tụt nhiều thì quay lại `numHands = 1` |
| Màn hình dọc khiến tay phải vung xa hơn theo chiều dọc | Lề `EDGE_MARGIN` có thể chỉnh riêng cho trục dọc nếu cần |
