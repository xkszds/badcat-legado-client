package app.badcat.client.runtime

import app.badcat.engine.BookSource
import app.badcat.engine.EngineResult
import app.badcat.engine.EngineErrorCode
import app.badcat.engine.LegadoSourceElement
import app.badcat.engine.LegadoRuleElementValue
import app.badcat.engine.LegadoSourceRuleMode
import app.badcat.engine.SourceAnalyzeRuleContext
import app.badcat.engine.SourceDocument
import app.badcat.engine.SourceHttpRequest
import app.badcat.engine.SourceHttpResponse
import app.badcat.engine.SourceScriptRuntime
import app.badcat.engine.SourceWebViewClient
import app.badcat.engine.SourceWebViewRequest
import kotlinx.coroutines.runBlocking
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue

class AndroidLegadoAnalyzeRuleStageHostTest {
    @Test
    fun jsonPathStageConsumesPreviousStructuredJsonStageResult() = runBlocking {
        val source = BookSource("source-A", "Source A", "https://reader.example/")
        val host = AndroidLegadoAnalyzeRuleStageHost(
            source = source,
            request = SourceHttpRequest(source.id, source.baseUrl),
            document = SourceDocument(
                source.baseUrl,
                """{"data":{"items":[{"name":"original","names":["original"]}]},"fallback":{"items":[{"name":"wrong","names":["wrong"]}]}}""",
                "application/json",
            ),
            ruleContext = SourceAnalyzeRuleContext(),
            scriptRuntime = object : SourceScriptRuntime {
                override suspend fun evaluate(source: BookSource, script: String, bindings: Map<String, String>) =
                    EngineResult.Success("")
                override suspend fun evaluateAnalyzeRule(
                    source: BookSource,
                    script: String,
                    bindings: Map<String, String>,
                    context: SourceAnalyzeRuleContext,
                ) = EngineResult.Success("")
            },
            webJsExecutor = AndroidWebJsAnalyzeRuleStageExecutor(object : SourceWebViewClient {
                override suspend fun execute(request: SourceWebViewRequest): EngineResult<SourceHttpResponse> =
                    error("WebView is not used by JSONPath stages")
            }),
        )

        val first = host.evaluate(LegadoSourceRuleMode.JSON, "$.data.items[*]", null)
        assertIs<EngineResult.Success<*>>(first)
        val firstValues = (first as EngineResult.Success<*>).value as List<*>
        val previousObject = firstValues.single()
        val second = host.evaluate(LegadoSourceRuleMode.JSON, "$.names[*]", previousObject)

        assertIs<EngineResult.Success<*>>(second)
        assertEquals("original", ((second as EngineResult.Success<*>).value as List<*>).single())
    }

    @Test
    fun xpathStageChainsAgainstPreviousNativeNodesInsteadOfOriginalDocument() = runBlocking {
        val source = BookSource("source-A", "Source A", "https://reader.example/")
        val html = """<main><section class="result"><article><a href="/book/1">First</a></article></section><section class="result"><article><a href="/book/2">Second</a></article></section></main>"""
        val host = AndroidLegadoAnalyzeRuleStageHost(
            source = source,
            request = SourceHttpRequest(source.id, source.baseUrl),
            document = SourceDocument(source.baseUrl, html, "text/html"),
            ruleContext = SourceAnalyzeRuleContext(),
            scriptRuntime = object : SourceScriptRuntime {
                override suspend fun evaluate(source: BookSource, script: String, bindings: Map<String, String>) =
                    EngineResult.Success("")
                override suspend fun evaluateAnalyzeRule(
                    source: BookSource,
                    script: String,
                    bindings: Map<String, String>,
                    context: SourceAnalyzeRuleContext,
                ) = EngineResult.Success("")
            },
            webJsExecutor = AndroidWebJsAnalyzeRuleStageExecutor(object : SourceWebViewClient {
                override suspend fun execute(request: SourceWebViewRequest): EngineResult<SourceHttpResponse> =
                    error("WebView is not used by XPath stages")
            }),
        )

        val first = host.evaluate(LegadoSourceRuleMode.XPATH, "//section[@class='result']", null)
        assertIs<EngineResult.Success<*>>(first)
        val selected = (first as EngineResult.Success<*>).value as List<*>
        assertEquals(2, selected.size)

        val second = host.evaluate(LegadoSourceRuleMode.XPATH, ".//a/@href", selected)
        assertIs<EngineResult.Success<*>>(second)
        val values = (second as EngineResult.Success<*>).value as List<*>
        assertEquals(2, values.size)
        assertEquals(listOf("/book/1", "/book/2"), values.map { (it as LegadoXPathNodeValue).asString() })
    }

