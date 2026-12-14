# Pixel art generator / Công cụ vẽ pixel art

**English.** Every sprite in the game is drawn by code here, pixel by pixel, with the palette in `palette.py`. `build.py` writes:

- `art/<name>.aseprite`: editable sources with frames and animation tags; open them in [Aseprite](https://www.aseprite.org/).
- `app/src/main/assets/sprites/<name>.png` and `.json`: horizontal sprite strips with Aseprite's JSON export format (array of frames, `meta.frameTags`). A sheet exported from Aseprite in the same format can replace them directly.

```sh
python -I tools/art/build.py                       # all sprites
python -I tools/art/build.py --only byte-bug --preview build/art-preview
```

Requires Python 3.11+ and Pillow. Output is deterministic. Each `.aseprite` file is read back and compared with what was drawn.

**Tiếng Việt.** Toàn bộ sprite của game được vẽ bằng code ở đây, từng pixel, theo bảng màu trong `palette.py`. `build.py` xuất:

- `art/<name>.aseprite`: file nguồn có frame và tag animation, mở được bằng Aseprite để chỉnh tay.
- `app/src/main/assets/sprites/<name>.png` và `.json`: sprite sheet ngang, JSON theo định dạng export của Aseprite. Có thể export từ Aseprite cùng định dạng để thay thế trực tiếp.

Cần Python 3.11+ và Pillow. Kết quả luôn giống nhau giữa các lần chạy; mỗi file `.aseprite` được đọc lại để so với hình đã vẽ.
