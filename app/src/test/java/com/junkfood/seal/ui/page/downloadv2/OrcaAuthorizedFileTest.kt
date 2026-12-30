package com.junkfood.seal.ui.page.downloadv2

import org.junit.Assert.*
import org.junit.Test

class OrcaAuthorizedFileTest {
    private val fixture = OpenAudioResult("My own test recording", "Fixture author", "cc0",
        "https://example.org/recording", "https://example.org/assets/original.wav",
        "https://creativecommons.org/publicdomain/zero/1.0/")

    @Test fun directPublishedAudioOnly() {
        assertEquals(OrcaDirectFile(fixture.url, "wav", "audio/wav"), OrcaAuthorizedFile.plan(fixture))
        assertNull(OrcaAuthorizedFile.plan(fixture.copy(license = "by")))
        assertNull(OrcaAuthorizedFile.plan(fixture.copy(licenseUrl = "https://example.org/license")))
        assertNull(OrcaAuthorizedFile.plan(fixture.copy(url = "https://example.org/recording")))
        assertNull(OrcaAuthorizedFile.plan(fixture.copy(url = "https://example.org/list.m3u8")))
        assertNull(OrcaAuthorizedFile.plan(fixture.copy(url = "https://www.youtube.com/watch?v=12345678901")))
        assertNull(OrcaAuthorizedFile.plan(fixture.copy(url = "https://example.googlevideo.com/file.mp3")))
        assertNull(OrcaAuthorizedFile.plan(fixture.copy(url = "https://open.spotify.com/file.mp3")))
        assertNull(OrcaAuthorizedFile.plan(fixture.copy(url = "http://example.org/file.mp3")))
        assertNull(OrcaAuthorizedFile.plan(fixture.copy(url = "https://127.0.0.1/file.mp3")))
        assertNull(OrcaAuthorizedFile.plan(fixture.copy(url = "https://user@example.org/file.mp3")))
    }
    @Test fun generatedNameCannotEscapeMusicFolder() {
        val name = OrcaAuthorizedFile.fileName("../teste\\a: gravação", "wav", "12345678")
        assertFalse(name.contains('/'))
        assertFalse(name.contains('\\'))
        assertTrue(name.endsWith("-12345678.wav"))
        assertEquals("Orca-audio-abcd.mp3", OrcaAuthorizedFile.fileName("...", "mp3", "abcd"))
    }
    @Test fun metadataMustDescribeAnAudioFile() {
        assertTrue(OrcaAuthorizedFile.validHeader("audio/mpeg", 32000))
        assertTrue(OrcaAuthorizedFile.validHeader("application/ogg", -1))
        assertFalse(OrcaAuthorizedFile.validHeader("text/html", 32000))
        assertFalse(OrcaAuthorizedFile.validHeader("application/json", 32000))
        assertFalse(OrcaAuthorizedFile.validHeader("audio/mpeg", 0))
        assertFalse(OrcaAuthorizedFile.validHeader("audio/mpeg", Long.MAX_VALUE))
    }
}