    @Test
    fun cssStageChainsAgainstPreviousNativeNodesInsteadOfOriginalDocument() = runBlocking {
        val source = BookSource("source-A", "Source A", "https://reader.example/")
        val html = """<main><section class="card"><a href="/book/1">First</a></section><section class="card"><a href="/book/2">Second</a></section><a href="/decoy">Decoy</a></main>"""
        val host = AndroidLegadoAnalyzeRuleStageHost(
            source = source,
            request = SourceHttpRequest(source.id, source.baseUrl),
            document = SourceDocument(source.baseUrl, html, "text/html"),
            ruleContext = SourceAnalyzeRuleContext(),
            scriptRuntime = object : SourceScriptRuntime {
                override suspend fun evaluate(source: BookSource, script: String, bindings: Map<String, String>) =
                    EngineResult.Success("")
                override suspend fun evaluateAnalyzeRule(
                    source: BookSource,
                    script: String,
                    bindings: Map<String, String>,
                    context: SourceAnalyzeRuleContext,
                ) = EngineResult.Success("")
            },
            webJsExecutor = AndroidWebJsAnalyzeRuleStageExecutor(object : SourceWebViewClient {
                override suspend fun execute(request: SourceWebViewRequest): EngineResult<SourceHttpResponse> =
                    error("WebView is not used by CSS stages")
            }),
        )

        val first = host.evaluate(LegadoSourceRuleMode.DEFAULT, "section.card", null)
        assertIs<EngineResult.Success<*>>(first)
        val selected = (first as EngineResult.Success<*>).value as List<*>
        assertEquals(2, selected.size)

        val second = host.evaluate(LegadoSourceRuleMode.DEFAULT, "a", selected)
        assertIs<EngineResult.Success<*>>(second)
        val links = (second as EngineResult.Success<*>).value as List<*>
        assertEquals(2, links.size)
        assertEquals(listOf("/book/1", "/book/2"), links.map { (it as LegadoSourceElement).attr("href") })
    }

