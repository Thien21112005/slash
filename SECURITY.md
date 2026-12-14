# Security Policy

## Supported versions

Only the latest version on the `main` branch receives fixes while the project is pre-1.0.

## Reporting a vulnerability

Please do **not** open a public issue for security problems. Use GitHub's private vulnerability reporting instead: open the repository's **Security** tab and choose **Report a vulnerability**.

Especially relevant for this project:

- Any path where camera frames, images or hand landmarks could leave the device or be stored.
- Camera access that starts without an explicit user action, or that keeps running after the player turns the camera off or leaves the app.
- Any change that adds the `INTERNET` permission or another way for data to leave the device.

You can expect an initial response within 7 days.

---

## Báo cáo lỗ hổng bảo mật

Vui lòng **không** mở issue công khai cho vấn đề bảo mật. Hãy dùng tính năng báo cáo riêng của GitHub: vào tab **Security** của repository và chọn **Report a vulnerability**.

Đặc biệt quan trọng với dự án này: bất kỳ đường nào khiến frame camera, ảnh hoặc landmark bàn tay rời khỏi thiết bị hay bị lưu lại; camera tự bật khi người chơi chưa thao tác, hoặc vẫn chạy sau khi người chơi đã tắt hay thoát app; mọi thay đổi thêm quyền `INTERNET`.
