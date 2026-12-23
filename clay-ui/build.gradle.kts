plugins {
    alias(libs.plugins.android.library)
    `maven-publish`
}

// Claymorphism: soft, inflated, pastel 3D shapes. A clay part has a light inner highlight up-left,
// a soft inner shade down-right and a wide drop shadow below. A press squashes it and it bounces
// back on a spring. Drawn with ui-core's SoftSurfaceDrawable (cached soft shadows).

android {
    namespace = "com.styleuikit.clay"
    compileSdk {
        version = release(37)
    }

    defaultConfig {
        minSdk = 26
    }

    // Every resource here starts with clay_, so it cannot collide with another style or the app.
    resourcePrefix = "clay_"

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
            artifactId = "clay-ui"
            version = providers.gradleProperty("sdkVersion").get()
            afterEvaluate { from(components["release"]) }
        }
    }
}
