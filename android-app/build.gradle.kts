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
}

val keystorePropertiesFile = file("keystore.properties")
val keystoreProperties = Properties()
if (keystorePropertiesFile.exists()) {
    keystoreProperties.load(keystorePropertiesFile.inputStream())
}

android {
    namespace = "com.vsevolodganin.clicktrack"

    defaultConfig {
        applicationId = "com.vsevolodganin.clicktrack"
        versionCode = providers.gradleProperty("clicktrack.android.versionCode").get().toInt()
        versionName = providers.gradleProperty("clicktrack.android.versionName").get()
    }

    androidResources {
        localeFilters += setOf("en", "ru")
    }

    signingConfigs {
        getByName("debug") {
            storeFile = file("debug.keystore")
            storePassword = "android"
            keyAlias = "androiddebugkey"
            keyPassword = "android"
        }

        if (keystorePropertiesFile.exists()) {
            create("release") {
                storeFile = keystoreProperties["releaseStoreFile"]?.let(::file)
                storePassword = keystoreProperties["releaseStorePassword"] as String?
                keyAlias = keystoreProperties["releaseKeyAlias"] as String?
                keyPassword = keystoreProperties["releaseKeyPassword"] as String?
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
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")

            if (keystorePropertiesFile.exists()) {
                signingConfig = signingConfigs.getByName("release")
            }
        }

        debug {
            applicationIdSuffix = ".debug"
        }
    }
}

// FIXME: Workaround for an AGP 9.5 bug. AGP registers generateReleaseComposePreviewRunfiles,
// but release has no unit test component by default, so the task fails when realized
// (IDE Gradle import, `tasks --all`). Check on AGP updates and remove when fixed.
androidComponents {
    beforeVariants(selector().withBuildType("release")) { variantBuilder ->
        variantBuilder.hostTests[HostTestBuilder.UNIT_TEST_TYPE]?.enable = true
    }
}

base {
    archivesName = "click-track-v${providers.gradleProperty("clicktrack.android.versionName").get()}"
}

dependencies {
    implementation(project(":multiplatform"))

    // Needed because androidx.appcompat.app.AppLocalesMetadataHolderService is declared in AndroidManifest.xml
    implementation(libs.androidx.appcompat)

    // Needed because androidx.work.impl.foreground.SystemForegroundService is declared in AndroidManifest.xml
    implementation(libs.androidx.workManager)

    coreLibraryDesugaring(libs.desugarJdkLibs)
}
