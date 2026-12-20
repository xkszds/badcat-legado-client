package app.badcat.engine

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue

class SourceRequestFactoryTest {

    private fun source(
        header: String? = null,
        cookieJar: Boolean? = true,
        id: String = "https://reader.example/",
        baseUrl: String = "https://reader.example/",
    ) = BookSource(
        id = id,
        name = "Fixture",
        baseUrl = baseUrl,
        header = header,
        enabledCookieJar = cookieJar,
    )

    @Test
    fun jsoupHelperRequestUsesFixedTimeoutAndDisablesRedirectsWithoutChangingHeaders() {
        val original = assertIs<EngineResult.Success<SourceHttpRequest>>(
            SourceRequestFactory.create(
                source(header = """{"X-Source":"source"}"""),
                "https://reader.example/redirect",
                method = "GET",
                headers = mapOf("X-Request" to "request"),
                headerMapOverride = true,
            ),
        ).value
        val request = original.withJsoupConnectionOptions(30_000)

        assertEquals(30_000L, request.timeoutMillis)
        assertEquals(30_000L, request.connectTimeoutMillis)
        assertEquals(false, request.followRedirects)
        assertEquals(original.headers, request.headers)
        assertEquals(original.url, request.url)
        assertEquals(original.method, request.method)
        assertEquals(true, request.useCookieJar)
        assertEquals(true, request.preserveExplicitBodyContentType)
    }

    @Test
    fun jsoupHeaderMapKeepsProxyAsAnOrdinaryHeaderAndDropsAnalyzeUrlSourceKey() {
        val created = assertIs<EngineResult.Success<SourceHttpRequest>>(
            SourceRequestFactory.create(
                source(id = "tts:voice-1"),
                "https://reader.example/redirect",
                headers = mapOf("proxy" to "opaque-proxy-header"),
                headerMapOverride = true,
                extractProxyHeader = false,
            ),
        ).value

        assertEquals("opaque-proxy-header", created.headers["proxy"])
        assertEquals(null, created.proxy)
        assertEquals("tts:voice-1", created.cookieStoreKey)

        val request = created.withJsoupConnectionOptions(30_000)
        assertEquals("opaque-proxy-header", request.headers["proxy"])
        assertEquals(null, request.proxy)
        assertEquals(null, request.cookieStoreKey)
        assertEquals(true, request.isJsoupConnection)
    }

    @Test
    fun differentlyCasedRequestHeaderDoesNotReplaceSourceHeader() {
        val result = SourceRequestFactory.create(
            source = source("""{"User-Agent":"LegadoFixture","Accept":"text/html"}"""),
            url = "https://reader.example/search",
            headers = mapOf("user-agent" to "RequestOverride"),
        )

        val request = assertIs<EngineResult.Success<SourceHttpRequest>>(result).value
        assertEquals("LegadoFixture", request.headers["User-Agent"])
        assertEquals("RequestOverride", request.headers["user-agent"])
        assertEquals("text/html", request.headers["Accept"])
        assertEquals(3, request.headers.size)
        assertEquals(true, request.useCookieJar)
    }

    @Test
    fun differentlyCasedSourceHeadersAndRequestOverrideRemainDistinct() {
        val result = SourceRequestFactory.create(
            source(header = """{"Accept":"text/html","accept":"application/json","User-Agent":"Source"}"""),
            "https://reader.example/search",
            headers = mapOf("USER-AGENT" to "Request"),
        )

        val request = assertIs<EngineResult.Success<SourceHttpRequest>>(result).value
        assertEquals(4, request.headers.size)
        assertEquals("text/html", request.headers["Accept"])
        assertEquals("application/json", request.headers["accept"])
        assertEquals("Source", request.headers["User-Agent"])
        assertEquals("Request", request.headers["USER-AGENT"])
    }

    @Test
    fun requestHeaderOverridesOnlyAnExactlyMatchingSourceKey() {
        val result = SourceRequestFactory.create(
            source(header = """{"Accept":"text/html","accept":"application/json"}"""),
            "https://reader.example/search",
            headers = mapOf("Accept" to "application/xml"),
        )
        val request = assertIs<EngineResult.Success<SourceHttpRequest>>(result).value
        assertEquals(2, request.headers.size)
        assertEquals("application/xml", request.headers["Accept"])
        assertEquals("application/json", request.headers["accept"])
    }

