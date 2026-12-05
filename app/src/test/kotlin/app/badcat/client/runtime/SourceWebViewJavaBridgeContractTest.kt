package app.badcat.client.runtime

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue
import app.badcat.engine.LegadoSourceElement
import app.badcat.engine.LegadoSourceElementList

class SourceWebViewJavaBridgeContractTest {
    @Test
    fun openUrlOverloadsForwardTheSourceNameAndExposeJavascriptAnnotations() {
        val calls = mutableListOf<Pair<String, List<String?>>>()
        val bridge = SourceWebViewJavaBridge(
            sourceId = "source-key",
            sourceTag = "测试书源",
            keyValueStore = InMemorySourceScriptKeyValueStore,
            userAgent = "test-agent",
            hostActionHandler = { event, args -> calls += event to args },
        )

        bridge.openUrl("https://reader.example.test/next")
        bridge.openUrl("https://reader.example.test/file", "application/pdf")

        assertEquals(
            listOf(
                SourceWebViewHostEventPolicy.OPEN_URL to listOf("https://reader.example.test/next", null, "测试书源"),
                SourceWebViewHostEventPolicy.OPEN_URL to listOf("https://reader.example.test/file", "application/pdf", "测试书源"),
            ),
            calls,
        )
        val overloads = bridge.javaClass.methods.filter { it.name == "openUrl" }
        assertEquals(2, overloads.size)
        assertTrue(overloads.all { it.isAnnotationPresent(android.webkit.JavascriptInterface::class.java) })
    }

    @Test
    fun getTagReturnsTheCurrentPinnedBookSourceDisplayName() {
        val bridge = SourceWebViewJavaBridge(
            sourceId = "https://source.example.test/",
            sourceTag = "测试书源",
            keyValueStore = InMemorySourceScriptKeyValueStore,
            userAgent = "test-agent",
        )

        assertEquals("测试书源", bridge.getTag())
        assertTrue(bridge.javaClass.methods.any { method ->
            method.name == "getTag" && method.parameterCount == 0 &&
                method.isAnnotationPresent(android.webkit.JavascriptInterface::class.java)
        })
    }

    @Test
    fun asyncRequestForwardsFunctionParametersAndCallbackId() {
        var forwarded: Triple<String, List<String?>, String>? = null
        val bridge = SourceWebViewJavaBridge(
            sourceId = "web-source-A",
            keyValueStore = InMemorySourceScriptKeyValueStore,
            userAgent = "test-agent",
            cookieReader = { "sid=abc123; theme=dark" },
            rpcRequest = { name, params, callbackId ->
                forwarded = Triple(name, params, callbackId)
            },
        )

        bridge.request("getAwait", """["https://example.test/book","{}","5000"]""", "callback-17")

        assertEquals(
            Triple("getAwait", listOf("https://example.test/book", "{}", "5000"), "callback-17"),
            forwarded,
        )
    }

    @Test
    fun startBrowserOverloadsDispatchSourceScopedForegroundAction() {
        val actions = mutableListOf<Pair<String, List<String?>>>()
        val bridge = SourceWebViewJavaBridge(
            sourceId = "browser-source",
            keyValueStore = InMemorySourceScriptKeyValueStore,
            userAgent = "test-agent",
            hostActionHandler = { name, args -> actions += name to args },
        )

        bridge.startBrowser("https://reader.example.test/challenge", "验证页面")
        bridge.startBrowser("https://reader.example.test/challenge", "验证页面", "<html>challenge</html>")

        assertEquals(
            listOf(
                SourceWebViewHostEventPolicy.START_BROWSER to listOf("https://reader.example.test/challenge", "验证页面", null),
                SourceWebViewHostEventPolicy.START_BROWSER to listOf("https://reader.example.test/challenge", "验证页面", "<html>challenge</html>"),
            ),
            actions,
        )
    }

    @Test
    fun startBrowserAwaitOverloadsUseSynchronousRpcWithPinnedDefaults() {
        val calls = mutableListOf<Pair<String, List<String?>>>()
        val bridge = SourceWebViewJavaBridge(
            sourceId = "browser-await-source",
            keyValueStore = InMemorySourceScriptKeyValueStore,
            userAgent = "test-agent",
            syncRpcRequest = { name, args ->
                calls += name to args
                """{"body":"<html/>","code":200,"message":"OK","headers":{},"url":"https://example.test/final","protocol":"HTTP_1_1","successful":true,"callTime":1}"""
            },
        )

        bridge.startBrowserAwaitJson("https://example.test/start", "验证")
        bridge.startBrowserAwaitJson("https://example.test/start", "验证", false)
        bridge.startBrowserAwaitJson("https://example.test/start", "验证", false, "<html>seed</html>")

        val expected: List<Pair<String, List<String?>>> = listOf(
            "startBrowserAwait" to listOf("https://example.test/start", "验证", "true", null),
            "startBrowserAwait" to listOf("https://example.test/start", "验证", "false", null),
            "startBrowserAwait" to listOf("https://example.test/start", "验证", "false", "<html>seed</html>"),
        )
        assertEquals(expected, calls)
        assertTrue(bridge.javaClass.methods.any { method ->
            method.name == "startBrowserAwaitJson" && method.parameterTypes.contentEquals(
                arrayOf(String::class.java, String::class.java, Boolean::class.javaPrimitiveType!!, String::class.java),
            )
        })
    }

