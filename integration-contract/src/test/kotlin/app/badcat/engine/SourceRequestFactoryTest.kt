package app.badcat.engine

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs

class SourceRequestFactoryTest {

    private fun source(
        header: String? = null,
        cookieJar: Boolean? = true,
    ) = BookSource(
        id = "https://reader.example/",
        name = "Fixture",
        baseUrl = "https://reader.example/",
        header = header,
        enabledCookieJar = cookieJar,
    )


    @Test
    fun appliesPinnedLegadoDefaultUserAgentOnlyWhenSourceDoesNotOverrideIt() {
        val defaultRequest = assertIs<EngineResult.Success<SourceHttpRequest>>(
            SourceRequestFactory.create(source(), "https://reader.example/search"),
        ).value
        assertEquals(SourceRequestFactory.LEGADO_DEFAULT_USER_AGENT, defaultRequest.headers["User-Agent"])

        val customRequest = assertIs<EngineResult.Success<SourceHttpRequest>>(
            SourceRequestFactory.create(
                source(header = """{"user-agent":"CustomSourceUA"}"""),
                "https://reader.example/search",
            ),
        ).value
        assertEquals("CustomSourceUA", customRequest.headers["user-agent"])

        val disabledRequest = assertIs<EngineResult.Success<SourceHttpRequest>>(
            SourceRequestFactory.create(
                source(header = """{"User-Agent":"null"}"""),
                "https://reader.example/search",
            ),
        ).value
        assertEquals("null", disabledRequest.headers["User-Agent"])
    }

    @Test
    fun parsesSourceHeadersAndAppliesPerRequestOverrideCaseInsensitively() {
        val result = SourceRequestFactory.create(
            source = source("""{"User-Agent":"LegadoFixture","Accept":"text/html"}"""),
            url = "https://reader.example/search",
            headers = mapOf("user-agent" to "RequestOverride"),
        )

        val request = assertIs<EngineResult.Success<SourceHttpRequest>>(result).value
        assertEquals("RequestOverride", request.headers["user-agent"])
        assertEquals("text/html", request.headers["Accept"])
        assertEquals(2, request.headers.size)
        assertEquals(true, request.useCookieJar)
        assertEquals("https://reader.example/", request.sourceBaseUrl)
    }

    @Test
    fun sourceHeaderNamesAreMergedCaseInsensitivelyBeforeRequestOverrides() {
        val result = SourceRequestFactory.create(
            source(header = """{"Accept":"text/html","accept":"application/json","User-Agent":"Source"}"""),
            "https://reader.example/search",
            headers = mapOf("USER-AGENT" to "Request"),
        )

        val request = assertIs<EngineResult.Success<SourceHttpRequest>>(result).value
        assertEquals(2, request.headers.size)
        assertEquals("application/json", request.headers["accept"])
        assertEquals("Request", request.headers["USER-AGENT"])
    }

    @Test
    fun proxyOptionIsRemovedFromDestinationHeadersAndRequestOverrideWins() {
        val result = SourceRequestFactory.create(
            source(header = """{"proxy":"http://source:pass@proxy.example:8080","Accept":"text/html"}"""),
            "https://reader.example/search",
            headers = mapOf("Proxy" to "socks5://reader:secret@proxy.example:1080"),
        )
        val request = assertIs<EngineResult.Success<SourceHttpRequest>>(result).value
        assertEquals(null, request.headers["Proxy"])
        assertEquals(null, request.headers["proxy"])
        assertEquals(ProxyProtocol.SOCKS5, request.proxyConfig?.protocol)
        assertEquals("reader", request.proxyConfig?.credentials?.username)
        assertEquals("text/html", request.headers["Accept"])
    }

    @Test
    fun rejectsDnsIpCombinedWithProxy() {
        val result = SourceRequestFactory.create(
            source(header = """{"proxy":"http://proxy.example:8080"}"""),
            LegadoResolvedUrl(url = "https://reader.example/", dnsIp = "203.0.113.10"),
        )
        assertEquals(EngineErrorCode.INVALID_SOURCE, assertIs<EngineResult.Failure>(result).code)
    }

    @Test
    fun cookieJarCanBeDisabledAndMethodIsNormalized() {
        val result = SourceRequestFactory.create(
            source = source(cookieJar = false),
            url = "https://reader.example/search",
            method = "post",
            body = "q=fixture",
        )

        val request = assertIs<EngineResult.Success<SourceHttpRequest>>(result).value
        assertEquals("POST", request.method)
        assertEquals("q=fixture", request.body)
        assertEquals(false, request.useCookieJar)
    }

