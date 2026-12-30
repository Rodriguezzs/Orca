package com.junkfood.seal.ui.page.downloadv2
import org.junit.Assert.*
import org.junit.Test
class NeravaProviderTest {
    @Test fun templateEncodesQuery() {
        val provider = NeravaProvider.make("Example", "https://example.com/search?q={query}")!!
        assertEquals("https://example.com/search?q=piano%20%26%20jazz", provider.url("piano & jazz"))
    }
    @Test fun recognizesCompletedSearchAndHome() {
        assertEquals("https://example.com/search?q={query}&lang=pt",
            NeravaProvider.make("Example", "https://example.com/search?q=abc&lang=pt")!!.template)
        assertEquals(NeravaProvider.presets[0].template,
            NeravaProvider.make("Spotify", "https://open.spotify.com")!!.template)
    }
    @Test fun blocksUnsafeTemplates() {
        for (url in listOf("http://example.com/search?q={query}", "javascript:{query}", "https://{query}/search", "https://example.com@evil.test?q={query}", "https://example.com:8443/?q={query}"))
            assertNull(url, NeravaProvider.make("Bad", url))
    }
    @Test fun noOptionalProvidersByDefault() {
        assertTrue(NeravaProvider.activeProviders("[]").isEmpty())
        assertTrue(NeravaProvider.activeProviders("invalid").isEmpty())
    }
    @Test fun presetsAreExplicitAndRemovable() {
        val spotify = NeravaProvider.presets.first()
        val custom = NeravaProvider.make("Example", "https://example.com/search?q={query}")!!
        val enabled = NeravaProvider.changePreset(listOf(custom), spotify, true)
        assertEquals(listOf(custom, spotify), enabled)
        assertEquals(enabled, NeravaProvider.activeProviders(NeravaProvider.toStored(enabled)))
        assertEquals(enabled, NeravaProvider.changePreset(enabled, spotify, true))
        assertEquals(listOf(custom), NeravaProvider.changePreset(enabled, spotify, false))
    }
    @Test fun persistenceRoundTrip() {
        val p = NeravaProvider.make("Example", "https://example.com/search?q={query}")!!
        assertEquals(listOf(p), NeravaProvider.parseStored(NeravaProvider.toStored(listOf(p))))
    }
}