    @Test
    fun synchronousVerificationCodeHelperUsesCorrelatedForegroundRpc() {
        val calls = mutableListOf<Pair<String, List<String?>>>()
        val bridge = SourceWebViewJavaBridge(
            sourceId = "verification-source",
            keyValueStore = InMemorySourceScriptKeyValueStore,
            userAgent = "test-agent",
            syncRpcRequest = { name, args ->
                calls += name to args
                "2468"
            },
        )

        assertEquals("2468", bridge.getVerificationCode("https://img.example.test/captcha.png"))
        val expectedCalls: List<Pair<String, List<String?>>> = listOf(
            "getVerificationCode" to listOf("https://img.example.test/captcha.png"),
        )
        assertEquals(expectedCalls, calls)
        assertTrue(bridge.javaClass.methods.any { method ->
            method.name == "getVerificationCode" && method.parameterTypes.contentEquals(arrayOf(String::class.java))
        })
    }

    @Test
    fun synchronousOverrideUrlOverloadsPreservePinnedArgumentsAndDefaults() {
        val calls = mutableListOf<Pair<String, List<String?>>>()
        val bridge = SourceWebViewJavaBridge(
            sourceId = "web-source-A",
            keyValueStore = InMemorySourceScriptKeyValueStore,
            userAgent = "test-agent",
            syncRpcRequest = { name, args ->
                calls += name to args
                "https://redirect.example.test/final"
            },
        )

        assertEquals(
            "https://redirect.example.test/final",
            bridge.webViewGetOverrideUrl("<html></html>", "https://start.example.test", "return location.href", "https://redirect\\.example\\.test/.*"),
        )
        bridge.webViewGetOverrideUrl(null, "https://start.example.test", null, "https://redirect\\.example\\.test/.*", true)
        bridge.webViewGetOverrideUrl("<html></html>", "https://start.example.test", null, "https://redirect\\.example\\.test/.*", false, 250L)

        assertEquals(
            listOf(
                "webViewGetOverrideUrl" to listOf("<html></html>", "https://start.example.test", "return location.href", "https://redirect\\.example\\.test/.*", "false", "0"),
                "webViewGetOverrideUrl" to listOf(null, "https://start.example.test", null, "https://redirect\\.example\\.test/.*", "true", "0"),
                "webViewGetOverrideUrl" to listOf("<html></html>", "https://start.example.test", null, "https://redirect\\.example\\.test/.*", "false", "250"),
            ),
            calls,
        )
    }

    @Test
    fun synchronousBackstageWebViewOverloadsPreservePinnedArgumentsAndDefaults() {
        val calls = mutableListOf<Pair<String, List<String?>>>()
        val bridge = SourceWebViewJavaBridge(
            sourceId = "web-source-A",
            keyValueStore = InMemorySourceScriptKeyValueStore,
            userAgent = "test-agent",
            syncRpcRequest = { name, args ->
                calls += name to args
                "matched-resource"
            },
        )

        assertEquals("matched-resource", bridge.webView("<html/>", "https://start.example.test", "return 1"))
        bridge.webView(null, "https://start.example.test", null, true)
        assertEquals("matched-resource", bridge.webViewGetSource(null, "https://start.example.test", null, "https://cdn\\.example\\.test/.*"))
        bridge.webViewGetSource("<html/>", "https://start.example.test", "window.run()", "https://cdn\\.example\\.test/.*", true)
        bridge.webViewGetSource(null, "https://start.example.test", null, "https://cdn\\.example\\.test/.*", false, 350L)

        assertEquals(
            listOf(
                "webView" to listOf("<html/>", "https://start.example.test", "return 1", "false"),
                "webView" to listOf(null, "https://start.example.test", null, "true"),
                "webViewGetSource" to listOf(null, "https://start.example.test", null, "https://cdn\\.example\\.test/.*", "false", "0"),
                "webViewGetSource" to listOf("<html/>", "https://start.example.test", "window.run()", "https://cdn\\.example\\.test/.*", "true", "0"),
                "webViewGetSource" to listOf(null, "https://start.example.test", null, "https://cdn\\.example\\.test/.*", "false", "350"),
            ),
            calls,
        )
    }

    @Test
    fun hostEventPolicyRejectsStaleRequestsUnknownEventsAndOversizedConfig() {
        assertTrue(SourceWebViewHostEventPolicy.shouldDeliver("request-1", "request-1", "upConfig", "{}"))
        assertEquals(false, SourceWebViewHostEventPolicy.shouldDeliver("request-2", "request-1", "upConfig", "{}"))
        assertEquals(false, SourceWebViewHostEventPolicy.shouldDeliver("request-1", "request-1", "unknown", "{}"))
        assertEquals(false, SourceWebViewHostEventPolicy.shouldDeliver(
            "request-1", "request-1", "upConfig", "x".repeat(SourceWebViewHostEventPolicy.MAX_CONFIG_CHARS + 1),
        ))
    }

    @Test
    fun hostEventDeliveryReportsMissingOrFailingForegroundConsumers() {
        assertEquals(
            SourceWebViewHostEventDelivery.NO_CONSUMER_MESSAGE,
            SourceWebViewHostEventDelivery.deliverUpConfig(null, "source-A", "{}"),
        )

        var delivered: Pair<String, String>? = null
        val listener = SourceWebViewHostEventListener { sourceId, config ->
            delivered = sourceId to config
        }
        assertEquals(null, SourceWebViewHostEventDelivery.deliverUpConfig(listener, "source-A", """{"x":1}"""))
        assertEquals("source-A" to """{"x":1}""", delivered)

        val failingListener = SourceWebViewHostEventListener { _, _ ->
            error("screen is no longer available")
        }
        assertEquals(
            SourceWebViewHostEventDelivery.CONSUMER_FAILED_MESSAGE,
            SourceWebViewHostEventDelivery.deliverUpConfig(failingListener, "source-A", "{}"),
        )
    }

