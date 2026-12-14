# ADR 0002: Play in portrait orientation

- **Status:** Accepted
- **Date:** 2026-12-14
- **Amends:** [ADR 0001](0001-native-android.md) (orientation and frame size)

## Context

Up to M2 the game ran in landscape (`sensorLandscape`) with a 640x360 frame. While testing hand tracking on a Galaxy A71, the project owner found that holding the phone sideways makes it hard for the front camera to see the hand: the camera sits on a short edge, so it ends up at one side of the player instead of facing them, and the phone is awkward to stand up.

In portrait the front camera sits at the top center, facing the player, and the phone is easy to lean against something. The upright camera frame is 3:4 (480x640), which is closer to a portrait play area than a landscape one.

## Decision

- The activity is locked to `portrait`. Landscape is no longer supported.
- The logical frame is **360x640** (9:16), still scaled by whole numbers with nearest-neighbor filtering. On a 1080x2400 screen that is x3 (1080x1920), with dark bands above and below.
- Gameplay constants written in pixels are scaled to keep the same feel. Gravity goes from 320 to 570 px/s² (320 × 640 / 360), so arcs take about as long as before. Fractions of the width or height stay as they are.
- Slash speed is still measured in play-area widths per second. The width is now the short side, so the thresholds are tuned again on the device in M3.
- CameraX asks for a 480x640 analysis stream, because the size is given after rotation to the target orientation.

## Consequences

- One fixed orientation: no layout or camera handling for landscape.
- The bands above and below the frame on tall phones can hold the camera controls later without covering the play area.
- The art track uses a 360x640 canvas; nothing drawn for 640x360 needs to be kept.
- ADR 0001 stays valid except for the orientation and frame size.
