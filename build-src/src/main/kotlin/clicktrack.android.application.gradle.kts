import com.android.build.api.dsl.ApplicationExtension

plugins {
    id("com.android.application")
}

configure<ApplicationExtension> {
    compileSdk {
        version = release(AndroidCommon.COMPILE_SDK) { minorApiLevel = AndroidCommon.COMPILE_SDK_MINOR }
    }

    defaultConfig {
        minSdk = AndroidCommon.MIN_SDK
        targetSdk = AndroidCommon.TARGET_SDK
    }

    compileOptions {
        isCoreLibraryDesugaringEnabled = true
        sourceCompatibility = AndroidCommon.JAVA_VERSION
        targetCompatibility = AndroidCommon.JAVA_VERSION
    }
}