    @Test
    fun pinnedRssUiActionsAreForwardedWithExactArguments() {
        val calls = mutableListOf<Pair<String, List<String?>>>()
        val bridge = SourceWebViewJavaBridge(
            sourceId = "web-source-A",
            keyValueStore = InMemorySourceScriptKeyValueStore,
            userAgent = "test-agent",
            hostActionHandler = { type, args -> calls += type to args },
        )

        bridge.searchBook("cat novel")
        bridge.searchBook("cat novel", "source-A")
        bridge.addBook("https://books.example.test/book/1")
        bridge.showPhoto("https://img.example.test/cover.jpg")
        bridge.open("explore", "https://books.example.test/explore", "玄幻", "source-A")

        assertEquals(
            listOf(
                SourceWebViewHostEventPolicy.SEARCH_BOOK to listOf("cat novel", null),
                SourceWebViewHostEventPolicy.SEARCH_BOOK to listOf("cat novel", "source-A"),
                SourceWebViewHostEventPolicy.ADD_BOOK to listOf("https://books.example.test/book/1"),
                SourceWebViewHostEventPolicy.SHOW_PHOTO to listOf("https://img.example.test/cover.jpg"),
                SourceWebViewHostEventPolicy.OPEN to listOf("explore", "https://books.example.test/explore", "玄幻", "source-A"),
            ),
            calls,
        )
    }

    @Test
    fun pinnedRssUiActionsRejectUnknownRoutesAndUnboundedArguments() {
        val bridge = SourceWebViewJavaBridge(
            sourceId = "web-source-A",
            keyValueStore = InMemorySourceScriptKeyValueStore,
            userAgent = "test-agent",
        )
        assertFailsWith<IllegalArgumentException> { bridge.open("intent", "evil://launch") }
        assertFailsWith<IllegalArgumentException> { bridge.open("explore") }
        assertFailsWith<IllegalArgumentException> { bridge.searchBook(" ") }
        assertFailsWith<IllegalArgumentException> {
            bridge.showPhoto("x".repeat(SourceWebViewHostEventPolicy.MAX_ACTION_FIELD_CHARS + 1))
        }
    }

    @Test
    fun hostEventPolicyAndDeliveryValidateAndDispatchRssUiActions() {
        val encoded = """["cat novel","source-A"]"""
        assertTrue(SourceWebViewHostEventPolicy.shouldDeliver(
            "request-1", "request-1", SourceWebViewHostEventPolicy.SEARCH_BOOK, encoded,
        ))
        assertEquals(false, SourceWebViewHostEventPolicy.shouldDeliver(
            "request-2", "request-1", SourceWebViewHostEventPolicy.SEARCH_BOOK, encoded,
        ))
        assertEquals(false, SourceWebViewHostEventPolicy.shouldDeliver(
            "request-1", "request-1", SourceWebViewHostEventPolicy.OPEN, """["intent",null,null,null]""",
        ))

        assertEquals(
            "当前页面暂不支持书源搜索",
            SourceWebViewHostEventDelivery.deliverAction(
                null, "source-A", SourceWebViewHostEventPolicy.SEARCH_BOOK, listOf("cat novel", null),
            ),
        )
        var received: List<String?>? = null
        val listener = object : SourceWebViewHostEventListener {
            override fun onUpConfig(sourceId: String, config: String) = Unit
            override fun onSearchBook(sourceId: String, key: String, searchScope: String?) {
                received = listOf(sourceId, key, searchScope)
            }
        }
        assertEquals(
            null,
            SourceWebViewHostEventDelivery.deliverAction(
                listener, "source-A", SourceWebViewHostEventPolicy.SEARCH_BOOK, listOf("cat novel", null),
            ),
        )
        assertEquals(listOf("source-A", "cat novel", null), received)
    }
    @Test
    fun addBookHostActionIsLimitedToExactCurrentSourceAndBook() {
        assertTrue(SourceWebViewHostEventPolicy.matchesCurrentBook(
            "source-A", "source-A",
            "https://books.example.test/book/1", "https://books.example.test/book/1",
        ))
        assertEquals(false, SourceWebViewHostEventPolicy.matchesCurrentBook(
            "source-B", "source-A",
            "https://books.example.test/book/1", "https://books.example.test/book/1",
        ))
        assertEquals(false, SourceWebViewHostEventPolicy.matchesCurrentBook(
            "source-A", "source-A",
            "https://books.example.test/book/2", "https://books.example.test/book/1",
        ))
        assertEquals(false, SourceWebViewHostEventPolicy.matchesCurrentBook(
            "source-A", "source-A", " ", "https://books.example.test/book/1",
        ))
    }

    @Test
    fun asyncRequestRejectsMalformedOrOversizedParameters() {
        val bridge = SourceWebViewJavaBridge(
            sourceId = "web-source-A",
            keyValueStore = InMemorySourceScriptKeyValueStore,
            userAgent = "test-agent",
        )

        assertFailsWith<IllegalArgumentException> {
            bridge.request("getAwait", "not-json", "callback-1")
        }
        assertFailsWith<IllegalArgumentException> {
            bridge.request("getAwait", "[]", "x".repeat(161))
        }
    }

