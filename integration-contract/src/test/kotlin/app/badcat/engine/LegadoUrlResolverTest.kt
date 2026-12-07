package app.badcat.engine

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs

class LegadoUrlResolverTest {
    @Test
    fun absoluteSearchUrlIgnoresMalformedLegacySourceBaseUrl() {
        val result = LegadoUrlResolver.resolve(
            "https://www.txtduo.net/##Rosiapng",
            "https://www.txtduo.net/search.html?searchkey=cat",
        )
        val value = assertIs<EngineResult.Success<LegadoResolvedUrl>>(result).value
        assertEquals("https://www.txtduo.net/search.html?searchkey=cat", value.url)
    }


    @Test
    fun resolvesHistoricalDashSearchUrlAgainstValidSourceBaseLikePinnedNetworkUtils() {
        val resolved = assertIs<EngineResult.Success<LegadoResolvedUrl>>(
            LegadoUrlResolver.resolve(
                baseUrl = "http://www.daomubiji.com",
                ruleUrl = "-",
            ),
        ).value

        assertEquals("http://www.daomubiji.com/-", resolved.url)
        assertEquals("GET", resolved.method)
        assertEquals(null, java.net.URI(resolved.url).rawUserInfo)
    }

    @Test
    fun resolvesRelativeUrlAndPageList() {
        val result = LegadoUrlResolver.resolve(
            "https://example.com/books/",
            "search?page=<1,2,3>",
            page = 2,
        )
        val value = assertIs<EngineResult.Success<LegadoResolvedUrl>>(result).value
        assertEquals("https://example.com/books/search?page=2", value.url)
    }

    @Test
    fun usesLastPageValueWhenPageExceedsList() {
        val result = LegadoUrlResolver.resolve("https://example.com/", "search/<a,b>", page = 8)
        val value = assertIs<EngineResult.Success<LegadoResolvedUrl>>(result).value
        assertEquals("https://example.com/search/b", value.url)
    }

    @Test
    fun encodesUnicodeAndSpacesInRawQueryBeforeResolvingUri() {
        val result = LegadoUrlResolver.resolve(
            "https://example.com/",
            "search?q=中文 x&tag=a+b",
        )
        val value = assertIs<EngineResult.Success<LegadoResolvedUrl>>(result).value
        assertEquals(
            "https://example.com/search?q=%E4%B8%AD%E6%96%87%20x&tag=a+b",
            value.url,
        )
    }

    @Test
    fun parsesStaticRequestOptions() {
        val result = LegadoUrlResolver.resolve(
            "https://example.com/",
            "api/search, {\"method\":\"POST\",\"headers\":{\"X-Test\":\"yes\"},\"body\":{\"q\":\"cat\"},\"timeout\":5000,\"followRedirects\":false,\"retry\":2}",
        )
        val value = assertIs<EngineResult.Success<LegadoResolvedUrl>>(result).value
        assertEquals("POST", value.method)
        assertEquals("yes", value.headers["X-Test"])
        assertEquals("{\"q\":\"cat\"}", value.body)
        assertEquals(5000L, value.timeoutMillis)
        assertEquals(false, value.followRedirects)
        assertEquals(2, value.retryCount)
    }

    @Test
    fun fallsBackToPinnedDefaultGsonForLegacyUnquotedOptionNames() {
        // Strict JSON rejects unquoted member names; pinned AnalyzeUrl retries
        // with the default GSON instance, which retains this legacy syntax.
        val result = LegadoUrlResolver.resolve(
            "https://example.com/",
            """search, {method:"POST",body:"q=cat"}""",
        )
        val value = assertIs<EngineResult.Success<LegadoResolvedUrl>>(result).value
        assertEquals("POST", value.method)
        assertEquals("q=cat", value.body)
    }

    @Test
    fun parsesLegacySingleQuotedStaticPostOptionsUsedByPublicBookSources() {
        val result = LegadoUrlResolver.resolve(
            "https://69shuba.cx/",
            "/modules/article/search.php,{'charset':'gbk','body':'searchkey=Douluo&searchtype=all','method':'POST'}",
        )
        val value = assertIs<EngineResult.Success<LegadoResolvedUrl>>(result).value
        assertEquals("https://69shuba.cx/modules/article/search.php", value.url)
        assertEquals("POST", value.method)
        assertEquals("gbk", value.charset)
        assertEquals("searchkey=Douluo&searchtype=all", value.body)
    }

