# ADR 0001: Ship SLASH.exe as a native Android app (Kotlin + MediaPipe)

- **Status:** Accepted
- **Date:** 2026-12-14
- **Amended by:** [ADR 0002](0002-portrait-orientation.md): portrait, 360x640 frame

## Context

The original documentation ([SLASH.exe-All-Docs.md](../../SLASH.exe-All-Docs.md)) describes a web game (Vite + TypeScript + Phaser 3 + MediaPipe Tasks Vision + PWA) and lists "APK / native Android" under *Won't have in MVP*.

The project owner decided the game should be an installable **native Android app (APK)**. Several approaches were weighed:

| Option | Verdict |
|---|---|
| Wrap the web build with Capacitor | Least effort, but runs inside a WebView |
| **Kotlin + CameraX + MediaPipe Tasks for Android** | **Chosen:** first-party MediaPipe support, lowest tracking latency |
| Unity + community MediaPipe plugin | Unofficial plugin, heavy setup |
| Godot + custom Android plugin | Highest technical risk for hand tracking |

## Decision

- Language: **Kotlin**. Build: **Gradle (Kotlin DSL)** with a version catalog.
- Modules: `:core` (pure Kotlin/JVM gameplay logic, unit-tested) and `:app` (Android).
- Camera: **CameraX** `ImageAnalysis` with `STRATEGY_KEEP_ONLY_LATEST`.
- Hand tracking: **MediaPipe Tasks Vision for Android** (`HandLandmarker`, `LIVE_STREAM` mode), model bundled in `assets/`.
- Rendering: custom game loop on a `SurfaceView`, drawing a fixed **640x360** frame scaled with nearest-neighbor filtering. No third-party engine.
- Platform: Android only, `minSdk 24`, `targetSdk 36`, landscape.
- Distribution: signed APK on GitHub Releases. Google Play is optional and comes after the MVP.

## What this supersedes in the original documentation

| Docs section | Original | Now |
|---|---|---|
| §01 Non-goals, §03 Won't have | No APK / native Android | Native Android APK is the product |
| §03 Must have | PWA manifest, responsive web layout | Android launcher icon, landscape activity |
| §04 Architecture | Vite, TypeScript, Phaser 3, PWA | Kotlin, Gradle, CameraX, MediaPipe Android, SurfaceView |
| §04.6 Camera | `getUserMedia`, `requestVideoFrameCallback` | CameraX `ImageAnalysis`, runtime `CAMERA` permission |
| §04.7 Deployment | Static HTTPS hosting | APK build (CI artifact, GitHub Releases) |
| §05.1 Orientation | Do not lock orientation via API | Activity locked to `sensorLandscape` |
| §10.3 Device/browser tests | Chrome, Edge, Safari iOS | Android devices across API levels and camera qualities |

Everything else (game design, entities, scoring, slash detection, privacy, art direction) still applies unchanged.

## Consequences

- iOS is out of scope. Supporting it later would mean a separate port.
- Android Studio and the Android SDK are required for local development; CI builds the APK on GitHub-hosted runners.
- Privacy becomes stronger and easy to verify: the app declares **no `INTERNET` permission**, so camera data cannot leave the device.
- Gameplay logic lives in `:core`, which cannot import Android classes, so it stays testable on the plain JVM.