    @Test
    fun synchronousNetworkHelpersForwardPinnedArgumentPositions() {
        val calls = mutableListOf<Pair<String, List<String?>>>()
        val bridge = SourceWebViewJavaBridge(
            sourceId = "web-source-A",
            keyValueStore = InMemorySourceScriptKeyValueStore,
            userAgent = "test-agent",
            syncRpcRequest = { name, params ->
                calls += name to params
                "result:$name"
            },
        )

        assertEquals("result:ajax", bridge.ajax("https://example.test/a"))
        assertEquals("result:ajax", bridge.ajax("https://example.test/a", 4500))
        assertTrue(bridge.javaClass.methods.any { method ->
            method.name == "ajax" && method.parameterTypes.contentEquals(
                arrayOf(String::class.java, Int::class.javaPrimitiveType),
            )
        })
        assertEquals("result:connect", bridge.connect("https://example.test/c"))
        assertEquals("result:connect", bridge.connect("https://example.test/c", """{"X":"1"}""", 7000))
        assertEquals("result:get", bridge.get("https://example.test/g", """{"X":"2"}""", 8000))
        assertEquals("result:head", bridge.head("https://example.test/h", """{}"""))
        assertEquals("result:post", bridge.post("https://example.test/p", "q=cat", """{}""", 9000))

        assertEquals(
            listOf<Pair<String, List<String?>>>(
                "ajax" to listOf("https://example.test/a"),
                "ajax" to listOf("https://example.test/a", "4500"),
                "connect" to listOf("https://example.test/c"),
                "connect" to listOf("https://example.test/c", """{"X":"1"}""", "7000"),
                "get" to listOf("https://example.test/g", """{"X":"2"}""", "8000"),
                "head" to listOf("https://example.test/h", """{}"""),
                "post" to listOf("https://example.test/p", "q=cat", """{}""", "9000"),
            ),
            calls,
        )
    }


    @Test
    fun synchronousFileHelpersExposePinnedOverloadsAndSourceScopedCallbacks() {
        val calls = mutableListOf<Pair<String, List<String?>>>()
        val bridge = SourceWebViewJavaBridge(
            sourceId = "web-source-files",
            keyValueStore = InMemorySourceScriptKeyValueStore,
            userAgent = "test-agent",
            syncRpcRequest = { name, params ->
                calls += name to params
                "rpc:$name"
            },
            fileReadHandler = { path, charset -> "read:" + path + ":" + (charset ?: "") },
            fileDeleteHandler = { path -> path == "/source-file/item.bin" },
        )

        assertEquals("rpc:downloadFile", bridge.downloadFile("https://example.test/a.bin"))
        assertEquals("rpc:downloadFileHex", bridge.downloadFile("aabb", "https://example.test/a.bin"))
        assertEquals("rpc:cacheFile", bridge.cacheFile("https://example.test/a.js"))
        assertEquals("rpc:cacheFile", bridge.cacheFile("https://example.test/a.js", 120))
        assertEquals("read:/source-file/item.bin:", bridge.readTxtFile("/source-file/item.bin"))
        assertEquals("read:/source-file/item.bin:GBK", bridge.readTxtFile("/source-file/item.bin", "GBK"))
        assertEquals(true, bridge.deleteFile("/source-file/item.bin"))
        assertEquals("rpc:importScript", bridge.importScript("https://example.test/lib.js"))
        assertEquals("read:/source-file/item.bin:", bridge.importScript("/source-file/item.bin"))

        assertEquals(
            listOf<Pair<String, List<String?>>>(
                "downloadFile" to listOf("https://example.test/a.bin"),
                "downloadFileHex" to listOf("aabb", "https://example.test/a.bin"),
                "cacheFile" to listOf("https://example.test/a.js"),
                "cacheFile" to listOf("https://example.test/a.js", "120"),
                "importScript" to listOf("https://example.test/lib.js"),
            ),
            calls,
        )
        assertTrue(bridge.javaClass.methods.any { method ->
            method.name == "readTxtFile" && method.parameterTypes.contentEquals(arrayOf(String::class.java, String::class.java))
        })
        assertTrue(bridge.javaClass.methods.any { method ->
            method.name == "downloadFile" && method.parameterTypes.contentEquals(arrayOf(String::class.java, String::class.java))
        })
    }

    @Test
    fun zipArchiveHelpersUseSourcePrivateCallbacksAndFailClosedForNativeFormats() {
        val calls = mutableListOf<String>()
        val bridge = SourceWebViewJavaBridge(
            sourceId = "archive-source",
            keyValueStore = InMemorySourceScriptKeyValueStore,
            userAgent = "test-agent",
            archiveUnzipHandler = { calls += "unzip:$it"; "/opaque/archive/folder" },
            folderTextHandler = { calls += "folder:$it"; "chapter text" },
        )
        assertEquals("/opaque/archive/folder", bridge.unzipFile("/source/archive.zip"))
        assertEquals("/opaque/archive/folder", bridge.unArchiveFile("/source/archive.zip"))
        assertEquals("chapter text", bridge.getTxtInFolder("/opaque/archive/folder"))
        assertEquals(
            listOf("unzip:/source/archive.zip", "unzip:/source/archive.zip", "folder:/opaque/archive/folder"),
            calls,
        )
        assertFailsWith<UnsupportedOperationException> { bridge.un7zFile("/source/archive.7z") }
        assertFailsWith<UnsupportedOperationException> { bridge.unrarFile("/source/archive.rar") }
    }

    @Test
    fun base64AndEncodeUriOverloadsMatchPinnedLegadoSemantics() {
        val bridge = SourceWebViewJavaBridge(
            sourceId = "web-source-encoding",
            keyValueStore = InMemorySourceScriptKeyValueStore,
            userAgent = "test-agent",
        )

        assertEquals("a+b%2Fc", bridge.encodeURI("a b/c"))
        assertEquals("a+b%2Fc", bridge.encodeURI("a b/c", "UTF-8"))
        assertEquals("SGVsbG8=", bridge.base64Encode("Hello"))
        assertEquals("SGVsbG8=", bridge.base64Encode("Hello", 2))
        assertEquals("SGVsbG8", bridge.base64Encode("Hello", 3))
        assertEquals("w78", bridge.base64Encode("ÿ", 11))
        assertEquals("Hello", bridge.base64Decode("SGVsbG8="))
        assertEquals("Hello", bridge.base64Decode("SGVsbG8", 2))
        assertEquals("Hello", bridge.base64Decode("SGVsbG8=", "UTF-8"))
        assertFailsWith<IllegalArgumentException> { bridge.base64Encode("x", 32) }
    }

