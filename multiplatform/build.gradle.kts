import org.jetbrains.kotlin.gradle.plugin.mpp.KotlinNativeTarget

plugins {
    id("clicktrack.multiplatform")
    id("clicktrack.include-in-coverage")
    id("clicktrack.ktlint")
    alias(libs.plugins.jetbrains.compose)
    alias(libs.plugins.compose.compiler)
    alias(libs.plugins.sqldelight)
    alias(libs.plugins.metro)
    alias(libs.plugins.buildconfig)
    kotlin("plugin.serialization")
}

group = "com.vsevolodganin.clicktrack"

kotlin {
    android {
        namespace = "com.vsevolodganin.clicktrack.multiplatform"

        androidResources {
            enable = true
        }

        withHostTest {
            isIncludeAndroidResources = true
        }
    }

    sourceSets {
        commonMain {
            dependencies {
                implementation(libs.jetbrains.compose.runtime)
                implementation(libs.jetbrains.compose.foundation)
                implementation(libs.jetbrains.compose.ui)
                implementation(libs.jetbrains.compose.material3)
                implementation(libs.jetbrains.compose.materialIconsExtended)
                implementation(libs.jetbrains.compose.uiToolingPreview)
                implementation(libs.jetbrains.compose.resources)
                implementation(libs.bundles.decompose)
                implementation(libs.bundles.kotlinx.serialization)
                implementation(libs.kotlinx.datetime)
                implementation(libs.uuid)
                implementation(libs.metro.runtime)
                implementation(libs.sqldelight.runtime)
                implementation(libs.sqldelight.coroutines)
                implementation(libs.multiplatformSettings)
                implementation(libs.multiplatformSettings.coroutines)
                implementation(libs.reorderable)
            }
        }

        commonTest {
            dependencies {
                implementation(kotlin("test"))
                implementation(libs.kotlinx.coroutines.test)
                implementation(libs.turbine)
                implementation(libs.multiplatformSettings.test)
            }
        }

        androidMain {
            dependencies {
                implementation(libs.androidx.appcompat)
                implementation(libs.androidx.annotation)
                implementation(libs.androidx.activity.compose)
                implementation(libs.androidx.fragment)
                implementation(libs.androidx.constraintLayout.compose)
                implementation(libs.androidx.dataStore)
                implementation(libs.androidx.workManager)
                implementation(libs.androidx.splashScreen)
                implementation(libs.androidx.media3.session)
                implementation(libs.firebase.bom.let { project.dependencies.platform(it) })
                implementation(libs.firebase.crashlytics)
                implementation(libs.googlePlay.review)
                implementation(libs.googlePlay.services.wearable)
                implementation(libs.sqldelight.androidDriver)
            }
        }

        getByName("androidHostTest") {
            dependencies {
                implementation(libs.mockk.android)
                implementation(libs.mockk.agent)
                implementation(libs.testParameterInjector)
                implementation(libs.sqldelight.sqliteDriver)
                implementation(libs.robolectric)
                implementation(libs.androidx.test.core)
                implementation(libs.androidx.compose.uiTestJunit4)
                implementation(libs.androidx.compose.uiTestManifest)
            }
        }

        iosMain {
            dependencies {
                implementation(libs.sqldelight.nativeDriver)
            }
        }
    }

    targets.withType<KotlinNativeTarget>().configureEach {
        binaries.framework {
            baseName = "ClickTrackMultiplatform"
            isStatic = true
        }
        compilations.getByName("main").cinterops.create("crashlyticsInternal")
    }

    swiftPMDependencies {
        iosMinimumDeploymentTarget.set("15.0")

        swiftPackage(
            url = url("https://github.com/firebase/firebase-ios-sdk.git"),
            version = exact("13.2.0"),
            products = listOf(product("FirebaseCrashlytics")),
        )
    }
}

sqldelight {
    databases {
        create("Database") {
            packageName = "com.vsevolodganin.clicktrack"
            schemaOutputDirectory = file("src/commonMain/sqldelight/schema")
        }
    }
}

compose.resources {
    publicResClass = true
    packageOfResClass = "clicktrack.multiplatform.generated.resources"
}

buildConfig {
    packageName("com.vsevolodganin.clicktrack.multiplatform")

    sourceSets.named("androidMain") {
        buildConfigField("Int", "VERSION_CODE", "${providers.gradleProperty("clicktrack.android.versionCode").get().toInt()}")
        buildConfigField("String", "VERSION_NAME", "\"${providers.gradleProperty("clicktrack.android.versionName").get()}\"")
    }
}

dependencies {
    coreLibraryDesugaring(libs.desugarJdkLibs)
}
