# M4a — Camera toàn màn hình, tracking mượt, art pixel nhiều frame: kế hoạch chi tiết

> Thuộc [ROADMAP](../ROADMAP.md): kết thúc phần tune của M3, làm trước một phần M4 (Data Core, feedback, HUD) và track art (mục 10). Yêu cầu của người chơi sau khi thử bản M3:
> 1. Bỏ khung preview ở góc; camera (trước **hoặc** sau) làm nền **toàn màn hình**, game vẽ trong suốt phía trên.
> 2. Hand tracking đang chậm và giật.
> 3. Vẽ lại toàn bộ hình ảnh theo kiểu Aseprite, nhiều frame, chi tiết; mỗi virus có hiệu ứng riêng; hiệu ứng chém và chết cũng là pixel art.
> 4. Làm lại toàn bộ giao diện.

## 1. Vì sao tracking chậm và giật

| Nguyên nhân | Ảnh hưởng | Cách sửa |
|---|---|---|
| `numHands = 2` (từ M3) | Khi chỉ thấy một tay, MediaPipe chạy **palm detection ở mọi frame** (chỉ bỏ qua khi đã theo đủ số tay), nên chậm hẳn | Về `numHands = 1`; MediaPipe tự bám theo tay đang theo. `HandSelector` vẫn giữ (vô hại với một ứng viên) |
| Mỗi frame cấp phát 2 bitmap (~1,2 MB mỗi cái) | GC chạy liên tục, game và camera giật | Dùng lại bitmap: chép buffer RGBA vào bitmap nguồn cố định, xoay/lật vào một bể 3 bitmap |
| EMA `alpha = 0.5` ở tốc độ camera ~20–30 Hz | Trễ cố định khoảng 1 frame camera, lúc nhanh vẫn trễ | **One Euro filter**: đứng yên thì lọc mạnh (hết rung), di nhanh thì gần như không trễ |
| Con trỏ chỉ cập nhật theo nhịp camera (~25 Hz) trong khi game vẽ 60 Hz | Con trỏ nhảy cóc | Con trỏ hiển thị tiến dần về vị trí mới mỗi frame game (hằng số thời gian ngắn); cú chém vẫn dùng mẫu thật |

## 2. Camera toàn màn hình

- Bỏ `PreviewView` (và thư viện `camera-view`). CameraX chỉ còn `ImageAnalysis` 480x640, ít tải hơn.
- Frame đã xoay/lật (chính là ảnh đưa vào MediaPipe) được chuyển sang game thread qua **triple buffer** (`FrameExchange`), nên hình nền và vị trí tay **khớp nhau từng frame**.
- Màn hình vẽ: frame camera phủ kín màn hình (cắt giữa, không lọc để ra chất pixel), phủ một lớp tối + scanline cho dễ nhìn, rồi đến khung game 360x640 nền **trong suốt**.
- **Ánh xạ tay theo đúng phần ảnh đang hiển thị** (`CameraFit` trong `:core`): bàn tay trên màn hình ở đâu thì con trỏ ở đó. Thay cho `EDGE_MARGIN`.
- Nút đổi camera trước/sau. Camera trước lật gương, camera sau không lật.
- Camera tắt: nền cyberspace pixel art (có chuyển động nhẹ).

## 3. Giao diện mới (vẽ trong game, pixel art)

- Font **VT323** (OFL, đủ dấu tiếng Việt), vẽ không khử răng cưa; kèm giấy phép trong `app/src/main/assets/fonts/`.
- Không còn nút Android: mọi nút vẽ bằng pixel art trong khung game và nhận chạm qua `UiLayout` (tọa độ game). Chạm vào nút không tạo cú chém.
- Bố cục dọc 360x640:
  - Thanh trên: điểm (trái), tim có animation (phải), nút tạm dừng.
  - Thanh dưới: nút camera bật/tắt, nút đổi camera, dòng trạng thái tracking.
  - Màn hình bắt đầu: logo `SLASH.exe` có glitch, khẩu hiệu, lời nhắc nhấp nháy.
  - Tạm dừng / kết thúc: hộp thoại pixel, điểm.
- Con trỏ tay: ngắm pixel 4 frame xoay, đổi màu khi tay mờ.

## 4. Art

**Công cụ.** Máy không có Aseprite, nên art được **vẽ bằng code** (Python + Pillow) trong `tools/art/`: mỗi sprite là các hàm vẽ từng pixel với palette cố định, outline, đổ bóng, highlight. Script xuất:
- `art/*.aseprite`: file nguồn mở được bằng Aseprite (nhiều frame, tag animation) để chỉnh tay sau này;
- `app/src/main/assets/sprites/*.png` + `*.json`: sprite sheet theo **định dạng JSON export của Aseprite** (`frames` dạng mảng, `meta.frameTags`), nên sau này export lại từ Aseprite là game đọc được ngay.

**Palette** giữ màu neon hiện có (cyan, magenta, violet, hazard, spark) và thêm sắc độ tối/sáng cho từng màu để đổ bóng.