    @Test
    fun timeFormatBridgeExposesPinnedLongTimestampOverloads() {
        val bridge = SourceWebViewJavaBridge(
            sourceId = "web-source-time",
            keyValueStore = InMemorySourceScriptKeyValueStore,
            userAgent = "test-agent",
        )

        assertEquals(bridge.timeFormat(0L), bridge.timeFormat("0"))
        assertEquals("1970-01-01 00:00:00", bridge.timeFormatUTC(0L, "yyyy-MM-dd HH:mm:ss", 0))
        assertEquals(
            bridge.timeFormatUTC(0L, "yyyy-MM-dd HH:mm:ss", 0),
            bridge.timeFormatUTC("0", "yyyy-MM-dd HH:mm:ss", 0),
        )
    }

    @Test
    fun utilityDelegateSupportsUriEncodingAndSourceScopedStorage() {
        val bridge = SourceWebViewJavaBridge(
            sourceId = "web-source-A",
            keyValueStore = InMemorySourceScriptKeyValueStore,
            userAgent = "test-agent",
            cookieReader = { "sid=abc123; theme=dark" },
        )

        assertEquals("a%20b", bridge.encodeURIComponent("a b"))
        assertEquals("a b", bridge.decodeURIComponent("a%20b"))
        assertEquals("value-A", bridge.put("marker", "value-A"))
        assertEquals("value-A", bridge.get("marker"))
        assertEquals("test-agent", bridge.getWebViewUA())
        assertEquals("sid=abc123; theme=dark", bridge.getCookie("https://example.test/reader"))
        assertEquals("dark", bridge.getCookie("https://example.test/reader", "theme"))
        assertEquals("", bridge.getCookie("https://example.test/reader", "missing"))
        assertEquals("trace", bridge.log("trace"))
    }

    @Test
    fun inheritedRssUiHelpersForwardShortAndLongToastAndDeduplicateUpConfig() {
        val toastCalls = mutableListOf<Pair<String?, Boolean>>()
        val configCalls = mutableListOf<String>()
        val bridge = SourceWebViewJavaBridge(
            sourceId = "web-source-A",
            keyValueStore = InMemorySourceScriptKeyValueStore,
            userAgent = "test-agent",
            toastHandler = { message, isLong -> toastCalls += message to isLong },
            upConfigHandler = { configCalls += it },
        )
        bridge.toast("hello")
        bridge.longToast("stay longer")
        bridge.upConfig("""{"fullScreen":true}""")
        bridge.upConfig("""{"fullScreen":true}""")
        bridge.upConfig("""{"fullScreen":false}""")
        assertEquals(
            listOf<Pair<String?, Boolean>>("hello" to false, "stay longer" to true),
            toastCalls,
        )
        assertEquals(listOf("""{"fullScreen":true}""", """{"fullScreen":false}"""), configCalls)
        assertFailsWith<IllegalArgumentException> {
            bridge.upConfig("x".repeat(SourceWebViewHostEventPolicy.MAX_CONFIG_CHARS + 1))
        }
    }

    @Test
    fun analyzeRuleSynchronousSelectorsUseRequestScopedContentAndPreserveListResults() {
        val context = SourceWebViewAnalyzeRuleContext(
            content = """<html><body><h1>First</h1><ul><li>A</li><li>B</li></ul></body></html>""",
            baseUrl = "https://reader.example.test/book/1",
        )
        val bridge = SourceWebViewJavaBridge(
            sourceId = "web-source-A",
            keyValueStore = InMemorySourceScriptKeyValueStore,
            userAgent = "test-agent",
            analyzeRuleContext = context,
        )
        assertEquals("First", bridge.getString("h1"))
        assertEquals(listOf("A", "B"), bridge.getStringList("li").toList())
        assertEquals("Second", bridge.getString("h1", "<h1>Second</h1>"))
        assertEquals(listOf("X", "Y"), bridge.getStringList("li", "<li>X</li><li>Y</li>").toList())
        bridge.setContent("<p>Updated</p>", "https://reader.example.test/next")
        assertEquals("Updated", bridge.getString("p"))
        assertEquals("https://reader.example.test/next", bridge.setBaseUrl("https://reader.example.test/next"))
        assertEquals("https://reader.example.test/final", bridge.setRedirectUrl("https://reader.example.test/final"))
    }

    @Test
    fun webViewBridgePassesPreviousCaptureGroupsToStringAndStringList() {
        val context = SourceWebViewAnalyzeRuleContext(
            content = """<i data-key="foo">Foo</i><i data-key="bar">Bar</i>""",
            baseUrl = "https://reader.example.test/book/",
        )
        val bridge = SourceWebViewJavaBridge(
            sourceId = "web-source-A",
            keyValueStore = InMemorySourceScriptKeyValueStore,
            userAgent = "test-agent",
            analyzeRuleContext = context,
        )
        val captures = """["whole","foo"]"""
        assertEquals(
            "Foo",
            bridge.getStringWithPreviousResultJson("@CSS:[data-key='$1']@text", null, false, captures),
        )
        assertEquals(
            listOf("Foo"),
            bridge.getStringListWithPreviousResultJson("@CSS:[data-key='$1']@text", null, false, captures).toList(),
        )
    }

    @Test
    fun analyzeRuleGetStringSupportsPinnedUnescapeBooleanOverload() {
        val context = SourceWebViewAnalyzeRuleContext(
            content = """{"name":"Tom &amp; Jerry &#x1F431;"}""",
            baseUrl = "https://reader.example.test/book/",
        )
        val bridge = SourceWebViewJavaBridge(
            sourceId = "web-source-A",
            keyValueStore = InMemorySourceScriptKeyValueStore,
            userAgent = "test-agent",
            analyzeRuleContext = context,
        )

        assertEquals("Tom &amp; Jerry &#x1F431;", bridge.getString("$.name", false))
        assertEquals("Tom & Jerry 🐱", bridge.getString("$.name", true))
        assertEquals("Tom & Jerry 🐱", bridge.getString("$.name"))
    }