    @Test
    fun regexStageConsumesPreviousCssNodesInsteadOfOriginalDocument() = runBlocking {
        val source = BookSource("source-A", "Source A", "https://reader.example/")
        val html = """<main><section class="card"><a href="/book/1">First</a></section><section class="card"><a href="/book/2">Second</a></section><a href="/decoy">Decoy</a></main>"""
        val host = AndroidLegadoAnalyzeRuleStageHost(
            source,
            SourceHttpRequest(source.id, source.baseUrl),
            SourceDocument(source.baseUrl, html, "text/html"),
            SourceAnalyzeRuleContext(),
            object : SourceScriptRuntime {
                override suspend fun evaluate(source: BookSource, script: String, bindings: Map<String, String>) =
                    EngineResult.Success("")
                override suspend fun evaluateAnalyzeRule(
                    source: BookSource,
                    script: String,
                    bindings: Map<String, String>,
                    context: SourceAnalyzeRuleContext,
                ) = EngineResult.Success("")
            },
            AndroidWebJsAnalyzeRuleStageExecutor(object : SourceWebViewClient {
                override suspend fun execute(request: SourceWebViewRequest): EngineResult<SourceHttpResponse> =
                    error("WebView is not used by regex stages")
            }),
        )

        val first = host.evaluate(LegadoSourceRuleMode.DEFAULT, "section.card", null)
        assertIs<EngineResult.Success<*>>(first)
        val selected = (first as EngineResult.Success<*>).value
        val second = host.evaluate(LegadoSourceRuleMode.REGEX, """href="([^"]+)"""", selected)

        assertIs<EngineResult.Success<*>>(second)
        val captures = (second as EngineResult.Success<*>).value as List<*>
        assertEquals(listOf("/book/1", "/book/2"), captures.map {
            (it as LegadoRuleElementValue.RegexCapture).groups.getOrNull(1)
        })
    }

    @Test
    fun structuredJsonCannotSilentlyFallBackToOriginalHtmlForCss() = runBlocking {
        val source = BookSource("source-A", "Source A", "https://reader.example/")
        val host = AndroidLegadoAnalyzeRuleStageHost(
            source,
            SourceHttpRequest(source.id, source.baseUrl),
            SourceDocument(source.baseUrl, "<p>original page</p>", "text/html"),
            SourceAnalyzeRuleContext(),
            object : SourceScriptRuntime {
                override suspend fun evaluate(source: BookSource, script: String, bindings: Map<String, String>) =
                    EngineResult.Success("")
                override suspend fun evaluateAnalyzeRule(
                    source: BookSource,
                    script: String,
                    bindings: Map<String, String>,
                    context: SourceAnalyzeRuleContext,
                ) = EngineResult.Success("")
            },
            AndroidWebJsAnalyzeRuleStageExecutor(object : SourceWebViewClient {
                override suspend fun execute(request: SourceWebViewRequest): EngineResult<SourceHttpResponse> =
                    error("WebView is not used by CSS stages")
            }),
        )

        val result = host.evaluate(LegadoSourceRuleMode.DEFAULT, "p@text", mapOf("name" to "typed result"))

        assertIs<EngineResult.Failure>(result)
        assertEquals(EngineErrorCode.UNSUPPORTED_RULE, (result as EngineResult.Failure).code)
    }

    @Test
    fun javascriptStageHydratesStructuredJsonResultBeforeRhinoEvaluation() = runBlocking {
        val source = BookSource("source-A", "Source A", "https://reader.example/")
        var receivedScript: String? = null
        var receivedResult: String? = null
        val runtime = object : SourceScriptRuntime {
            override suspend fun evaluate(
                source: BookSource,
                script: String,
                bindings: Map<String, String>,
            ): EngineResult<String> = EngineResult.Success("wrong-entry-point")

            override suspend fun evaluateAnalyzeRule(
                source: BookSource,
                script: String,
                bindings: Map<String, String>,
                context: SourceAnalyzeRuleContext,
            ): EngineResult<String> {
                receivedScript = script
                receivedResult = bindings["result"]
                return EngineResult.Success("rhino-result")
            }
        }
        val unusedWebView = object : SourceWebViewClient {
            override suspend fun execute(request: SourceWebViewRequest): EngineResult<SourceHttpResponse> =
                error("WebView must not be used for ordinary JavaScript")
        }
        val host = AndroidLegadoAnalyzeRuleStageHost(
            source = source,
            request = SourceHttpRequest(source.id, source.baseUrl),
            document = SourceDocument(source.baseUrl, "<p>page</p>"),
            ruleContext = SourceAnalyzeRuleContext(),
            scriptRuntime = runtime,
            webJsExecutor = AndroidWebJsAnalyzeRuleStageExecutor(unusedWebView),
        )
        val structured = mapOf("bookId" to 42, "enabled" to true, "items" to listOf("a", "b"))

        val result = host.evaluate(LegadoSourceRuleMode.JAVASCRIPT, "result.items[1]", structured)

        assertEquals("rhino-result", (result as EngineResult.Success).value)
        assertEquals(com.google.gson.Gson().toJson(structured), receivedResult)
        assertTrue(receivedScript.orEmpty().startsWith("result = JSON.parse(result);"))
        assertTrue(receivedScript.orEmpty().endsWith("result.items[1]"))
    }

    @Test
    fun javascriptStageKeepsStringResultAsAStringAndHydratesPrimitiveTypes() = runBlocking {
        val source = BookSource("source-A", "Source A", "https://reader.example/")
        val captured = mutableListOf<Pair<String, String>>()
        val runtime = object : SourceScriptRuntime {
            override suspend fun evaluate(source: BookSource, script: String, bindings: Map<String, String>) =
                EngineResult.Success("wrong-entry-point")
            override suspend fun evaluateAnalyzeRule(
                source: BookSource,
                script: String,
                bindings: Map<String, String>,
                context: SourceAnalyzeRuleContext,
            ): EngineResult<String> {
                captured += script to bindings.getValue("result")
                return EngineResult.Success("ok")
            }
        }
        val unusedWebView = object : SourceWebViewClient {
            override suspend fun execute(request: SourceWebViewRequest): EngineResult<SourceHttpResponse> =
                error("WebView must not be used for ordinary JavaScript")
        }
        val host = AndroidLegadoAnalyzeRuleStageHost(
            source, SourceHttpRequest(source.id, source.baseUrl), SourceDocument(source.baseUrl, ""),
            SourceAnalyzeRuleContext(), runtime, AndroidWebJsAnalyzeRuleStageExecutor(unusedWebView),
        )

        host.evaluate(LegadoSourceRuleMode.JAVASCRIPT, "result.toUpperCase()", "plain")
        host.evaluate(LegadoSourceRuleMode.JAVASCRIPT, "result + 1", 41)
        host.evaluate(LegadoSourceRuleMode.JAVASCRIPT, "result === null", null)

        assertEquals("plain", captured[0].second)
        assertEquals("result.toUpperCase()", captured[0].first)
        assertEquals("41", captured[1].second)
        assertTrue(captured[1].first.startsWith("result = JSON.parse(result);"))
        assertEquals("null", captured[2].second)
        assertTrue(captured[2].first.startsWith("result = JSON.parse(result);"))
    }

    @Test
    fun webJsStageUsesIsolatedWebViewAndNeverCallsRhino() = runBlocking {
        val source = BookSource("source-A", "Source A", "https://reader.example/")
        val request = SourceHttpRequest(source.id, source.baseUrl)
        val context = SourceAnalyzeRuleContext(key = "keyword", page = 2)
        var rhinoCalls = 0
        var captured: SourceWebViewRequest? = null
        val runtime = object : SourceScriptRuntime {
            override suspend fun evaluate(
                source: BookSource,
                script: String,
                bindings: Map<String, String>,
            ): EngineResult<String> {
                rhinoCalls++
                return EngineResult.Success("unexpected-rhino")
            }

            override suspend fun evaluateAnalyzeRule(
                source: BookSource,
                script: String,
                bindings: Map<String, String>,
                context: SourceAnalyzeRuleContext,
            ): EngineResult<String> {
                rhinoCalls++
                return EngineResult.Success("unexpected-rhino")
            }
        }
        val webViewClient = object : SourceWebViewClient {
            override suspend fun execute(request: SourceWebViewRequest): EngineResult<SourceHttpResponse> {
                captured = request
                return EngineResult.Success(
                    SourceHttpResponse(
                        statusCode = 200,
                        finalUrl = request.preloadedResponse!!.finalUrl,
                        body = "web-result",
                    ),
                )
            }
        }
        val host = AndroidLegadoAnalyzeRuleStageHost(
            source = source,
            request = request,
            document = SourceDocument(source.baseUrl, "<p>original</p>", "text/html"),
            ruleContext = context,
            scriptRuntime = runtime,
            webJsExecutor = AndroidWebJsAnalyzeRuleStageExecutor(webViewClient),
        )

        val result = host.evaluate(LegadoSourceRuleMode.WEB_JAVASCRIPT, "document.title", "<p>stage</p>")

        assertEquals("web-result", (result as EngineResult.Success).value)
        assertEquals(0, rhinoCalls)
        assertEquals("<p>original</p>", captured?.preloadedResponse?.body)
        assertEquals(context, captured?.ruleContext)
        assertEquals(com.google.gson.Gson().toJson("<p>stage</p>"), captured?.initialResultJson)
    }

    @Test
    fun javascriptStageUsesAnalyzeRuleRhinoEntryPoint() = runBlocking {
        val source = BookSource("source-A", "Source A", "https://reader.example/")
        val context = SourceAnalyzeRuleContext(key = "keyword", page = 4)
        var receivedBindings: Map<String, String>? = null
        var receivedContext: SourceAnalyzeRuleContext? = null
        val runtime = object : SourceScriptRuntime {
            override suspend fun evaluate(
                source: BookSource,
                script: String,
                bindings: Map<String, String>,
            ): EngineResult<String> = EngineResult.Success("wrong-entry-point")

            override suspend fun evaluateAnalyzeRule(
                source: BookSource,
                script: String,
                bindings: Map<String, String>,
                context: SourceAnalyzeRuleContext,
            ): EngineResult<String> {
                receivedBindings = bindings
                receivedContext = context
                return EngineResult.Success("rhino-result")
            }
        }
        val unusedWebView = object : SourceWebViewClient {
            override suspend fun execute(request: SourceWebViewRequest): EngineResult<SourceHttpResponse> =
                error("WebView must not be used for ordinary JavaScript")
        }
        val host = AndroidLegadoAnalyzeRuleStageHost(
            source = source,
            request = SourceHttpRequest(source.id, source.baseUrl),
            document = SourceDocument(source.baseUrl, "<p>page</p>", key = "keyword", page = 4),
            ruleContext = context,
            scriptRuntime = runtime,
            webJsExecutor = AndroidWebJsAnalyzeRuleStageExecutor(unusedWebView),
        )

        val result = host.evaluate(LegadoSourceRuleMode.JAVASCRIPT, "return result;", "selected text")

        assertEquals("rhino-result", (result as EngineResult.Success).value)
        assertEquals("selected text", receivedBindings?.get("result"))
        assertEquals("keyword", receivedBindings?.get("key"))
        assertEquals("4", receivedBindings?.get("page"))
        assertEquals(context, receivedContext)
    }

    @Test
    fun javascriptStageReceivesNativeCssAndXPathResultsFromPreviousStages() = runBlocking {
        val source = BookSource("native-rhino", "Native Rhino fixture", "https://reader.example/")
        val html = """<main><div class="card"><span>Alpha</span></div><div class="card"><span>Beta</span></div></main>"""
        val runtime = RhinoSourceScriptRuntime()
        val host = AndroidLegadoAnalyzeRuleStageHost(
            source = source,
            request = SourceHttpRequest(source.id, source.baseUrl),
            document = SourceDocument(source.baseUrl, html, "text/html"),
            ruleContext = SourceAnalyzeRuleContext(),
            scriptRuntime = runtime,
            webJsExecutor = AndroidWebJsAnalyzeRuleStageExecutor(object : SourceWebViewClient {
                override suspend fun execute(request: SourceWebViewRequest): EngineResult<SourceHttpResponse> =
                    error("WebView is not used by Rhino stages")
            }),
        )

        val css = host.evaluate(LegadoSourceRuleMode.DEFAULT, "div.card", null)
        assertIs<EngineResult.Success<*>>(css)
        val cssResult = host.evaluate(
            LegadoSourceRuleMode.JAVASCRIPT,
            "result.get(0).text() + ':' + result.get(1).text()",
            (css as EngineResult.Success<*>).value,
        )
        assertIs<EngineResult.Success<*>>(cssResult)
        assertEquals("Alpha:Beta", (cssResult as EngineResult.Success<*>).value)

        val xpath = host.evaluate(LegadoSourceRuleMode.XPATH, "//div[@class='card']", null)
        assertIs<EngineResult.Success<*>>(xpath)
        val xpathResult = host.evaluate(
            LegadoSourceRuleMode.JAVASCRIPT,
            "result.get(0).asElement().text() + ':' + result.get(1).asElement().text()",
            (xpath as EngineResult.Success<*>).value,
        )
        assertIs<EngineResult.Success<*>>(xpathResult)
        assertEquals("Alpha:Beta", (xpathResult as EngineResult.Success<*>).value)
        runtime.clearSourceState(source.id)
    }



    @Test
    fun productionPipelineCarriesCssThroughRhinoIntoTerminalWebJs() = runBlocking {
        val source = BookSource("ordered-webview", "Ordered WebView fixture", "https://reader.example/")
        val request = SourceHttpRequest(source.id, source.baseUrl)
        val context = SourceAnalyzeRuleContext(key = "keyword", page = 2)
        val document = SourceDocument(
            source.baseUrl,
            """<main><div class="card"><span>Alpha</span></div><div class="card"><span>Beta</span></div></main>""",
            "text/html",
        )
        var rhinoInput: Any? = null
        var webViewRequest: SourceWebViewRequest? = null
        val runtime = object : SourceScriptRuntime {
            override suspend fun evaluate(
                source: BookSource,
                script: String,
                bindings: Map<String, String>,
            ): EngineResult<String> = EngineResult.Success("wrong-runtime")

            override suspend fun evaluateAnalyzeRule(
                source: BookSource,
                script: String,
                bindings: Map<String, String>,
                context: SourceAnalyzeRuleContext,
            ): EngineResult<String> = EngineResult.Success("wrong-rhino-entry")

            override suspend fun evaluateAnalyzeRuleWithResult(
                source: BookSource,
                script: String,
                bindings: Map<String, String>,
                context: SourceAnalyzeRuleContext,
                result: Any?,
            ): EngineResult<String> {
                rhinoInput = result
                val nodes = result as? List<*> ?: error("CSS collection was flattened before Rhino")
                val first = nodes.firstOrNull() as? LegadoSourceElement
                    ?: error("Rhino did not receive a native CSS element")
                return EngineResult.Success("rhino:${first.text()}")
            }
        }
        val webView = object : SourceWebViewClient {
            override suspend fun execute(request: SourceWebViewRequest): EngineResult<SourceHttpResponse> {
                webViewRequest = request
                return EngineResult.Success(
                    SourceHttpResponse(
                        statusCode = 200,
                        finalUrl = request.preloadedResponse!!.finalUrl,
                        body = "\"webjs-final\"",
                        contentType = "application/json",
                    ),
                )
            }
        }
        val response = SourceHttpResponse(
            statusCode = 200,
            finalUrl = document.url,
            body = document.body,
            contentType = document.contentType,
            request = request,
            analyzeRuleContext = context,
        )
        val result = AndroidLegadoAnalyzeRuleStageExecutor(runtime, webView).evaluate(
            source = source,
            response = response,
            document = document,
            rule = """div.card<js>result.get(0).text()</js>@webjs:document.title""",
            initialValue = null,
        )

        assertTrue(result is EngineResult.Success)
        assertEquals("webjs-final", (result as EngineResult.Success).value)
        val receivedNodes = rhinoInput as? List<*>
        assertEquals(2, receivedNodes?.size)
        assertTrue(receivedNodes?.all { it is LegadoSourceElement } == true)
        val webRequest = webViewRequest ?: error("Terminal WebJS stage was not dispatched")
        assertEquals("document.title", webRequest.javaScript)
        assertEquals("\"rhino:Alpha\"", webRequest.initialResultJson)
        assertEquals(document.body, webRequest.preloadedResponse?.body)
    }



    @Test
    fun productionPipelineCarriesXPathNodesThroughRhinoIntoTerminalWebJs() = runBlocking {
        val source = BookSource("ordered-xpath-webview", "Ordered XPath WebView fixture", "https://reader.example/")
        val request = SourceHttpRequest(source.id, source.baseUrl)
        val document = SourceDocument(
            source.baseUrl,
            """<main><div class="card"><span>Alpha</span></div><div class="card"><span>Beta</span></div></main>""",
            "text/html",
        )
        var webViewRequest: SourceWebViewRequest? = null
        val webView = object : SourceWebViewClient {
            override suspend fun execute(request: SourceWebViewRequest): EngineResult<SourceHttpResponse> {
                webViewRequest = request
                return EngineResult.Success(
                    SourceHttpResponse(
                        statusCode = 200,
                        finalUrl = request.preloadedResponse!!.finalUrl,
                        body = "\"webjs-final\"",
                        contentType = "application/json",
                    ),
                )
            }
        }
        val response = SourceHttpResponse(
            statusCode = 200,
            finalUrl = document.url,
            body = document.body,
            contentType = document.contentType,
            request = request,
            analyzeRuleContext = SourceAnalyzeRuleContext(),
        )

        val result = AndroidLegadoAnalyzeRuleStageExecutor(RhinoSourceScriptRuntime(), webView).evaluate(
            source = source,
            response = response,
            document = document,
            rule = """@XPath://div[@class='card']<js>result.get(0).asElement().text()</js>@webjs:document.title""",
            initialValue = null,
        )

        assertIs<EngineResult.Success<*>>(result)
        assertEquals("webjs-final", (result as EngineResult.Success<*>).value)
        val webRequest = webViewRequest ?: error("Terminal WebJS stage was not dispatched")
        assertEquals("document.title", webRequest.javaScript)
        assertEquals("\"Alpha\"", webRequest.initialResultJson)
        assertEquals(document.body, webRequest.preloadedResponse?.body)
    }

    @Test
    fun productionPipelineCarriesJsonValuesThroughRhinoIntoTerminalWebJs() = runBlocking {
        val source = BookSource("ordered-json-webview", "Ordered JSON WebView fixture", "https://reader.example/")
        val request = SourceHttpRequest(source.id, source.baseUrl)
        val document = SourceDocument(
            source.baseUrl,
            """{"data":{"items":[{"name":"Alpha"},{"name":"Beta"}]}}""",
            "application/json",
        )
        var webViewRequest: SourceWebViewRequest? = null
        val webView = object : SourceWebViewClient {
            override suspend fun execute(request: SourceWebViewRequest): EngineResult<SourceHttpResponse> {
                webViewRequest = request
                return EngineResult.Success(
                    SourceHttpResponse(
                        statusCode = 200,
                        finalUrl = request.preloadedResponse!!.finalUrl,
                        body = "\"webjs-final\"",
                        contentType = "application/json",
                    ),
                )
            }
        }
        val response = SourceHttpResponse(
            statusCode = 200,
            finalUrl = document.url,
            body = document.body,
            contentType = document.contentType,
            request = request,
            analyzeRuleContext = SourceAnalyzeRuleContext(),
        )

        val result = AndroidLegadoAnalyzeRuleStageExecutor(RhinoSourceScriptRuntime(), webView).evaluate(
            source = source,
            response = response,
            document = document,
            rule = """@Json:$.data.items[*]<js>result[0].name</js>@webjs:document.title""",
            initialValue = null,
        )

        assertIs<EngineResult.Success<*>>(result)
        assertEquals("webjs-final", (result as EngineResult.Success<*>).value)
        val webRequest = webViewRequest ?: error("Terminal WebJS stage was not dispatched")
        assertEquals("document.title", webRequest.javaScript)
        assertEquals("\"Alpha\"", webRequest.initialResultJson)
        assertEquals(document.body, webRequest.preloadedResponse?.body)
    }

}