    @Test
    fun preservesBackslashEscapesInsideLegacySingleQuotedOptions() {
        val result = LegadoUrlResolver.resolve(
            "https://example.com/",
            """search, {'method':'POST','body':'pattern=\d+'}""",
        )
        val value = assertIs<EngineResult.Success<LegadoResolvedUrl>>(result).value
        assertEquals("pattern=\\d+", value.body)
    }

    @Test
    fun mapsOnlyPinnedAnalyzeUrlMethodsAndDefaultsUnknownMethodsToGet() {
        val cases = mapOf(
            "GET" to "GET",
            "POST" to "POST",
            "HEAD" to "HEAD",
            "PUT" to "GET",
            "PATCH" to "GET",
            "PROPPATCH" to "GET",
            "REPORT" to "GET",
            "DELETE" to "GET",
        )
        cases.forEach { (configured, expected) ->
            val resolved = assertIs<EngineResult.Success<LegadoResolvedUrl>>(
                LegadoUrlResolver.resolve(
                    "https://example.com/",
                    """search, {"method":"$configured","body":"payload"}""",
                ),
            ).value
            assertEquals(expected, resolved.method, "method=$configured")
            assertEquals("payload", resolved.body)
        }
    }

    @Test
    fun rejectsScriptSyntaxInsteadOfSendingItLiterally() {
        val result = LegadoUrlResolver.resolve("https://example.com/", "{{key}}/search")
        val failure = assertIs<EngineResult.Failure>(result)
        assertEquals(EngineErrorCode.UNSUPPORTED_RULE, failure.code)
    }

    @Test
    fun rejectsBaseAndResolvedUrlsWithUnsafeSchemesOrCredentials() {
        val invalidBases = listOf(
            "file:///tmp/",
            "https://user:password@example.com/",
            "/relative/base/",
        )
        invalidBases.forEach { base ->
            assertIs<EngineResult.Failure>(
                LegadoUrlResolver.resolve(base, "search"),
            )
        }

        val credentialRedirect = LegadoUrlResolver.resolve(
            "https://example.com/",
            "https://user:password@other.example/search",
        )
        assertIs<EngineResult.Failure>(credentialRedirect)
    }

    @Test
    fun ignoringMalformedOptionsDoesNotBypassResolvedUrlSecurityChecks() {
        val failure = assertIs<EngineResult.Failure>(
            LegadoUrlResolver.resolve(
                "https://example.com/",
                "https://user:password@other.example/search, {malformed}",
            ),
        )
        assertEquals(EngineErrorCode.INVALID_SOURCE, failure.code)
    }

    @Test
    fun parsesPinnedDnsIpAndResolveIpAliases() {
        listOf("dnsIp", "resolveIp").forEach { key ->
            val resolved = assertIs<EngineResult.Success<LegadoResolvedUrl>>(
                LegadoUrlResolver.resolve(
                    "https://example.com/",
                    """search, {"$key":" 127.0.0.1, ::1 "}""",
                ),
            ).value
            assertEquals("127.0.0.1, ::1", resolved.dnsIp)
        }
    }

    @Test
    fun keepsExplicitlyUnimplementedAnalyzeUrlTypeAndServerIdFailClosed() {
        listOf(
            """search, {"type":"image"}""",
            """search, {"serverID":123}""",
        ).forEach { rule ->
            val failure = assertIs<EngineResult.Failure>(
                LegadoUrlResolver.resolve("https://example.com/", rule),
            )
            assertEquals(EngineErrorCode.UNSUPPORTED_RULE, failure.code)
        }
    }