    @Test
    fun analyzeRuleBaseUrlTracksDocumentBaseUntilExplicitRedirectOverride() {
        val context = SourceWebViewAnalyzeRuleContext(
            content = """<a href="next">Next</a>""",
            baseUrl = "https://reader.example.test/book/",
        )
        val bridge = SourceWebViewJavaBridge(
            sourceId = "web-source-A",
            keyValueStore = InMemorySourceScriptKeyValueStore,
            userAgent = "test-agent",
            analyzeRuleContext = context,
        )
        assertEquals("https://reader.example.test/book/next", bridge.getString("a@href"))
        bridge.setBaseUrl("https://reader.example.test/section/")
        assertEquals("https://reader.example.test/section/next", bridge.getString("a@href"))
        bridge.setRedirectUrl("https://cdn.example.test/chapter/")
        assertEquals("https://cdn.example.test/chapter/next", bridge.getString("a@href"))
    }

    @Test
    fun analyzeRuleSourceRulePutGetAndNestedSelectorInterpolationFollowUpstreamOrder() {
        val variables = linkedMapOf<String, String>()
        variables["external"] = "persisted"
        val context = SourceWebViewAnalyzeRuleContext(
            content = """<h1 class="title">Book</h1><div id="Book">Selected</div>""",
            baseUrl = "https://reader.example.test/book/",
            variableReader = { variables[it] },
            variableWriter = { key, value -> variables[key] = value },
        )

        assertEquals("Selected", context.getString("""#{{@.title@text}}@text"""))
        assertEquals(
            "Book",
            context.getString("""@put:{"savedTitle":"@.title@text"}@.title@text##Book##@get:{savedTitle}"""),
        )
        assertEquals("Book", variables["savedTitle"])
        assertEquals(
            "persisted",
            context.getString("""@.title@text##Book##@get:{external}"""),
        )
    }

    @Test
    fun analyzeRuleReplacementAndUrlModesMatchSourceRuleContract() {
        val context = SourceWebViewAnalyzeRuleContext(
            content = """<p>Old Old</p><a href="next">Next</a>""",
            baseUrl = "https://reader.example.test/book/",
        )
        assertEquals("New New", context.getString("""p@text##Old##New"""))
        assertEquals("New Old", context.getString("""p@text##Old##New##"""))
        assertEquals("https://reader.example.test/book/", context.getString("missing", null, true))
        assertEquals(
            listOf("https://reader.example.test/book/next"),
            context.getStringList("a@href", null, true).toList(),
        )
    }

    @Test
    fun analyzeRuleElementApisRetainElementWrappersAndRegexCaptureGroups() {
        val context = SourceWebViewAnalyzeRuleContext(
            content = """<ul><li>A</li><li>B</li></ul>""",
            baseUrl = "https://reader.example.test/book/",
        )
        val elements = context.getElements("li")
        assertEquals(listOf("A", "B"), elements.map { (it as LegadoSourceElement).text() })
        val selected = context.getElement("li") as LegadoSourceElementList
        assertEquals(2, selected.size)
        assertEquals("A", selected.first()?.text())
        assertEquals(
            listOf("<li>A</li>", "<li>", "A"),
            context.getElement(":(<li>)([A-Z])</li>") as List<String>,
        )
        assertEquals(
            listOf(
                listOf("<li>A</li>", "<li>", "A"),
                listOf("<li>B</li>", "<li>", "B"),
            ),
            context.getElements(":(<li>)([A-Z])</li>"),
        )
    }

    @Test
    fun webViewBridgeExposesAnalyzeRuleElementMethods() {
        val context = SourceWebViewAnalyzeRuleContext(
            content = "<ul><li>A</li><li>B</li></ul>",
            baseUrl = "https://reader.example.test/book/",
        )
        val bridge = SourceWebViewJavaBridge(
            sourceId = "web-source-A",
            keyValueStore = InMemorySourceScriptKeyValueStore,
            userAgent = "test-agent",
            analyzeRuleContext = context,
        )

        val selected = bridge.getElement("li") as LegadoSourceElementList
        assertEquals(2, selected.size)
        val values = bridge.getElements("li")
        assertEquals(2, values.size)
        assertEquals(listOf("A", "B"), values.map { (it as LegadoSourceElement).text() })
        val singleWire = com.google.gson.JsonParser.parseString(bridge.getElementJson("li")).asJsonObject
        assertEquals("cssCollection", singleWire.get("__badcatType").asString)
        val listWire = com.google.gson.JsonParser.parseString(bridge.getElementsJson("li")).asJsonObject
        assertEquals("cssCollection", listWire.get("__badcatType").asString)
        assertEquals(2, listWire.getAsJsonArray("items").size())
    }

