package io.legado.app.model.analyzeRule

import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class AnalyzeUrlCallTimeContractTest {
    @Test
    fun textResponseCallTimeStartsAfterLimiterAndCookieSetup() {
        val source = File("src/main/java/io/legado/app/model/analyzeRule/AnalyzeUrl.kt").readText()
        val start = source.indexOf("suspend fun getStrResponseAwait(")
        val end = source.indexOf("\n    fun getStrResponse(", start)
        assertTrue("AnalyzeUrl text-response entry point is present", start >= 0 && end > start)

        val body = source.substring(start, end)
        val limiter = body.indexOf("AnalyzeUrlHttpRuntime.rateLimiter().acquire")
        val cookieSetup = body.indexOf("setCookie()", limiter)
        val timer = body.indexOf("val startedAt = System.currentTimeMillis()", cookieSetup)
        val request = body.indexOf("val response = if (webView && useWebView)", timer)

        assertTrue("source rate limiter is acquired before timing", limiter >= 0 && cookieSetup > limiter)
        assertTrue("cookie setup is completed before timing", timer > cookieSetup)
        assertTrue("response execution begins after timing starts", request > timer)
        assertTrue("timed requests do not repeat cookie setup", body.contains("request(applyCookie = false)"))
    }
}
