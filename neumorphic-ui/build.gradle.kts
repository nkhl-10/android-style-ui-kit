plugins {
    alias(libs.plugins.android.library)
    `maven-publish`
}

// Neumorphism: everything is cut from one surface colour and shaped by light. Raised parts cast a
// light shadow up-left and a dark one down-right; inset parts take the same shadows inside. A
// press pushes a raised part in. Drawn with ui-core's SoftSurfaceDrawable (cached soft shadows).
group = "com.styleuikit"
version = providers.gradleProperty("sdkVersion").get()

android {
    namespace = "com.styleuikit.neumorphic"
    compileSdk {
        version = release(37)
    }

    defaultConfig {
        minSdk = 26
    }

    // Every resource here starts with neu_, so it cannot collide with another style or the app.
    resourcePrefix = "neu_"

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
            artifactId = "neumorphic-ui"
            version = providers.gradleProperty("sdkVersion").get()
            afterEvaluate { from(components["release"]) }
        }
    }
}
