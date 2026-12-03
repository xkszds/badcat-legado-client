package app.badcat.client.runtime

import com.google.gson.Gson
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SourceWebViewResultCodecTest {
    private val gson = Gson()

    @Test
    fun parsesSynchronousStructuredResultEnvelope() {
        val encoded = """{"__badcatAnalyzeRuleResult":true,"state":"resolved","value":{"title":"Novel","rows":[1,2]}}"""
        val result = SourceWebViewResultCodec.parseEncoded(encoded)

        assertNotNull(result)
        assertEquals(SourceWebViewResultCodec.State.RESOLVED, result!!.state)
        assertEquals("""{"title":"Novel","rows":[1,2]}""", SourceWebViewResultCodec.responseBody(result))
    }

    @Test
    fun parsesPromisePollingStringEnvelopeAndPreservesNull() {
        val envelope = """{"__badcatAnalyzeRuleResult":true,"state":"resolved","value":null,"undefinedValue":false}"""
        val encodedCallback = gson.toJson(envelope)
        val result = SourceWebViewResultCodec.parseEncoded(encodedCallback)

        assertNotNull(result)
        assertEquals(SourceWebViewResultCodec.State.RESOLVED, result!!.state)
        assertEquals("null", SourceWebViewResultCodec.responseBody(result))
    }

    @Test
    fun distinguishesPendingRejectedAndUndefinedResults() {
        val pending = SourceWebViewResultCodec.parseEncoded(
            """{"__badcatAnalyzeRuleResult":true,"state":"pending","value":null}""",
        )
        val rejected = SourceWebViewResultCodec.parseEncoded(
            """{"__badcatAnalyzeRuleResult":true,"state":"rejected","error":"bridge failed"}""",
        )
        val undefined = SourceWebViewResultCodec.parseEncoded(
            """{"__badcatAnalyzeRuleResult":true,"state":"resolved","value":null,"undefinedValue":true}""",
        )

        assertEquals(SourceWebViewResultCodec.State.PENDING, pending?.state)
        assertEquals(SourceWebViewResultCodec.State.REJECTED, rejected?.state)
        assertEquals("bridge failed", rejected?.error)
        assertNull(SourceWebViewResultCodec.responseBody(undefined!!))
    }

    @Test
    fun keepsStringAndArrayValuesInTheirExpectedRepresentations() {
        val stringResult = SourceWebViewResultCodec.parseEncoded(
            """{"__badcatAnalyzeRuleResult":true,"state":"resolved","value":"chapter text"}""",
        )
        val arrayResult = SourceWebViewResultCodec.parseEncoded(
            """{"__badcatAnalyzeRuleResult":true,"state":"resolved","value":[{"name":"Chapter 1"}]}""",
        )

        assertEquals("chapter text", SourceWebViewResultCodec.responseBody(stringResult!!))
        assertEquals("""[{"name":"Chapter 1"}]""", SourceWebViewResultCodec.responseBody(arrayResult!!))
        assertTrue(SourceWebViewResultCodec.parseEncoded("\"plain\"") == null)
    }
}