    @Test
    fun matchesPinnedTypedUrlOptionCoercionForHeadersBodyTimeoutAndRetry() {
        val resolved = assertIs<EngineResult.Success<LegadoResolvedUrl>>(
            LegadoUrlResolver.resolve(
                "https://example.com/",
                """search, {"method":"POST","headers":{"X-Count":3,"X-Flag":true},"body":{"q":"<cat>","count":3.0},"timeout":"5000","retry":"2"}""",
            ),
        ).value
        assertEquals("POST", resolved.method)
        assertEquals("3", resolved.headers["X-Count"])
        assertEquals("true", resolved.headers["X-Flag"])
        assertEquals("""{"q":"<cat>","count":3.0}""", resolved.body)
        assertEquals(5000L, resolved.timeoutMillis)
        // Pinned IntJsonDeserializer accepts numeric tokens only; a string retry
        // becomes null and UrlOption.getRetry() therefore returns zero.
        assertEquals(0, resolved.retryCount)
    }

    @Test
    fun matchesPinnedGsonHeaderMapCoercionForStringAndObjectForms() {
        val stringHeaders = assertIs<EngineResult.Success<LegadoResolvedUrl>>(
            LegadoUrlResolver.resolve(
                "https://example.com/",
                """search, {"headers":"{\"X-Count\":3.0}"}""",
            ),
        ).value
        val objectHeaders = assertIs<EngineResult.Success<LegadoResolvedUrl>>(
            LegadoUrlResolver.resolve(
                "https://example.com/",
                """search, {"headers":{"X-Count":3.0}}""",
            ),
        ).value

        // Upstream parses a string-valued header object through its custom
        // MapDeserializerDoubleAsIntFix, while an Any?-typed object uses Gson's
        // ObjectTypeAdapter and retains an integral-looking Double.
        assertEquals("3", stringHeaders.headers["X-Count"])
        assertEquals("3.0", objectHeaders.headers["X-Count"])
    }

    @Test
    fun matchesPinnedTimeoutNumberCoercionAndRange() {
        val cases = listOf(
            "5000" to 5000L,
            "\"5000\"" to 5000L,
            "5000.0" to 5000L,
            "0" to null,
            "-1" to null,
            "1.5" to null,
            "\"invalid\"" to null,
            "2147483648" to null,
        )
        cases.forEach { (raw, expected) ->
            val resolved = assertIs<EngineResult.Success<LegadoResolvedUrl>>(
                LegadoUrlResolver.resolve(
                    "https://example.com/",
                    """/search, {"timeout":$raw}""",
                ),
            ).value
            assertEquals(expected, resolved.timeoutMillis, "timeout=$raw")
        }
    }

    @Test
    fun supportsPinnedLegadoEscapeCharsetForSearchQueryEncoding() {
        val resolved = assertIs<EngineResult.Success<LegadoResolvedUrl>>(
            LegadoUrlResolver.resolve(
                "https://example.com/",
                """search?q=中文, {"charset":"escape"}""",
            ),
        ).value
        assertEquals("escape", resolved.charset)
        assertEquals("https://example.com/search?q=%25u4e2d%25u6587", resolved.url)
    }

    @Test
    fun rejectsRetryCountAboveTransportLimitAtResolutionTime() {
        val failure = assertIs<EngineResult.Failure>(
            LegadoUrlResolver.resolve(
                "https://example.com/",
                """search, {"retry":6}""",
            ),
        )
        assertEquals(EngineErrorCode.INVALID_SOURCE, failure.code)
    }

    @Test
    fun matchesPinnedAnalyzeUrlForDbxsnMalformedSearchOptions() {
        // Exact public corpus descriptor: www.dbxsn.com, searchUrl
        // "/plus/search.php?q={{key}}, {\"body\": \"id\"=\"search-form\"}".
        // The key has already been interpolated before AnalyzeUrl resolves the URL.
        val resolved = assertIs<EngineResult.Success<LegadoResolvedUrl>>(
            LegadoUrlResolver.resolve(
                "https://www.dbxsn.com",
                """/plus/search.php?q=cat, {"body": "id"="search-form"}""",
            ),
        ).value
        assertEquals("https://www.dbxsn.com/plus/search.php?q=cat", resolved.url)
        assertEquals("GET", resolved.method)
        assertEquals(null, resolved.body)
    }

