plugins {
    alias(libs.plugins.android.application)
}

// The showcase app. Screen 1 lists the style SDKs; each opens its own screen that renders every
// component of that style, in light and dark, so the set can be seen and touched rather than only
// compiled. Not published.
android {
    namespace = "com.styleuikit.sample"
    compileSdk {
        version = release(37)
    }

    defaultConfig {
        applicationId = "com.styleuikit.sample"
        // Same floor as the library, so the API 26-30 tint fallback can be seen on a real device.
        minSdk = 26
        targetSdk = 37
        versionCode = 1
        versionName = providers.gradleProperty("sdkVersion").get()
    }

    buildTypes {
        release {
            isMinifyEnabled = false
        }
    }

    buildFeatures {
        viewBinding = true
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}

dependencies {
    implementation(project(":ui-core"))
    implementation(project(":liquid-glass-ui"))
    implementation(project(":flat-ui"))
    implementation(project(":neumorphic-ui"))
    implementation(project(":clay-ui"))
    implementation(project(":skeuo-ui"))
    implementation(libs.androidx.fragment.ktx)
    implementation(libs.androidx.constraintlayout)
    implementation(libs.androidx.coordinatorlayout)
}
