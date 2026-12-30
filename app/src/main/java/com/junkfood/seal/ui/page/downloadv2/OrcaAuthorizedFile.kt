package com.junkfood.seal.ui.page.downloadv2

import java.net.URI
import java.net.HttpURLConnection
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

internal data class OrcaDirectFile(val url: String, val extension: String, val mime: String)

/** Direct, independently offered audio files only. Never resolves streams or player URLs. */
internal object OrcaAuthorizedFile {
    private val supported = mapOf(
        "mp3" to "audio/mpeg", "wav" to "audio/wav", "ogg" to "audio/ogg",
        "oga" to "audio/ogg", "opus" to "audio/opus", "flac" to "audio/flac",
        "m4a" to "audio/mp4", "aac" to "audio/aac", "aiff" to "audio/aiff",
        "aif" to "audio/aiff",
    )
    private val blockedHosts = setOf("youtube.com", "youtu.be", "googlevideo.com",
        "ytimg.com", "spotify.com", "scdn.co", "amazon.com", "amazon.com.br", "media-amazon.com")

    private fun validUri(address: String): URI? = runCatching {
        val uri = URI(address)
        val host = uri.host?.lowercase(Locale.ROOT)?.trimEnd('.') ?: return null
        if (uri.scheme != "https" || uri.userInfo != null || uri.fragment != null ||
            (uri.port != -1 && uri.port != 443) ||
            blockedHosts.any { host == it || host.endsWith(".$it") } ||
            host == "localhost" || host.endsWith(".local") ||
            host.startsWith("[") || host.all { it.isDigit() || it == '.' }) return null
        uri
    }.getOrNull()

    internal fun plan(result: OpenAudioResult): OrcaDirectFile? {
        val expected = when (result.license) {
            "cc0" -> "/publicdomain/zero/1.0/"
            "pdm" -> "/publicdomain/mark/1.0/"
            else -> return null
        }
        val license = runCatching { URI(result.licenseUrl) }.getOrNull() ?: return null
        if (license.scheme !in setOf("http", "https") || license.host != "creativecommons.org" ||
            license.userInfo != null || license.path != expected || license.query != null || license.fragment != null ||
            (license.port != -1 && license.port != 443)) return null
        if (validUri(result.source) == null) return null
        val uri = validUri(result.url) ?: return null
        val extension = uri.path.substringAfterLast('/').substringAfterLast('.', "").lowercase(Locale.ROOT)
        val mime = supported[extension] ?: return null
        return OrcaDirectFile(result.url, extension, mime)
    }

    internal fun fileName(title: String, extension: String, nonce: String): String {
        require(extension in supported)
        require(nonce.matches(Regex("[a-zA-Z0-9-]{1,50}")))
        val clean = title.replace(Regex("[^\\p{L}\\p{N} ._()-]"), "_").trim(' ', '.').take(90)
            .trim(' ', '.').ifBlank { "Orca-audio" }
        return "$clean-$nonce.$extension"
    }

    internal fun validHeader(contentType: String?, length: Long): Boolean {
        val type = contentType?.substringBefore(';')?.trim()?.lowercase(Locale.ROOT) ?: return false
        return (type.startsWith("audio/") || type == "application/ogg") &&
            length != 0L && length <= 512L * 1024 * 1024
    }

    /** HEAD checks that the published URL is an actual audio file, without fetching audio bytes. */
    suspend fun verify(file: OrcaDirectFile): Boolean = withContext(Dispatchers.IO) {
        val connection = URI(file.url).toURL().openConnection() as HttpURLConnection
        connection.requestMethod = "HEAD"
        connection.instanceFollowRedirects = false
        connection.connectTimeout = 10_000
        connection.readTimeout = 12_000
        connection.setRequestProperty("Accept", "audio/*, application/ogg")
        try {
            connection.responseCode == 200 && validHeader(connection.contentType, connection.contentLengthLong)
        } finally { connection.disconnect() }
    }
}
