import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
}

// ---- Versioning -------------------------------------------------------------
// VERSION holds "major.minor". CI passes the build number (GitHub run number),
// which becomes the patch part and feeds a monotonically increasing versionCode.
val baseVersion = rootProject.file("VERSION").readText().trim()
val buildNumber = System.getenv("THEKEY_BUILD_NUMBER").orEmpty().trim().ifEmpty { "0" }.toIntOrNull()
    ?: throw GradleException("THEKEY_BUILD_NUMBER must be a whole number")
val appVersionName = "$baseVersion.$buildNumber"
// The 2023 Play Store builds used versionCode 1..3, so stay above them. The release
// workflow also checks that every new build number is above the last tag's.
val appVersionCode = 100 + buildNumber
check(buildNumber >= 0 && appVersionCode <= 2_100_000_000) { "versionCode $appVersionCode is out of range" }

// ---- Release signing (from environment / CI secrets, never from the repo) ----
val keystoreFile = System.getenv("THEKEY_KEYSTORE_FILE")?.let { file(it) }
val hasReleaseKey = keystoreFile != null && keystoreFile.exists()

android {
    namespace = "com.cahitkarahan.thekey"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.cahitkarahan.thekey"
        minSdk = 14
        targetSdk = 36
        versionCode = appVersionCode
        versionName = appVersionName
        resourceConfigurations += listOf("en", "tr")
        vectorDrawables.useSupportLibrary = false
        // No PNG copies of the vectors: the only vectors live in -anydpi-v21 / -v26 folders (status icon,
        // adaptive icon layers) and older Android uses the hand-made PNGs. Saves about 17 KB.
        vectorDrawables.generatedDensities()
    }

    signingConfigs {
        if (hasReleaseKey) {
            create("release") {
                storeFile = keystoreFile
                storePassword = System.getenv("THEKEY_KEYSTORE_PASSWORD")
                keyAlias = System.getenv("THEKEY_KEY_ALIAS")
                keyPassword = System.getenv("THEKEY_KEY_PASSWORD")
                enableV1Signing = true // Android < 7 needs JAR signing
                enableV2Signing = true
                enableV3Signing = true
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
            signingConfig = if (hasReleaseKey) signingConfigs.getByName("release") else signingConfigs.getByName("debug")
        }
        debug {
            applicationIdSuffix = ".debug"
            versionNameSuffix = "-debug"
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_1_8
        targetCompatibility = JavaVersion.VERSION_1_8
    }

    buildFeatures {
        buildConfig = true
        aidl = false
        renderScript = false
        resValues = false
        shaders = false
    }

    lint {
        abortOnError = true
        checkReleaseBuilds = true
        warningsAsErrors = false
        error += listOf("NewApi", "InlinedApi")
        disable += listOf("GradleDependency", "OldTargetApi", "MinSdkTooLow", "ExpiredTargetSdkVersion", "SetTextI18n")
        sarifReport = true
        textReport = true
        htmlReport = true
    }

    packaging {
        resources.excludes += listOf("META-INF/**", "kotlin/**", "**.properties", "DebugProbesKt.bin")
    }

    // Google Play (App Bundle) delivery. Keep every language in the base APK: the in-app
    // language switch (Settings → Language) needs the Turkish strings even when the
    // phone is set to English, and language splits would only install the device's.
    // Density splits stay on (they only drop launcher/notification icons for other
    // screens); there is no native code, so the ABI split never produces anything.
    bundle {
        language { enableSplit = false }
        density { enableSplit = true }
        abi { enableSplit = true }
    }

    dependenciesInfo {
        includeInApk = false // keeps the APK smaller and reproducible (F-Droid friendly)
        includeInBundle = false
    }

    testOptions {
        unitTests.isReturnDefaultValues = true
    }
}

dependencies {
    // The app has ZERO runtime dependencies on purpose: framework APIs only.
    testImplementation(libs.junit)
    testImplementation(libs.json)
}
