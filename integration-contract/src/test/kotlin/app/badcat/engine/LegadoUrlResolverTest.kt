package app.badcat.engine

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs

class LegadoUrlResolverTest {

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
    fun firstQuestionMarkEncodingIncludesFollowingFragmentAndRestoresItForUrlJs() {
        val resolved = assertIs<EngineResult.Success<LegadoResolvedUrl>>(
            LegadoUrlResolver.resolve(
                "https://example.com/books/",
                "search?q=中文#chapter",
            ),
        ).value

        assertEquals(
            "https://example.com/books/search?q=%E4%B8%AD%E6%96%87%23chapter",
            resolved.url,
        )
        assertEquals(
            "https://example.com/books/search?q=中文#chapter",
            resolved.urlForScript,
        )
    }

    @Test
    fun firstQuestionMarkAfterFragmentIsRestoredAndLeftForRequestStage() {
        val resolved = assertIs<EngineResult.Success<LegadoResolvedUrl>>(
            LegadoUrlResolver.resolve(
                "https://example.com/books/",
                "search#chapter?q=中文",
            ),
        ).value

        assertEquals(
            "https://example.com/books/search#chapter?q=%E4%B8%AD%E6%96%87",
            resolved.url,
        )
        assertEquals(
            "https://example.com/books/search#chapter?q=中文",
            resolved.urlForScript,
        )
    }

    @Test
    fun preservesEmptyQueryMarkerDuringUriResolution() {
        val resolved = assertIs<EngineResult.Success<LegadoResolvedUrl>>(
            LegadoUrlResolver.resolve("https://example.com/books/", "search?"),
        ).value

        assertEquals("https://example.com/books/search?", resolved.url)
        assertEquals("https://example.com/books/search?", resolved.urlForScript)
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
        assertEquals("{\n  \"q\": \"cat\"\n}", value.body)
        assertEquals(5000L, value.timeoutMillis)
        assertEquals(false, value.followRedirects)
        assertEquals(2, value.retryCount)
    }

    @Test
    fun rejectsSingleQuotedUrlOptionsBecausePinnedGsonFallbackIsNotFullyLenient() {
        val value = assertIs<EngineResult.Success<LegadoResolvedUrl>>(
            LegadoUrlResolver.resolve(
                "https://example.com/",
                """search, {'method':'POST','body':'q=cat'}""",
            ),
        ).value

        assertEquals("GET", value.method)
        assertEquals(null, value.body)
    }

    @Test
    fun rejectsLenientOnlyUrlOptionSyntaxThatPinnedGsonDoesNotAccept() {
        val malformedOptions = listOf(
            """search, {"method":"POST" /* comment */}""",
            """search, {method:"POST"}""",
        )

        malformedOptions.forEach { rule ->
            val value = assertIs<EngineResult.Success<LegadoResolvedUrl>>(
                LegadoUrlResolver.resolve("https://example.com/", rule),
            ).value
            assertEquals("GET", value.method, rule)
            assertEquals(null, value.body, rule)
        }
    }

    @Test
    fun retriesUrlOptionParsingWithPinnedLegacyStrictGsonAfterStrictFailure() {
        val value = assertIs<EngineResult.Success<LegadoResolvedUrl>>(
            LegadoUrlResolver.resolve(
                "https://example.com/",
                """search, {"webView":TRUE}""",
            ),
        ).value

        assertEquals(true, value.webView)
    }

    @Test
    fun mapsOnlyPostAndHeadExplicitlyAndFallsBackToGetForOtherMethods() {
        val expected = mapOf(
            "POST" to "POST",
            "HEAD" to "HEAD",
            "GET" to "GET",
            "PUT" to "GET",
            "PATCH" to "GET",
            "PROPPATCH" to "GET",
            "REPORT" to "GET",
            "DELETE" to "GET",
            "OPTIONS" to "GET",
        )
        expected.forEach { (configured, actual) ->
            val raw = "search, {\"method\":\"$configured\"}"
            val result = LegadoUrlResolver.resolve("https://example.com/", raw)
            val value = assertIs<EngineResult.Success<LegadoResolvedUrl>>(result).value
            assertEquals(actual, value.method, "method=$configured")
        }
    }

    @Test
    fun rejectsScriptSyntaxInsteadOfSendingItLiterally() {
        val result = LegadoUrlResolver.resolve("https://example.com/", "{{key}}/search")
        val failure = assertIs<EngineResult.Failure>(result)
        assertEquals(EngineErrorCode.UNSUPPORTED_RULE, failure.code)
    }

    @Test
    fun resolvesUrlReferencesBeforeApplyingTheHttpTransportGate() {
        val credentialed = assertIs<EngineResult.Success<LegadoResolvedUrl>>(
            LegadoUrlResolver.resolve(
                "https://user:password@example.com/base/",
                "../search",
            ),
        ).value
        assertEquals("https://user:password@example.com/search", credentialed.url)
        assertEquals("https://user:password@example.com", credentialed.baseUrl)

        val invalidBaseFallback = assertIs<EngineResult.Success<LegadoResolvedUrl>>(
            LegadoUrlResolver.resolve("/relative/base/", "search"),
        ).value
        assertEquals("search", invalidBaseFallback.url)

        val javascript = assertIs<EngineResult.Success<LegadoResolvedUrl>>(
            LegadoUrlResolver.resolve("https://example.com/", "javascript:alert(1)"),
        ).value
        assertEquals("", javascript.url)
    }