    @Test
    fun defaultUserAgentIsInsertedBeforeUrlOptionHeadersWithUpstreamExactKeyOverride() {
        val differentlyCased = assertIs<EngineResult.Success<SourceHttpRequest>>(
            SourceRequestFactory.create(
                source(),
                "https://reader.example/search",
                headers = mapOf("user-agent" to "Option-UA"),
            ),
        ).value
        assertEquals(true, differentlyCased.injectDefaultUserAgentBeforeHeaders)
        assertEquals(mapOf("user-agent" to "Option-UA"), differentlyCased.headers)

        val exact = assertIs<EngineResult.Success<SourceHttpRequest>>(
            SourceRequestFactory.create(
                source(),
                "https://reader.example/search",
                headers = mapOf("User-Agent" to "Option-UA"),
            ),
        ).value
        assertEquals(false, exact.injectDefaultUserAgentBeforeHeaders)
        assertEquals(mapOf("User-Agent" to "Option-UA"), exact.headers)
    }

    @Test
    fun savedLoginHeaderEligibilityUsesPinnedRegistrableDomainAndRelativeBaseUrlFallback() {
        val sameSite = assertIs<EngineResult.Success<SourceHttpRequest>>(
            SourceRequestFactory.create(
                source(id = "https://www.example.co.uk/", baseUrl = "https://www.example.co.uk/"),
                "https://img.example.co.uk/cover.jpg",
            ),
        ).value
        val crossSite = assertIs<EngineResult.Success<SourceHttpRequest>>(
            SourceRequestFactory.create(
                source(id = "https://www.example.co.uk/", baseUrl = "https://www.example.co.uk/"),
                "https://cdn.other.co.uk/cover.jpg",
            ),
        ).value
        val relativeResolved = assertIs<EngineResult.Success<LegadoResolvedUrl>>(
            LegadoUrlResolver.resolve("https://www.example.co.uk/", "cover.jpg"),
        ).value
        val relative = assertIs<EngineResult.Success<SourceHttpRequest>>(
            SourceRequestFactory.create(
                source(id = "https://www.example.co.uk/", baseUrl = "https://www.example.co.uk/"),
                relativeResolved,
            ),
        ).value
        val unknownSourceKey = assertIs<EngineResult.Success<SourceHttpRequest>>(
            SourceRequestFactory.create(
                source(id = "tts:voice-1", baseUrl = "https://reader.example/"),
                "https://cdn.other.test/cover.jpg",
            ),
        ).value

        assertEquals(true, sameSite.loginHeaderEligible)
        assertEquals(false, crossSite.loginHeaderEligible)
        assertEquals(true, relative.loginHeaderEligible)
        assertEquals(true, unknownSourceKey.loginHeaderEligible)

        // NetworkUtils.getSubDomainOrNull() returns null for a bare public suffix;
        // upstream consequently keeps its fail-open behavior for this malformed key.
        val publicSuffixSource = assertIs<EngineResult.Success<SourceHttpRequest>>(
            SourceRequestFactory.create(
                source(id = "https://co.uk/", baseUrl = "https://co.uk/"),
                "https://img.example.co.uk/cover.jpg",
            ),
        ).value
        assertEquals(true, publicSuffixSource.loginHeaderEligible)
    }

    @Test
    fun loginHeaderGateUsesInitialUrlBeforeUrlOptionJsRewrite() {
        val resolved = assertIs<EngineResult.Success<LegadoResolvedUrl>>(
            LegadoUrlResolver.resolve(
                "https://reader.example/",
                """https://reader.example/cover.jpg, {'js':'return "https://cdn.other.test/cover.jpg"'}""",
            ),
        ).value.copy(
            url = "https://cdn.other.test/cover.jpg",
            urlForScript = null,
        )
        val request = assertIs<EngineResult.Success<SourceHttpRequest>>(
            SourceRequestFactory.create(source(), resolved),
        ).value

        assertEquals("https://cdn.other.test/cover.jpg", request.url)
        assertEquals(true, request.loginHeaderEligible)
    }

    @Test
    fun requestFactoryRetainsSourceAndUrlOptionHeaderLayersSeparately() {
        val request = assertIs<EngineResult.Success<SourceHttpRequest>>(
            SourceRequestFactory.create(
                source(header = """{"Authorization":"source","X-Source":"base"}"""),
                "https://reader.example/search",
                headers = mapOf("Authorization" to "option", "X-Option" to "last"),
            ),
        ).value

        assertEquals(mapOf("Authorization" to "source", "X-Source" to "base"), request.baseHeaders)
        assertEquals(mapOf("Authorization" to "option", "X-Option" to "last"), request.urlOptionHeaders)
        assertEquals("option", request.headers["Authorization"])
    }

