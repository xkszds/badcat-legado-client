package io.legado.app.model.analyzeRule

import app.badcat.engine.EngineResult
import app.badcat.engine.SourceHttpRequest
import app.badcat.engine.SourceHttpResponse
import app.badcat.engine.SourceRequestClient
import app.badcat.engine.SourceRequestRateLimiter
import io.legado.app.help.http.CookieStore
import io.legado.app.help.http.CookieStoreBackend
import kotlinx.coroutines.runBlocking
import okhttp3.Cookie
import okhttp3.Protocol
import okhttp3.Request
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.After
import org.junit.Test

class AnalyzeUrlMutableHeaderMapTest {
    @After
    fun resetCookieStore() { CookieStore.install(null) }

    @Test
    fun jsFacingHeaderMapMutationsReachTheSharedRequestFactory() = runBlocking {
        CookieStore.install(emptyCookieStore())
        val captured = mutableListOf<SourceHttpRequest>()
        val client = object : SourceRequestClient {
            override suspend fun execute(request: SourceHttpRequest): EngineResult<SourceHttpResponse> {
                captured += request
                val raw = Response.Builder()
                    .request(Request.Builder().url(request.url).build())
                    .protocol(Protocol.HTTP_1_1)
                    .code(200)
                    .message("OK")
                    .body("ok".toResponseBody())
                    .build()
                return EngineResult.Success(SourceHttpResponse(200, request.url, body = "ok", rawResponse = raw))
            }
        }
        AnalyzeUrlHttpRuntime.install(client, SourceRequestRateLimiter { _, _ -> Unit })
        val analyze = AnalyzeUrl(
            "https://reader.example/search",
            headerMapF = mapOf("X-Initial" to "before"),
        )
        analyze.headerMap["X-Initial"] = "after"
        analyze.headerMap["X-Script"] = "added"
        analyze.getStrResponseAwait()

        assertEquals("after", captured.single().headers["X-Initial"])
        assertEquals("added", captured.single().headers["X-Script"])
        assertTrue(captured.single().headers.keys.none { it.equals("CookieJar", true) })
    }

    private fun emptyCookieStore() = object : CookieStoreBackend {
        override fun getCookie(url: String): String = ""
        override fun getPersistentCookie(url: String): String = ""
        override fun getSessionCookie(url: String): String = ""
        override fun saveResponseCookies(url: String, cookies: List<Cookie>) = Unit
        override fun removeCookieKey(url: String, key: String) = Unit
        override fun setCookie(url: String, cookie: String) = Unit
        override fun replaceCookie(url: String, cookie: String) = Unit
        override fun removeForUrl(url: String) = Unit
        override fun clearPersistentCookies() = Unit
    }
}
