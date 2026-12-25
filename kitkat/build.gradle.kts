plugins {
    alias(libs.plugins.android.application)
}

android {
    namespace = "com.shilapi.xcertplay.kitkat"
    compileSdk {
        version = release(36)
    }

    defaultConfig {
        applicationId = "com.shihab.diplay.kitkat"
        minSdk = 19
        targetSdk = 19
        versionCode = 2
        versionName = "0.2.12-kitkat"
        multiDexEnabled = true
        ndk {
            abiFilters += listOf("armeabi-v7a")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }

    packaging {
        jniLibs {
            excludes += setOf("lib/arm64-v8a/**", "lib/x86_64/**", "lib/x86/**")
        }
    }
}

dependencies {
    implementation(project(":shared"))
    implementation("androidx.multidex:multidex:2.0.1")
}