    @Test
    fun resolvesQueryOnlyAndFragmentOnlyReferencesLikeJavaUrl() {
        val base = "https://example.com/books/page.html?old=1"
        val query = assertIs<EngineResult.Success<LegadoResolvedUrl>>(
            LegadoUrlResolver.resolve(base, "?page=2"),
        ).value
        val fragment = assertIs<EngineResult.Success<LegadoResolvedUrl>>(
            LegadoUrlResolver.resolve(base, "#chapter-2"),
        ).value

        assertEquals("https://example.com/books/?page=2", query.url)
        assertEquals("https://example.com/books/page.html?old=1#chapter-2", fragment.url)
    }

    @Test
    fun parsesBinaryTypeOptionAlreadySupportedByTheTransport() {
        val resolved = assertIs<EngineResult.Success<LegadoResolvedUrl>>(
            LegadoUrlResolver.resolve(
                "https://example.com/",
                """search, {"type":"image"}""",
            ),
        ).value
        assertEquals("image", resolved.type)
    }

    @Test
    fun acceptsEscapeCharsetAsRequestParameterEncodingMode() {
        val resolved = assertIs<EngineResult.Success<LegadoResolvedUrl>>(
            LegadoUrlResolver.resolve(
                "https://example.com/",
                """search?q=中, {"charset":"escape"}""",
            ),
        ).value
        assertEquals("escape", resolved.charset)
        assertEquals("https://example.com/search?q=%u4e2d", resolved.url)
        assertEquals("https://example.com/search?q=中", resolved.urlForScript)
    }

    @Test
    fun nonFiniteNumbersInUrlOptionAnyFieldsInvalidateTheWholeOptionsObject() {
        val invalidOptions = listOf(
            """{"method":"POST","timeout":1e309}""",
            """{"method":"POST","followRedirects":1e309}""",
            """{"method":"POST","webView":1e309}""",
            """{"method":"POST","body":{"value":1e309}}""",
            """{"method":"POST","headers":{"X-Value":1e309}}""",
        )
        invalidOptions.forEach { options ->
            val resolved = assertIs<EngineResult.Success<LegadoResolvedUrl>>(
                LegadoUrlResolver.resolve("https://example.com/", "/search, $options"),
            ).value
            assertEquals("GET", resolved.method, options)
            assertEquals(null, resolved.timeoutMillis, options)
            assertEquals(emptyMap(), resolved.headers, options)
        }

        val invalidDuplicateOptions = listOf(
            """{"method":"POST","timeout":1e309,"timeout":5}""",
            """{"method":"POST","body":{"value":1e309},"body":"ok"}""",
            """{"method":"POST","body":{"value":1e309,"value":5}}""",
            """{"method":"POST","headers":{"X-Value":1e309},"headers":"{}"}""",
        )
        invalidDuplicateOptions.forEach { options ->
            val resolved = assertIs<EngineResult.Success<LegadoResolvedUrl>>(
                LegadoUrlResolver.resolve("https://example.com/", "/search, $options"),
            ).value
            assertEquals("GET", resolved.method, options)
        }

        // JSON-string headers use the separate MapDeserializerDoubleAsIntFix
        // path, which preserves its non-finite numeric coercion behavior.
        val encodedHeaders = assertIs<EngineResult.Success<LegadoResolvedUrl>>(
            LegadoUrlResolver.resolve(
                "https://example.com/",
                """search, {"headers":"{\"X-Value\":1e309}"}""",
            ),
        ).value
        assertEquals("Infinity", encodedHeaders.headers["X-Value"])
    }

    @Test
    fun longOptionFieldsMatchPinnedGsonNextLongCoercion() {
        val overflowBoundary = assertIs<EngineResult.Success<LegadoResolvedUrl>>(
            LegadoUrlResolver.resolve(
                "https://example.com/",
                """/search, {"serverID":9223372036854775808,"webViewDelayTime":"7.0"}""",
            ),
        ).value
        assertEquals(Long.MAX_VALUE, overflowBoundary.serverId)
        assertEquals(7L, overflowBoundary.webViewDelayTimeMillis)

        val invalidFraction = assertIs<EngineResult.Success<LegadoResolvedUrl>>(
            LegadoUrlResolver.resolve(
                "https://example.com/",
                """/search, {"method":"POST","serverID":1.5}""",
            ),
        ).value
        assertEquals("GET", invalidFraction.method)
        assertEquals(null, invalidFraction.serverId)
    }

