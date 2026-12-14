package io.github.thien21112005.slash.core

/**
 * Single source of tunable constants. Values are starting points; record tuned
 * values per device in doc/ROADMAP.md section 11.
 */
object GameConfig {
    const val WIDTH = 640
    const val HEIGHT = 360
    const val TICK_HZ = 60

    object Entities {
        /** How long a hit entity stays on screen for its destroy effect. */
        const val HIT_LINGER_SEC = 0.25f
    }

    object Mapping {
        /** Fraction of the camera frame ignored on each edge, so players need not reach the border. */
        const val EDGE_MARGIN = 0.1f
    }

    object Smoothing {
        const val ALPHA = 0.5f
        const val RESET_AFTER_MS = 250L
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

    object Trail {
        const val MAX_POINTS = 32
        const val MAX_AGE_MS = 120L
        const val MIN_DISTANCE = 4f
    }

    object Combo {
        const val WINDOW_MS = 800L
        const val STEP = 3
        const val MAX_MULTIPLIER = 5
    }

    object Caps {
        const val MAX_ENTITIES = 30
        const val MAX_PARTICLES = 300
    }
}