    @Test
    fun postCharsetEncodesOnlyFormBodyAndLeavesUrlQueryUntouched() {
        val request = assertIs<EngineResult.Success<SourceHttpRequest>>(
            SourceRequestFactory.create(
                source(),
                LegadoResolvedUrl(
                    url = "https://reader.example/search?already=%2f",
                    method = "POST",
                    body = "q=中文",
                    charset = "GBK",
                ),
            ),
        ).value
        assertEquals("https://reader.example/search?already=%2f", request.url)
        assertEquals("q=%D6%D0%CE%C4", request.body)
    }

    @Test
    fun rejectsMethodsNotSupportedByTheTransportBeforeCreatingRequest() {
        val result = SourceRequestFactory.create(
            source = source(),
            url = "https://reader.example/search",
            method = "DELETE",
        )

        val failure = assertIs<EngineResult.Failure>(result)
        assertEquals(EngineErrorCode.UNSUPPORTED_RULE, failure.code)
    }

    @Test
    fun rejectsNonHttpAndCredentialBearingUrls() {
        listOf(
            "javascript:alert(1)",
            "file:///etc/passwd",
            "https://user:password@reader.example/search",
            "/relative/search",
        ).forEach { url ->
            val result = SourceRequestFactory.create(source(), url)
            val failure = assertIs<EngineResult.Failure>(result)
            assertEquals(EngineErrorCode.INVALID_SOURCE, failure.code)
        }
    }

    @Test
    fun rejectsHeaderInjectionAndInvalidHeaderNames() {
        val injectedValue = SourceRequestFactory.create(
            source(),
            "https://reader.example/",
            headers = mapOf("X-Test" to "safe\r\nInjected: yes"),
        )
        val invalidName = SourceRequestFactory.create(
            source(),
            "https://reader.example/",
            headers = mapOf("Bad Header" to "value"),
        )

        assertEquals(
            EngineErrorCode.INVALID_SOURCE,
            assertIs<EngineResult.Failure>(injectedValue).code,
        )
        assertEquals(
            EngineErrorCode.INVALID_SOURCE,
            assertIs<EngineResult.Failure>(invalidName).code,
        )
    }

    @Test
    fun rejectsOutOfRangeRetryAndTimeoutOptions() {
        val excessiveRetry = SourceRequestFactory.create(
            source(),
            LegadoResolvedUrl(
                url = "https://reader.example/",
                retryCount = 6,
            ),
        )
        val excessiveTimeout = SourceRequestFactory.create(
            source(),
            LegadoResolvedUrl(
                url = "https://reader.example/",
                timeoutMillis = Int.MAX_VALUE.toLong() + 1,
            ),
        )
        val zeroTimeout = SourceRequestFactory.create(
            source(),
            LegadoResolvedUrl(
                url = "https://reader.example/",
                timeoutMillis = 0,
            ),
        )

        listOf(excessiveRetry, excessiveTimeout, zeroTimeout).forEach { result ->
            assertEquals(
                EngineErrorCode.INVALID_SOURCE,
                assertIs<EngineResult.Failure>(result).code,
            )
        }
    }

    @Test
    fun supportsEscapeParameterCharsetForPostFormBody() {
        val result = SourceRequestFactory.create(
            source(),
            LegadoResolvedUrl(
                url = "https://reader.example/",
                method = "POST",
                body = "q=雪 猫",
                charset = "escape",
            ),
        )
        val request = assertIs<EngineResult.Success<SourceHttpRequest>>(result).value
        assertEquals("q=%u96ea%20%u732b", request.body)
        assertEquals("escape", request.parameterCharset)
        assertEquals("https://reader.example/", request.url)
    }

    @Test
    fun rejectsUnsupportedParameterCharsetBeforeTransport() {
        val result = SourceRequestFactory.create(
            source(),
            LegadoResolvedUrl(
                url = "https://reader.example/",
                charset = "not-a-real-charset",
            ),
        )

        assertEquals(
            EngineErrorCode.INVALID_SOURCE,
            assertIs<EngineResult.Failure>(result).code,
        )
    }

    @Test
    fun rejectsMalformedOrNonStringHeaderValues() {
        val malformed = SourceRequestFactory.create(
            source = source("""{"User-Agent":42}"""),
            url = "https://reader.example/",
        )

        assertIs<EngineResult.Failure>(malformed)
    }

