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
- A pixel data blade as the weapon: with the camera it follows the index fingertip and points away from the palm; with touch it follows the finger. Slashes leave a pixel brush trail.
- A 3-2-1 countdown before each run, spawns that start slow and ramp up into groups, and streaks with a x1 to x5 combo multiplier and a bonus for cutting several viruses in one swing.
- Larger, more detailed viruses (48 and 64 px) and a bigger explosion; hand-drawn pixel digits for scores; DOUBLE, TRIPLE, MULTI, COMBO and MISS banners; shockwaves, hit stop, a white flash on bombs and a red frame when a life is lost.
- Pixel HUD with in-game buttons for the camera, front/back lens switch and pause, a logo title screen, and framed pause and game over panels with accuracy. VT323 pixel font.

### Changed

- The game is played in portrait on a 360x640 frame (ADR 0002).
- The camera feed fills the screen behind a transparent game frame instead of a corner preview.
- Smoother, faster hand tracking: one tracked hand, a One Euro filter, reused frame bitmaps and an eased cursor.
- Slashes that start at a screen edge no longer trigger the system back gesture.
