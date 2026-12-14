import com.android.build.api.artifact.SingleArtifact
import org.jetbrains.kotlin.gradle.dsl.JvmTarget
import java.net.URI
import java.security.MessageDigest

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
}

android {
    namespace = "io.github.thien21112005.slash"
    compileSdk = 36

    defaultConfig {
        applicationId = "io.github.thien21112005.slash"
        // MediaPipe Tasks requires API 24+.
        minSdk = 24
        targetSdk = 36
        versionCode = 1
        versionName = "0.0.1"
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro",
            )
        }
    }

    buildFeatures {
        // BuildConfig.DEBUG gates the slash tuning overlay.
        buildConfig = true
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    lint {
        warningsAsErrors = false
        abortOnError = true
    }

    androidResources {
        // MediaPipe memory-maps the model from assets, which requires it to be stored uncompressed.
        noCompress += "task"
    }
}

kotlin {
    compilerOptions {
        jvmTarget.set(JvmTarget.JVM_17)
    }
}

/**
 * Privacy guard (ADR 0001): fails if the merged manifest of a variant requests network access.
 * Libraries can add permissions silently through manifest merging, so check the merged result.
 */
abstract class CheckNetworkPermissionsTask : DefaultTask() {
    @get:InputFile
    @get:PathSensitive(PathSensitivity.NONE)
    abstract val mergedManifest: RegularFileProperty

    @TaskAction
    fun check() {
        val forbidden = setOf(
            "android.permission.INTERNET",
            "android.permission.ACCESS_NETWORK_STATE",
            "android.permission.ACCESS_WIFI_STATE",
            "android.permission.CHANGE_NETWORK_STATE",
        )
        val declared = Regex("""<uses-permission(?:-sdk-23)?\b[^>]*android:name="([^"]+)"""")
            .findAll(mergedManifest.get().asFile.readText())
            .map { it.groupValues[1] }
            .toSortedSet()
        val leaked = declared.intersect(forbidden)
        if (leaked.isNotEmpty()) {
            throw GradleException("Merged manifest requests network permissions: $leaked")
        }
        logger.lifecycle("Merged manifest permissions: ${declared.ifEmpty { setOf("(none)") }}")
    }
}

/**
 * Downloads a build-time asset once and verifies its SHA-256, so the binary model is never
 * committed to git and a tampered or changed file fails the build.
 */
abstract class DownloadVerifiedAssetTask : DefaultTask() {
    @get:Input
    abstract val url: Property<String>

    @get:Input
    abstract val sha256: Property<String>

    @get:Input
    abstract val fileName: Property<String>

    @get:OutputDirectory
    abstract val outputDir: DirectoryProperty

    @TaskAction
    fun download() {
        val target = outputDir.get().asFile.resolve(fileName.get())
        if (target.isFile && sha256Of(target) == sha256.get()) return
        target.parentFile.mkdirs()
        val partial = target.resolveSibling("${target.name}.part")
        URI(url.get()).toURL().openStream().use { input ->
            partial.outputStream().use { input.copyTo(it) }
        }
        val actual = sha256Of(partial)
        if (actual != sha256.get()) {
            partial.delete()
            throw GradleException("Checksum mismatch for ${url.get()}: expected ${sha256.get()}, got $actual")
        }
        target.delete()
        check(partial.renameTo(target)) { "Could not move ${partial.name} into place" }
    }

    private fun sha256Of(file: File): String {
        val digest = MessageDigest.getInstance("SHA-256")
        file.inputStream().use { input ->
            val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
            while (true) {
                val read = input.read(buffer)
                if (read < 0) break
                digest.update(buffer, 0, read)
            }
        }
        return digest.digest().joinToString("") { "%02x".format(it) }
    }
}

val checkNetworkPermissions by tasks.registering {
    group = "verification"
    description = "Fails if any variant's merged manifest requests network access."
}

androidComponents {
    onVariants { variant ->
        val name = variant.name.replaceFirstChar { it.uppercase() }
        val perVariant = tasks.register<CheckNetworkPermissionsTask>("check${name}NetworkPermissions") {
            group = "verification"
            mergedManifest.set(variant.artifacts.get(SingleArtifact.MERGED_MANIFEST))
        }
        checkNetworkPermissions.configure { dependsOn(perVariant) }

        // MediaPipe hand landmarker model (Apache 2.0), pinned to a versioned URL and checksum.
        val handModel = tasks.register<DownloadVerifiedAssetTask>("download${name}HandLandmarkerModel") {
            group = "build setup"
            url.set("https://storage.googleapis.com/mediapipe-models/hand_landmarker/hand_landmarker/float16/1/hand_landmarker.task")
            sha256.set("fbc2a30080c3c557093b5ddfc334698132eb341044ccee322ccf8bcf3607cde1")
            fileName.set("hand_landmarker.task")
        }
        variant.sources.assets?.addGeneratedSourceDirectory(handModel, DownloadVerifiedAssetTask::outputDir)
    }
}

tasks.named("check") { dependsOn(checkNetworkPermissions) }

dependencies {
    implementation(project(":core"))
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.activity.ktx)
    implementation(libs.camerax.core)
    implementation(libs.camerax.camera2)
    implementation(libs.camerax.lifecycle)
    implementation(libs.camerax.view)
    implementation(libs.mediapipe.tasks.vision)
}
