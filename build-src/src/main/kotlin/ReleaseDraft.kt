import groovy.json.JsonOutput
import groovy.json.JsonSlurper
import java.io.File
import java.net.URI
import java.net.URLEncoder
import java.net.http.HttpClient
import java.net.http.HttpRequest
import java.net.http.HttpResponse
import java.nio.charset.StandardCharsets
import java.security.KeyFactory
import java.security.Signature
import java.security.spec.PKCS8EncodedKeySpec
import java.util.Base64
import org.gradle.api.GradleException

enum class ReleasePlatform(
    val tagPrefix: String,
    val releaseBranch: String,
    val displayName: String,
    val assetExtension: String,
    val versionFile: String,
    val buildNumberRegex: Regex,
    val versionNameRegex: Regex,
    val storeBadge: String,
) {
    ANDROID(
        tagPrefix = "android-release",
        releaseBranch = "release/android",
        displayName = "Android",
        assetExtension = "apk",
        versionFile = "gradle.properties",
        buildNumberRegex = "(clicktrack\\.android\\.versionCode=)(\\d+)".toRegex(),
        versionNameRegex = "(clicktrack\\.android\\.versionName=)(\\S+)".toRegex(),
        storeBadge = """
            <a href="https://play.google.com/store/apps/details?id=${ReleaseDraft.ANDROID_PACKAGE_NAME}&utm_source=github.com">
                <img alt="Get it on Google Play" src="https://raw.githubusercontent.com/vganin/click-track/HEAD/.github/google-play-badge.svg" width="260">
            </a>
        """.trimIndent(),
    ),
    IOS(
        tagPrefix = "ios-release",
        releaseBranch = "release/ios",
        displayName = "iOS",
        assetExtension = "ipa",
        versionFile = "ios-app/ClickTrack.xcodeproj/project.pbxproj",
        buildNumberRegex = "(CURRENT_PROJECT_VERSION = )(\\d+)".toRegex(),
        versionNameRegex = "(MARKETING_VERSION = )([^;]+)".toRegex(),
        storeBadge = """
            <a href="https://apps.apple.com/app/id${ReleaseDraft.IOS_APP_STORE_ID}">
                <img alt="Download on the App Store" src="https://raw.githubusercontent.com/vganin/click-track/HEAD/.github/app-store-badge.svg" width="230">
            </a>
        """.trimIndent(),
    ),
}

object ReleaseDraft {
    const val ANDROID_PACKAGE_NAME = "com.vsevolodganin.clicktrack"
    const val IOS_APP_STORE_ID = "6840671907"

    private const val CHANGES_START = "<!-- changes:start -->"
    private const val CHANGES_END = "<!-- changes:end -->"

    fun update(platform: ReleasePlatform, version: String, asset: File, repository: String, token: String, gitDir: File) {
        val gitHub = GitHubApi(repository, token)
        val tag = "${platform.tagPrefix}/v$version"
        val name = "${platform.displayName} v$version"
        val target = git(gitDir, "rev-parse", "HEAD").trim()

        val releases = gitHub.releases()
        val previousTag = publishedVersions(platform, releases)
            .filter { it < ReleaseVersion.parse(version) }
            .maxOrNull()
            ?.let { "${platform.tagPrefix}/v$it" }
        val generatedChanges = generatedChanges(previousTag, gitDir)
        val draft = releases.firstOrNull { it["draft"] == true && it["tag_name"] == tag }

        val releaseId = if (draft != null) {
            val draftId = (draft["id"] as Number).toLong()
            val body = mergeChanges((draft["body"] as String?).orEmpty(), generatedChanges)
            gitHub.updateRelease(draftId, mapOf("tag_name" to tag, "name" to name, "target_commitish" to target, "body" to body))
            gitHub.releaseAssetIds(draftId).forEach(gitHub::deleteReleaseAsset)
            println("Updated draft release $name")
            draftId
        } else {
            val body = "## What's Changed\n$generatedChanges\n\n${platform.storeBadge}"
            val created = gitHub.createRelease(
                mapOf("tag_name" to tag, "name" to name, "target_commitish" to target, "body" to body, "draft" to true),
            )
            println("Created draft release $name")
            (created["id"] as Number).toLong()
        }

        gitHub.uploadReleaseAsset(releaseId, "click-track-v$version.${platform.assetExtension}", asset)
    }

