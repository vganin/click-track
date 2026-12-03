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
        compileSdk {
            version = release(AndroidCommon.COMPILE_SDK) { minorApiLevel = AndroidCommon.COMPILE_SDK_MINOR }
        }
        minSdk = AndroidCommon.MIN_SDK

        enableCoreLibraryDesugaring = true

        compilerOptions {
            jvmTarget.set(JvmTarget.fromTarget(AndroidCommon.JAVA_VERSION.toString()))
        }
    }

    iosArm64()
    iosSimulatorArm64()
}
