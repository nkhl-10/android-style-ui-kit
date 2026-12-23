plugins {
    alias(libs.plugins.android.library)
    `maven-publish`
}

// What every style SDK in this repo shares: contrast maths, motion and haptics rules, the soft
// shadow engine, the base controls (toggle, slider, progress, bars, field, dialog) and one icon set.
// It draws nothing of its own look; each style module paints on top of it.
group = "com.styleuikit"
version = providers.gradleProperty("sdkVersion").get()

android {
    namespace = "com.styleuikit.core"
    compileSdk {
        version = release(37)
    }

    defaultConfig {
        minSdk = 26
    }

    // Lint holds every resource here to the ui_ prefix, so no style or app can collide with it.
    resourcePrefix = "ui_"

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
    api(libs.androidx.core.ktx)
    api(libs.androidx.appcompat)
}

publishing {
    publications {
        register<MavenPublication>("release") {
            groupId = "com.styleuikit"
            artifactId = "ui-core"
            version = providers.gradleProperty("sdkVersion").get()
            afterEvaluate { from(components["release"]) }
        }
    }
}