    fun publishedVersions(platform: ReleasePlatform, releases: List<Map<*, *>>): List<ReleaseVersion> = releases
        .filter { it["draft"] != true }
        .map { it["tag_name"] as String }
        .filter { it.startsWith("${platform.tagPrefix}/v") }
        .mapNotNull { ReleaseVersion.parseOrNull(it.removePrefix("${platform.tagPrefix}/v")) }

    private fun generatedChanges(previousTag: String?, gitDir: File): String {
        val changes = previousTag
            ?.let { git(gitDir, "log", "--no-merges", "--format=%s", "$it..HEAD").lines() }
            .orEmpty()
            .filter { it.isNotBlank() && !it.startsWith("Bump ") }
            .map { "- $it" }
            .ifEmpty { listOf("- ") }
        return (listOf(CHANGES_START) + changes + CHANGES_END).joinToString("\n")
    }

    private fun mergeChanges(body: String, generatedChanges: String): String {
        val lines = body.replace("\r", "").lines()
        val start = lines.indexOf(CHANGES_START)
        val end = lines.indexOf(CHANGES_END)
        if (start == -1 || end < start) return body
        return (lines.subList(0, start) + generatedChanges + lines.subList(end + 1, lines.size)).joinToString("\n")
    }
}

object PlayGeneratedApks {
    private const val API_URL = "https://androidpublisher.googleapis.com/androidpublisher/v3/applications"
    private const val SCOPE = "https://www.googleapis.com/auth/androidpublisher"
    private const val ATTEMPTS = 20
    private const val RETRY_DELAY_MILLIS = 30_000L

    private val client = HttpClient.newBuilder().followRedirects(HttpClient.Redirect.NORMAL).build()

    fun downloadUniversalApk(serviceAccountJson: String, packageName: String, versionCode: Int, destination: File) {
        val accessToken = accessToken(serviceAccountJson)
        val apksUrl = "$API_URL/$packageName/generatedApks/$versionCode"
        val downloadId = (1..ATTEMPTS).firstNotNullOfOrNull { attempt ->
            val response = send(HttpRequest.newBuilder(URI(apksUrl)).header("Authorization", "Bearer $accessToken").GET())
            val generatedApks = when (response.statusCode()) {
                200 -> (parse(response.body()) as Map<*, *>)["generatedApks"] as List<*>?
                404 -> null
                else -> throw GradleException("Listing generated APKs failed with ${response.statusCode()}:\n${response.body()}")
            }
            val universalApk = generatedApks?.firstOrNull()?.let { (it as Map<*, *>)["generatedUniversalApk"] as Map<*, *>? }
            universalApk?.get("downloadId") as String? ?: run {
                if (attempt < ATTEMPTS) {
                    println("Universal APK for version code $versionCode is not ready yet, retrying")
                    Thread.sleep(RETRY_DELAY_MILLIS)
                }
                null
            }
        } ?: throw GradleException("Google Play generated no universal APK for version code $versionCode")

        destination.parentFile.mkdirs()
        val request = HttpRequest.newBuilder(URI("$apksUrl/downloads/${encode(downloadId)}:download?alt=media"))
            .header("Authorization", "Bearer $accessToken")
            .GET()
            .build()
        val response = client.send(request, HttpResponse.BodyHandlers.ofFile(destination.toPath()))
        if (response.statusCode() != 200) {
            throw GradleException("Downloading universal APK failed with ${response.statusCode()}:\n${destination.readText()}")
        }
    }

