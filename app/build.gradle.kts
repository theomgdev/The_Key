import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
}

// ---- Versioning -------------------------------------------------------------
// VERSION holds "major.minor". CI passes the build number (GitHub run number),
// which becomes the patch part and feeds a monotonically increasing versionCode.
val baseVersion = rootProject.file("VERSION").readText().trim()
val buildNumber = (System.getenv("THEKEY_BUILD_NUMBER") ?: "0").toInt()
val appVersionName = "$baseVersion.$buildNumber"
// Old Play Store builds used versionCode 1..3, so stay above them.
val appVersionCode = 100 + buildNumber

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
