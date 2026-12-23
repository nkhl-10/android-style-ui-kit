plugins {
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.android.library) apply false
}

// On GitHub Actions (GITHUB_REPOSITORY is set) every SDK module also gets this repository's GitHub
// Packages Maven registry, so `publishAllPublicationsToGitHubPackagesRepository` uploads
// com.styleuikit:<module>:<sdkVersion>. Local builds are unchanged: use publishToMavenLocal.
subprojects {
    pluginManager.withPlugin("maven-publish") {
        val repo = System.getenv("GITHUB_REPOSITORY") ?: return@withPlugin
        extensions.configure<PublishingExtension> {
            repositories {
                maven {
                    name = "GitHubPackages"
                    url = uri("https://maven.pkg.github.com/$repo")
                    credentials {
                        username = System.getenv("GITHUB_ACTOR")
                        password = System.getenv("GITHUB_TOKEN")
                    }
                }
            }
        }
    }
}
