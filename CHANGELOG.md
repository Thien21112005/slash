# Changelog

All notable changes to this project are documented in this file.
The format follows [Keep a Changelog](https://keepachangelog.com/en/1.1.0/) and the project uses [Semantic Versioning](https://semver.org/).

## [Unreleased]

### Added

- Project documentation, roadmap, implementation plan and ADR 0001 (native Android).
- Gradle build with a version catalog and a checksum-pinned wrapper.
- `:core` module: data model, tunable config, segment-circle collision, ring buffer and pixel-perfect viewport, with JUnit 5 tests.
- `:app` module: full-screen landscape activity and a fixed-timestep game loop rendering a 640x360 frame with nearest-neighbor scaling.
- Architecture dependency check, CI workflow (tests, lint, debug APK artifact) and Dependabot.
- Touch gameplay: byte bugs and corrupted bombs on arcs, slicing, score, lives, pause and restart.
- Hand tracking: camera toggle with a privacy rationale, on-device MediaPipe Hand Landmarker, hand cursor and tracking status. The app has no network permissions.

### Changed

- The game is played in portrait on a 360x640 frame (ADR 0002).