    @Test
    fun resolvedHeaderMapOverrideStillMergesUrlOptionHeadersAfterTheOverride() {
        val source = source(header = """{"Authorization":"source","X-Source":"hidden"}""")
        val resolved = assertIs<EngineResult.Success<LegadoResolvedUrl>>(
            LegadoUrlResolver.resolve(
                baseUrl = source.baseUrl,
                ruleUrl = """https://reader.example/search,{"headers":{"X-Option":"url-option"}}""",
            ),
        ).value

        val request = assertIs<EngineResult.Success<SourceHttpRequest>>(
            SourceRequestFactory.create(
                source = source,
                resolved = resolved,
                headerMapOverride = true,
                headerMap = mapOf("X-Explicit" to "explicit"),
            ),
        ).value

        assertEquals(mapOf("X-Explicit" to "explicit"), request.baseHeaders)
        assertEquals(mapOf("X-Option" to "url-option"), request.urlOptionHeaders)
        assertEquals(
            mapOf("X-Explicit" to "explicit", "X-Option" to "url-option"),
            request.headers,
        )
        assertEquals(true, request.bypassLoginHeaders)
    }

    @Test
    fun analyzeUrlBatchRequestKeepsSourceHeadersAndDoesNotBypassLoginHeaders() {
        val request = assertIs<EngineResult.Success<SourceHttpRequest>>(
            SourceRequestFactory.create(
                source(header = """{"Authorization":"source-token","X-Source":"source"}"""),
                "https://reader.example/chapter",
                headers = emptyMap(),
                headerMapOverride = false,
            ),
        ).value

        assertEquals(
            mapOf("Authorization" to "source-token", "X-Source" to "source"),
            request.baseHeaders,
        )
        assertEquals(false, request.bypassLoginHeaders)
        assertEquals(true, request.injectDefaultUserAgentBeforeHeaders)
    }

    @Test
    fun explicitHeaderMapOverrideReplacesSourceHeadersAndSuppressesDefaultUserAgent() {
        val request = assertIs<EngineResult.Success<SourceHttpRequest>>(
            SourceRequestFactory.create(
                source(header = """{"Authorization":"source","X-Source":"keep-out"}"""),
                "https://reader.example/search",
                headers = mapOf("X-Explicit" to "only"),
                headerMapOverride = true,
            ),
        ).value

        assertEquals(mapOf("X-Explicit" to "only"), request.headers)
        assertEquals(false, request.injectDefaultUserAgentBeforeHeaders)
        assertEquals(true, request.bypassLoginHeaders)
    }

    @Test
    fun emptyExplicitHeaderMapClearsSourceHeadersAndProxy() {
        val request = assertIs<EngineResult.Success<SourceHttpRequest>>(
            SourceRequestFactory.create(
                source(header = """{"Authorization":"source","proxy":"http://proxy.example:8080"}"""),
                "https://reader.example/search",
                headers = emptyMap(),
                headerMapOverride = true,
            ),
        ).value

        assertTrue(request.headers.isEmpty())
        assertEquals(null, request.proxy)
        assertEquals(true, request.bypassLoginHeaders)
    }

    @Test
    fun explicitHeaderMapProxyIsExtractedButUrlOptionProxyRemainsAnHttpHeader() {
        val override = assertIs<EngineResult.Success<SourceHttpRequest>>(
            SourceRequestFactory.create(
                source(header = """{"proxy":"http://source-proxy.example:8080"}"""),
                "https://reader.example/search",
                headers = mapOf("proxy" to "http://explicit-proxy.example:8081"),
                headerMapOverride = true,
            ),
        ).value
        assertEquals("explicit-proxy.example", override.proxy?.host)
        assertEquals(8081, override.proxy?.port)
        assertEquals(false, override.headers.containsKey("proxy"))

        val urlOption = assertIs<EngineResult.Success<SourceHttpRequest>>(
            SourceRequestFactory.create(
                source(header = """{"proxy":"http://source-proxy.example:8080"}"""),
                "https://reader.example/search",
                headers = mapOf("proxy" to "ordinary-header"),
            ),
        ).value
        assertEquals("source-proxy.example", urlOption.proxy?.host)
        assertEquals(8080, urlOption.proxy?.port)
        assertEquals("ordinary-header", urlOption.headers["proxy"])
    }

    @Test
    fun explicitHeaderMapDoesNotParseOrMergeMalformedSourceHeader() {
        val request = assertIs<EngineResult.Success<SourceHttpRequest>>(
            SourceRequestFactory.create(
                source(header = """not-json"""),
                "https://reader.example/search",
                headers = mapOf("Accept" to "application/json"),
                headerMapOverride = true,
            ),
        ).value
        assertEquals(mapOf("Accept" to "application/json"), request.headers)
    }

