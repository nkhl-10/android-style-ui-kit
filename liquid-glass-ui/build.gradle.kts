plugins {
    alias(libs.plugins.android.library)
    `maven-publish`
}

// Gradle matches an includeBuild substitution on the project's group + name, not on the
// publication block below, so both have to agree.
group = "com.styleuikit"
version = providers.gradleProperty("sdkVersion").get()

android {
    namespace = "com.styleuikit.liquidglass"
    compileSdk {
        version = release(37)
    }

    defaultConfig {
        // Android 8.0 (API 26) and up, like the other style SDKs.
        // GlassBlur needs the software fallback below API 31; see its own notes.
        minSdk = 26
    }

    buildFeatures {
        viewBinding = true
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    publishing {
        singleVariant("release") {
            withSourcesJar()
        }
    }
}

dependencies {
    // Shared with the other style SDKs: contrast rules, motion, icons. api, so an app that adds only
    // liquid-glass-ui still compiles against the shared types.
    api(project(":ui-core"))
    api(libs.androidx.core.ktx)
    api(libs.androidx.appcompat)
    api(libs.material)
    implementation(libs.androidx.constraintlayout)
    implementation(libs.androidx.coordinatorlayout)
    // api: GlassSpacingDecoration is a public RecyclerView.ItemDecoration.
    api(libs.androidx.recyclerview)
}

publishing {
    publications {
        register<MavenPublication>("release") {
            groupId = "com.styleuikit"
            artifactId = "liquid-glass-ui"
            version = providers.gradleProperty("sdkVersion").get()
            afterEvaluate { from(components["release"]) }
        }
    }
}
