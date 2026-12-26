@file:Suppress("UnstableApiUsage")

import com.android.build.api.variant.HostTestBuilder
import java.util.Properties

plugins {
    id("clicktrack.android.application")
    id("clicktrack.include-in-coverage")
    id("clicktrack.ktlint")
    id("com.google.gms.google-services")
    id("com.google.firebase.crashlytics")
    alias(libs.plugins.compose.compiler)
    alias(libs.plugins.metro)
}

val phoneKeystorePropertiesFile = rootProject.file("android-app/keystore.properties")
val phoneKeystoreProperties = Properties()
if (phoneKeystorePropertiesFile.exists()) {
    phoneKeystorePropertiesFile.inputStream().use(phoneKeystoreProperties::load)
}

android {
    namespace = "com.vsevolodganin.clicktrack.wear"

    defaultConfig {
        applicationId = "com.vsevolodganin.clicktrack"
        minSdk = 30
        versionCode = 1_000_000 + providers.gradleProperty("clicktrack.android.versionCode").get().toInt()
        versionName = providers.gradleProperty("clicktrack.android.versionName").get()
    }

    buildFeatures {
        compose = true
    }

    androidResources {
        localeFilters += setOf("en", "ru")
    }

    signingConfigs {
        getByName("debug") {
            storeFile = rootProject.file("android-app/debug.keystore")
            storePassword = "android"
            keyAlias = "androiddebugkey"
            keyPassword = "android"
        }

        if (phoneKeystorePropertiesFile.exists()) {
            create("release") {
                storeFile = phoneKeystoreProperties["releaseStoreFile"]?.let { rootProject.file("android-app/$it") }
                storePassword = phoneKeystoreProperties["releaseStorePassword"] as String?
                keyAlias = phoneKeystoreProperties["releaseKeyAlias"] as String?
                keyPassword = phoneKeystoreProperties["releaseKeyPassword"] as String?
            }
        }
    }

    testOptions {
        unitTests.isIncludeAndroidResources = true

        screenshotTests.create("screenshotTest") {
            engineVersion = libs.versions.screenshotTest.get()
            imageDifferenceThreshold = 0.0005f
            targetVariants.add("debug")

            dependencies {
                implementation(libs.androidx.compose.uiTooling)
                implementation(libs.screenshotTest.validationApi)
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                rootProject.file("android-app/proguard-rules.pro"),
            )

            if (phoneKeystorePropertiesFile.exists()) {
                signingConfig = signingConfigs.getByName("release")
            }
        }

        debug {
            applicationIdSuffix = ".debug"
        }
    }
}

// FIXME: Same AGP 9.5 bug as in android-app: remove both when fixed.
androidComponents {
    beforeVariants(selector().withBuildType("release")) { variantBuilder ->
        variantBuilder.hostTests[HostTestBuilder.UNIT_TEST_TYPE]?.enable = true
    }
}

base {
    archivesName = "click-track-wear-v${providers.gradleProperty("clicktrack.android.versionName").get()}"
}

dependencies {
    implementation(project(":multiplatform"))

    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.fragment)
    implementation(libs.androidx.splashScreen)
    implementation(libs.androidx.wear.ambient)
    implementation(libs.androidx.wear.compose.foundation)
    implementation(libs.androidx.wear.compose.material3)
    implementation(libs.androidx.wear.compose.navigation)
    implementation(libs.androidx.wear.input)
    implementation(libs.androidx.wear.ongoing)
    implementation(libs.androidx.wear.toolingPreview)
    implementation(libs.jetbrains.compose.resources)
    implementation(libs.jetbrains.compose.uiToolingPreview)
    implementation(libs.metro.runtime)

    coreLibraryDesugaring(libs.desugarJdkLibs)

    testImplementation(kotlin("test-junit"))
    testImplementation(libs.androidx.compose.uiTestJunit4)
    testImplementation(libs.robolectric)
}
