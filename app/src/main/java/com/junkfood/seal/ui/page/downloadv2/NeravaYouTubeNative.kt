package com.junkfood.seal.ui.page.downloadv2

import java.net.URI
import kotlinx.serialization.json.*

internal data class NeravaVideo(val id: String, val title: String, val channel: String, val thumbnail: String?, val durationSeconds: Long? = null) {
    val watchUrl get() = "https://www.youtube.com/watch?v=$id"
}

internal object NeravaYouTubeNative {
    private val idPattern = Regex("[A-Za-z0-9_-]{11}")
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

}