    @Test
    fun rejectsBlankIdentityOrUrl() {
        val result = SourceRequestFactory.create(
            source = source(),
            url = " ",
        )

        assertIs<EngineResult.Failure>(result)
    }
    @Test
    fun getQueryUsesLegadoRfc3986EncodingAfterSourceAndRequestHeadersMerge() {
        val result = SourceRequestFactory.create(
            source(),
            "https://reader.example/search?q=中文 x&tag=a+b",
        )

        val request = assertIs<EngineResult.Success<SourceHttpRequest>>(result).value
        assertEquals(
            "https://reader.example/search?q=%E4%B8%AD%E6%96%87%20x&tag=a+b",
            request.url,
        )
    }

    @Test
    fun postTextBodyUsesLegadoFormEncodingWhenContentTypeIsAbsent() {
        val result = SourceRequestFactory.create(
            source(),
            "https://reader.example/search",
            method = "POST",
            body = "q=中文&tag=a b",
        )

        val request = assertIs<EngineResult.Success<SourceHttpRequest>>(result).value
        assertEquals("q=%E4%B8%AD%E6%96%87&tag=a+b", request.body)
    }

    @Test
    fun postJsonAndExplicitContentTypeBodiesAreNotFormEncoded() {
        val json = SourceRequestFactory.create(
            source(),
            "https://reader.example/search",
            method = "POST",
            body = """{"q":"中文"}""",
        )
        val typed = SourceRequestFactory.create(
            source(header = """{"Content-Type":"application/json"}"""),
            "https://reader.example/search",
            method = "POST",
            body = "q=中文",
        )

        assertEquals(
            """{"q":"中文"}""",
            assertIs<EngineResult.Success<SourceHttpRequest>>(json).value.body,
        )
        assertEquals(
            "q=中文",
            assertIs<EngineResult.Success<SourceHttpRequest>>(typed).value.body,
        )
    }

    @Test
    fun resolvedUrlOptionsArePassedIntoTransportRequest() {
        val resolved = LegadoResolvedUrl(
            url = "https://reader.example/search",
            method = "POST",
            headers = mapOf("X-Source" to "url-option"),
            body = """{"q":"cat"}""",
            timeoutMillis = 8_000,
            followRedirects = false,
            retryCount = 2,
            charset = "UTF-8",
        )

        val result = SourceRequestFactory.create(source(), resolved)
        val request = assertIs<EngineResult.Success<SourceHttpRequest>>(result).value

        assertEquals(resolved.url, request.url)
        assertEquals("https://reader.example/", request.sourceBaseUrl)
        assertEquals("POST", request.method)
        assertEquals("url-option", request.headers["X-Source"])
        assertEquals(resolved.body, request.body)
        assertEquals(8_000L, request.readTimeoutMillis)
        assertEquals(null, request.callTimeoutMillis)
        assertEquals(null, request.timeoutMillis)
        assertEquals(false, request.followRedirects)
        assertEquals(2, request.retryCount)
        assertEquals("UTF-8", request.parameterCharset)
    }
    @Test
    fun rejectsHeaderInjectionInsideImportedSourceHeaderJson() {
        val result = SourceRequestFactory.create(
            source = source("""{"X-Forwarded-Host":"reader.example\r\nHost:evil.example"}"""),
            url = "https://reader.example/",
        )
        assertEquals(
            EngineErrorCode.INVALID_SOURCE,
            assertIs<EngineResult.Failure>(result).code,
        )
    }

    @Test
    fun acceptsUppercaseHttpSchemeButRejectsMalformedAuthority() {
        val accepted = SourceRequestFactory.create(source(), "HTTPS://reader.example/search")
        val malformed = SourceRequestFactory.create(source(), "https:///missing-host/search")
        assertIs<EngineResult.Success<SourceHttpRequest>>(accepted)
        assertEquals(
            EngineErrorCode.INVALID_SOURCE,
            assertIs<EngineResult.Failure>(malformed).code,
        )
    }



    @Test
    fun rejectsInvalidExplicitPortsBeforeTransport() {
        listOf(
            "https://reader.example:0/search",
            "https://reader.example:65536/search",
        ).forEach { url ->
            assertEquals(
                EngineErrorCode.INVALID_SOURCE,
                assertIs<EngineResult.Failure>(SourceRequestFactory.create(source(), url)).code,
            )
        }
        assertIs<EngineResult.Success<SourceHttpRequest>>(
            SourceRequestFactory.create(source(), "https://reader.example:65535/search"),
        )
    }

}
