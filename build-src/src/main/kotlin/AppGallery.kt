import groovy.json.JsonOutput
import java.io.File
import java.net.URI
import java.net.http.HttpClient
import java.net.http.HttpRequest
import java.net.http.HttpResponse
import java.security.MessageDigest
import java.util.HexFormat
import org.gradle.api.GradleException

class AppGallery(private val clientId: String, clientSecret: String, private val apiUrl: String = API_URL) {
    private val client = HttpClient.newHttpClient()
    private val accessToken = accessToken(clientSecret)

    fun uploadToDraft(packageName: String, apk: File, fileName: String) {
        val appId = appId(packageName)
        val objectId = uploadFile(appId, apk, fileName, isForMainlandChina = "CN" in releaseCountries(appId))
        val packageId = addPackage(appId, objectId, fileName)
        awaitPackageParsed(appId, packageId)
    }

    private fun accessToken(clientSecret: String): String {
        val response = send(
            HttpRequest.newBuilder(URI("$apiUrl/oauth2/v1/token"))
                .header("Content-Type", "application/json")
                .POST(
                    jsonBody(
                        mapOf("grant_type" to "client_credentials", "client_id" to clientId, "client_secret" to clientSecret),
                    ),
                ),
        )
        return parseObject(response)["access_token"] as String? ?: throw GradleException("AppGallery returned no access token:\n$response")
    }

    private fun appId(packageName: String): String {
        val response = request("GET", "appid-list?packageName=${encode(packageName)}")
        val app = (response["appids"] as List<*>?)?.firstOrNull() as Map<*, *>?
        return app?.get("value") as String? ?: throw GradleException("AppGallery Connect has no app with package name $packageName")
    }

    private fun releaseCountries(appId: String): List<String> {
        val appInfo = request("GET", "app-info?appId=$appId")["appInfo"] as Map<*, *>?
        val countries = appInfo?.get("publishCountry") as String?
        if (countries.isNullOrEmpty()) throw GradleException("The AppGallery draft has no release countries saved")
        return countries.split(",")
    }

    private fun uploadFile(appId: String, file: File, fileName: String, isForMainlandChina: Boolean): String {
        val sha256 = HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(file.readBytes()))
        val chineseMainlandFlag = if (isForMainlandChina) 1 else 0
        val query = "appId=$appId&fileName=${encode(fileName)}&sha256=$sha256&contentLength=${file.length()}" +
            "&chineseMainlandFlag=$chineseMainlandFlag"
        val urlInfo = request("GET", "upload-url/for-obs?$query")["urlInfo"] as Map<*, *>
        val upload = HttpRequest.newBuilder(URI(urlInfo["url"] as String)).PUT(HttpRequest.BodyPublishers.ofFile(file.toPath()))
        (urlInfo["headers"] as Map<*, *>?).orEmpty()
            .mapKeys { it.key as String }
            .filterKeys { it.lowercase() !in HEADERS_SET_BY_HTTP_CLIENT }
            .forEach { (name, value) -> upload.header(name, value as String) }
        send(upload)
        return urlInfo["objectId"] as String
    }

    private fun addPackage(appId: String, objectId: String, fileName: String): String {
        val response = request(
            "PUT",
            "app-file-info?appId=$appId",
            mapOf("fileType" to APP_PACKAGE_FILE_TYPE, "files" to listOf(mapOf("fileName" to fileName, "fileDestUrl" to objectId))),
        )
        return (response["pkgVersion"] as List<*>?)?.firstOrNull()?.toString()
            ?: throw GradleException("AppGallery returned no package ID:\n$response")
    }

    private fun awaitPackageParsed(appId: String, packageId: String) {
        repeat(ATTEMPTS) { attempt ->
            val response = request("GET", "package/compile/status?appId=$appId&pkgIds=$packageId")
            val state = (response["pkgStateList"] as List<*>?)?.firstOrNull() as Map<*, *>?
            when ((state?.get("successStatus") as Number?)?.toInt()) {
                PACKAGE_NORMAL -> return
                PACKAGE_FAILED -> throw GradleException("AppGallery rejected the package:\n$response")
            }
            if (attempt < ATTEMPTS - 1) {
                println("AppGallery is still processing the package, retrying")
                Thread.sleep(RETRY_DELAY_MILLIS)
            }
        }
        throw GradleException("AppGallery didn't finish processing package $packageId")
    }

    private fun request(method: String, path: String, body: Map<String, Any>? = null): Map<*, *> {
        val response = send(
            HttpRequest.newBuilder(URI("$apiUrl/publish/v2/$path"))
                .header("client_id", clientId)
                .header("Authorization", "Bearer $accessToken")
                .header("Content-Type", "application/json")
                .method(method, body?.let(::jsonBody) ?: HttpRequest.BodyPublishers.noBody()),
        )
        val json = parseObject(response)
        val code = ((json["ret"] as Map<*, *>?)?.get("code") as Number?)?.toInt()
        if (code != 0) throw GradleException("AppGallery request ${path.substringBefore('?')} failed:\n$response")
        return json
    }

    private fun send(request: HttpRequest.Builder): String {
        val builtRequest = request.build()
        val response = client.send(builtRequest, HttpResponse.BodyHandlers.ofString())
        if (response.statusCode() !in 200..299) {
            throw GradleException("AppGallery request ${builtRequest.uri().path} failed with ${response.statusCode()}:\n${response.body()}")
        }
        return response.body()
    }

    private fun jsonBody(fields: Map<String, Any>) = HttpRequest.BodyPublishers.ofString(JsonOutput.toJson(fields))

    private fun parseObject(json: String) = parse(json) as Map<*, *>

    private companion object {
        const val API_URL = "https://connect-api.cloud.huawei.com/api"
        const val APP_PACKAGE_FILE_TYPE = 5
        const val PACKAGE_NORMAL = 0
        const val PACKAGE_FAILED = 2
        const val ATTEMPTS = 20
        const val RETRY_DELAY_MILLIS = 30_000L
        val HEADERS_SET_BY_HTTP_CLIENT = setOf("host", "content-length")
    }
}
