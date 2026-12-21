package app.badcat.client.runtime

import org.junit.Assert.assertThrows
import org.junit.Test

class RhinoSourceCookieExtensionsTest {
    @Test
    fun unconnectedCookieReadAndRemoveFailClosed() {
        val helper = RhinoSourceCookieExtensions()
        val url = "https://cookie-host-unavailable.example/"

        assertThrows(UnsupportedOperationException::class.java) {
            helper.getCookie(url)
        }
        assertThrows(UnsupportedOperationException::class.java) {
            helper.getKey(url, "sid")
        }
        assertThrows(UnsupportedOperationException::class.java) {
            helper.removeCookie(url)
        }
    }
}
