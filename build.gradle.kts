import com.github.benmanes.gradle.versions.updates.DependencyUpdatesTask
import java.util.Locale
import javax.xml.parsers.DocumentBuilderFactory
import javax.xml.xpath.XPathConstants
import javax.xml.xpath.XPathFactory
import kotlin.math.roundToInt
import org.w3c.dom.Element

plugins {
    id("clicktrack.ktlint")
    alias(libs.plugins.jetbrains.compose) apply false
    alias(libs.plugins.compose.compiler) apply false
    alias(libs.plugins.properties)
    alias(libs.plugins.versions)
    alias(libs.plugins.kotlinx.kover)
}

buildscript {
    repositories {
        google()
        mavenCentral()
        gradlePluginPortal()
    }

    dependencies {
        classpath(libs.kotlin.gradlePlugin)
        classpath(libs.kotlinx.serialization.gradlePlugin)
        classpath(libs.android.gradlePlugin)
        classpath(libs.gms.gradlePlugin)
        classpath(libs.firebase.crashlytics.gradlePlugin)
    }
}

allprojects {
    repositories {
        google()
        mavenCentral()
    }
}

kover {
    reports {
        filters {
            excludes {
                packages(
                    "clicktrack.multiplatform.generated.resources",
                    "com.vsevolodganin.clicktrack.multiplatform",
                )
                classes(
                    "*MetroFactory*",
                    "*MetroMembersInjector*",
                    "*BindsMirror*",
                    "*MetroContribution*",
                )
            }
        }
    }
}

tasks.register<Delete>("clean") {
    delete(rootProject.layout.buildDirectory)
}

allprojects {
    tasks.withType<org.jetbrains.kotlin.gradle.tasks.KotlinCompilationTask<*>>().configureEach {
        compilerOptions {
            val allKotlinWarningsAsErrors = project.findProperty("allKotlinWarningsAsErrors")?.toString()
            allWarningsAsErrors.set(allKotlinWarningsAsErrors?.toBoolean() ?: true)
            freeCompilerArgs.add("-Xexpect-actual-classes")
        }
    }
}

tasks.withType<DependencyUpdatesTask>().configureEach {
    fun isNotStable(version: String): Boolean {
        val regex = "^[0-9,.v-]+$".toRegex()
        return !regex.matches(version)
    }

    rejectVersionIf {
        isNotStable(candidate.version)
    }
}

tasks.register("koverBadge") {
    group = "verification"
    dependsOn("koverXmlReport", "koverHtmlReport")
    val xmlReport = layout.buildDirectory.file("reports/kover/report.xml")
    val badgeFile = layout.buildDirectory.file("reports/kover/html/coverage-badge.svg")
    doLast {
        val doc = DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(xmlReport.get().asFile)
        val counter = XPathFactory.newInstance().newXPath()
            .evaluate("/report/counter[@type='LINE']", doc, XPathConstants.NODE) as Element
        val covered = counter.getAttribute("covered").toDouble()
        val missed = counter.getAttribute("missed").toDouble()
        val percent = covered * 100 / (covered + missed)
        val color = when {
            percent >= 80 -> "#4c1"
            percent >= 60 -> "#97ca00"
            percent >= 40 -> "#dfb317"
            percent >= 20 -> "#fe7d37"
            else -> "#e05d44"
        }
        val label = "Coverage"
        val message = "%.1f%%".format(Locale.ROOT, percent)
        val labelTextWidth = 52
        val messageTextWidth = message.sumOf {
            when (it) {
                '.' -> 3.9
                '%' -> 11.9
                else -> 7.0
            }
        }.roundToInt()
        val labelWidth = labelTextWidth + 10
        val messageWidth = messageTextWidth + 10
        val width = labelWidth + messageWidth
        fun text(value: String, x: Double, textWidth: Int) =
            """<text x="$x" y="15" fill="#010101" fill-opacity=".3" textLength="$textWidth">$value</text>""" +
                """<text x="$x" y="14" textLength="$textWidth">$value</text>"""
        badgeFile.get().asFile.writeText(
            """
            <svg xmlns="http://www.w3.org/2000/svg" width="$width" height="20" role="img" aria-label="$label: $message">
            <title>$label: $message</title>
            <linearGradient id="s" x2="0" y2="100%"><stop offset="0" stop-color="#bbb" stop-opacity=".1"/><stop offset="1" stop-opacity=".1"/></linearGradient>
            <clipPath id="r"><rect width="$width" height="20" rx="3" fill="#fff"/></clipPath>
            <g clip-path="url(#r)">
            <rect width="$labelWidth" height="20" fill="#555"/>
            <rect x="$labelWidth" width="$messageWidth" height="20" fill="$color"/>
            <rect width="$width" height="20" fill="url(#s)"/>
            </g>
            <g fill="#fff" text-anchor="middle" font-family="Verdana,Geneva,DejaVu Sans,sans-serif" font-size="11">
            ${text(label, labelWidth / 2.0, labelTextWidth)}
            ${text(message, labelWidth + messageWidth / 2.0, messageTextWidth)}
            </g>
            </svg>
            """.trimIndent(),
        )
    }
}

tasks.register("checkAndroid") {
    group = "verification"
    description = "Runs all checks on Android code"
    dependsOn(
        ":android-app:check",
        ":android-app:testDebugScreenshotTestDefaultTestSuite",
        ":multiplatform:testAndroidHostTest",
        ":multiplatform:verifyCommonMainDatabaseMigration",
    )
}

tasks.register("checkIos") {
    group = "verification"
    description = "Runs all checks on iOS code"
    dependsOn(
        ":multiplatform:iosSimulatorArm64Test",
        ":multiplatform:verifyCommonMainDatabaseMigration",
    )
}

