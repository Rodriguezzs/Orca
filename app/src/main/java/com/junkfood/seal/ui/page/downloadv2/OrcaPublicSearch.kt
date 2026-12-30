package com.junkfood.seal.ui.page.downloadv2

import java.io.ByteArrayOutputStream
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URI
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.schabi.newpipe.extractor.NewPipe
import org.schabi.newpipe.extractor.ServiceList
import org.schabi.newpipe.extractor.downloader.Downloader
import org.schabi.newpipe.extractor.downloader.Request
import org.schabi.newpipe.extractor.downloader.Response
import org.schabi.newpipe.extractor.stream.StreamInfoItem

/** Metadata-only adapter; never resolves or transfers media streams. */
internal object OrcaPublicSearch {
    private val videoId = Regex("[A-Za-z0-9_-]{11}")
    private val lock = Any()
    private const val MAX_RESPONSE = 4 * 1024 * 1024

    internal fun allowedRequest(url: String, method: String): Boolean = runCatching {
        val uri = URI(url)
        uri.scheme == "https" && uri.host == "www.youtube.com" && uri.userInfo == null &&
            (uri.port == -1 || uri.port == 443) && uri.fragment == null &&
            when (method) {
                "GET", "HEAD" -> uri.path in setOf("/", "/results", "/sw.js")
                "POST" -> uri.path in setOf("/youtubei/v1/search", "/youtubei/v1/guide")
                else -> false
            }
    }.getOrDefault(false)

    internal fun resultId(url: String): String? = runCatching {
        val uri = URI(url)
        if (uri.scheme != "https" || uri.host != "www.youtube.com" || uri.userInfo != null ||
            (uri.port != -1 && uri.port != 443) || uri.path != "/watch") return null
        uri.rawQuery?.split('&')?.firstOrNull { it.startsWith("v=") }?.substring(2)
            ?.takeIf { videoId.matches(it) }
    }.getOrNull()

    private fun safeThumbnail(raw: String): Boolean = runCatching {
        val uri = URI(raw)
        uri.scheme == "https" && uri.host in setOf("i.ytimg.com", "img.youtube.com") &&
            uri.userInfo == null && (uri.port == -1 || uri.port == 443)
    }.getOrDefault(false)

    private val transport = object : Downloader() {
        override fun execute(request: Request): Response {
            if (!allowedRequest(request.url(), request.httpMethod())) throw IOException("Non-search request rejected")
            val connection = URI(request.url()).toURL().openConnection() as HttpURLConnection
            connection.instanceFollowRedirects = false
            connection.connectTimeout = 10_000
            connection.readTimeout = 12_000
            connection.requestMethod = request.httpMethod()
            request.headers().forEach { (name, values) ->
                if (!name.equals("Authorization", true) && !name.equals("Host", true))
                    values.forEach { connection.addRequestProperty(name, it) }
            }
            try {
                request.dataToSend()?.let { data ->
                    if (data.size > 64 * 1024) throw IOException("Search request too large")
                    connection.doOutput = true
                    connection.outputStream.use { it.write(data) }
                }
                val code = connection.responseCode
                if (code !in 200..299) throw IOException("Public search unavailable: HTTP $code")
                val body = connection.inputStream.use { input ->
                    val out = ByteArrayOutputStream()
                    val buf = ByteArray(8192)
                    while (true) {
                        val n = input.read(buf)
                        if (n < 0) break
                        if (out.size() + n > MAX_RESPONSE) throw IOException("Search response too large")
                        out.write(buf, 0, n)
                    }
                    out.toString("UTF-8")
                }
                return Response(code, connection.responseMessage,
                    connection.headerFields.filterKeys { it != null }, body, request.url())
            } finally {
                connection.disconnect()
            }
        }
    }

    suspend fun search(query: String): List<NeravaVideo> = withContext(Dispatchers.IO) {
        synchronized(lock) {
            NewPipe.init(transport)
            val extractor = ServiceList.YouTube.getSearchExtractor(query.trim().take(160), listOf("videos"), "")
            // SearchExtractor only: no StreamExtractor or player endpoints.
            extractor.fetchPage()
            extractor.initialPage.items.filterIsInstance<StreamInfoItem>().mapNotNull { item ->
                val id = resultId(item.url) ?: return@mapNotNull null
                val title = item.name?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
                NeravaVideo(id, title, item.uploaderName.orEmpty(),
                    item.thumbnails.firstOrNull { safeThumbnail(it.url) }?.url,
                    item.duration.takeIf { it > 0 })
            }.distinctBy { it.id }.take(20)
        }
    }
}