    @Test
    fun ignoresMalformedAndTruncatedOptionsLikePinnedAnalyzeUrl() {
        listOf(
            "search, {bad}",
            """search, {"body":""",
        ).forEach { rule ->
            val resolved = assertIs<EngineResult.Success<LegadoResolvedUrl>>(
                LegadoUrlResolver.resolve("https://example.com/", rule),
            ).value
            assertEquals("https://example.com/search", resolved.url)
            assertEquals("GET", resolved.method)
            assertEquals(null, resolved.body)
            assertEquals(emptyMap(), resolved.headers)
        }
    }

    @Test
    fun rejectsIncompleteInterpolationMarkersInsteadOfSendingThemLiterally() {
        listOf(
            "{{key/search",
            "search/{{key",
        ).forEach { rule ->
            val failure = assertIs<EngineResult.Failure>(
                LegadoUrlResolver.resolve("https://example.com/", rule),
            )
            assertEquals(EngineErrorCode.UNSUPPORTED_RULE, failure.code)
        }
    }

    @Test
    fun allowsLiteralClosingBracesInsideStaticPostBodies() {
        val result = LegadoUrlResolver.resolve(
            "https://example.com/",
            """search, {"method":"POST","body":"literal }}"}""",
        )
        val resolved = assertIs<EngineResult.Success<LegadoResolvedUrl>>(result).value
        assertEquals("literal }}", resolved.body)
    }

    @Test
    fun doesNotTreatAnOrdinaryAtJsSubstringAsAnEmbeddedScriptMarker() {
        val result = LegadoUrlResolver.resolve(
            "https://example.com/",
            "/catalog/@js-guide",
        )
        val resolved = assertIs<EngineResult.Success<LegadoResolvedUrl>>(result).value
        assertEquals("https://example.com/catalog/@js-guide", resolved.url)
    }

    @Test
    fun rejectsAtJsSyntaxInsteadOfTreatingItAsAStaticUrl() {
        val result = LegadoUrlResolver.resolve(
            "https://example.com/",
            "@js: 'https://example.com/search?q=' + key",
        )
        val failure = assertIs<EngineResult.Failure>(result)
        assertEquals(EngineErrorCode.UNSUPPORTED_RULE, failure.code)
    }

    @Test
    fun preservesScriptOptionsAndParsesWebViewOptions() {
        val supported = LegadoUrlResolver.resolve(
            "https://example.com/",
            """search, {"js":"return key","bodyJs":"return result"}""",
        )
        val resolved = assertIs<EngineResult.Success<LegadoResolvedUrl>>(supported).value
        assertEquals("return key", resolved.js)
        assertEquals("return result", resolved.bodyJs)

        val webView = assertIs<EngineResult.Success<LegadoResolvedUrl>>(
            LegadoUrlResolver.resolve(
                "https://example.com/",
                """search, {"webView":true,"webJs":"return document.title","webViewDelayTime":1250}""",
            ),
        ).value
        assertEquals(true, webView.webView)
        assertEquals("return document.title", webView.webJs)
        assertEquals(1250L, webView.webViewDelayMillis)

        // Pinned AnalyzeUrl stores webJs but does not enable WebView by itself.
        val webJsOnly = assertIs<EngineResult.Success<LegadoResolvedUrl>>(
            LegadoUrlResolver.resolve(
                "https://example.com/",
                """search, {"webJs":"return document.title"}""",
            ),
        ).value
        assertEquals(false, webJsOnly.webView)
        assertEquals("return document.title", webJsOnly.webJs)
    }
    @Test
    fun parsesUrlAndBodyJavaScriptOptionsForTheGatewayRuntime() {
        val result = LegadoUrlResolver.resolve(
            baseUrl = "https://example.test/",
            ruleUrl = """/search,{"method":"POST","body":"q=cat","js":"return result + '/v2'","bodyJs":"return result.trim()"}""",
        )
        val resolved = assertIs<EngineResult.Success<LegadoResolvedUrl>>(result).value
        assertEquals("POST", resolved.method)
        assertEquals("return result + '/v2'", resolved.js)
        assertEquals("return result.trim()", resolved.bodyJs)
    }

