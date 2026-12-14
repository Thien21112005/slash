plugins {
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.kotlin.android) apply false
    alias(libs.plugins.kotlin.jvm) apply false
}

/**
 * Enforces the package dependency rules from doc/PLAN.md section 2.1 inside :app.
 * (:core is a plain JVM module, so it cannot depend on Android at all.)
 */
val checkArchitecture by tasks.registering {
    group = "verification"
    description = "Fails if forbidden imports cross package boundaries in :app."
    val appSrc = layout.projectDirectory.dir("app/src/main/java")
    inputs.dir(appSrc).optional()
    val root = rootDir
    doLast {
        val base = appSrc.asFile.resolve("io/github/thien21112005/slash")
        val rules = listOf(
            Triple("game", Regex("""^import\s+(io\.github\.thien21112005\.slash\.hand\.|com\.google\.mediapipe\.|androidx\.camera\.)"""),
                "game must not depend on hand tracking, MediaPipe or CameraX"),
            Triple("hand", Regex("""^import\s+io\.github\.thien21112005\.slash\.game\."""),
                "hand must not depend on game rendering"),
        )
        val violations = mutableListOf<String>()
        for ((pkg, pattern, reason) in rules) {
            base.resolve(pkg).takeIf { it.isDirectory }?.walkTopDown()
                ?.filter { it.isFile && it.extension == "kt" }
                ?.forEach { file ->
                    file.readLines().forEachIndexed { i, line ->
                        if (pattern.containsMatchIn(line.trim())) {
                            violations += "${file.relativeTo(root)}:${i + 1}  $reason\n    ${line.trim()}"
                        }
                    }
                }
        }
        if (violations.isNotEmpty()) {
            throw GradleException("Architecture check failed (${violations.size}):\n" + violations.joinToString("\n"))
        }
        logger.lifecycle("Architecture check passed.")
    }
}