    @Test
    fun onlyExactLowercaseProxyIsExtractedFromExplicitHeaderMap() {
        val request = assertIs<EngineResult.Success<SourceHttpRequest>>(
            SourceRequestFactory.create(
                source(),
                "https://reader.example/search",
                headers = mapOf("Proxy" to "ordinary-header"),
                headerMapOverride = true,
            ),
        ).value
        assertEquals(null, request.proxy)
        assertEquals("ordinary-header", request.headers["Proxy"])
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
    fun nullCookieJarFlagMatchesPinnedAnalyzeUrlAndDisablesCookieJar() {
        val request = assertIs<EngineResult.Success<SourceHttpRequest>>(
            SourceRequestFactory.create(
                source = source(cookieJar = null),
                url = "https://reader.example/search",
            ),
        ).value

        // Pinned AnalyzeUrl sets enabledCookieJar = source?.enabledCookieJar == true.
        assertEquals(false, request.useCookieJar)
    }

    @Test
    fun unknownMethodNamesFallBackToGetLikeAnalyzeUrl() {
        for (method in listOf("DELETE", "OPTIONS", "PUT", "PATCH", "PROPPATCH", "REPORT", "CUSTOM")) {
            val result = SourceRequestFactory.create(
                source = source(),
                url = "https://reader.example/search",
                method = method,
            )
            assertEquals(
                "GET",
                assertIs<EngineResult.Success<SourceHttpRequest>>(result).value.method,
                method,
            )
        }
    }

    @Test
    fun disablingWebViewUsesOrdinaryTransportForTextButDefaultStillFailsClosed() {
        val resolved = LegadoResolvedUrl(
            url = "https://reader.example/search",
            webView = true,
            webJs = "document.title = 'fixture'",
        )
        val ordinaryHttp = assertIs<EngineResult.Success<SourceHttpRequest>>(
            SourceRequestFactory.create(source(), resolved, useWebView = false),
        ).value
        val defaultWebView = SourceRequestFactory.create(source(), resolved)

        assertEquals("https://reader.example/search", ordinaryHttp.url)
        assertEquals(null, ordinaryHttp.type)
        val failure = assertIs<EngineResult.Failure>(defaultWebView)
        assertEquals(EngineErrorCode.UNSUPPORTED_RULE, failure.code)
    }

    @Test
    fun webViewTextRequestsFailClosedButTypeResponsesBypassTheWebViewBranch() {
        val unsupportedText = SourceRequestFactory.create(
            source(),
            LegadoResolvedUrl(
                url = "https://reader.example/search",
                webView = true,
                webJs = "document.title = 'fixture'",
                webViewDelayTimeMillis = 250L,
            ),
        )
        val binaryType = SourceRequestFactory.create(
            source(),
            LegadoResolvedUrl(
                url = "https://reader.example/image",
                type = "image",
                webView = true,
                webJs = "document.title = 'fixture'",
                webViewDelayTimeMillis = 250L,
            ),
        )

        val failure = assertIs<EngineResult.Failure>(unsupportedText)
        assertEquals(EngineErrorCode.UNSUPPORTED_RULE, failure.code)
        assertTrue(failure.message.contains("WebView"))

        val binaryRequest = assertIs<EngineResult.Success<SourceHttpRequest>>(binaryType).value
        assertEquals("image", binaryRequest.type)
        assertEquals("GET", binaryRequest.method)
    }

    @Test
    fun rejectsNonHttpAndRelativeUrlsAtTheTransportBoundary() {
        listOf(
            "javascript:alert(1)",
            "file:///etc/passwd",
            "ftp://reader.example/file",
            "/relative/search",
        ).forEach { url ->
            val result = SourceRequestFactory.create(source(), url)
            val failure = assertIs<EngineResult.Failure>(result)
            assertEquals(EngineErrorCode.INVALID_SOURCE, failure.code)
        }
    }

    @Test
    fun preservesEmbeddedUrlCredentialsForPinnedAnalyzeUrlCompatibility() {
        val request = assertIs<EngineResult.Success<SourceHttpRequest>>(
            SourceRequestFactory.create(
                source(),
                "https://user:password@reader.example/search",
            ),
        ).value
        assertEquals("https://user:password@reader.example/search", request.url)
    }

    @Test
    fun rejectsDataUriAtTransportWhenTypeIsMissing() {
        val result = SourceRequestFactory.create(
            source(),
            "data:image/png;base64,AAECAw==",
        )
        assertEquals(
            EngineErrorCode.INVALID_SOURCE,
            assertIs<EngineResult.Failure>(result).code,
        )
    }

    @Test
    fun dataUriFastPathAcceptsWhitespaceTypeBecauseOnlyNullDisablesTypeMode() {
        val resolved = assertIs<EngineResult.Success<LegadoResolvedUrl>>(
            LegadoUrlResolver.resolve(
                source().baseUrl,
                """data:application/octet-stream;base64,YQ==, {"method":"HEAD","type":"   "}""",
            ),
        ).value
        val request = assertIs<EngineResult.Success<SourceHttpRequest>>(
            SourceRequestFactory.create(source(), resolved),
        ).value
        assertEquals("GET", request.method)
        assertEquals("   ", request.type)
    }

    @Test
    fun dataUriFastPathPreservesAnalyzeUrlNormalizedMethod() {
        val value = "data:application/octet-stream;base64,YQ?Yg=="
        fun request(method: String): SourceHttpRequest {
            val resolved = assertIs<EngineResult.Success<LegadoResolvedUrl>>(
                LegadoUrlResolver.resolve(
                    source().baseUrl,
                    """$value, {"method":"$method","type":"hex"}""",
                ),
            ).value
            return assertIs<EngineResult.Success<SourceHttpRequest>>(
                SourceRequestFactory.create(source(), resolved),
            ).value
        }
        val get = request("GET")
        val post = request("POST")
        val head = request("HEAD")
        assertEquals("GET", get.method)
        assertEquals("POST", post.method)
        assertEquals("GET", head.method)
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
    fun preservesUpstreamRetryCountsAndStillRejectsOutOfRangeTimeoutOptions() {
        val highRetry = assertIs<EngineResult.Success<SourceHttpRequest>>(
            SourceRequestFactory.create(
                source(),
                LegadoResolvedUrl(url = "https://reader.example/", retryCount = 6),
            ),
        ).value
        val negativeRetry = assertIs<EngineResult.Success<SourceHttpRequest>>(
            SourceRequestFactory.create(
                source(),
                LegadoResolvedUrl(url = "https://reader.example/", retryCount = -2),
            ),
        ).value
        assertEquals(6, highRetry.retryCount)
        assertEquals(-2, negativeRetry.retryCount)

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
        listOf(excessiveTimeout, zeroTimeout).forEach { result ->
            assertEquals(
                EngineErrorCode.INVALID_SOURCE,
                assertIs<EngineResult.Failure>(result).code,
            )
        }
    }

    @Test
    fun escapeCharsetUsesLegacyCodeUnitEncodingForQueryAndFormRequests() {
        val query = SourceRequestFactory.create(
            source(),
            LegadoResolvedUrl(
                url = "https://reader.example/search?q=中 a",
                charset = "escape",
            ),
        )
        val form = SourceRequestFactory.create(
            source(),
            LegadoResolvedUrl(
                url = "https://reader.example/search",
                method = "POST",
                body = "q=中 a",
                charset = "escape",
            ),
        )
        val emptyCharset = SourceRequestFactory.create(
            source(),
            LegadoResolvedUrl(
                url = "https://reader.example/search?q=中",
                charset = "",
            ),
        )

        assertEquals(
            "https://reader.example/search?q=%u4e2d%20a",
            assertIs<EngineResult.Success<SourceHttpRequest>>(query).value.url,
        )
        assertEquals(
            "q=%u4e2d%20a",
            assertIs<EngineResult.Success<SourceHttpRequest>>(form).value.body,
        )
        assertEquals(
            "https://reader.example/search?q=%E4%B8%AD",
            assertIs<EngineResult.Success<SourceHttpRequest>>(emptyCharset).value.url,
        )
    }

    @Test
    fun unsupportedCharsetFailsOnlyWhenAnalyzeUrlActuallyEncodesParameters() {
        val unusedText = SourceRequestFactory.create(
            source(),
            LegadoResolvedUrl(url = "https://reader.example/", charset = "not-a-real-charset"),
        )
        val unusedType = SourceRequestFactory.create(
            source(),
            LegadoResolvedUrl(url = "https://reader.example/image", charset = "not-a-real-charset", type = "image"),
        )
        val unusedJsonBody = SourceRequestFactory.create(
            source(),
            LegadoResolvedUrl(
                url = "https://reader.example/search",
                method = "POST",
                body = """{"q":"value"}""",
                charset = "not-a-real-charset",
            ),
        )
        val unusedExplicitContentType = SourceRequestFactory.create(
            source(header = """{"Content-Type":"application/json"}"""),
            LegadoResolvedUrl(
                url = "https://reader.example/search",
                method = "POST",
                body = "q=value",
                charset = "not-a-real-charset",
            ),
        )
        listOf(unusedText, unusedType, unusedJsonBody, unusedExplicitContentType).forEach {
            assertIs<EngineResult.Success<SourceHttpRequest>>(it)
        }

        val encodedQuery = SourceRequestFactory.create(
            source(),
            LegadoResolvedUrl(
                url = "https://reader.example/search?q=value",
                charset = "not-a-real-charset",
            ),
        )
        val encodedForm = SourceRequestFactory.create(
            source(),
            LegadoResolvedUrl(
                url = "https://reader.example/search",
                method = "POST",
                body = "q=value",
                charset = "not-a-real-charset",
            ),
        )
        listOf(encodedQuery, encodedForm).forEach {
            assertEquals(EngineErrorCode.INVALID_SOURCE, assertIs<EngineResult.Failure>(it).code)
        }
    }

    @Test
    fun ignoresMalformedSourceHeadersAndStringifiesNullValuesLikeAnalyzeUrl() {
        val malformed = SourceRequestFactory.create(
            source = source("not-json"),
            url = "https://reader.example/",
        )
        val nullValue = SourceRequestFactory.create(
            source = source("""{"User-Agent":null,"X-Null":null}"""),
            url = "https://reader.example/",
        )

        assertIs<EngineResult.Success<SourceHttpRequest>>(malformed)
        val request = assertIs<EngineResult.Success<SourceHttpRequest>>(nullValue).value
        assertEquals("null", request.headers["User-Agent"])
        assertEquals("null", request.headers["X-Null"])
    }

    @Test
    fun sourceHeaderJsonUsesUpstreamLegacyStrictAndStringValueSemantics() {
        val lenientOnlyHeaders = listOf(
            """{'X-Source':'single-quoted'}""",
            """{X-Source:"unquoted-key"}""",
            """{"X-Source":"comment"} /* trailing comment */""",
        )
        lenientOnlyHeaders.forEach { raw ->
            val request = assertIs<EngineResult.Success<SourceHttpRequest>>(
                SourceRequestFactory.create(
                    source(raw),
                    "https://reader.example/",
                ),
            ).value
            assertTrue(request.headers.isEmpty(), raw)
            assertEquals(true, request.injectDefaultUserAgentBeforeHeaders, raw)
        }

        val valid = assertIs<EngineResult.Success<SourceHttpRequest>>(
            SourceRequestFactory.create(
                source(
                    """{"X-Null":null,"X-Number":7,"X-Boolean":true,"X-Array":[1,2],"X-Object":{"a":1}}""",
                ),
                "https://reader.example/",
            ),
        ).value
        assertEquals("null", valid.headers["X-Null"])
        assertEquals("7", valid.headers["X-Number"])
        assertEquals("true", valid.headers["X-Boolean"])
        assertEquals("[1,2]", valid.headers["X-Array"])
        assertEquals("""{"a":1}""", valid.headers["X-Object"])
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
    fun headRequestEncodesQueryWithSameAnalyzeUrlRulesAsGet() {
        val result = SourceRequestFactory.create(
            source(),
            LegadoResolvedUrl(
                url = "https://reader.example/search?q=中文 x&tag=a+b",
                method = "HEAD",
            ),
        )
        val request = assertIs<EngineResult.Success<SourceHttpRequest>>(result).value
        assertEquals("HEAD", request.method)
        assertEquals(
            "https://reader.example/search?q=%E4%B8%AD%E6%96%87%20x&tag=a+b",
            request.url,
        )
    }

    @Test
    fun typeBinaryHeadRequestUsesGetLikeAnalyzeUrlGetResponseAwait() {
        val binary = SourceRequestFactory.create(
            source(),
            LegadoResolvedUrl(
                url = "https://reader.example/image",
                method = "HEAD",
                type = "image",
            ),
        )
        val ordinary = SourceRequestFactory.create(
            source(),
            LegadoResolvedUrl(
                url = "https://reader.example/search",
                method = "HEAD",
            ),
        )
        assertEquals(
            "GET",
            assertIs<EngineResult.Success<SourceHttpRequest>>(binary).value.method,
        )
        assertEquals(
            "HEAD",
            assertIs<EngineResult.Success<SourceHttpRequest>>(ordinary).value.method,
        )
    }

    @Test
    fun postContentTypeLookupMatchesAnalyzeUrlExactKeyAndBlankSemantics() {
        val lowercaseHeader = SourceRequestFactory.create(
            source(header = """{"content-type":"text/plain"}"""),
            LegadoResolvedUrl(
                url = "https://reader.example/search",
                method = "POST",
                body = "q=猫",
            ),
        )
        val whitespaceHeader = SourceRequestFactory.create(
            source(header = """{"Content-Type":" "}"""),
            LegadoResolvedUrl(
                url = "https://reader.example/search",
                method = "POST",
                body = "q=猫",
            ),
        )

        assertEquals(
            "q=%E7%8C%AB",
            assertIs<EngineResult.Success<SourceHttpRequest>>(lowercaseHeader).value.body,
        )
        assertEquals(
            "q=猫",
            assertIs<EngineResult.Success<SourceHttpRequest>>(whitespaceHeader).value.body,
        )
    }

    @Test
    fun postNullBodyIsPreparedAsAnEmptyFormBody() {
        val result = SourceRequestFactory.create(
            source(),
            LegadoResolvedUrl(
                url = "https://reader.example/search",
                method = "POST",
                body = null,
            ),
        )
        val request = assertIs<EngineResult.Success<SourceHttpRequest>>(result).value
        assertEquals("", request.body)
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
            origin = "https://origin.example/book/7",
            serverId = 42L,
            dnsIp = "1.1.1.1,8.8.8.8",
        )

        val result = SourceRequestFactory.create(source(), resolved)
        val request = assertIs<EngineResult.Success<SourceHttpRequest>>(result).value

        assertEquals(resolved.url, request.url)
        assertEquals("POST", request.method)
        assertEquals("url-option", request.headers["X-Source"])
        assertEquals(resolved.body, request.body)
        assertEquals(8_000L, request.timeoutMillis)
        assertEquals(false, request.followRedirects)
        assertEquals(2, request.retryCount)
        assertEquals("UTF-8", request.requestCharset)
        assertEquals("https://origin.example/book/7", request.origin)
        assertEquals(42L, request.serverId)
        assertEquals("1.1.1.1,8.8.8.8", request.dnsIp)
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
    fun acceptsUppercaseHttpSchemeAndNormalizesExtraAuthoritySlashesLikeOkHttp() {
        val accepted = SourceRequestFactory.create(source(), "HTTPS://reader.example/search")
        val normalized = SourceRequestFactory.create(source(), "https:///missing-host/search")
        assertEquals(
            "https://reader.example/search",
            assertIs<EngineResult.Success<SourceHttpRequest>>(accepted).value.url,
        )
        assertEquals(
            "https://missing-host/search",
            assertIs<EngineResult.Success<SourceHttpRequest>>(normalized).value.url,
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


    @Test
    fun consumesBlankSourceProxyHeaderWithoutSendingItToTheServer() {
        val result = SourceRequestFactory.create(
            source(header = """{"proxy":"  "}"""),
            "https://reader.example/search",
        )
        val request = assertIs<EngineResult.Success<SourceHttpRequest>>(result).value
        assertEquals(emptyMap(), request.headers)
    }

    @Test
    fun parsesConfiguredSourceProxyAndDoesNotSendItAsARequestHeader() {
        val result = SourceRequestFactory.create(
            source(header = """{"proxy":"http://127.0.0.1:8080","X-Test":"value"}"""),
            "https://reader.example/search",
        )
        val request = assertIs<EngineResult.Success<SourceHttpRequest>>(result).value
        assertEquals(LegadoProxyConfig(LegadoProxyProtocol.HTTP, "127.0.0.1", 8080), request.proxy)
        assertEquals(mapOf("X-Test" to "value"), request.headers)
    }

    @Test
    fun rejectsDnsIpCombinedWithConfiguredSourceProxy() {
        val resolved = LegadoResolvedUrl(
            url = "https://reader.example/search",
            dnsIp = "1.1.1.1",
        )
        val result = SourceRequestFactory.create(
            source(header = """{"proxy":"http://127.0.0.1:8080"}"""),
            resolved,
        )
        val failure = assertIs<EngineResult.Failure>(result)
        assertEquals(EngineErrorCode.INVALID_SOURCE, failure.code)
        assertEquals("dnsIp cannot be used together with a proxy", failure.message)
    }

    @Test
    fun proxyHeaderMatchingRemainsCaseSensitiveLikeAnalyzeUrl() {
        val result = SourceRequestFactory.create(
            source(header = """{"Proxy":"proxy.example","proxy":""}"""),
            "https://reader.example/search",
        )
        val request = assertIs<EngineResult.Success<SourceHttpRequest>>(result).value
        assertEquals(mapOf("Proxy" to "proxy.example"), request.headers)
        assertEquals(null, request.proxy)
    }

    @Test
    fun rejectsMalformedSourceProxyWithoutLeakingCredentials() {
        val result = SourceRequestFactory.create(
            source(header = """{"proxy":"http://user:secret@proxy.example:70000"}"""),
            "https://reader.example/search",
        )
        val failure = assertIs<EngineResult.Failure>(result)
        assertEquals(EngineErrorCode.INVALID_SOURCE, failure.code)
        assertTrue(!failure.message.contains("secret"))
    }

    @Test
    fun sourceProxySupportsAuthenticatedSocks5AndRejectsSocks4Credentials() {
        val socks5 = SourceRequestFactory.create(
            source(header = """{"proxy":"socks5://user:p%40ss@proxy.example:1080"}"""),
            "https://reader.example/search",
        )
        val socks4 = SourceRequestFactory.create(
            source(header = """{"proxy":"socks4://user:pass@proxy.example:1080"}"""),
            "https://reader.example/search",
        )
        val parsed = assertIs<EngineResult.Success<SourceHttpRequest>>(socks5).value.proxy
        assertEquals(LegadoProxyProtocol.SOCKS5, parsed?.protocol)
        assertEquals(LegadoProxyCredentials("user", "p@ss"), parsed?.credentials)
        assertEquals(EngineErrorCode.INVALID_SOURCE, assertIs<EngineResult.Failure>(socks4).code)
    }


    @Test
    fun urlOptionProxyHeaderRemainsAnOrdinaryRequestHeader() {
        val result = SourceRequestFactory.create(
            source(header = """{"proxy":"http://127.0.0.1:8080"}"""),
            LegadoResolvedUrl(
                url = "https://reader.example/search",
                headers = mapOf("proxy" to "request-header-value"),
            ),
        )
        val request = assertIs<EngineResult.Success<SourceHttpRequest>>(result).value
        assertEquals(
            LegadoProxyConfig(LegadoProxyProtocol.HTTP, "127.0.0.1", 8080),
            request.proxy,
        )
        assertEquals("request-header-value", request.headers["proxy"])
    }


    @Test
    fun nonUrlSourceKeyIsPreservedAsTheUpstreamCookieStoreNamespace() {
        val synthetic = assertIs<EngineResult.Success<SourceHttpRequest>>(
            SourceRequestFactory.create(
                source().copy(id = "tts:voice-1"),
                "https://reader.example/search",
            ),
        ).value
        val ordinary = assertIs<EngineResult.Success<SourceHttpRequest>>(
            SourceRequestFactory.create(source(), "https://reader.example/search"),
        ).value

        assertEquals("tts:voice-1", synthetic.cookieStoreKey)
        assertEquals(null, ordinary.cookieStoreKey)
    }

    @Test
    fun resolvedEscapeCharsetQueryIsEncodedExactlyOnceByRequestFactory() {
        val resolved = assertIs<EngineResult.Success<LegadoResolvedUrl>>(
            LegadoUrlResolver.resolve(
                "https://reader.example/",
                """search?q=中, {"charset":"escape"}""",
            ),
        ).value
        val request = assertIs<EngineResult.Success<SourceHttpRequest>>(
            SourceRequestFactory.create(source(), resolved),
        ).value

        assertEquals("https://reader.example/search?q=%u4e2d", request.url)
        assertEquals("escape", request.requestCharset)
    }


    @Test
    fun sourceHeaderValuesUseBaseSourceStringDeserializerSemantics() {
        val request = assertIs<EngineResult.Success<SourceHttpRequest>>(
            SourceRequestFactory.create(
                source(
                    """{"X-Number":42,"X-Flag":true,"X-Object":{"nested":"value"},"X-Array":["one","two"]}""",
                ),
                "https://reader.example/search",
            ),
        ).value

        assertEquals("42", request.headers["X-Number"])
        assertEquals("true", request.headers["X-Flag"])
        assertEquals("""{"nested":"value"}""", request.headers["X-Object"])
        assertEquals("""["one","two"]""", request.headers["X-Array"])
    }


    @Test
    fun webViewRequestsRequireExplicitHostAllowance() {
        val source = BookSource(
            id = "https://webview-contract.example/source.json",
            name = "WebView contract",
            baseUrl = "https://webview-contract.example/",
        )
        val resolved = (LegadoUrlResolver.resolve(
            source.baseUrl,
            """/search,{"webView":true}""",
        ) as EngineResult.Success).value

        val denied = SourceRequestFactory.create(source, resolved)
        val allowed = SourceRequestFactory.create(source, resolved, allowWebView = true)

        assertTrue(denied is EngineResult.Failure)
        assertTrue(allowed is EngineResult.Success)
        assertEquals("https://webview-contract.example/search", (allowed as EngineResult.Success).value.url)
    }

}