    @Test
    fun encodesUnicodeAndRepeatedHashCharactersInsideSourceUrlFragments() {
        val result = LegadoUrlResolver.resolve(
            "https://example.com/",
            "/search#♤#Qyc",
        )
        val value = assertIs<EngineResult.Success<LegadoResolvedUrl>>(result).value
        assertEquals("https://example.com/search#%E2%99%A4%23Qyc", value.url)
    }
    @Test
    fun defaultsToZeroRetriesButHonorsExplicitRetrySettings() {
        val default = assertIs<EngineResult.Success<LegadoResolvedUrl>>(
            LegadoUrlResolver.resolve("https://example.com/", "/search"),
        ).value
        assertEquals(0, default.retryCount)
        val disabled = assertIs<EngineResult.Success<LegadoResolvedUrl>>(
            LegadoUrlResolver.resolve("https://example.com/", """/search,{"retry":0}"""),
        ).value
        assertEquals(0, disabled.retryCount)
        val enabled = assertIs<EngineResult.Success<LegadoResolvedUrl>>(
            LegadoUrlResolver.resolve("https://example.com/", """/search,{"retry":3}"""),
        ).value
        assertEquals(3, enabled.retryCount)
    }
    @Test
    fun followsPinnedFollowRedirectsBooleanOptionParsing() {
        val cases = listOf(
            "true" to true,
            "false" to false,
            "0" to false,
            "1" to true,
            "0.0" to false,
            "1.0" to true,
            "\" TRUE \"" to true,
            "\" 0 \"" to false,
            "null" to null,
            "0.5" to null,
            "1.5" to null,
            "\"yes\"" to null,
            "[]" to null,
            "{}" to null,
        )
        cases.forEach { (raw, expected) ->
            val resolved = assertIs<EngineResult.Success<LegadoResolvedUrl>>(
                LegadoUrlResolver.resolve(
                    "https://example.com/",
                    """/search, {"followRedirects":$raw}""",
                ),
            ).value
            assertEquals(expected, resolved.followRedirects, "followRedirects=$raw")
        }

        val missing = assertIs<EngineResult.Success<LegadoResolvedUrl>>(
            LegadoUrlResolver.resolve("https://example.com/", "/search"),
        ).value
        assertEquals(null, missing.followRedirects)
    }


    @Test
    fun clampsNegativeWebViewDelayAndRejectsDelayBeyondHostLimit() {
        val negative = assertIs<EngineResult.Success<LegadoResolvedUrl>>(
            LegadoUrlResolver.resolve(
                "https://example.com/",
                """/search, {"webView":true,"webViewDelayTime":-10}""",
            ),
        ).value
        assertEquals(0L, negative.webViewDelayMillis)

        val tooLong = assertIs<EngineResult.Failure>(
            LegadoUrlResolver.resolve(
                "https://example.com/",
                """/search, {"webView":true,"webViewDelayTime":60001}""",
            ),
        )
        assertEquals(EngineErrorCode.INVALID_SOURCE, tooLong.code)
    }

    @Test
    fun followsPinnedWebViewFalseSetAndPreservesEveryOtherPresentValue() {
        val falseValues = listOf("null", "\"\"", "false", "\"false\"")
        falseValues.forEach { raw ->
            val resolved = assertIs<EngineResult.Success<LegadoResolvedUrl>>(
                LegadoUrlResolver.resolve(
                    "https://example.com/",
                    """/search, {"webView":$raw}""",
                ),
            ).value
            assertEquals("https://example.com/search", resolved.url)
            assertEquals(false, resolved.webView, "webView=$raw")
        }

        val trueValues = listOf("0", "\"0\"", "\"true\"", "true", "\"FALSE\"", "\" false \"", "[]", "{}")
        trueValues.forEach { raw ->
            val resolved = assertIs<EngineResult.Success<LegadoResolvedUrl>>(
                LegadoUrlResolver.resolve(
                    "https://example.com/",
                    """/search, {"webView":$raw}""",
                ),
            ).value
            assertEquals(true, resolved.webView, "webView=$raw")
        }
    }

}
