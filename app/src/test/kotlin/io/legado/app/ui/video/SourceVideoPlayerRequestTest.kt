package io.legado.app.ui.video

import io.legado.app.help.http.CookieManager
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotSame
import org.junit.Assert.assertTrue
import org.junit.Test

class SourceVideoPlayerRequestTest {
    @Test
    fun sourceHeadersAndStoredCookieAreCarriedIntoThePlayerRequest() {
        val input = linkedMapOf("User-Agent" to "source-agent", "cookie" to "header=1")
        val request = SourceVideoPlayerRequest.create(
            url = "https://media.example/video.m3u8",
            title = "Episode 1",
            sourceKey = "https://source.example/source.json",
            headers = input,
            storedCookie = "session=2",
            isFloat = true,
        )

        assertEquals("https://media.example/video.m3u8", request.url)
        assertEquals("Episode 1", request.title)
        assertEquals("https://source.example/source.json", request.sourceKey)
        assertTrue(request.isFloat)
        assertEquals("source-agent", request.headers["User-Agent"])
        assertEquals(CookieManager.mergeCookies("session=2", "header=1"), request.headers["Cookie"])
        assertFalse(request.headers.containsKey("cookie"))
        assertNotSame(input, request.headers)
        assertEquals("header=1", input["cookie"])
    }

    @Test
    fun requestWithoutStoredCookieKeepsExistingHeaderCaseAndValue() {
        val request = SourceVideoPlayerRequest.create(
            url = "https://media.example/video.mp4",
            title = "Episode",
            sourceKey = null,
            headers = mapOf("cookie" to "session=1"),
            storedCookie = null,
            isFloat = false,
        )
        assertEquals("session=1", request.headers["cookie"])
        assertFalse(request.isFloat)
    }
}
