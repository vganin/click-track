import groovy.json.JsonOutput
import groovy.json.JsonSlurper
import java.io.File
import java.net.URI
import java.net.URLEncoder
import java.net.http.HttpClient
import java.net.http.HttpRequest
import java.net.http.HttpResponse
import java.nio.charset.StandardCharsets
import org.gradle.api.GradleException

internal class GitHubApi(private val repository: String, private val token: String) {
    private val client = HttpClient.newHttpClient()
    private val apiUrl = System.getenv("GITHUB_API_URL") ?: "https://api.github.com"

    fun releases(): List<Map<*, *>> = pages("releases?")

    fun closedPullRequests(base: String): List<Map<*, *>> = pages("pulls?state=closed&base=${encode(base)}&")

    fun createRelease(fields: Map<String, Any>) = request("POST", "$apiUrl/repos/$repository/releases", fields) as Map<*, *>

    fun updateRelease(id: Long, fields: Map<String, Any>) {
        request("PATCH", "$apiUrl/repos/$repository/releases/$id", fields)
    }

    fun releaseAssetIds(releaseId: Long): List<Long> =
        (request("GET", "$apiUrl/repos/$repository/releases/$releaseId/assets?per_page=100") as List<*>)
            .map { ((it as Map<*, *>)["id"] as Number).toLong() }

    fun deleteReleaseAsset(id: Long) {
        request("DELETE", "$apiUrl/repos/$repository/releases/assets/$id")
    }

    fun uploadReleaseAsset(releaseId: Long, name: String, file: File) {
        send(
            request("$UPLOADS_URL/repos/$repository/releases/$releaseId/assets?name=${encode(name)}")
                .header("Content-Type", "application/octet-stream")
                .POST(HttpRequest.BodyPublishers.ofFile(file.toPath())),
        )
    }

    private fun pages(path: String): List<Map<*, *>> = generateSequence(1) { it + 1 }
        .map { page -> request("GET", "$apiUrl/repos/$repository/${path}per_page=100&page=$page") as List<*> }
        .takeWhile { it.isNotEmpty() }
        .flatten()
        .map { it as Map<*, *> }
        .toList()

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
        const val UPLOADS_URL = "https://uploads.github.com"
    }
}

internal fun parse(json: String): Any = JsonSlurper().parseText(json)

internal fun encode(value: String): String = URLEncoder.encode(value, StandardCharsets.UTF_8)