| Sprite | Kích thước | Tag animation |
|---|---|---|
| `byte-bug` | 32x32 | `fly` 6, `hit` 2, `destroy` 8 |
| `data-core` (mới, +25 điểm, bay chậm, to) | 48x48 | `fly` 8 (vòng quay), `hit` 2, `destroy` 8 (vỡ mảnh) |
| `corrupted-bomb` | 32x32 | `fly` 6 (ngòi cháy, nhấp nháy cảnh báo), `hit` 2 |
| `explosion` | 64x64 | `boom` 10 |
| `slash-hit` | 48x48 | `hit` 6 (vệt chém hình lưỡi liềm tại điểm trúng) |
| `spark` | 16x16 | `burst` 6 |
| `cursor` | 16x16 | `track` 4, `weak` 4 |
| `heart` | 13x12 | `full` 4 (đập), `break` 5, `empty` 1 |
| `icons` | 16x16 | `camera-on`, `camera-off`, `switch`, `pause`, `play` |
| `logo` | 168x40 | `glitch` 6 |
| `bg-cyberspace` | 360x640 | 1 frame (nền khi tắt camera) |

**Hiệu ứng trong game:** cú trúng sinh `slash-hit` xoay theo hướng chém, tia lửa và hạt pixel bay theo hướng chém, chữ điểm nổi lên; con virus chạy animation `destroy` riêng; bom nổ `explosion`, rung màn hình nhẹ, tim vỡ. Giới hạn hạt theo `Caps.MAX_PARTICLES`.

## 5. Các bước (mỗi bước một commit)

| # | Bước | Commit |
|---|---|---|
| 1 | Plan này | `docs(plan): add m4a visual overhaul plan` |
| 2 | `numHands = 1` | `fix(hand): track one hand so palm detection stops running every frame` |
| 3 | One Euro filter + test | `feat(core): add one euro filter` |
| 4 | Dùng One Euro thay EMA, xóa EMA | `feat(hand): smooth hand positions with the one euro filter` |
| 5 | Dùng lại bitmap | `perf(hand): reuse frame bitmaps instead of allocating per frame` |
| 6 | Con trỏ hiển thị tiến dần | `feat(game): ease the hand cursor between camera samples` |
| 7 | `CameraFit` + test | `feat(core): map the hand onto the displayed camera area` |
| 8 | `FrameExchange`, camera trước/sau, bỏ preview | `feat(hand): share camera frames with the game and switch lenses` |
| 9 | Nền camera toàn màn hình, khung game trong suốt | `feat(game): draw the camera feed full screen behind the game` |
| 10 | Font VT323 | `feat(app): add the vt323 pixel font` |
| 11 | Công cụ vẽ art + ghi file Aseprite | `build(tools): add pixel art generator with aseprite export` |
| 12 | Vẽ từng nhóm sprite | `feat(art): draw ...` (mỗi nhóm một commit) |
| 13 | Đọc sprite sheet + animation | `feat(game): load aseprite sprite sheets` |
| 14 | Data Core | `feat(core): add data core target` |
| 15 | Vẽ entity bằng sprite, animation chết | `feat(game): animate entities with sprites` |
| 16 | Hiệu ứng: chém, tia lửa, hạt, chữ điểm, nổ, rung | `feat(game): add hit, burst and explosion effects` |
| 17 | Giao diện mới + nút trong game | `feat(game): redraw the hud and screens as pixel art` |
| 18 | Thử trên máy, ghi kết quả | `docs(roadmap): record m4a progress` |

**Tiến độ (14/12/2026):** bước 1–17 xong, CI xanh. Thêm ngoài kế hoạch: entity bị chém trôi chậm tại chỗ để animation vỡ dễ nhìn; vùng giữa màn hình được loại khỏi cử chỉ back của hệ thống, để cú chém bắt đầu từ mép không thoát game. Bước 18: đã chạy trên A71: màn tiêu đề, HUD, nút, sprite, hiệu ứng chém đều đúng, FPS ~60; độ mượt của tracking tay cần chủ máy thử trực tiếp.

## 6. Kiểm thử

- **Unit:** One Euro (đứng yên thì gần như không rung, bước nhảy thì bám nhanh, reset), `CameraFit` (cắt giữa, lật, điểm ngoài khung bị kẹp), Data Core (điểm, spawn), đọc JSON sprite sheet (tách sang `:core` nếu được).
- **Công cụ art:** script tự đọc lại file `.aseprite` vừa ghi (kiểm tra header, số frame, kích thước) và in ra contact sheet để xem bằng mắt.
- **Trên máy:** FPS game ổn định ~60; số lần nhận diện mỗi giây tăng so với M3; con trỏ nằm trên bàn tay trong ảnh; đổi camera trước/sau được; mọi animation chạy; chạm nút không tạo cú chém.

## 7. Rủi ro

| Rủi ro | Giảm thiểu |
|---|---|
| File `.aseprite` ghi tay sai định dạng | Theo đặc tả chính thức; script tự kiểm tra; PNG + JSON là nguồn game dùng, không phụ thuộc file `.aseprite` |
| Vẽ camera mỗi frame tốn GPU | Canvas phần cứng, bitmap 480x640, chỉ đổi khi có frame mới |
| MediaPipe đọc bitmap bất đồng bộ trong lúc bị ghi đè | Bể 3 bitmap; chỉ ghi vào bitmap không do game giữ |
| Art vẽ bằng code nhìn "máy móc" | Xem contact sheet sau mỗi nhóm, chỉnh tay từng chi tiết trước khi commit |
