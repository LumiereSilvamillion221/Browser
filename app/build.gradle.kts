plugins {
    id("com.android.application")
}

val geckoviewVersion: String = providers.gradleProperty("geckoviewVersion").orNull
    ?: error("Set geckoviewVersion (gradle.properties or -PgeckoviewVersion=...). See README.")

android {
    namespace = "app.veil.browser"
    // The newest GeckoView requires compileSdk 37.2 (a minor API level)
    compileSdk {
        version = release(37) {
            minorApiLevel = 2
        }
    }

    defaultConfig {
        applicationId = "app.veil.browser"
        minSdk = 26 // GeckoView needs Android 8.0+
        targetSdk = 35
        versionCode = 2
        versionName = "0.2.0"
        ndk { abiFilters += "arm64-v8a" } // matches the arm64-only GeckoView artifact below
    }

    packaging { jniLibs { useLegacyPackaging = true } }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}

dependencies {
    // Release-channel GeckoView, arm64 only (keeps the APK far smaller than the all-ABI build).
    implementation("org.mozilla.geckoview:geckoview-arm64-v8a:$geckoviewVersion")
}
