# M4b: Vũ khí, combo và hiệu ứng pixel. Kế hoạch chi tiết

Tiếp theo [M4a](M4a-visual-overhaul.md). Yêu cầu từ người chơi sau khi thử bản M4a:

- Điểm theo dõi đang nằm ở **giữa lòng bàn tay**, không phải đầu ngón tay. Người chơi muốn chém bằng đầu ngón tay.
- Thay con trỏ tròn bằng một **vũ khí** (thanh đao), vẽ **thật to**: khi vung tay trước camera, tay che màn hình nên điểm nhỏ rất khó thấy.
- Tắt camera thì vẫn chơi quẹt màn hình như thường, nhưng ngón tay cũng hiện thanh đao. Bật camera thì chém bằng tay.
- Thêm hiệu ứng:
  - **streak**: chém liên tiếp bao nhiêu con;
  - **đếm ngược 3 2 1** trước mỗi lượt;
  - virus ra **từ từ** rồi dồn dần;
  - virus **to hơn**;
  - **đường chém** vẽ bằng pixel;
  - **số điểm** nổi lên bằng chữ số pixel tự vẽ;
  - và thêm nhiều hiệu ứng khác. Tất cả đều vẽ kiểu Aseprite.

## 1. Vũ khí theo đầu ngón tay

**Điểm chém** chuyển từ tâm lòng bàn tay sang **đầu ngón trỏ** (landmark 8). Tâm lòng bàn tay (landmark 0, 5, 9, 13, 17) vẫn được giữ làm **chuôi**, chỉ để xoay thanh đao theo hướng chuôi → mũi.

- `HandSample` có thêm `gripX`, `gripY` (mặc định trùng `x`, `y` cho cảm ứng và cho test cũ).
- `BladePose.of(landmarks)` (core, có test) trả về mũi và chuôi.
- Mũi và chuôi mỗi cái qua một One Euro filter riêng. Đầu ngón tay rung hơn lòng bàn tay, nên sau khi thử trên máy có thể phải tăng `MIN_CUTOFF` một chút.
- `SlashDetector` không đổi, vẫn đọc `x`, `y`, nay là đầu ngón tay. Đầu ngón đi nhanh hơn lòng bàn tay, nên chém sẽ nhạy hơn.

**Thanh đao** là sprite pixel dài khoảng 112 px game (khoảng 1/3 chiều ngang màn hình), có viền phát sáng.

- Vẽ sẵn **16 hướng** trong công cụ art, không xoay bằng Canvas, để mép pixel vẫn sạch.
- Mũi đao đặt đúng điểm chém, thân kéo ngược về phía chuôi.
- Bật camera: hướng đao lấy theo chuôi → mũi.
- Quẹt tay trên màn hình: đao hiện ở ngón tay, hướng theo chiều quẹt, nhấc tay lên thì mờ dần.
- Đao cũng có animation (ánh sáng chạy dọc lưỡi) và bản "mờ" khi tracking yếu.

**Đường chém** không còn là đường kẻ. Game đóng dấu một "cọ" pixel dọc theo vệt chém. Frame của cọ đổi theo tuổi của điểm: lõi trắng → magenta → tím → tàn lửa rời rạc.

## 2. Lượt chơi

- **Đếm ngược:** thêm `Phase.COUNTDOWN` (3 giây) giữa READY và PLAYING. Chơi lại cũng đếm ngược. Trong lúc đếm ngược không có virus.
- **Virus ra từ từ:** thêm `DifficultyDirector`, tính theo thời gian sống sót của lượt:
  - khoảng cách giữa hai lần ra virus giảm dần từ 1.4 s xuống 0.55 s trong khoảng 75 s;
  - từ giây 20 có lúc ra 2 con cùng lúc, từ giây 45 có lúc ra 3 con;
  - tỉ lệ bom tăng nhẹ, có trần.
- **Streak và combo:** thêm `ComboSystem`.
  - Chém trúng liên tiếp thì tăng streak. Để rơi một virus thường hoặc chém trúng bom thì streak về 0.
  - Hệ số nhân x1 → x5 ở streak 5/10/15/20.
  - Chém nhiều con trong một nhát (các lần trúng cách nhau không quá 250 ms) được thưởng thêm và hiện "DOUBLE / TRIPLE / MULTI".
  - Lưu streak dài nhất để hiện ở màn kết thúc.

## 3. Art mới (vẽ bằng `tools/art`, xuất `.aseprite` + PNG + JSON)

| Sheet | Kích thước | Tag |
|---|---|---|
| `byte-bug` (vẽ lại) | 48x48 | fly 6, hit 2, destroy 8 |
| `data-core` (vẽ lại) | 64x64 | fly 8, hit 2, destroy 8 |
| `corrupted-bomb` (vẽ lại) | 48x48 | fly 6, hit 2 |
| `explosion` (vẽ lại) | 96x96 | boom 10 |
| `blade` | 128x128 | `d00`…`d15`: 16 hướng, mỗi hướng 4 frame ánh sáng chạy, cộng bản `weak` |
| `trail` | 16x16 | `age`: 6 frame cọ từ lõi sáng tới tàn lửa |
| `digits` | 12x16 | 0–9, `+`, `x`: chữ số pixel có viền và đổ bóng |
| `countdown` | 96x96 | `3`, `2`, `1`, `go`: mỗi cái 6 frame nảy ra rồi vỡ |
| `banners` | 128x32 | `double`, `triple`, `multi`, `combo`, `miss` |
| `shockwave` | 64x64 | ring 6: vòng sóng khi chém Data Core hay chém nhiều con |