tasks.register("incrementAndroidAppVersion") {
    val newVersionName = providers.gradleProperty("versionName").orNull?.takeIf { it.isNotBlank() }
    doLast {
        val versionCodePropertyName = "clicktrack.android.versionCode"
        val versionNamePropertyName = "clicktrack.android.versionName"
        val gradlePropertiesFile = rootProject.file("gradle.properties")
        val currentGradleProperties = gradlePropertiesFile.readText()
        var updatedGradleProperties = currentGradleProperties.replace("$versionCodePropertyName=(\\d+)".toRegex()) { matchResult ->
            val currentVersionCode = matchResult.groupValues[1].toInt()
            val nextVersionCode = currentVersionCode + 1
            "$versionCodePropertyName=$nextVersionCode"
        }
        if (newVersionName != null) {
            if (!newVersionName.matches("\\S+".toRegex())) {
                throw GradleException("Invalid Android app version name: '$newVersionName'")
            }
            updatedGradleProperties = updatedGradleProperties.replace("(?m)^$versionNamePropertyName=.*$".toRegex()) {
                "$versionNamePropertyName=$newVersionName"
            }
        }
        gradlePropertiesFile.writeText(updatedGradleProperties)
    }
}

tasks.register("incrementIosAppVersion") {
    val newVersionName = providers.gradleProperty("versionName").orNull?.takeIf { it.isNotBlank() }
    doLast {
        val projectFile = rootProject.file("ios-app/ClickTrack.xcodeproj/project.pbxproj")
        val buildNumberRegex = "CURRENT_PROJECT_VERSION = (\\d+);".toRegex()
        val currentProject = projectFile.readText()
        val currentBuildNumbers = buildNumberRegex.findAll(currentProject).map { it.groupValues[1].toInt() }.toSet()
        val currentBuildNumber = currentBuildNumbers.singleOrNull()
            ?: throw GradleException("Expected a single iOS app build number, found $currentBuildNumbers")
        val nextBuildNumber = currentBuildNumber + 1
        var updatedProject = currentProject.replace(buildNumberRegex, "CURRENT_PROJECT_VERSION = $nextBuildNumber;")
        if (newVersionName != null) {
            if (!newVersionName.matches("\\d+(\\.\\d+){0,2}".toRegex())) {
                throw GradleException("Invalid iOS app marketing version: '$newVersionName'")
            }
            updatedProject = updatedProject.replace("MARKETING_VERSION = [^;]+;".toRegex(), "MARKETING_VERSION = $newVersionName;")
        }
        projectFile.writeText(updatedProject)
    }
}

tasks.register("updateAndroidReleaseDraft") {
    val versionCode = providers.gradleProperty("clicktrack.android.versionCode").map(String::toInt)
    val versionName = providers.gradleProperty("clicktrack.android.versionName")
    val apkFile = layout.buildDirectory.file("release/click-track.apk")
    val serviceAccountJson = providers.environmentVariable("PLAY_SERVICE_ACCOUNT_JSON")
    val repository = providers.environmentVariable("GITHUB_REPOSITORY")
    val token = providers.environmentVariable("GITHUB_TOKEN")
    val gitDir = rootDir
    doLast {
        val apk = apkFile.get().asFile
        PlayGeneratedApks.downloadUniversalApk(serviceAccountJson.get(), ReleaseDraft.ANDROID_PACKAGE_NAME, versionCode.get(), apk)
        ReleaseDraft.update(ReleasePlatform.ANDROID, versionName.get(), apk, repository.get(), token.get(), gitDir)
    }
}

tasks.register("uploadAppGalleryDraft") {
    val versionCode = providers.gradleProperty("clicktrack.android.versionCode").map(String::toInt)
    val versionName = providers.gradleProperty("clicktrack.android.versionName")
    val apkFile = layout.buildDirectory.file("huawei-app-gallery/click-track.apk")
    val serviceAccountJson = providers.environmentVariable("PLAY_SERVICE_ACCOUNT_JSON")
    val clientId = providers.environmentVariable("HUAWEI_CLIENT_ID")
    val clientSecret = providers.environmentVariable("HUAWEI_CLIENT_SECRET")
    val isForMainlandChina = providers.environmentVariable("HUAWEI_MAINLAND_CHINA").map(String::toBooleanStrict)
    doLast {
        val apk = apkFile.get().asFile
        val appGallery = AppGallery(clientId.get(), clientSecret.get())
        PlayGeneratedApks.downloadUniversalApk(serviceAccountJson.get(), ReleaseDraft.ANDROID_PACKAGE_NAME, versionCode.get(), apk)
        val fileName = "click-track-v${versionName.get()}.apk"
        appGallery.uploadToDraft(ReleaseDraft.ANDROID_PACKAGE_NAME, apk, fileName, isForMainlandChina.get())
        println("Uploaded version ${versionName.get()} (${versionCode.get()}) to the AppGallery draft")
    }
}

tasks.register("updateIosReleaseDraft") {
    val ipaFile = providers.gradleProperty("releaseAsset").map(::file)
    val projectFile = file("ios-app/ClickTrack.xcodeproj/project.pbxproj")
    val repository = providers.environmentVariable("GITHUB_REPOSITORY")
    val token = providers.environmentVariable("GITHUB_TOKEN")
    val gitDir = rootDir
    doLast {
        val marketingVersions = "MARKETING_VERSION = ([^;]+);".toRegex().findAll(projectFile.readText()).map { it.groupValues[1] }.toSet()
        val marketingVersion = marketingVersions.singleOrNull()
            ?: throw GradleException("Expected a single iOS app marketing version, found $marketingVersions")
        ReleaseDraft.update(ReleasePlatform.IOS, marketingVersion, ipaFile.get(), repository.get(), token.get(), gitDir)
    }
}
