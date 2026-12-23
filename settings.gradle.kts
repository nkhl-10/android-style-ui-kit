pluginManagement {
    repositories {
        google()
        mavenCentral()
        gradlePluginPortal()
    }
}
dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        mavenCentral()
    }
}

rootProject.name = "android-style-uikit"
// One repo, several style SDKs. ui-core is what they share; each style is its own artifact, so an
// app ships only the look it uses.
include(":ui-core")
include(":liquid-glass-ui")
include(":flat-ui")
include(":neumorphic-ui")
include(":clay-ui")
include(":skeuo-ui")
// A one-screen app that renders every component, so the set can be seen and touched.
include(":sample")
