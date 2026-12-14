package io.github.thien21112005.slash.core

/**
 * Single source of tunable constants. Values are starting points; record tuned
 * values per device in doc/ROADMAP.md section 11.
 */
object GameConfig {
    /** Portrait play area (ADR 0002). */
    const val WIDTH = 360
    const val HEIGHT = 640
    const val TICK_HZ = 60

    object Entities {
        /** How long a hit entity stays on screen: its hit flash plus destroy animation. */
        const val HIT_LINGER_SEC = 0.72f

        /** Share of its speed a hit entity keeps; it then drifts without gravity. */
        const val HIT_SPEED_KEEP = 0.15f
    }

    object Spawn {
        /**
         * Downward acceleration in game pixels per second squared. Scaled with the height
         * (320 at 360 px) so arcs last about as long as in the landscape build.
         */
        const val GRAVITY = 570f
        const val DATA_CORE_CHANCE = 0.12f

        /** Launch x range, as a fraction of the screen width. */
        const val LAUNCH_X_MIN = 0.15f
        const val LAUNCH_X_MAX = 0.85f

        /** Where the arc heads by the time it falls back down, as a fraction of the width. */
        const val TARGET_X_MIN = 0.3f
        const val TARGET_X_MAX = 0.7f

        /** Apex height range, as a fraction of the screen height measured from the top. */
        const val PEAK_Y_MIN = 0.25f
        const val PEAK_Y_MAX = 0.55f
    }

    /** Ramp over a run (DifficultyDirector): slow and sparse first, then denser. */
    object Difficulty {
        const val RAMP_SEC = 75f
        const val START_INTERVAL_SEC = 1.4f
        const val MIN_INTERVAL_SEC = 0.55f
        const val START_BOMB_CHANCE = 0.1f
        const val MAX_BOMB_CHANCE = 0.2f
        const val PAIRS_AFTER_SEC = 20f
        const val TRIPLES_AFTER_SEC = 45f
        const val PAIR_CHANCE = 0.3f
        const val TRIPLE_CHANCE = 0.15f
    }

    object Run {
        /** The 3, 2, 1 before each run. */
        const val COUNTDOWN_SEC = 3f
    }

    object Lives {
        const val START = 3
    }

    /** One Euro filter on hand positions (play-area units, seconds). */
    object Smoothing {
        /** Cutoff while the hand is still, in Hz: lower removes more jitter. */
        const val MIN_CUTOFF = 1.0f
        /** How fast the cutoff rises with speed: higher means less lag when moving fast. */
        const val BETA = 5.0f
        /** Cutoff for the speed estimate, in Hz. */
        const val D_CUTOFF = 1.0f
        /** After a longer gap (hand lost), the next sample is taken as-is. */
        const val RESET_AFTER_MS = 250L
        /** The drawn cursor closes ~63% of the gap to the latest sample in this time. */
        const val CURSOR_TIME_CONSTANT_MS = 30f
    }

    object Tracking {
        /** Below this handedness score the hand still counts, but the HUD shows it as blurry. */
        const val LOW_CONFIDENCE = 0.6f
        const val MIN_DETECTION_CONFIDENCE = 0.5f
        const val MIN_PRESENCE_CONFIDENCE = 0.5f
        const val MIN_TRACKING_CONFIDENCE = 0.5f
        /** A sample older than this is treated as no hand (camera stalled or stopped). */
        const val STALE_AFTER_MS = 250L
        /**
         * Hands tracked at once. MediaPipe skips palm detection only while it tracks this
         * many hands, so 2 would run detection on every frame with one hand in view.
         */
        const val MAX_HANDS = 1
        /** Farther than this between two results (fraction of the frame), the tracked hand is taken as gone. */
        const val MAX_HAND_JUMP = 0.25f
    }

    object Slash {
        /** Speed in play-area widths per second. */
        const val SPEED_THRESHOLD = 1.5f
        const val RELEASE_RATIO = 0.6f
        const val MIN_SAMPLES = 2
        const val COOLDOWN_MS = 80L
        const val MIN_CONFIDENCE = 0.6f
        const val MAX_DT_MS = 150L
    }

    object Touch {
        /** Shorter drag segments (game pixels) are merged into the next one. */
        const val MIN_SEGMENT = 2f

        /** A touch that never moves farther than this (game pixels) is a tap, not a slash. */
        const val TAP_SLOP = 6f
    }

    object Trail {
        const val MAX_POINTS = 48
        const val MAX_AGE_MS = 220L
        const val MIN_DISTANCE = 4f
    }

    object Combo {
        /** Hits per multiplier step: x2 at a streak of 5, x3 at 10, ... */
        const val STEP = 5
        const val MAX_MULTIPLIER = 5

        /** Hits this close together count as one swing. */
        const val MULTI_WINDOW_MS = 250L

        /** Extra points for each target after the first in one swing. */
        const val MULTI_BONUS = 10
    }

    object Caps {
        const val MAX_ENTITIES = 30
        const val MAX_PARTICLES = 300
    }
}
