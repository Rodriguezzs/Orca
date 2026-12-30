package com.junkfood.seal.ui.page.downloadv2

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class OpenAudioSearchTest {
    @Test fun queryIsEncoded() {
        val endpoint = OpenAudioSearch.endpoint("piano & license=by")
        assertTrue(endpoint.contains("piano+%26+license%3Dby"))
        assertTrue(endpoint.contains("&license=cc0,pdm"))
    }

    @Test fun onlyPublicDomainOrCc0WithHttpsAndLicenseUrl() {
        val input = """
            {"results":[
              {"title":"Original A","creator":"Test","license":"cc0","license_url":"https://creativecommons.org/publicdomain/zero/1.0/","url":"https://example.org/a.ogg","foreign_landing_url":"https://example.org/a","mature":false},
              {"title":"Original B","license":"pdm","license_url":"https://creativecommons.org/publicdomain/mark/1.0/","url":"https://example.org/b.ogg","foreign_landing_url":"https://example.org/b"},
              {"title":"Other","license":"by","license_url":"https://creativecommons.org/licenses/by/4.0/","url":"https://example.org/c.ogg","foreign_landing_url":"https://example.org/c"},
              {"title":"Bad URL","license":"cc0","license_url":"https://creativecommons.org/publicdomain/zero/1.0/","url":"http://example.org/a.ogg","foreign_landing_url":"https://example.org/a"},
              {"title":"Bad license","license":"cc0","license_url":"https://evil.example/publicdomain/zero/1.0/","url":"https://example.org/d.ogg","foreign_landing_url":"https://example.org/d"},
              {"title":"Duplicate","license":"cc0","license_url":"https://creativecommons.org/publicdomain/zero/1.0/","url":"https://example.org/a.ogg","foreign_landing_url":"https://example.org/a"}
            ]}
        """.trimIndent()
        assertEquals(listOf("Original A", "Original B"), OpenAudioSearch.parse(input).map { it.title })
    }
}
