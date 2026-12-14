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
- Hand slashes: a speed-based slash detector turns hand motion into slashes.
- Pixel art drawn in code by `tools/art`, exported as Aseprite files and sprite sheets: animated byte bug, data core and bomb with hit and destroy frames, explosion, slash, spark, cursor, hearts, icons, logo and a cyberspace backdrop.
- Data Core target worth 25 points, with a larger hitbox and a slower arc.
- Hit effects: slash crescent along the swing, sparks, pixel debris, floating score, and a screen shake on bombs.
- Pixel HUD with in-game buttons for the camera, front/back lens switch and pause, a logo title screen, and framed pause and game over panels with accuracy. VT323 pixel font.

### Changed

- The game is played in portrait on a 360x640 frame (ADR 0002).
- The camera feed fills the screen behind a transparent game frame instead of a corner preview.
- Smoother, faster hand tracking: one tracked hand, a One Euro filter, reused frame bitmaps and an eased cursor.
- Slashes that start at a screen edge no longer trigger the system back gesture.
