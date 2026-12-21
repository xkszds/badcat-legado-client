package app.badcat.client.runtime

import app.badcat.engine.BookSource
import app.badcat.engine.EngineResult
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class RhinoSourceUtilityCompatibilityVectorTest {
    @Test
    fun uriBase64DigestHmacAndTimezoneGoldenVectors() = runBlocking {
        val source = BookSource(
            id = "https://utility-vectors.example/",
            name = "Utility vectors",
            baseUrl = "https://utility-vectors.example/",
        )
        val runtime = RhinoSourceScriptRuntime()
        val script = """
            [
              java.encodeURI('a b/中?x=1&y=2'),
              java.encodeURIComponent('a b/中?x=1&y=2'),
              java.decodeURIComponent('a%20b%2F%E4%B8%AD%3Fx%3D1%26y%3D2'),
              java.decodeURI('%2F%3F%26%20%E4%B8%AD'),
              java.base64Encode('你好🙂'),
              java.base64Decode('5L2g5aW98J+Zgg=='),
              java.digestHex('abc', 'SHA-256'),
              java.HMacHex('The quick brown fox jumps over the lazy dog', 'HmacSHA256', 'key'),
              java.timeFormatUTC(0, 'yyyy-MM-dd HH:mm:ss', 28800000),
              java.timeFormatUTC(0, 'yyyy-MM-dd HH:mm:ss', -18000000)
            ].join('|')
        """.trimIndent()

        val result = runtime.evaluate(source, script)
        assertTrue("Expected utility vector result, got $result", result is EngineResult.Success)
        assertEquals(
            "a+b%2F%E4%B8%AD%3Fx%3D1%26y%3D2" +
                "|a%20b%2F%E4%B8%AD%3Fx%3D1%26y%3D2" +
                "|a b/中?x=1&y=2" +
                "|%2F%3F%26 中" +
                "|5L2g5aW98J+Zgg==" +
                "|你好🙂" +
                "|ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad" +
                "|f7bc83f430538424b13298e6aa6fb143ef4d59a14946175997479dbc2d1a3cd8" +
                "|1970-01-01 08:00:00" +
                "|1969-12-31 19:00:00",
            (result as EngineResult.Success).value,
        )
        runtime.clearSourceState(source.id)
    }
}
