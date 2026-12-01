plugins {
    id("clicktrack.multiplatform")
    id("clicktrack.include-in-coverage")
    id("clicktrack.ktlint")
    alias(libs.plugins.jetbrains.compose)
    alias(libs.plugins.compose.compiler)
    alias(libs.plugins.sqldelight)
    alias(libs.plugins.metro)
    alias(libs.plugins.buildconfig)
    alias(libs.plugins.roborazzi)
    kotlin("native.cocoapods")
    kotlin("plugin.serialization")
}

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
                implementation(libs.simpleIcons)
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
                implementation(libs.androidx.media)
                implementation(libs.firebase.bom.let { project.dependencies.platform(it) })
                implementation(libs.firebase.crashlytics)
                implementation(libs.googlePlay.review)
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
                implementation(libs.androidx.compose.ui.test.junit4)
                implementation(libs.androidx.compose.ui.test.manifest)
                implementation(libs.roborazzi)
                implementation(libs.roborazzi.compose)
                implementation(libs.roborazzi.junitRule)
                implementation(libs.composablePreviewScanner)
            }
        }

        iosMain {
            dependencies {
                implementation(libs.sqldelight.nativeDriver)
            }
        }
    }

    cocoapods {
        name = "ClickTrackMultiplatform"
        version = "1.0"
        summary = "Shared multiplatform code"
        homepage = "https://www.vsevolodganin.com/"

        ios.deploymentTarget = "15.0"

        framework {
            baseName = "ClickTrackMultiplatform"
        }

        pod("FirebaseCrashlytics") {
            version = "12.8.0"
        }

        podfile = rootProject.file("ios-app/Podfile")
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

roborazzi {
    outputDir.set(file("src/androidHostTest/screenshots"))
}

tasks.withType<Test>().configureEach {
    maxHeapSize = "2g"
}

tasks.withType<org.jetbrains.kotlin.gradle.targets.native.tasks.PodGenTask>().configureEach {
    doLast {
        val podfile = podfile.get()
        val minimalTarget = "deployment_target_major < 12 || (deployment_target_major == 12 && deployment_target_minor < 0)"
        val raisedTarget = "version = \"#{12}.#{0}\""
        val content = podfile.readText()
        check(minimalTarget in content && raisedTarget in content) {
            "Synthetic Podfile no longer raises pod deployment targets to 12.0, update the iOS 15.0 workaround"
        }
        podfile.writeText(
            content
                .replace(minimalTarget, "deployment_target_major < 15")
                .replace(raisedTarget, "version = \"15.0\""),
        )
    }
}
