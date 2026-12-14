# Contributing to SLASH.exe

**English** | [Tiếng Việt](#đóng-góp-cho-slashexe)

Thanks for your interest in the project. Please read [doc/ROADMAP.md](doc/ROADMAP.md) and [doc/PLAN.md](doc/PLAN.md) first: work follows the milestone order, and anything outside the MVP scope goes to the post-MVP backlog.

## Setup

Install [Android Studio](https://developer.android.com/studio), open the project folder and let Gradle sync.

## Before opening a pull request

```bash
./gradlew checkArchitecture :core:test :app:lintDebug :app:assembleDebug
```

It must pass. CI runs the same command.

## Rules

- **Architecture:** gameplay logic goes in `:core` (no Android imports) and gets unit tests. In `:app`, the `game` package must not import `hand`, CameraX or MediaPipe, and `hand` must not import `game`. `./gradlew checkArchitecture` enforces this.
- **Privacy:** never upload, store or log camera frames or hand landmarks. Do not add the `INTERNET` permission.
- **Commits:** follow [Conventional Commits](https://www.conventionalcommits.org/), for example `feat(core): detect slashes from hand velocity`. Allowed types: `feat`, `fix`, `docs`, `style`, `refactor`, `perf`, `test`, `build`, `ci`, `chore`, `revert`. Scopes are listed in [doc/PLAN.md](doc/PLAN.md#7-quy-trình-git).
- **Scope:** keep each pull request to a single roadmap step.

---

# Đóng góp cho SLASH.exe

[English](#contributing-to-slashexe) | **Tiếng Việt**

Cảm ơn bạn đã quan tâm đến dự án. Hãy đọc [doc/ROADMAP.md](doc/ROADMAP.md) và [doc/PLAN.md](doc/PLAN.md) trước: công việc đi theo thứ tự milestone, những gì nằm ngoài phạm vi MVP thì đưa vào backlog sau MVP.

## Cài đặt

Cài [Android Studio](https://developer.android.com/studio), mở thư mục dự án và chờ Gradle sync xong.

## Trước khi mở pull request

```bash
./gradlew checkArchitecture :core:test :app:lintDebug :app:assembleDebug
```

Lệnh này phải pass. CI cũng chạy đúng lệnh này.

## Quy tắc

- **Kiến trúc:** logic gameplay nằm trong `:core` (không import Android) và phải có unit test. Trong `:app`, package `game` không được import `hand`, CameraX hay MediaPipe, còn `hand` không được import `game`. Lệnh `./gradlew checkArchitecture` sẽ kiểm tra việc này.
- **Quyền riêng tư:** không bao giờ upload, lưu hoặc log frame camera hay landmark của bàn tay. Không thêm quyền `INTERNET`.
- **Commit:** theo [Conventional Commits](https://www.conventionalcommits.org/), ví dụ `feat(core): detect slashes from hand velocity`. Các type được dùng: `feat`, `fix`, `docs`, `style`, `refactor`, `perf`, `test`, `build`, `ci`, `chore`, `revert`. Danh sách scope nằm trong [doc/PLAN.md](doc/PLAN.md#7-quy-trình-git).
- **Phạm vi:** mỗi pull request chỉ làm một bước trong roadmap.
