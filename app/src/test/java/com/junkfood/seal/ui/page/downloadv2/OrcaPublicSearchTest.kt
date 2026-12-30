package com.junkfood.seal.ui.page.downloadv2

import org.junit.Assert.*
import org.junit.Test

class OrcaPublicSearchTest {
    @Test fun searchEndpointsOnly() {
        assertTrue(OrcaPublicSearch.allowedRequest("https://www.youtube.com/youtubei/v1/search?prettyPrint=false", "POST"))
        assertTrue(OrcaPublicSearch.allowedRequest("https://www.youtube.com/results?search_query=trees", "GET"))
        assertTrue(OrcaPublicSearch.allowedRequest("https://www.youtube.com/sw.js", "GET"))
        for (url in listOf(
            "https://www.youtube.com/youtubei/v1/player",
            "https://www.youtube.com/watch?v=12345678901",
            "https://rr1.googlevideo.com/videoplayback",
            "https://www.youtube.com.evil.test/youtubei/v1/search",
            "http://www.youtube.com/results",
            "https://www.youtube.com:444/results",
            "https://user@www.youtube.com/results"
        )) assertFalse(url, OrcaPublicSearch.allowedRequest(url, "GET") || OrcaPublicSearch.allowedRequest(url, "POST"))
    }

    @Test fun extractsOnlyValidatedWatchIds() {
        assertEquals("12345678901", OrcaPublicSearch.resultId("https://www.youtube.com/watch?v=12345678901&t=5"))
        assertNull(OrcaPublicSearch.resultId("https://evil.test/watch?v=12345678901"))
        assertNull(OrcaPublicSearch.resultId("https://www.youtube.com/watch?v=malformed"))
        assertNull(OrcaPublicSearch.resultId("https://www.youtube.com/playlist?list=12345678901"))
    }

}
