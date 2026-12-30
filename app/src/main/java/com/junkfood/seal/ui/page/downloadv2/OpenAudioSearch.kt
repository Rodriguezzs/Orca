package com.junkfood.seal.ui.page.downloadv2

import java.net.HttpURLConnection
import java.net.URI
import java.net.URLEncoder
import java.net.URL
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive

internal data class OpenAudioResult(
    val title: String,
    val creator: String,
    val license: String,
    val source: String,
    val url: String,
    val licenseUrl: String,
)

internal object OpenAudioSearch {
    private val allowedLicenses = setOf("cc0", "pdm")
    private const val MAX_RESPONSE = 1_048_576

    internal fun endpoint(query: String): String {
        val safe = URLEncoder.encode(query.trim().take(160), "UTF-8")
        return "https://api.openverse.org/v1/audio/?q=$safe&license=cc0,pdm&page_size=20"
    }

    private fun isHttps(value: String): Boolean =
        runCatching {
            val uri = URI(value)
            uri.scheme.equals("https", ignoreCase = true) && !uri.host.isNullOrBlank() &&
                uri.userInfo == null && (uri.port == -1 || uri.port == 443)
        }.getOrDefault(false)

    internal fun parse(body: String): List<OpenAudioResult> {
        val root = Json.parseToJsonElement(body) as? JsonObject ?: return emptyList()
        val rows = root["results"] as? JsonArray ?: return emptyList()
        return rows.mapNotNull { raw ->
            val row = raw as? JsonObject ?: return@mapNotNull null
            fun text(key: String): String =
                (row[key] as? JsonPrimitive)?.takeIf { it.isString }?.content.orEmpty()
            val license = text("license").lowercase()
            val licenseUrl = text("license_url")
            val url = text("url")
            val source = text("foreign_landing_url")
            val title = text("title")
            val mature = (row["mature"] as? JsonPrimitive)?.content
            if (license !in allowedLicenses || !isHttps(url) || !isHttps(source) ||
                title.isBlank() || mature == "true") return@mapNotNull null
            val expected = if (license == "cc0") "/publicdomain/zero/" else "/publicdomain/mark/"
            if (!licenseUrl.startsWith("https://creativecommons.org$expected") &&
                !licenseUrl.startsWith("http://creativecommons.org$expected")) return@mapNotNull null
            OpenAudioResult(title, text("creator"), license, source, url, licenseUrl)
        }.distinctBy { it.url }.take(20)
    }

    suspend fun search(query: String): List<OpenAudioResult> = withContext(Dispatchers.IO) {
        val connection = URL(endpoint(query)).openConnection() as HttpURLConnection
        connection.connectTimeout = 10_000
        connection.readTimeout = 12_000
        connection.instanceFollowRedirects = false
        connection.setRequestProperty("Accept", "application/json")
        connection.setRequestProperty("User-Agent", "Orca/0.3 (Openverse audio search)")
        try {
            check(connection.responseCode == 200) { "Search unavailable" }
            val buffer = connection.inputStream.use { stream ->
                val output = java.io.ByteArrayOutputStream()
                val chunk = ByteArray(8192)
                while (true) {
                    val count = stream.read(chunk)
                    if (count <= 0) break
                    check(output.size() + count <= MAX_RESPONSE) { "Search response too large" }
                    output.write(chunk, 0, count)
                }
                output.toString("UTF-8")
            }
            parse(buffer)
        } finally {
            connection.disconnect()
        }
    }
}
