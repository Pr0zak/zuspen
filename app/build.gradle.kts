import java.util.Properties

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}

android {
    namespace = "io.github.pr0zak.zuspen"
    compileSdk = 36

    defaultConfig {
        applicationId = "io.github.pr0zak.zuspen"
        minSdk = 30
        targetSdk = 36
        // One source of truth: VERSION at the repo root (e.g. 0.1.0). The release
        // tag v<VERSION> must match it; the release workflow checks.
        val ver = rootProject.file("VERSION").readText().trim()
        val (maj, min, pat) = ver.split(".").map { it.toInt() }
        versionName = ver
        versionCode = maj * 10000 + min * 100 + pat
    }

    // Two builds from one source. "github": the APK on GitHub releases, which can update itself from them. "play": the
    // Google Play build, which must not, so it has no permission to install packages (that is in src/github/).
    flavorDimensions += "store"
    productFlavors {
        create("github") {
            dimension = "store"
            buildConfigField("boolean", "SELF_UPDATE", "true")
        }
        create("play") {
            dimension = "store"
            buildConfigField("boolean", "SELF_UPDATE", "false")
        }
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }

    // The upload/signing key lives in keystores/ (git-ignored), its passwords in
    // keystores/signing.properties. CI writes both from repository secrets.
    val signing = Properties().apply {
        val f = rootProject.file("keystores/signing.properties")
        if (f.exists()) f.inputStream().use { load(it) }
    }
    val hasKey = signing.getProperty("storeFile") != null
    signingConfigs {
        create("release") {
            storeFile = signing.getProperty("storeFile")?.let { rootProject.file(it) }
            storePassword = signing.getProperty("storePassword")
            keyAlias = signing.getProperty("keyAlias")
            keyPassword = signing.getProperty("keyPassword")
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            if (hasKey) signingConfig = signingConfigs.getByName("release")
        }
        debug {
            // Same key as release when it is here, so debug and release install over each other.
            if (hasKey) signingConfig = signingConfigs.getByName("release")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions {
        jvmTarget = "17"
    }
}

dependencies {
    implementation("androidx.core:core-ktx:1.15.0")
    implementation("androidx.activity:activity-compose:1.9.3")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.8.7")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.9.0")
    // Gemini Nano on phones that have it (Ask AI, no key).
    implementation("com.google.mlkit:genai-prompt:1.0.0")

    implementation(platform("androidx.compose:compose-bom:2024.12.01"))
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-extended")

    testImplementation("junit:junit:4.13.2")
    // Android's org.json is a stub in JVM unit tests.
    testImplementation("org.json:json:20250517")
}
