plugins {
    alias(libs.plugins.android.library)
    `maven-publish`
}

// Skeuomorphism: parts that look and behave like real objects - leather, paper, wood, metal,
// glass and glossy plastic, lit from above, with physical presses, a rotary knob, a keypad and an
// analog clock. Textures are made in code once and cached: the SDK ships no images.

android {
    namespace = "com.styleuikit.skeuo"
    compileSdk {
        version = release(37)
    }

    defaultConfig {
        minSdk = 26
    }

    // Every resource here starts with skeuo_, so it cannot collide with another style or the app.
    resourcePrefix = "skeuo_"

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
    api(project(":ui-core"))
}

publishing {
    publications {
        register<MavenPublication>("release") {
            groupId = "com.styleuikit"
            artifactId = "skeuo-ui"
            version = providers.gradleProperty("sdkVersion").get()
            afterEvaluate { from(components["release"]) }
        }
    }
}
