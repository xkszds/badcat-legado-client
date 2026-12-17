package io.legado.app.model.analyzeRule

import app.badcat.engine.EngineResult
import app.badcat.engine.SourceHttpRequest
import app.badcat.engine.SourceHttpResponse
import app.badcat.engine.SourceRequestClient
import app.badcat.engine.SourceRequestRateLimiter
import kotlinx.coroutines.runBlocking
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.Protocol
import okhttp3.Request
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AnalyzeUrlSharedTransportTest {
    @Test
    fun constructorResolvesStaticUrlOptionsAndUsesTheInstalledSharedClient() = runBlocking {
        val limiterCalls = java.util.concurrent.atomic.AtomicInteger()
        val captured = mutableListOf<SourceHttpRequest>()
        val client = object : SourceRequestClient {
            override suspend fun execute(request: SourceHttpRequest): EngineResult<SourceHttpResponse> {
                captured += request
                val rawRequest = Request.Builder().url(request.url).build()
                val raw = Response.Builder()
                    .request(rawRequest)
                    .protocol(Protocol.HTTP_1_1)
                    .code(200)
                    .message("OK")
                    .body("fixture response".toResponseBody("text/plain".toMediaType()))
                    .build()
                return EngineResult.Success(
                    SourceHttpResponse(
                        statusCode = 200,
                        finalUrl = request.url,
                        body = "fixture response",
                        statusMessage = "OK",
                        rawResponse = raw,
                    ),
                )
            }
        }
        val limiter = SourceRequestRateLimiter { _, _ -> limiterCalls.incrementAndGet() }
        AnalyzeUrlHttpRuntime.install(client, limiter)

        val analyze = AnalyzeUrl(
            "https://reader.example/search?q=hello world, {\"method\":\"GET\",\"retry\":2}",
        )
        val response = analyze.getStrResponseAwait()

        assertEquals("https://reader.example/search", analyze.urlNoQuery)
        assertEquals("fixture response", response.body)
        assertEquals(1, limiterCalls.get())
        assertEquals(1, captured.size)
        assertTrue(captured.single().url.contains("q=hello%20world") || captured.single().url.contains("q=hello+world"))
        assertEquals(2, captured.single().retryCount)
    }

    @Test
    fun skipRateLimitOnlySkipsTextRequestAdmission() = runBlocking {
        val limiterCalls = java.util.concurrent.atomic.AtomicInteger()
        val client = object : SourceRequestClient {
            override suspend fun execute(request: SourceHttpRequest): EngineResult<SourceHttpResponse> {
                val raw = Response.Builder()
                    .request(Request.Builder().url(request.url).build())
                    .protocol(Protocol.HTTP_1_1)
                    .code(200)
                    .message("OK")
                    .body("ok".toResponseBody())
                    .build()
                return EngineResult.Success(
                    SourceHttpResponse(200, request.url, body = "ok", statusMessage = "OK", rawResponse = raw),
                )
            }
        }
        AnalyzeUrlHttpRuntime.install(client, SourceRequestRateLimiter { _, _ -> limiterCalls.incrementAndGet() })
        AnalyzeUrl("https://reader.example/").getStrResponseAwait(skipRateLimit = true)
        assertEquals(0, limiterCalls.get())
    }
}
