rootProject.name = "ClickTrack"

includeBuild("build-src")

include(":android-app")
include(":multiplatform")
include(":wear-app")

pluginManagement {
    repositories {
        google()
        mavenCentral()
        gradlePluginPortal()
    }
}
