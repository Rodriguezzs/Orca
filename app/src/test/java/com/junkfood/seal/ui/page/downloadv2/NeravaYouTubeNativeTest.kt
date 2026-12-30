package com.junkfood.seal.ui.page.downloadv2
import org.junit.Assert.*
import org.junit.Test
class NeravaYouTubeNativeTest {
    @Test fun copiedUrlIsCanonicalAndContainsOnlyId() {
        val result = NeravaVideo("AbCdEf123_-", "title&autoplay=1", "creator", null)
        assertEquals("https://www.youtube.com/watch?v=AbCdEf123_-", result.watchUrl)
    }
    @Test fun endpointIsOfficialAndEncoded() {
        val endpoint = NeravaYouTubeNative.endpoint("cats & dogs")
        assertTrue(endpoint.startsWith("https://www.googleapis.com/youtube/v3/search?"))
        assertTrue(endpoint.endsWith("cats%20%26%20dogs"))
        assertFalse(endpoint.contains("key="))
    }
    @Test fun parsesOnlyVideoMetadataAndValidThumbnails() {
        val json = """
            {"items":[
              {"id":{"videoId":"12345678901"},"snippet":{"title":"Original title","channelTitle":"Creator","thumbnails":{"medium":{"url":"https://i.ytimg.com/vi/12345678901/mqdefault.jpg"}}}},
              {"id":{"videoId":"bad/id"},"snippet":{"title":"Bad id"}},
              {"id":{"channelId":"channel"},"snippet":{"title":"Not a video"}},
              {"id":{"videoId":"ABCDEFGHIJK"},"snippet":{"title":"Second","channelTitle":"Channel","thumbnails":{"medium":{"url":"https://evil.test/img.png"}}}},
              {"id":{"videoId":"12345678901"},"snippet":{"title":"Duplicate"}}
            ]}
        """.trimIndent()
        val result = NeravaYouTubeNative.parse(json)
        assertEquals(2, result.size)
        assertEquals("https://www.youtube.com/watch?v=12345678901", result.first().watchUrl)
        assertNotNull(result.first().thumbnail)
        assertNull(result[1].thumbnail)
    }
}
