import com.android.build.api.dsl.KotlinMultiplatformAndroidLibraryTarget
import org.jetbrains.kotlin.gradle.dsl.JvmTarget
import org.jetbrains.kotlin.gradle.dsl.KotlinMultiplatformExtension

plugins {
    kotlin("multiplatform")
    id("com.android.kotlin.multiplatform.library")
}

configure<KotlinMultiplatformExtension> {
    applyDefaultHierarchyTemplate()

    extensions.configure<KotlinMultiplatformAndroidLibraryTarget> {
        compileSdk = AndroidCommon.COMPILE_SDK
        minSdk = AndroidCommon.MIN_SDK

        enableCoreLibraryDesugaring = true

        compilerOptions {
            jvmTarget.set(JvmTarget.fromTarget(AndroidCommon.JAVA_VERSION.toString()))
        }
    }

    iosX64()
    iosArm64()
    iosSimulatorArm64()
}
