package com.junkfood.seal.ui.page.downloadv2

import java.net.URI
import java.net.URLEncoder
import kotlinx.serialization.json.*

internal data class NeravaProvider(val name: String, val template: String) {
    fun url(query: String): String = template.replace("{query}", encode(query.trim().take(160)))

    companion object {
        val presets = listOf(
            NeravaProvider("Spotify", "https://open.spotify.com/search/{query}"),
            NeravaProvider("Amazon Music", "https://music.amazon.com.br/search/{query}"),
        )

        // Suggestions never become active unless explicitly selected or added by the user.
        fun activeProviders(stored: String): List<NeravaProvider> = parseStored(stored)

        fun changePreset(active: List<NeravaProvider>, preset: NeravaProvider, enabled: Boolean): List<NeravaProvider> {
            require(preset in presets)
            val remaining = active.filterNot { it.template == preset.template }
            return if (enabled && remaining.size < 30) remaining + preset else remaining
        }

        internal fun encode(value: String): String =
            URLEncoder.encode(value, "UTF-8").replace("+", "%20")

        fun make(name: String, input: String): NeravaProvider? {
            val label = name.trim().take(60).ifBlank { return null }
            var template = input.trim().take(2000)
            if (!template.contains("{query}")) {
                val uri = runCatching { URI(template) }.getOrNull() ?: return null
                val host = uri.host?.lowercase() ?: return null
                val path = uri.rawPath.orEmpty().trimEnd('/')
                val known = when (host) {
                    "open.spotify.com" -> presets[0].template
                    "music.amazon.com.br" -> presets[1].template
                    "www.youtube.com", "m.youtube.com", "youtube.com" ->
                        "https://www.youtube.com/results?search_query={query}"
                    else -> null
                }
                if (known != null) {
                    if (uri.scheme != "https" || uri.userInfo != null || (uri.port != -1 && uri.port != 443)) return null
                    template = known
                } else {
                    val searchParam = Regex("([?&](?:q|query|search_query|keywords|search|term)=)[^&#]*")
                    val match = searchParam.find(template)
                    if (match != null) {
                        template = template.replaceRange(match.range, match.groupValues[1] + "{query}")
                    } else if (path.contains("/search/")) {
                        template = template.replace(Regex("/search/[^/?#]+(?=[?#]|$)"), "/search/{query}")
                    } else return null
                }
            }
            if (template.windowed(7).count { it == "{query}" } != 1) return null
            val uri = runCatching { URI(template.replace("{query}", "test%20query")) }.getOrNull() ?: return null
            if (uri.scheme != "https" || uri.host.isNullOrBlank() || uri.userInfo != null ||
                (uri.port != -1 && uri.port != 443) ||
                !uri.rawAuthority.orEmpty().contains(uri.host) ||
                template.substringBefore('/').contains("{query}")) return null
            // A placeholder may never change origin or authority.
            val authority = template.substringAfter("https://").substringBefore('/').substringBefore('?').substringBefore('#')
            if (authority.contains("{query}")) return null
            return NeravaProvider(label, template)
        }

        fun parseStored(value: String): List<NeravaProvider> = runCatching {
            (Json.parseToJsonElement(value) as? JsonArray).orEmpty().mapNotNull { element ->
                val o = element as? JsonObject ?: return@mapNotNull null
                val name = (o["name"] as? JsonPrimitive)?.content ?: return@mapNotNull null
                val template = (o["template"] as? JsonPrimitive)?.content ?: return@mapNotNull null
                make(name, template)
            }.distinctBy { it.template }.take(30)
        }.getOrDefault(emptyList())

        fun toStored(providers: List<NeravaProvider>): String = JsonArray(providers.map {
            buildJsonObject { put("name", it.name); put("template", it.template) }
        }).toString()
    }
}
