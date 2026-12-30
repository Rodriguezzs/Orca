package com.junkfood.seal.ui.page.downloadv2

import java.net.URI
import java.net.URLEncoder

/** Only the official YouTube search surface; no extraction, downloads, or injected scripts. */
internal object NeravaYouTube {
    private val hosts = setOf("www.youtube.com", "m.youtube.com", "youtube.com")
    private val consentHosts = setOf("consent.youtube.com", "consent.google.com")

    internal enum class Navigation { SEARCH, EXTERNAL, BLOCK }

    internal fun searchUrl(query: String): String {
        val encoded = URLEncoder.encode(query.trim().take(160), "UTF-8")
        return "https://m.youtube.com/results?search_query=$encoded"
    }

    internal fun decide(address: String): Navigation {
        val uri = runCatching { URI(address) }.getOrNull() ?: return Navigation.BLOCK
        if (!uri.scheme.equals("https", true) || uri.userInfo != null ||
            (uri.port != -1 && uri.port != 443)) return Navigation.BLOCK
        val host = uri.host?.lowercase() ?: return Navigation.BLOCK
        if (host in consentHosts) return Navigation.SEARCH
        if (host !in hosts) return Navigation.BLOCK
        val path = uri.path ?: ""
        return when {
            path == "/results" || path == "/search" || path == "/" -> Navigation.SEARCH
            path == "/watch" || path.startsWith("/shorts/") || path.startsWith("/live/") ||
                path == "/playlist" || path.startsWith("/channel/") || path.startsWith("/@") ||
                path.startsWith("/c/") || path.startsWith("/user/") -> Navigation.EXTERNAL
            else -> Navigation.BLOCK
        }
    }
}
