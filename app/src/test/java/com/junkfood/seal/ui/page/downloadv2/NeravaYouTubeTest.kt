package com.junkfood.seal.ui.page.downloadv2

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class NeravaYouTubeTest {
    @Test fun queryUsesOfficialSearchAndIsEncoded() {
        val url = NeravaYouTube.searchUrl("piano & foo")
        assertTrue(url.startsWith("https://m.youtube.com/results?search_query="))
        assertTrue(url.endsWith("piano+%26+foo"))
        assertEquals(NeravaYouTube.Navigation.SEARCH, NeravaYouTube.decide(url))
    }

    @Test fun mediaResultsOpenOnlyOfficialPlayer() {
        for (url in listOf("https://www.youtube.com/watch?v=example", "https://m.youtube.com/shorts/example", "https://www.youtube.com/playlist?list=example")) {
            assertEquals(NeravaYouTube.Navigation.EXTERNAL, NeravaYouTube.decide(url))
        }
    }

    @Test fun rejectsHostSpoofingAndUnsafeSchemes() {
        for (url in listOf("http://www.youtube.com/results", "file:///data/data", "https://www.youtube.com.evil.example/results", "https://www.youtube.com@evil.example/results", "https://accounts.google.com/login", "https://youtube.com:8443/results")) {
            assertEquals(NeravaYouTube.Navigation.BLOCK, NeravaYouTube.decide(url))
        }
    }
}
