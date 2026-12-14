package app.badcat.client.runtime

import app.badcat.engine.SourceHttpResponse
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class RhinoSourceHttpResponseCompatibilityTest {
    @Test
    fun exposesAnalyzeUrlCallTimeAndOkHttpSuccessSemantics() {
        val successful = RhinoSourceHttpResponse(
            SourceHttpResponse(
                statusCode = 204,
                finalUrl = "https://example.test/empty",
                body = "",
                statusMessage = "No Content",
                callTime = 37,
            ),
        )
        assertEquals(37, successful.callTime())
        assertTrue(successful.isSuccessful())

        val failed = RhinoSourceHttpResponse(
            SourceHttpResponse(
                statusCode = 503,
                finalUrl = "https://example.test/unavailable",
                body = "unavailable",
                statusMessage = "Service Unavailable",
                callTime = 91,
            ),
        )
        assertEquals(91, failed.callTime())
        assertFalse(failed.isSuccessful())
    }
}
