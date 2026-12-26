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

fun registerPrepareRelease(taskName: String, platform: ReleasePlatform) = tasks.register(taskName) {
    val releaseVersion = providers.gradleProperty("releaseVersion")
    val baseBranch = providers.gradleProperty("baseBranch")
    val includeFeatures = providers.gradleProperty("includeFeatures").map(String::toBoolean)
    val mainBranch = providers.environmentVariable("GITHUB_REF_NAME")
    val repository = providers.environmentVariable("GITHUB_REPOSITORY")
    val token = providers.environmentVariable("GITHUB_TOKEN")
    val outputFile = providers.environmentVariable("GITHUB_OUTPUT").map(::File)
    val gitDir = rootDir
    val releaseDir = file("release")
    doLast {
        val release = ReleaseBranch(platform, mainBranch.get(), repository.get(), token.get(), gitDir, releaseDir)
            .prepare(releaseVersion.get().trim(), baseBranch.get().trim(), includeFeatures.get())
        println("Prepared ${platform.displayName} ${release.version} (${release.buildNumber}) on ${release.branch}")
        outputFile.get().appendText(
            """
            branch=${release.branch}
            version=${release.version}
            build_number=${release.buildNumber}
            commit=${release.commit}

            """.trimIndent(),
        )
    }
}

registerPrepareRelease("prepareAndroidRelease", ReleasePlatform.ANDROID)
registerPrepareRelease("prepareIosRelease", ReleasePlatform.IOS)

tasks.register("updateAndroidReleaseDraft") {
    val version = providers.gradleProperty("releaseVersion")
    val buildNumber = providers.gradleProperty("releaseBuildNumber").map(String::toInt)
    val commit = providers.gradleProperty("releaseCommit")
    val apkFile = layout.buildDirectory.file("release/click-track.apk")
    val serviceAccountJson = providers.environmentVariable("PLAY_SERVICE_ACCOUNT_JSON")
    val repository = providers.environmentVariable("GITHUB_REPOSITORY")
    val token = providers.environmentVariable("GITHUB_TOKEN")
    val gitDir = rootDir
    doLast {
        val apk = apkFile.get().asFile
        PlayGeneratedApks.downloadUniversalApk(serviceAccountJson.get(), ReleaseDraft.ANDROID_PACKAGE_NAME, buildNumber.get(), apk)
        ReleaseDraft.update(ReleasePlatform.ANDROID, version.get(), commit.get(), apk, repository.get(), token.get(), gitDir)
    }
}

tasks.register("updateIosReleaseDraft") {
    val version = providers.gradleProperty("releaseVersion")
    val commit = providers.gradleProperty("releaseCommit")
    val ipaFile = providers.gradleProperty("releaseAsset").map(::file)
    val repository = providers.environmentVariable("GITHUB_REPOSITORY")
    val token = providers.environmentVariable("GITHUB_TOKEN")
    val gitDir = rootDir
    doLast {
        ReleaseDraft.update(ReleasePlatform.IOS, version.get(), commit.get(), ipaFile.get(), repository.get(), token.get(), gitDir)
    }
}