    @Test
    fun retryCountMatchesPinnedUpstreamIntegerAndTransportClampSemantics() {
        val cases = listOf(
            """{"retry":6}""" to 6,
            """{"retry":-2}""" to -2,
            """{"retry":null}""" to 0,
            """{"retry":"3"}""" to 3,
            """{"retry":"3.0"}""" to 3,
            """{"retry":3.0}""" to 3,
        )
        cases.forEach { (options, expected) ->
            val resolved = assertIs<EngineResult.Success<LegadoResolvedUrl>>(
                LegadoUrlResolver.resolve("https://example.com/", "/search, $options"),
            ).value
            assertEquals(expected, resolved.retryCount, options)
        }
    }

    @Test
    fun invalidIntegerRetryFieldsDiscardTheWholeOptionsObjectLikeGson() {
        val invalidOptions = listOf(
            """{"method":"POST","retry":1.5}""",
            """{"method":"POST","retry":2147483648}""",
            """{"method":"POST","retry":true}""",
            """{"method":"POST","retry":[]}""",
            """{"method":"POST","retry":1.5,"retry":2}""",
        )
        invalidOptions.forEach { options ->
            val resolved = assertIs<EngineResult.Success<LegadoResolvedUrl>>(
                LegadoUrlResolver.resolve("https://example.com/", "/search, $options"),
            ).value
            assertEquals("GET", resolved.method, options)
            assertEquals(0, resolved.retryCount, options)
        }
    }

    @Test
    fun urlOptionStringDeserializerCoercesPrimitivesAndJsonContainers() {
        val resolved = assertIs<EngineResult.Success<LegadoResolvedUrl>>(
            LegadoUrlResolver.resolve(
                "https://example.com/",
                """search, {"type":true,"js":{"x":1},"bodyJs":[1,2],"dnsIp":false}""",
            ),
        ).value
        assertEquals("true", resolved.type)
        assertEquals("""{"x":1}""", resolved.js)
        assertEquals("[1,2]", resolved.bodyJs)
        assertEquals("false", resolved.dnsIp)
    }

    @Test
    fun directHeaderObjectsAndJsonStringHeadersKeepDistinctUpstreamNumberCoercion() {
        val direct = assertIs<EngineResult.Success<LegadoResolvedUrl>>(
            LegadoUrlResolver.resolve(
                "https://example.com/",
                """search, {"headers":{"X-Decimal":3.0,"X-Integer":3}}""",
            ),
        ).value
        val encoded = assertIs<EngineResult.Success<LegadoResolvedUrl>>(
            LegadoUrlResolver.resolve(
                "https://example.com/",
                """search, {"headers":"{\"X-Decimal\":3.0,\"X-Integer\":3}"}""",
            ),
        ).value

        assertEquals("3.0", direct.headers["X-Decimal"])
        assertEquals("3", direct.headers["X-Integer"])
        assertEquals("3", encoded.headers["X-Decimal"])
        assertEquals("3", encoded.headers["X-Integer"])
    }

    @Test
    fun stringHeaderMapsUseUpstreamLegacyStrictGsonParsing() {
        val valid = assertIs<EngineResult.Success<LegadoResolvedUrl>>(
            LegadoUrlResolver.resolve(
                "https://example.com/",
                """search, {"headers":"{\"X-Test\":\"valid\"}"}""",
            ),
        ).value
        assertEquals("valid", valid.headers["X-Test"])

        val invalidHeaderJson = listOf(
            """search, {"headers":"{'X-Test':'single-quoted'}"}""",
            """search, {"headers":"{/* comment */ \"X-Test\":\"comment\"}"}""",
            """search, {"headers":"{X-Test:\"unquoted\"}"}""",
        )
        invalidHeaderJson.forEach { rule ->
            val resolved = assertIs<EngineResult.Success<LegadoResolvedUrl>>(
                LegadoUrlResolver.resolve("https://example.com/", rule),
            ).value
            assertEquals(emptyMap(), resolved.headers, rule)
        }
    }

    @Test
    fun ignoresMalformedOptionsAndMalformedHeaderOptionsLikeUpstream() {
        val malformedOptions = assertIs<EngineResult.Success<LegadoResolvedUrl>>(
            LegadoUrlResolver.resolve("https://example.com/", "search, {bad}"),
        ).value
        val malformedHeaders = assertIs<EngineResult.Success<LegadoResolvedUrl>>(
            LegadoUrlResolver.resolve(
                "https://example.com/",
                """search, {"headers":"not-json"}""",
            ),
        ).value
        val unsupportedHeaderRoot = assertIs<EngineResult.Success<LegadoResolvedUrl>>(
            LegadoUrlResolver.resolve(
                "https://example.com/",
                """search, {"headers":[]}""",
            ),
        ).value

        assertEquals("https://example.com/search", malformedOptions.url)
        assertEquals("GET", malformedOptions.method)
        assertEquals(emptyMap(), malformedOptions.headers)
        assertEquals(emptyMap(), malformedHeaders.headers)
        assertEquals(emptyMap(), unsupportedHeaderRoot.headers)
    }

