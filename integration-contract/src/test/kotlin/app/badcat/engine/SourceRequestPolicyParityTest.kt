package app.badcat.engine

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * Factory-level request-policy contract.
 * App-level source tests additionally compare prepared requests across the raw
 * gateway client and login-session-wrapped app client, and statically verify
 * that both production roots inject the same adapter/timeout callback. Those
 * source-level checks are not runtime execution evidence until they are run.
 */
class SourceRequestPolicyParityTest {
    private fun source() = BookSource(
        id = "https://policy.example/source.json",
        name = "Policy fixture",
        baseUrl = "https://policy.example/",
    )

    @Test
    fun defaultUrlOptionsMatchPlainGetRequestDefaults() {
        val resolved = assertIs<EngineResult.Success<LegadoResolvedUrl>>(
            LegadoUrlResolver.resolve(source().baseUrl, "/search"),
        ).value

        assertEquals("GET", resolved.method)
        assertEquals(0, resolved.retryCount)
        assertNull(resolved.timeoutMillis)
        assertNull(resolved.followRedirects)

        val fromResolved = assertIs<EngineResult.Success<SourceHttpRequest>>(
            SourceRequestFactory.create(source(), resolved),
        ).value
        val plainGet = assertIs<EngineResult.Success<SourceHttpRequest>>(
            SourceRequestFactory.create(source(), resolved.url),
        ).value

        assertEquals(plainGet, fromResolved)
        assertEquals(0, fromResolved.retryCount)
    }

    @Test
    fun explicitMethodTimeoutRedirectAndRetryOptionsSurviveRequestCreation() {
        val resolved = assertIs<EngineResult.Success<LegadoResolvedUrl>>(
            LegadoUrlResolver.resolve(
                source().baseUrl,
                """/search,{"method":"POST","timeout":7200,"followRedirects":false,"retry":4,"body":"q=cat"}""",
            ),
        ).value
        val request = assertIs<EngineResult.Success<SourceHttpRequest>>(
            SourceRequestFactory.create(source(), resolved),
        ).value

        assertEquals("POST", request.method)
        assertEquals("q=cat", request.body)
        assertEquals(7_200L, request.timeoutMillis)
        assertEquals(false, request.followRedirects)
        assertEquals(4, request.retryCount)
    }

    @Test
    fun methodFallbackMatchesPinnedLegadoBeforeRequestCreation() {
        val source = source()
        val methods = mapOf("POST" to "POST", "HEAD" to "HEAD", "PUT" to "GET", "DELETE" to "GET")
        methods.forEach { (configured, expected) ->
            val raw = "/path, {\"method\":\"$configured\"}"
            val resolved = assertIs<EngineResult.Success<LegadoResolvedUrl>>(
                LegadoUrlResolver.resolve(source.baseUrl, raw),
            ).value
            val request = assertIs<EngineResult.Success<SourceHttpRequest>>(
                SourceRequestFactory.create(source, resolved),
            ).value
            assertEquals(expected, request.method)
        }
    }

    @Test
    fun retryBoundaryMatchesNonSuccessNonRedirectResponses() {
        listOf(400, 401, 403, 404, 408, 425, 429, 500, 501, 502, 503, 504).forEach { status ->
            assertTrue(shouldRetryHttpResponse(status))
        }
        listOf(200, 204, 301, 302, 304, 307, 308).forEach { status ->
            assertTrue(!shouldRetryHttpResponse(status))
        }
    }
}
