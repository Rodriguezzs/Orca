package com.junkfood.seal.ui.page.downloadv2

import java.net.HttpURLConnection
import java.net.URI
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.*

internal data class NeravaVideo(val id: String, val title: String, val channel: String, val thumbnail: String?, val durationSeconds: Long? = null) {
    val watchUrl get() = "https://www.youtube.com/watch?v=$id"
}

internal object NeravaYouTubeNative {
    private const val MAX_RESPONSE = 1_048_576
    private val idPattern = Regex("[A-Za-z0-9_-]{11}")
    internal fun endpoint(query: String): String =
        "https://www.googleapis.com/youtube/v3/search?part=snippet&type=video&maxResults=20&safeSearch=moderate&q=" +
            NeravaProvider.encode(query.trim().take(160))
    private fun JsonObject.text(key: String) =
        (this[key] as? JsonPrimitive)?.takeIf { it.isString }?.content.orEmpty()

    internal fun parse(json: String): List<NeravaVideo> {
        val root = Json.parseToJsonElement(json) as? JsonObject ?: return emptyList()
        val rows = root["items"] as? JsonArray ?: return emptyList()
        return rows.mapNotNull { row ->
            val item = row as? JsonObject ?: return@mapNotNull null
            val id = (item["id"] as? JsonObject)?.text("videoId").orEmpty()
            if (!idPattern.matches(id)) return@mapNotNull null
            val snippet = item["snippet"] as? JsonObject ?: return@mapNotNull null
            val title = snippet.text("title")
            if (title.isBlank()) return@mapNotNull null
            val thumb = (snippet["thumbnails"] as? JsonObject)?.let { variants ->
                ((variants["medium"] ?: variants["default"]) as? JsonObject)?.text("url")
            }?.takeIf { raw -> runCatching {
                val uri = URI(raw)
                uri.scheme == "https" && uri.host in setOf("i.ytimg.com", "img.youtube.com") &&
                    uri.userInfo == null && (uri.port == -1 || uri.port == 443)
            }.getOrDefault(false) }
            NeravaVideo(id, title, snippet.text("channelTitle"), thumb)
        }.distinctBy { it.id }.take(20)
    }

    class SearchException(val status: Int) : Exception("YouTube search unavailable: HTTP $status")

    suspend fun search(query: String, key: String): List<NeravaVideo> = withContext(Dispatchers.IO) {
        require(key.isNotBlank())
        // Key is submitted only to Google's API over TLS; never place it in a URL or log.
        val connection = URI(endpoint(query)).toURL().openConnection() as HttpURLConnection
        connection.connectTimeout = 10_000
        connection.readTimeout = 12_000
        connection.instanceFollowRedirects = false
        connection.setRequestProperty("Accept", "application/json")
        connection.setRequestProperty("X-Goog-Api-Key", key)
        try {
            val status = connection.responseCode
            if (status != 200) throw SearchException(status)
            val body = connection.inputStream.use { stream ->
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
            parse(body)
        } finally {
            connection.disconnect()
        }
    }
}
