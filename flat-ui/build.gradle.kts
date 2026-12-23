plugins {
    alias(libs.plugins.android.library)
    `maven-publish`
}

// Flat Design: solid colours, clean shapes, no shadows or gradients. Pressed states change colour
// (with a ripple) instead of depth. Built on ui-core's base controls.
group = "com.styleuikit"
version = providers.gradleProperty("sdkVersion").get()

android {
    namespace = "com.styleuikit.flat"
    compileSdk {
        version = release(37)
    }

    defaultConfig {
        minSdk = 26
    }

    // Every resource here starts with flat_, so it cannot collide with another style or the app.
    resourcePrefix = "flat_"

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
            artifactId = "flat-ui"
            version = providers.gradleProperty("sdkVersion").get()
            afterEvaluate { from(components["release"]) }
        }
    }
}
