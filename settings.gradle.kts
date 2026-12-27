
val mavenMirror: String? = providers.gradleProperty("mavenMirror").orNull

pluginManagement {
    val mirror: String? = providers.gradleProperty("mavenMirror").orNull
    repositories {
        mirror?.let { maven(it) }
        google()
        mavenCentral()
        gradlePluginPortal()
    }
}
dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        mavenMirror?.let { maven(it) }
        google()
        mavenCentral()
        maven("https://api.mapbox.com/downloads/v2/releases/maven")
    }
}

rootProject.name = "SafariGroupMtwara"
include(":app")