Hitbox tăng theo sprite: Byte Bug 18, Data Core 26, bom 19.

## 4. Hiệu ứng trong game

- Số điểm nổi lên bằng `digits` (ví dụ `+25`, `x3`), nảy lên rồi mờ dần. Điểm trên HUD cũng dùng `digits`.
- Đếm ngược ở giữa màn hình bằng `countdown`.
- Bộ đếm streak ở giữa phía trên, có hệ số nhân. Banner hiện khi chém nhiều con một nhát và khi lên mốc combo.
- **Hit stop:** khựng khoảng 40 ms khi chém nhiều con một nhát hoặc chém trúng bom.
- Chém trúng bom thì màn hình chớp trắng. Mất mạng thì viền đỏ.
- Virus thường rơi ra ngoài màn hình thì hiện "MISS" ở mép dưới và streak bị cắt.
- Chém Data Core thì có thêm `shockwave`.

## 5. Các bước (mỗi bước một commit)

| # | Bước | Commit |
|---|---|---|
| 1 | Plan này | `docs(plan): add m4b weapon and juice plan` |
| 2 | `HandSample.grip*`, `BladePose` + test | `feat(core): describe the hand as a blade from palm to fingertip` |
| 3 | Tracker theo đầu ngón trỏ | `feat(hand): follow the index fingertip as the blade tip` |
| 4 | Art: thanh đao 16 hướng | `feat(art): draw the data blade in sixteen directions` |
| 5 | Art: cọ đường chém | `feat(art): draw the pixel slash trail brush` |
| 6 | Vẽ đao theo tay và theo ngón tay | `feat(game): wield a blade instead of a cursor` |
| 7 | Đường chém pixel | `feat(game): stamp a pixel trail along slashes` |
| 8 | Đếm ngược + test | `feat(core): count down before each run` |
| 9 | Độ khó tăng dần + test | `feat(core): ramp up spawns over a run` |
| 10 | Streak, combo, chém nhiều con + test | `feat(core): add streaks, combo multiplier and multi-slash bonus` |
| 11 | Art: virus to hơn, nổ to hơn | `feat(art): redraw viruses larger with more detail` |
| 12 | Hitbox mới | `feat(core): fit hitboxes to the larger sprites` |
| 13 | Art: chữ số, đếm ngược, banner, sóng | `feat(art): draw digits, countdown, banners and shockwave` |
| 14 | Chữ số pixel cho điểm | `feat(game): draw numbers with pixel digit sprites` |
| 15 | Đếm ngược, streak, banner | `feat(game): show the countdown, streak and combo banners` |
| 16 | Hit stop, chớp, MISS, shockwave | `feat(game): add hit stop, flashes and miss feedback` |
| 17 | Thử trên máy, ghi kết quả | `docs(roadmap): record m4b progress` |

**Tiến độ (14/12/2026):** bước 1–16 xong, CI xanh.

- Thêm ngoài plan: `Direction16` (chọn hướng có trễ để đao không giật qua lại); con trỏ cũ đã bỏ.
- Đã thử trên A71 khi chưa bật camera:
  - đếm ngược 3-2-1 hiện đúng;
  - quẹt tay hiện đao và đường chém pixel;
  - điểm nổi lên bằng chữ số pixel;
  - DOUBLE, sóng xung kích Data Core, MISS, streak và hệ số nhân hiện đúng;
  - FPS khoảng 60.
- Còn chờ người chơi thử chém bằng đầu ngón tay qua camera.

## 6. Kiểm thử

- **Unit:**
  - `BladePose`: chọn đúng landmark, chuôi nằm ở giữa lòng bàn tay;
  - đếm ngược: không ra virus trước khi hết giờ, pause trong lúc đếm;
  - `DifficultyDirector`: khoảng cách ra virus giảm dần và có sàn;
  - `ComboSystem`: hệ số nhân, cắt streak, thưởng chém nhiều con, streak dài nhất, reset.
- **Công cụ art:** đọc lại mọi file `.aseprite` sau khi ghi; xem contact sheet bằng mắt trước khi commit.
- **Trên máy:**
  - đao nằm đúng đầu ngón trỏ và đủ to để thấy khi tay che màn hình;
  - quẹt tay trên màn hình cũng hiện đao;
  - thấy đếm ngược;
  - streak và banner hiện đúng;
  - FPS khoảng 60.

## 7. Rủi ro

| Rủi ro | Giảm thiểu |
|---|---|
| Đầu ngón tay rung hơn lòng bàn tay | Filter riêng cho mũi; chỉnh `MIN_CUTOFF`/`BETA` sau khi đo; chuôi chỉ để xoay nên rung ít ảnh hưởng |
| Đầu ngón ra khỏi khung hình khi vung mạnh | MediaPipe vẫn đoán landmark gần mép; nếu mất tay thì đao mờ đi, không nhảy lung tung (`MAX_HAND_JUMP`) |
| Đao to che virus | Lưỡi đao bán trong suốt ở thân, chỉ mũi sáng rõ |
| Đóng dấu cọ dọc vệt chém tốn thời gian vẽ | Cách nhau 3 px, tối đa vài trăm dấu, bitmap nhỏ 16x16 |