    @Test
    fun cssElementFacadeDelegatesSelectionAndAccessorsToNativeJsoupNode() {
        val context = SourceWebViewAnalyzeRuleContext(
            content = "<ul><li class='entry'>A</li><li>B</li></ul>",
            baseUrl = "https://reader.example.test/",
        )
        val bridge = SourceWebViewJavaBridge(
            sourceId = "web-source-A",
            keyValueStore = InMemorySourceScriptKeyValueStore,
            userAgent = "test-agent",
            analyzeRuleContext = context,
        )
        val selected = bridge.getElement("li") as LegadoSourceElementList
        val first = selected.first()!!
        val token = context.registerCssNode(first)

        val selfMatch = com.google.gson.JsonParser.parseString(
            bridge.cssNodeCallJson(token, "select", """["li"]"""),
        ).asJsonObject
        assertEquals("cssElement", selfMatch.get("__badcatType").asString)
        val selectedToken = selfMatch.get("nodeToken").asString
        val selectedSize = com.google.gson.JsonParser.parseString(
            bridge.cssNodeCallJson(selectedToken, "size", "[]"),
        )
        assertEquals(1, selectedSize.asInt)

        val text = com.google.gson.JsonParser.parseString(
            bridge.cssNodeCallJson(token, "text", "[]"),
        )
        assertEquals("A", text.asString)
        val className = com.google.gson.JsonParser.parseString(
            bridge.cssNodeCallJson(token, "attr", """["class"]"""),
        )
        assertEquals("entry", className.asString)
        val parent = com.google.gson.JsonParser.parseString(
            bridge.cssNodeCallJson(token, "parent", "[]"),
        ).asJsonObject
        assertTrue(parent.get("html").asString.startsWith("<ul"))
    }

    @Test
    fun cssElementFacadeRetainsOriginalParentAndAncestorContext() {
        val context = SourceWebViewAnalyzeRuleContext(
            content = "<main><ul><li>A</li><li>B</li></ul></main>",
            baseUrl = "https://reader.example.test/",
        )
        val selected = context.getElements("li").first() as LegadoSourceElement
        assertEquals("ul", selected.parent()?.tagName())
        assertEquals(listOf("ul", "main"), selected.parents().map { it.tagName() }.take(2))
        assertEquals("B", selected.next()?.text())
        assertEquals("B", selected.siblings().first()?.text())
    }

    @Test
    fun setContentInvalidatesPreviousCssAndXPathNodeHandles() {
        val context = SourceWebViewAnalyzeRuleContext(
            content = "<p>old</p>",
            baseUrl = "https://reader.example.test/",
        )
        val css = context.getElements("p").first() as LegadoSourceElement
        val cssHandle = context.registerCssNode(css)
        val xpath = context.getElements("@xpath://p").first() as LegadoXPathNodeValue
        val xpathHandle = context.registerXPathNode(xpath)

        context.setContent("<p>new</p>")
        assertFailsWith<IllegalArgumentException> {
            context.callCssNode(cssHandle, "text", emptyList())
        }
        assertFailsWith<IllegalArgumentException> {
            context.selectXPathNode(xpathHandle, ".", firstOnly = true)
        }
    }

    @Test
    fun getElementJsonReceivesPreviousCaptureListFromWebViewResult() {
        val context = SourceWebViewAnalyzeRuleContext(
            content = "<ul><li data-key='foo'>Foo</li><li data-key='$1'>Literal</li></ul>",
            baseUrl = "https://reader.example.test/",
        )
        val bridge = SourceWebViewJavaBridge(
            sourceId = "web-source-A",
            keyValueStore = InMemorySourceScriptKeyValueStore,
            userAgent = "test-agent",
            analyzeRuleContext = context,
        )
        val result = com.google.gson.JsonParser.parseString(
            bridge.getElementWithPreviousResultJson("@CSS:[data-key='$1']", """["whole","foo"]"""),
        ).asJsonObject
        assertEquals("cssCollection", result.get("__badcatType").asString)
        assertEquals("Foo", result.getAsJsonArray("items")[0].asJsonObject.get("html").asString.substringAfter(">").substringBefore("<"))
    }

    @Test
    fun getElementWithPreviousResultUsesFirstMatchFromNestedRegexCaptureCollections() {
        val context = SourceWebViewAnalyzeRuleContext(
            content = "<ul><li data-key='foo'>Foo</li><li data-key='bar'>Bar</li></ul>",
            baseUrl = "https://reader.example.test/",
        )
        val bridge = SourceWebViewJavaBridge(
            sourceId = "web-source-A",
            keyValueStore = InMemorySourceScriptKeyValueStore,
            userAgent = "test-agent",
            analyzeRuleContext = context,
        )

        val result = com.google.gson.JsonParser.parseString(
            bridge.getElementWithPreviousResultJson(
                "@CSS:[data-key='$1']",
                """[["whole","foo"],["whole","bar"]]""",
            ),
        ).asJsonObject

        assertEquals("cssCollection", result.get("__badcatType").asString)
        assertEquals(
            "Foo",
            result.getAsJsonArray("items")[0].asJsonObject.get("html").asString
                .substringAfter(">").substringBefore("<"),
        )
    }

    @Test
    fun xpathNodeFacadeDelegatesNestedSelectionToPinnedParserNode() {
        val context = SourceWebViewAnalyzeRuleContext(
            content = "<root><item><b>A</b></item><item><b>B</b></item></root>",
            baseUrl = "https://reader.example.test/",
        )
        val bridge = SourceWebViewJavaBridge(
            sourceId = "web-source-A",
            keyValueStore = InMemorySourceScriptKeyValueStore,
            userAgent = "test-agent",
            analyzeRuleContext = context,
        )
        val first = bridge.getElements("@xpath://item").first() as LegadoXPathNodeValue
        val token = context.registerXPathNode(first)
        val nestedJson = com.google.gson.JsonParser.parseString(
            bridge.xpathNodeSelectJson(token, ".//b", false),
        ).asJsonArray
        assertEquals(1, nestedJson.size())
        assertEquals("xpathNode", nestedJson[0].asJsonObject.get("__badcatType").asString)
        assertEquals("<b>A</b>", nestedJson[0].asJsonObject.get("text").asString)

        val firstJson = com.google.gson.JsonParser.parseString(
            bridge.xpathNodeSelectJson(token, ".//b", true),
        ).asJsonObject
        assertEquals("xpathNode", firstJson.get("__badcatType").asString)
        assertEquals("<b>A</b>", firstJson.get("text").asString)
    }