    private fun accessToken(serviceAccountJson: String): String {
        val serviceAccount = parse(serviceAccountJson) as Map<*, *>
        val tokenUri = serviceAccount["token_uri"] as String
        val issuedAt = System.currentTimeMillis() / 1000
        val header = base64Url(JsonOutput.toJson(mapOf("alg" to "RS256", "typ" to "JWT")))
        val claims = base64Url(
            JsonOutput.toJson(
                mapOf(
                    "iss" to serviceAccount["client_email"],
                    "scope" to SCOPE,
                    "aud" to tokenUri,
                    "iat" to issuedAt,
                    "exp" to issuedAt + 3600,
                ),
            ),
        )
        val privateKeyBytes = Base64.getMimeDecoder().decode(
            (serviceAccount["private_key"] as String).replace("-----(BEGIN|END) PRIVATE KEY-----".toRegex(), ""),
        )
        val signature = Signature.getInstance("SHA256withRSA").run {
            initSign(KeyFactory.getInstance("RSA").generatePrivate(PKCS8EncodedKeySpec(privateKeyBytes)))
            update("$header.$claims".toByteArray())
            Base64.getUrlEncoder().withoutPadding().encodeToString(sign())
        }
        val form = "grant_type=${encode("urn:ietf:params:oauth:grant-type:jwt-bearer")}&assertion=$header.$claims.$signature"
        val response = send(
            HttpRequest.newBuilder(URI(tokenUri))
                .header("Content-Type", "application/x-www-form-urlencoded")
                .POST(HttpRequest.BodyPublishers.ofString(form)),
        )
        if (response.statusCode() != 200) {
            throw GradleException("Google OAuth token request failed with ${response.statusCode()}:\n${response.body()}")
        }
        return (parse(response.body()) as Map<*, *>)["access_token"] as String
    }

    private fun send(request: HttpRequest.Builder) = client.send(request.build(), HttpResponse.BodyHandlers.ofString())

    private fun base64Url(value: String) = Base64.getUrlEncoder().withoutPadding().encodeToString(value.toByteArray())
}

internal class GitHubApi(private val repository: String, private val token: String) {
    private val client = HttpClient.newHttpClient()

    fun releases(): List<Map<*, *>> = generateSequence(1) { it + 1 }
        .map { page -> request("GET", "$API_URL/repos/$repository/releases?per_page=100&page=$page") as List<*> }
        .takeWhile { it.isNotEmpty() }
        .flatten()
        .map { it as Map<*, *> }
        .toList()

    fun createRelease(fields: Map<String, Any>) = request("POST", "$API_URL/repos/$repository/releases", fields) as Map<*, *>

    fun updateRelease(id: Long, fields: Map<String, Any>) {
        request("PATCH", "$API_URL/repos/$repository/releases/$id", fields)
    }

    fun releaseAssetIds(releaseId: Long): List<Long> =
        (request("GET", "$API_URL/repos/$repository/releases/$releaseId/assets?per_page=100") as List<*>)
            .map { ((it as Map<*, *>)["id"] as Number).toLong() }

    fun deleteReleaseAsset(id: Long) {
        request("DELETE", "$API_URL/repos/$repository/releases/assets/$id")
    }

    fun uploadReleaseAsset(releaseId: Long, name: String, file: File) {
        send(
            request("$UPLOADS_URL/repos/$repository/releases/$releaseId/assets?name=${encode(name)}")
                .header("Content-Type", "application/octet-stream")
                .POST(HttpRequest.BodyPublishers.ofFile(file.toPath())),
        )
    }

    private fun request(method: String, url: String, fields: Map<String, Any>? = null): Any? {
        val body = fields?.let { HttpRequest.BodyPublishers.ofString(JsonOutput.toJson(it)) } ?: HttpRequest.BodyPublishers.noBody()
        return send(request(url).header("Content-Type", "application/json").method(method, body))
    }

    private fun request(url: String) = HttpRequest.newBuilder(URI(url))
        .header("Accept", "application/vnd.github+json")
        .header("Authorization", "Bearer $token")
        .header("X-GitHub-Api-Version", "2022-11-28")

    private fun send(request: HttpRequest.Builder): Any? {
        val response = client.send(request.build(), HttpResponse.BodyHandlers.ofString())
        if (response.statusCode() !in 200..299) {
            throw GradleException("GitHub API request failed with ${response.statusCode()}:\n${response.body()}")
        }
        return response.body().takeIf { it.isNotBlank() }?.let(::parse)
    }

    private companion object {
        val API_URL = System.getenv("GITHUB_API_URL") ?: "https://api.github.com"
        const val UPLOADS_URL = "https://uploads.github.com"
    }
}

internal fun git(gitDir: File, vararg args: String): String {
    val process = ProcessBuilder("git", *args).directory(gitDir).redirectErrorStream(true).start()
    val output = process.inputStream.bufferedReader().readText()
    if (process.waitFor() != 0) throw GradleException("git ${args.joinToString(" ")} failed:\n$output")
    return output
}

private fun parse(json: String): Any = JsonSlurper().parseText(json)

private fun encode(value: String): String = URLEncoder.encode(value, StandardCharsets.UTF_8)
