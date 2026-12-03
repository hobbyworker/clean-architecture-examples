pluginManagement {
    repositories {
        google()
        mavenCentral()
        gradlePluginPortal()
    }
}

dependencyResolutionManagement {
    repositoriesMode = RepositoriesMode.FAIL_ON_PROJECT_REPOS
    repositories {
        google()
        mavenCentral()
    }
}

rootProject.name = "android-compose-mvvm-sqldelight"

// One module per layer. Each module's build file lists the layers it may use, so code that breaks the rule
// does not build: domain uses nothing, data and presentation use domain, and only app uses all three.
include(":domain", ":data", ":presentation", ":app")