    @Test
    fun analyzeRuleSynchronousSelectorsFailClosedWhenContextOrRuleIsUnsupported() {
        val noContext = SourceWebViewJavaBridge(
            sourceId = "web-source-A",
            keyValueStore = InMemorySourceScriptKeyValueStore,
            userAgent = "test-agent",
        )
        assertFailsWith<UnsupportedOperationException> { noContext.getString("h1") }
        val context = SourceWebViewAnalyzeRuleContext("<p>text</p>", "https://reader.example.test/")
        val bridge = SourceWebViewJavaBridge(
            sourceId = "web-source-A",
            keyValueStore = InMemorySourceScriptKeyValueStore,
            userAgent = "test-agent",
            analyzeRuleContext = context,
        )
        assertFailsWith<IllegalArgumentException> { bridge.getString("@js: return 'not supported'") }
    }


    @Test
    fun analyzeRuleJavaScriptInterpolationDelegatesToRhinoWithPreviousResult() {
        var invocation: Triple<String, String, String>? = null
        val context = SourceWebViewAnalyzeRuleContext(
            content = "<h1>First</h1>",
            baseUrl = "https://reader.example.test/book/",
            javascriptEvaluator = { script, previousJson ->
                invocation = Triple(script, previousJson, "rhino")
                "h1"
            },
        )

        assertEquals("First", context.getString("{{result[1]}}@text", null, false, listOf("", "h1")))
        assertEquals(Triple("result[1]", """["","h1"]""", "rhino"), invocation)
    }

    @Test
    fun analyzeRuleJavaScriptInterpolationFailsClosedWithoutRhinoHost() {
        val context = SourceWebViewAnalyzeRuleContext(
            content = "<h1>First</h1>",
            baseUrl = "https://reader.example.test/book/",
        )
        assertFailsWith<UnsupportedOperationException> {
            context.getString("{{'h1'}}@text")
        }
    }
    @Test
    fun zipStringContentSupportsHexAndSourceScopedUrlDownloadWithCharsetOverload() {
        val archiveOut = java.io.ByteArrayOutputStream()
        java.util.zip.ZipOutputStream(archiveOut).use { zip ->
            zip.putNextEntry(java.util.zip.ZipEntry("chapter.txt"))
            zip.write("章节".toByteArray(Charsets.UTF_8))
            zip.closeEntry()
        }
        val archive = archiveOut.toByteArray()
        var rpcCall: Pair<String, List<String?>>? = null
        val bridge = SourceWebViewJavaBridge(
            sourceId = "web-source-zip",
            keyValueStore = InMemorySourceScriptKeyValueStore,
            userAgent = "test-agent",
            syncRpcRequest = { function, args ->
                rpcCall = function to args
                "/opaque/archive.zip"
            },
            fileReadBytesHandler = { path ->
                assertEquals("/opaque/archive.zip", path)
                archive
            },
        )
        val hex = archive.joinToString("") { "%02x".format(it) }
        assertEquals("章节", bridge.getZipStringContent(hex, "chapter.txt"))
        assertEquals("章节", bridge.getZipStringContent("https://example.test/archive.zip", "chapter.txt", "UTF-8"))
        assertEquals("downloadFile" to listOf("https://example.test/archive.zip"), rpcCall)

        val dataUri = "data:application/zip;base64," +
            java.util.Base64.getEncoder().encodeToString(archive)
        assertEquals("章节", bridge.getZipStringContent(dataUri, "chapter.txt"))
        assertEquals("downloadFile" to listOf(dataUri), rpcCall)
        assertEquals("", bridge.getZipStringContent(hex, "missing.txt"))
    }

    @Test
    fun importScriptBase64DataUriDownloadsThenReadsFromSourcePrivateStore() {
        val dataUri = "data:text/plain;base64," +
            java.util.Base64.getEncoder().encodeToString("var answer = 42;".toByteArray(Charsets.UTF_8))
        val calls = mutableListOf<Pair<String, List<String?>>>()
        val bridge = SourceWebViewJavaBridge(
            sourceId = "web-source-import-data",
            keyValueStore = InMemorySourceScriptKeyValueStore,
            userAgent = "test-agent",
            syncRpcRequest = { function, args ->
                calls += function to args
                "/opaque/imported-script.ext"
            },
            fileReadHandler = { path, charset ->
                assertEquals("/opaque/imported-script.ext", path)
                assertEquals(null, charset)
                "var answer = 42;"
            },
        )

        assertEquals("var answer = 42;", bridge.importScript(dataUri))
        assertEquals<List<Pair<String, List<String?>>>>(listOf("downloadFile" to listOf(dataUri)), calls)
    }

    @Test
    fun synchronousBatchMethodsForwardJsonAndRateLimitOptions() {
        val calls = mutableListOf<Pair<String, List<String?>>>()
        val bridge = SourceWebViewJavaBridge(
            sourceId = "web-source-batch",
            keyValueStore = InMemorySourceScriptKeyValueStore,
            userAgent = "test-agent",
            syncRpcRequest = { function, args ->
                calls += function to args
                "[]"
            },
        )

        assertEquals("[]", bridge.ajaxAllJson("""["https://a.test","https://b.test"]""", true))
        assertEquals("[]", bridge.ajaxTestAllJson("""["https://a.test"]""", 2500, false))
        val expectedCalls: List<Pair<String, List<String?>>> = listOf(
            "ajaxAll" to listOf("""["https://a.test","https://b.test"]""", "true"),
            "ajaxTestAll" to listOf("""["https://a.test"]""", "2500", "false"),
        )
        assertEquals(expectedCalls, calls)
    }

}