    @Test
    fun leavesIncompleteInterpolationMarkersLiteralLikePinnedAnalyzeUrl() {
        listOf(
            "{{key/search" to "https://example.com/{{key/search",
            "search/{{key" to "https://example.com/search/{{key",
        ).forEach { (rule, expectedUrl) ->
            val resolved = assertIs<EngineResult.Success<LegadoResolvedUrl>>(
                LegadoUrlResolver.resolve("https://example.com/", rule),
            ).value
            assertEquals(expectedUrl, resolved.url)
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
    fun preservesSupportedScriptOptionsIncludingWebView() {
        val supported = LegadoUrlResolver.resolve(
            "https://example.com/",
            """search, {"js":"return key","bodyJs":"return result","webJs":"return result","webView":true}""",
        )
        val resolved = assertIs<EngineResult.Success<LegadoResolvedUrl>>(supported).value
        assertEquals("return key", resolved.js)
        assertEquals("return result", resolved.bodyJs)
        assertEquals("return result", resolved.webJs)
        assertEquals(true, resolved.webView)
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
    fun preservesUnicodeAndRepeatedHashCharactersInsideSourceUrlFragmentsLikeUpstream() {
        val result = LegadoUrlResolver.resolve(
            "https://example.com/",
            "/search#♤#Qyc",
        )
        val value = assertIs<EngineResult.Success<LegadoResolvedUrl>>(result).value
        assertEquals("https://example.com/search#♤#Qyc", value.url)
    }
    @Test
    fun preservesOriginAndServerIdAsMetadataWithoutTurningThemIntoRequestHeaders() {
        val result = LegadoUrlResolver.resolve(
            "https://example.com/",
            """search, {"origin":"https://origin.example/book/7","serverID":42}""",
        )
        val resolved = assertIs<EngineResult.Success<LegadoResolvedUrl>>(result).value
        assertEquals("https://example.com/search", resolved.url)
        assertEquals("https://origin.example/book/7", resolved.origin)
        assertEquals(42L, resolved.serverId)
        assertEquals(emptyMap(), resolved.headers)
    }

    @Test
    fun ignoresInvalidUrlOptionObjectWhenGsonCannotDeserializeIt() {
        val result = LegadoUrlResolver.resolve(
            "https://example.com/",
            """search, {"serverID":"not-a-number"}""",
        )
        val resolved = assertIs<EngineResult.Success<LegadoResolvedUrl>>(result).value
        assertEquals(null, resolved.serverId)
    }

    @Test
    fun defaultsToZeroRetriesAndHonorsExplicitRetryCount() {
        val default = assertIs<EngineResult.Success<LegadoResolvedUrl>>(
            LegadoUrlResolver.resolve("https://example.com/", "/search"),
        ).value
        assertEquals(0, default.retryCount)
        val disabled = assertIs<EngineResult.Success<LegadoResolvedUrl>>(
            LegadoUrlResolver.resolve("https://example.com/", """/search,{"retry":0}"""),
        ).value
        assertEquals(0, disabled.retryCount)
    }
    @Test
    fun preservesAndNormalizesWebViewDelayTimeMetadata() {
        val positive = assertIs<EngineResult.Success<LegadoResolvedUrl>>(
            LegadoUrlResolver.resolve(
                "https://example.com/",
                """/search, {"webView":true,"webViewDelayTime":1500}""",
            ),
        ).value
        assertEquals(1500L, positive.webViewDelayTimeMillis)

        val numericString = assertIs<EngineResult.Success<LegadoResolvedUrl>>(
            LegadoUrlResolver.resolve(
                "https://example.com/",
                """/search, {"webViewDelayTime":"2500"}""",
            ),
        ).value
        assertEquals(2500L, numericString.webViewDelayTimeMillis)

        val negative = assertIs<EngineResult.Success<LegadoResolvedUrl>>(
            LegadoUrlResolver.resolve(
                "https://example.com/",
                """/search, {"webViewDelayTime":-10}""",
            ),
        ).value
        assertEquals(0L, negative.webViewDelayTimeMillis)
    }

    @Test
    fun webViewUsesPinnedUpstreamTruthinessAndPreservesWebJs() {
        val disabled = listOf(
            """{"webView":null}""",
            """{"webView":false}""",
            """{"webView":""}""",
            """{"webView":"false"}""",
        )
        disabled.forEach { options ->
            val resolved = assertIs<EngineResult.Success<LegadoResolvedUrl>>(
                LegadoUrlResolver.resolve("https://example.com/", "/search, $options"),
            ).value
            assertEquals(false, resolved.webView)
        }

        val enabled = listOf(
            """{"webView":true}""",
            """{"webView":0}""",
            """{"webView":"0"}""",
            """{"webView":"False"}""",
            """{"webView":"no"}""",
        )
        enabled.forEach { options ->
            val resolved = assertIs<EngineResult.Success<LegadoResolvedUrl>>(
                LegadoUrlResolver.resolve("https://example.com/", "/search, $options"),
            ).value
            assertEquals(true, resolved.webView)
        }
        val webJs = assertIs<EngineResult.Success<LegadoResolvedUrl>>(
            LegadoUrlResolver.resolve("https://example.com/", """/search, {"webJs":"return result"}"""),
        ).value
        assertEquals("return result", webJs.webJs)
    }

    @Test
    fun blankAndConfiguredDnsTypeAndWebJsOptionsArePreservedLikeUpstream() {
        val absent = listOf(
            """{"dnsIp":null}""",
            """{"dnsIp":""}""",
            """{"resolveIp":null}""",
            """{"resolveIp":" "}""",
            """{"type":null}""",
            """{"type":""}""",
            """{"webJs":null}""",
            """{"webJs":" "}""",
        )
        absent.forEach { options ->
            assertIs<EngineResult.Success<LegadoResolvedUrl>>(
                LegadoUrlResolver.resolve("https://example.com/", "/search, $options"),
            )
        }

        val dns = assertIs<EngineResult.Success<LegadoResolvedUrl>>(
            LegadoUrlResolver.resolve("https://example.com/", """/search, {"dnsIp":"127.0.0.1"}"""),
        ).value
        val alias = assertIs<EngineResult.Success<LegadoResolvedUrl>>(
            LegadoUrlResolver.resolve("https://example.com/", """/search, {"resolveIp":"127.0.0.1"}"""),
        ).value
        val type = assertIs<EngineResult.Success<LegadoResolvedUrl>>(
            LegadoUrlResolver.resolve("https://example.com/", """/search, {"type":"image"}"""),
        ).value
        val webJs = assertIs<EngineResult.Success<LegadoResolvedUrl>>(
            LegadoUrlResolver.resolve("https://example.com/", """/search, {"webJs":"return result"}"""),
        ).value
        assertEquals("127.0.0.1", dns.dnsIp)
        assertEquals("127.0.0.1", alias.dnsIp)
        assertEquals("image", type.type)
        assertEquals("return result", webJs.webJs)
    }

    @Test
    fun timeoutMatchesPinnedUpstreamNumericAndStringParsing() {
        val accepted = listOf(
            """{"timeout":5000}""" to 5000L,
            """{"timeout":5000.0}""" to 5000L,
            """{"timeout":" 5000 "}""" to 5000L,
        )
        accepted.forEach { (options, expected) ->
            val resolved = assertIs<EngineResult.Success<LegadoResolvedUrl>>(
                LegadoUrlResolver.resolve("https://example.com/", "/search, $options"),
            ).value
            assertEquals(expected, resolved.timeoutMillis)
        }

        val ignored = listOf(
            """{"timeout":0}""",
            """{"timeout":-1}""",
            """{"timeout":1.5}""",
            """{"timeout":"invalid"}""",
            """{"timeout":2147483648}""",
            """{"timeout":null}""",
        )
        ignored.forEach { options ->
            val resolved = assertIs<EngineResult.Success<LegadoResolvedUrl>>(
                LegadoUrlResolver.resolve("https://example.com/", "/search, $options"),
            ).value
            assertEquals(null, resolved.timeoutMillis, options)
        }
    }

    @Test
    fun followRedirectsUsesPinnedNullableBooleanParsing() {
        val cases = listOf(
            """{"followRedirects":true}""" to true,
            """{"followRedirects":1}""" to true,
            """{"followRedirects":"1"}""" to true,
            """{"followRedirects":false}""" to false,
            """{"followRedirects":0}""" to false,
            """{"followRedirects":"false"}""" to false,
        )
        cases.forEach { (options, expected) ->
            val resolved = assertIs<EngineResult.Success<LegadoResolvedUrl>>(
                LegadoUrlResolver.resolve("https://example.com/", "/search, $options"),
            ).value
            assertEquals(expected, resolved.followRedirects)
        }

        listOf(
            """{"followRedirects":null}""",
            """{"followRedirects":2}""",
            """{"followRedirects":"yes"}""",
        ).forEach { options ->
            val resolved = assertIs<EngineResult.Success<LegadoResolvedUrl>>(
                LegadoUrlResolver.resolve("https://example.com/", "/search, $options"),
            ).value
            assertEquals(null, resolved.followRedirects, options)
        }
    }

    @Test
    fun gsonDeserializedStringFieldsPreserveEmptyAndWhitespaceValues() {
        val resolved = assertIs<EngineResult.Success<LegadoResolvedUrl>>(
            LegadoUrlResolver.resolve(
                "https://example.com/",
                """/search, {"charset":"","origin":" ","js":"","bodyJs":""}""",
            ),
        ).value
        assertEquals("", resolved.charset)
        assertEquals(" ", resolved.origin)
        assertEquals("", resolved.js)
        assertEquals("", resolved.bodyJs)

        val unusedInvalidCharset = assertIs<EngineResult.Success<LegadoResolvedUrl>>(
            LegadoUrlResolver.resolve(
                "https://example.com/",
                """/search, {"charset":"not-a-real-charset"}""",
            ),
        ).value
        assertEquals("not-a-real-charset", unusedInvalidCharset.charset)

        val queryCharsetIsDeferredUntilRequestEncoding = assertIs<EngineResult.Success<LegadoResolvedUrl>>(
            LegadoUrlResolver.resolve(
                "https://example.com/",
                """/search?q=value, {"charset":"not-a-real-charset"}""",
            ),
        ).value
        assertEquals("https://example.com/search?q=value", queryCharsetIsDeferredUntilRequestEncoding.urlForScript)
    }

    @Test
    fun stripsBaseUrlOptionsBeforeResolvingRuleUrlWithoutApplyingThemAsRequestOptions() {
        val resolved = assertIs<EngineResult.Success<LegadoResolvedUrl>>(
            LegadoUrlResolver.resolve(
                "https://example.com/catalog/, {\"method\":\"POST\",\"headers\":{\"X-Base\":\"ignored\"}}",
                "search",
            ),
        ).value
        assertEquals("https://example.com/catalog/search", resolved.url)
        assertEquals("GET", resolved.method)
        assertEquals(emptyMap(), resolved.headers)
    }

    @Test
    fun stripsBaseUrlOptionsAtTheFirstCommaFollowedByAnObject() {
        val resolved = assertIs<EngineResult.Success<LegadoResolvedUrl>>(
            LegadoUrlResolver.resolve(
                "https://example.com/catalog/   , {\"ignored\":true},tail",
                "search",
            ),
        ).value
        assertEquals("https://example.com/catalog/search", resolved.url)
    }

    @Test
    fun urlOptionHeadersStringifyNullAndPrimitiveValuesLikeUpstream() {
        val resolved = assertIs<EngineResult.Success<LegadoResolvedUrl>>(
            LegadoUrlResolver.resolve(
                "https://example.com/",
                """/search, {"headers":{"X-Text":"plain","X-Number":42,"X-Flag":true,"X-Null":null}}""",
            ),
        ).value
        assertEquals("plain", resolved.headers["X-Text"])
        assertEquals("42", resolved.headers["X-Number"])
        assertEquals("true", resolved.headers["X-Flag"])
        assertEquals("null", resolved.headers["X-Null"])
    }

    @Test
    fun retainsRawQueryForUrlOptionJsWhileKeepingTransportUrlEncoded() {
        val resolved = assertIs<EngineResult.Success<LegadoResolvedUrl>>(
            LegadoUrlResolver.resolve(
                "https://example.com/",
                """/search?q=中文 x, {"charset":"GBK","js":"url"}""",
            ),
        ).value
        assertEquals("https://example.com/search?q=%D6%D0%CE%C4%20x", resolved.url)
        assertEquals("https://example.com/search?q=中文 x", resolved.urlForScript)
    }

    @Test
    fun jsonDeserializedBlankBodyIsPreservedWhileBlankHeaderStringIsIgnored() {
        val resolved = assertIs<EngineResult.Success<LegadoResolvedUrl>>(
            LegadoUrlResolver.resolve(
                "https://example.com/",
                """/search, {"method":"POST","body":"   ","headers":" "}""",
            ),
        ).value
        assertEquals("   ", resolved.body)
        assertEquals(emptyMap(), resolved.headers)
    }

    @Test
    fun nonblankTypeSelectsRawBytePathAndIgnoresWebViewBodyJsAndWebJs() {
        val resolved = assertIs<EngineResult.Success<LegadoResolvedUrl>>(
            LegadoUrlResolver.resolve(
                "https://example.com/",
                """/binary, {"type":"image","webView":true,"webJs":"ignored","bodyJs":"ignored","charset":"escape"}""",
            ),
        ).value
        assertEquals("image", resolved.type)
        assertEquals("ignored", resolved.bodyJs)
        assertEquals("escape", resolved.charset)
    }

    @Test
    fun whitespaceTypeStillSelectsTheRawBytePathLikeGsonFieldDeserialization() {
        val resolved = assertIs<EngineResult.Success<LegadoResolvedUrl>>(
            LegadoUrlResolver.resolve(
                "https://example.com/",
                """/binary, {"type":"   "}""",
            ),
        ).value
        assertEquals("   ", resolved.type)
    }

    @Test
    fun preservesBase64DataUriAndDefersTypeGateToTransport() {
        val dataUri = "data:image/png;base64,AAECAw=="
        val resolved = assertIs<EngineResult.Success<LegadoResolvedUrl>>(
            LegadoUrlResolver.resolve(
                "",
                """$dataUri, {"type":"image"}""",
            ),
        ).value
        assertEquals(dataUri, resolved.url)
        assertEquals(dataUri, resolved.urlForScript)
        assertEquals("image", resolved.type)

        val withoutType = assertIs<EngineResult.Success<LegadoResolvedUrl>>(
            LegadoUrlResolver.resolve("https://example.com/", dataUri),
        ).value
        assertEquals(dataUri, withoutType.url)
        assertEquals(null, withoutType.type)
    }


    @Test
    fun resolvesDnsIpAliasAndPreservesWhitespaceFromGsonFieldDeserialization() {
        val dnsIp = assertIs<EngineResult.Success<LegadoResolvedUrl>>(
            LegadoUrlResolver.resolve(
                "https://example.com/",
                """/search, {"dnsIp":" 1.1.1.1, [2001:db8::1] "}""",
            ),
        ).value
        val alias = assertIs<EngineResult.Success<LegadoResolvedUrl>>(
            LegadoUrlResolver.resolve(
                "https://example.com/",
                """/search, {"resolveIp":"8.8.8.8"}""",
            ),
        ).value
        val blank = assertIs<EngineResult.Success<LegadoResolvedUrl>>(
            LegadoUrlResolver.resolve(
                "https://example.com/",
                """/search, {"dnsIp":"  "}""",
            ),
        ).value

        assertEquals(" 1.1.1.1, [2001:db8::1] ", dnsIp.dnsIp)
        assertEquals("8.8.8.8", alias.dnsIp)
        assertEquals("  ", blank.dnsIp)
    }

    @Test
    fun dnsIpAlternateNameUsesLastJsonOccurrenceLikeGsonSerializedName() {
        val dnsIpThenAlias = assertIs<EngineResult.Success<LegadoResolvedUrl>>(
            LegadoUrlResolver.resolve(
                "https://example.com/",
                """/search, {"dnsIp":"1.1.1.1","resolveIp":"8.8.8.8"}""",
            ),
        ).value
        val aliasThenDnsIp = assertIs<EngineResult.Success<LegadoResolvedUrl>>(
            LegadoUrlResolver.resolve(
                "https://example.com/",
                """/search, {"resolveIp":"8.8.8.8","dnsIp":"1.1.1.1"}""",
            ),
        ).value
        val interleavedDuplicate = assertIs<EngineResult.Success<LegadoResolvedUrl>>(
            LegadoUrlResolver.resolve(
                "https://example.com/",
                """/search, {"dnsIp":"1.1.1.1","resolveIp":"8.8.8.8","dnsIp":"9.9.9.9"}""",
            ),
        ).value
        val reverseInterleavedDuplicate = assertIs<EngineResult.Success<LegadoResolvedUrl>>(
            LegadoUrlResolver.resolve(
                "https://example.com/",
                """/search, {"resolveIp":"8.8.8.8","dnsIp":"1.1.1.1","resolveIp":"9.9.9.9"}""",
            ),
        ).value
        val finalNullAlias = assertIs<EngineResult.Success<LegadoResolvedUrl>>(
            LegadoUrlResolver.resolve(
                "https://example.com/",
                """/search, {"dnsIp":"1.1.1.1","resolveIp":null}""",
            ),
        ).value
        val nestedAliasIgnored = assertIs<EngineResult.Success<LegadoResolvedUrl>>(
            LegadoUrlResolver.resolve(
                "https://example.com/",
                """/search, {"nested":{"dnsIp":"1.1.1.1"},"resolveIp":"8.8.8.8"}""",
            ),
        ).value

        assertEquals("8.8.8.8", dnsIpThenAlias.dnsIp)
        assertEquals("1.1.1.1", aliasThenDnsIp.dnsIp)
        assertEquals("9.9.9.9", interleavedDuplicate.dnsIp)
        assertEquals("9.9.9.9", reverseInterleavedDuplicate.dnsIp)
        assertEquals(null, finalNullAlias.dnsIp)
        assertEquals("8.8.8.8", nestedAliasIgnored.dnsIp)
    }

    @Test
    fun optionHeadersStringifyNestedValuesLikeAnalyzeUrlInit() {
        val result = LegadoUrlResolver.resolve(
            "https://example.com/",
            """search, {"headers":{"X-Object":{"token":"abc","enabled":true},"X-Array":[1,"two"],"X-Null":null,"X-Number":7,"X-Boolean":false}}""",
        )
        val resolved = assertIs<EngineResult.Success<LegadoResolvedUrl>>(result).value
        assertEquals("{token=abc, enabled=true}", resolved.headers["X-Object"])
        assertEquals("[1, two]", resolved.headers["X-Array"])
        assertEquals("null", resolved.headers["X-Null"])
        assertEquals("7", resolved.headers["X-Number"])
        assertEquals("false", resolved.headers["X-Boolean"])
    }

    @Test
    fun jsonObjectBodyMatchesPinnedGsonAnyDeserializationAndSerialization() {
        val resolved = assertIs<EngineResult.Success<LegadoResolvedUrl>>(
            LegadoUrlResolver.resolve(
                "https://example.com/",
                """search, {"method":"POST","body":{"amount":1.00,"large":1e3,"markup":"<tag>","omitted":null}}""",
            ),
        ).value
        assertEquals(
            "{\n  \"amount\": 1.0,\n  \"large\": 1000.0,\n  \"markup\": \"<tag>\"\n}",
            resolved.body,
        )
    }

    @Test
    fun bodyStringIsPreservedWithoutParsingAsJson() {
        val resolved = assertIs<EngineResult.Success<LegadoResolvedUrl>>(
            LegadoUrlResolver.resolve(
                "https://example.com/",
                """search, {"method":"POST","body":"{\"amount\":1.00}"}""",
            ),
        ).value
        assertEquals("""{"amount":1.00}""", resolved.body)
    }

    @Test
    fun stringFieldsUseGsonStringDeserializerForPrimitiveObjectAndArrayValues() {
        val resolved = assertIs<EngineResult.Success<LegadoResolvedUrl>>(
            LegadoUrlResolver.resolve(
                "https://example.com/",
                """search, {"origin":{"region":"us"},"js":["return","url"],"charset":true}""",
            ),
        ).value

        assertEquals("""{"region":"us"}""", resolved.origin)
        assertEquals("""["return","url"]""", resolved.js)
        assertEquals("true", resolved.charset)
    }

    @Test
    fun longTypedOptionsRequireAnExactInRangeIntegerLikeGson() {
        val accepted = assertIs<EngineResult.Success<LegadoResolvedUrl>>(
            LegadoUrlResolver.resolve(
                "https://example.com/",
                """/search, {"serverID":42.0}""",
            ),
        ).value
        assertEquals(42L, accepted.serverId)

        listOf(
            """{"method":"POST","serverID":42.5}""",
            """{"method":"POST","serverID":"42.5"}""",
            """{"method":"POST","webViewDelayTime":1.5}""",
        ).forEach { options ->
            val resolved = assertIs<EngineResult.Success<LegadoResolvedUrl>>(
                LegadoUrlResolver.resolve("https://example.com/", "/search, $options"),
            ).value
            assertEquals("GET", resolved.method, options)
            assertEquals(null, resolved.serverId, options)
        }

        val overflow = assertIs<EngineResult.Success<LegadoResolvedUrl>>(
            LegadoUrlResolver.resolve(
                "https://example.com/",
                """/search, {"method":"POST","serverID":9223372036854775808}""",
            ),
        ).value
        assertEquals("POST", overflow.method)
        assertEquals(Long.MAX_VALUE, overflow.serverId)
    }

    @Test
    fun invalidLongTypedOptionIgnoresTheWholeUrlOptionObjectLikeGson() {
        listOf(
            """{"method":"POST","serverID":"not-a-number"}""",
            """{"method":"POST","webViewDelayTime":{}}""",
        ).forEach { options ->
            val resolved = assertIs<EngineResult.Success<LegadoResolvedUrl>>(
                LegadoUrlResolver.resolve("https://example.com/", "/search, $options"),
            ).value
            assertEquals("GET", resolved.method, options)
            assertEquals(null, resolved.serverId, options)
        }
    }

    @Test
    fun pageTokenUsesPinnedUpstreamLazyAngleBracketMatching() {
        val resolved = assertIs<EngineResult.Success<LegadoResolvedUrl>>(
            LegadoUrlResolver.resolve(
                "https://example.com/",
                "search?page=<a<b,c>",
                page = 1,
            ),
        ).value

        assertEquals("https://example.com/search?page=a%3Cb", resolved.url)
    }

    @Test
    fun pageTokenTrimsOnlyAsciiCharactersLikePinnedUpstream() {
        val nonBreakingSpace = assertIs<EngineResult.Success<LegadoResolvedUrl>>(
            LegadoUrlResolver.resolve(
                "https://example.com/",
                "search/<a, b>",
                page = 2,
            ),
        ).value

        assertEquals("https://example.com/search/ b", nonBreakingSpace.url)
    }


    @Test
    fun resolvedBaseUrlAndConstructorLoginHeaderBaseRemainDistinct() {
        val resolved = assertIs<EngineResult.Success<LegadoResolvedUrl>>(
            LegadoUrlResolver.resolve(
                baseUrl = """https://reader.example/source/, {"headers":{"X-Base":"1"}}""",
                ruleUrl = "https://cdn.other.test/book",
            ),
        ).value

        // AnalyzeUrl updates baseUrl while resolving urlNoOption, but its
        // constructor-time login-header decision still uses the original source base.
        assertEquals("https://cdn.other.test", resolved.baseUrl)
        assertEquals("https://reader.example/source/", resolved.loginHeaderBaseUrl)
    }

    @Test
    fun nonHttpAnalyzeUrlRetainsTheBaseUrlAfterStrippingBaseOptions() {
        val result = LegadoUrlResolver.resolve(
            baseUrl = """https://reader.example/, {"headers":{"X-Base":"1"}}""",
            ruleUrl = "data:text/plain;base64,QQ==",
        )
        val resolved = assertIs<EngineResult.Success<LegadoResolvedUrl>>(result).value
        assertEquals("https://reader.example/", resolved.loginHeaderBaseUrl)
        assertEquals("https://reader.example/", resolved.baseUrl)
    }

    @Test
    fun blankRuleUrlResolvesToTheConfiguredBaseUrl() {
        val result = LegadoUrlResolver.resolve(
            baseUrl = "https://reader.example/catalog/",
            ruleUrl = "",
        )
        assertEquals(
            "https://reader.example/catalog/",
            assertIs<EngineResult.Success<LegadoResolvedUrl>>(result).value.url,
        )
    }

}
