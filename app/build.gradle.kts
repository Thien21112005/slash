import com.android.build.api.artifact.SingleArtifact
import org.jetbrains.kotlin.gradle.dsl.JvmTarget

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

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    lint {
        warningsAsErrors = false
        abortOnError = true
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
