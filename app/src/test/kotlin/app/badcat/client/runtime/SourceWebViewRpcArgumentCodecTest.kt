package app.badcat.client.runtime

import com.google.gson.JsonParser
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class SourceWebViewRpcArgumentCodecTest {
    @Test
    fun preservesObjectAndArrayArgumentsAsJsonWhileKeepingPrimitiveStrings() {
        val decoded = SourceWebViewRpcArgumentCodec.decode(
            JsonParser.parseString(
                """["https://reader.example/api",{"X-Token":"abc","X-Mode":"reader"},["a","b"],12000,true,null]""",
            ),
        )

        assertEquals(
            listOf(
                "https://reader.example/api",
                """{"X-Token":"abc","X-Mode":"reader"}""",
                """["a","b"]""",
                "12000",
                "true",
                null,
            ),
            decoded,
        )
    }

    @Test
    fun rejectsNonArrayRpcPayloads() {
        val failure = runCatching {
            SourceWebViewRpcArgumentCodec.decode(JsonParser.parseString("""{"url":"https://reader.example"}"""))
        }.exceptionOrNull()

        assertTrue(failure is IllegalArgumentException)
    }

    @Test
    fun webViewAwaitSerializesStructuredArgumentsInsteadOfObjectToString() {
        val wrapped = SourceWebViewScriptInjection.wrap(
            "getAwait('/api', {'X-Token':'abc'})",
            ruleMode = true,
        )

        assertTrue(wrapped.contains("""typeof value === "object" ? JSON.stringify(value) : String(value)"""))
    }
}
