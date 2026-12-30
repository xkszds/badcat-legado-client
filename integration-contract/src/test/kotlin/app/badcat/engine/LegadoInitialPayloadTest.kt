package app.badcat.engine

import com.google.gson.internal.LinkedTreeMap
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertIs
import kotlin.test.assertSame

class LegadoInitialPayloadTest {

    private class RecordingContext(
        private val jsValue: Any? = "script",
        private val jsFailure: Exception? = null,
        private val nestedValue: String = "nested",
    ) : LegadoSourceRuleContext {
        override val sourceRuleParserSession = LegadoSourceRuleParser.Session()
        val puts = mutableListOf<Pair<String, String>>()
        val jsScripts = mutableListOf<String>()
        var jsContent: Any? = null
        override fun getVariable(name: String): String = ""
        override fun putVariable(name: String, value: String) {
            puts += name to value
        }
        override fun evaluateNestedRule(rule: String, content: Any?): EngineResult<String> =
            EngineResult.Success(nestedValue)
        override fun evaluateJavaScript(script: String, content: Any?): EngineResult<String> {
            jsFailure?.let { throw it }
            return EngineResult.Success("script")
        }
        override fun evaluateJavaScriptResult(script: String, content: Any?): EngineResult<Any?> {
            jsFailure?.let { throw it }
            jsScripts += script
            jsContent = content
            return EngineResult.Success(jsValue)
        }
    }

    @Test
    fun classifiesOnlyTheExactGsonLinkedTreeMapRuntimeType() {
        val raw = LinkedTreeMap<String, Any?>().apply {
            put("title", "Map title")
        }
        val classified = assertIs<EngineResult.Success<LegadoInitialPayload.LinkedTreeMapPayload>>(
            LegadoInitialPayload.linkedTreeMap(raw),
        ).value
        assertSame(raw, classified.raw)

        val rejected = LegadoInitialPayload.linkedTreeMap(linkedMapOf("title" to "not pinned"))
        assertIs<EngineResult.Failure>(rejected)
    }

    @Test
    fun linkedTreeMapInitialContentUsesOnlyTheFirstRuleKey() {
        val raw = LinkedTreeMap<String, Any?>().apply {
            put("title", "wrong stripped-key value")
            put("title##Map##Changed", "Map title")
            put("other", "ignored")
        }
        val payload = assertIs<EngineResult.Success<LegadoInitialPayload.LinkedTreeMapPayload>>(
            LegadoInitialPayload.linkedTreeMap(raw),
        ).value
        val context = RecordingContext()
        val document = SourceDocument(
            url = "https://reader.example/book",
            body = "body must not replace the original map",
            initialPayload = payload,
        )

        val result = LegadoRuleExpressionDispatcher.evaluateSourceRuleString(
            document = document,
            sourceRule = """@put:{"stored":"should-not-run"}title##Map##Changed""",
            context = context,
        )

        assertEquals("Map title", assertIs<EngineResult.Success<String>>(result).value)
        assertEquals(emptyList(), context.puts)
    }

    @Test
    fun linkedTreeMapUrlModeRetainsBaseAndRedirectResolutionContext() {
        val raw = LinkedTreeMap<String, Any?>().apply {
            put("bookUrl", "/book/42")
            put("emptyUrl", "")
        }
        val payload = assertIs<EngineResult.Success<LegadoInitialPayload.LinkedTreeMapPayload>>(
            LegadoInitialPayload.linkedTreeMap(raw),
        ).value
        val document = SourceDocument(
            url = "https://reader.example/search",
            body = "{}",
            contentType = "application/json",
            initialPayload = payload,
        )

        val relative = LegadoRuleExpressionDispatcher.evaluateSourceRuleUrl(
            document = document,
            sourceRule = "bookUrl",
            baseUrl = "https://reader.example/",
            redirectUrl = java.net.URL("https://reader.example/search"),
            context = RecordingContext(),
        )
        val empty = LegadoRuleExpressionDispatcher.evaluateSourceRuleUrl(
            document = document,
            sourceRule = "emptyUrl",
            baseUrl = "https://reader.example/base/",
            redirectUrl = java.net.URL("https://reader.example/search"),
            context = RecordingContext(),
        )

        assertEquals(
            "https://reader.example/book/42",
            assertIs<EngineResult.Success<String>>(relative).value,
        )
        assertEquals(
            "https://reader.example/base/",
            assertIs<EngineResult.Success<String>>(empty).value,
        )
    }

    @Test
    fun linkedTreeMapListShortcutPreservesListAndUrlNormalization() {
        val raw = LinkedTreeMap<String, Any?>().apply {
            put("items", listOf("A", "B", "A"))
            put("urls", listOf("/one", "/two", "/one"))
        }
        val payload = assertIs<EngineResult.Success<LegadoInitialPayload.LinkedTreeMapPayload>>(
            LegadoInitialPayload.linkedTreeMap(raw),
        ).value
        val document = SourceDocument(
            url = "https://reader.example/search",
            body = "{}",
            contentType = "application/json",
            initialPayload = payload,
        )

        val items = LegadoInitialPayloadEvaluator.evaluateList(
            document, "items", RecordingContext(),
        )
        val urls = LegadoRuleExpressionDispatcher.evaluateSourceRuleUrls(
            document = document,
            sourceRule = "urls",
            context = RecordingContext(),
            redirectUrl = java.net.URL("https://reader.example/search"),
        )

        assertEquals(listOf("A", "B", "A"), assertIs<EngineResult.Success<List<String>?>>(items).value)
        assertEquals(
            listOf("https://reader.example/one", "https://reader.example/two"),
            assertIs<EngineResult.Success<List<String>?>>(urls).value,
        )
    }

    @Test
    fun linkedTreeMapListShortcutExecutesOnlyTheFirstSourceRuleSegment() {
        val raw = LinkedTreeMap<String, Any?>().apply {
            put("items", listOf("first"))
            put("second", listOf("must-not-run"))
        }
        val payload = assertIs<EngineResult.Success<LegadoInitialPayload.LinkedTreeMapPayload>>(
            LegadoInitialPayload.linkedTreeMap(raw),
        ).value
        val context = RecordingContext()

        val result = LegadoInitialPayloadEvaluator.evaluateList(
            SourceDocument("https://reader.example/", "ignored", initialPayload = payload),
            "items<js>second()</js>",
            context,
        )

        assertEquals(listOf("first"), assertIs<EngineResult.Success<List<String>?>>(result).value)
        assertEquals(emptyList(), context.puts)
        assertEquals(emptyList(), context.jsScripts)
    }

    @Test
    fun nativeObjectListShortcutExecutesOnlyTheFirstSourceRuleSegment() {
        val raw = Any()
        var propertyLookups = 0
        val payload = LegadoInitialPayload.NativeObjectPayload(
            raw = raw,
            readProperty = { actual, key ->
                assertSame(raw, actual)
                propertyLookups++
                assertEquals("items", key)
                EngineResult.Success(listOf("/first", "/second", "/first"))
            },
            evaluateJsonPath = { _, _ -> EngineResult.Success(null) },
        )
        val context = RecordingContext()

        val result = LegadoRuleExpressionDispatcher.evaluateSourceRuleUrls(
            document = SourceDocument(
                "https://reader.example/catalog/",
                "ignored",
                initialPayload = payload,
            ),
            sourceRule = "items<js>second()</js>",
            context = context,
            redirectUrl = java.net.URL("https://reader.example/catalog/list"),
        )

        assertEquals(
            listOf("https://reader.example/first", "https://reader.example/second"),
            assertIs<EngineResult.Success<List<String>?>>(result).value,
        )
        assertEquals(1, propertyLookups)
        assertEquals(emptyList(), context.jsScripts)
    }

    @Test
    fun nativeObjectListAndScalarShareSessionCacheAcrossContentJsonModes() {
        val raw = Any()
        var jsonCalls = 0
        var propertyCalls = 0
        val payload = LegadoInitialPayload.NativeObjectPayload(
            raw = raw,
            readProperty = { _, _ ->
                propertyCalls++
                EngineResult.Success("property")
            },
            evaluateJsonPath = { actual, expression ->
                assertSame(raw, actual)
                assertEquals("items", expression)
                jsonCalls++
                EngineResult.Success(if (jsonCalls == 1) listOf("one", "two") else "scalar")
            },
        )
        val context = RecordingContext()
        val document = SourceDocument("https://reader.example/", "ignored", initialPayload = payload)

        val listResult = LegadoInitialPayloadEvaluator.evaluateList(
            document = document,
            sourceRule = "items",
            context = context,
            contentIsJson = true,
        )
        val scalarResult = LegadoInitialPayloadEvaluator.evaluateScalar(
            document = document,
            sourceRule = "items",
            context = context,
            contentIsJson = false,
        )

        assertEquals(listOf("one", "two"), assertIs<EngineResult.Success<List<String>?>>(listResult).value)
        assertEquals("scalar", assertIs<EngineResult.Success<String>>(scalarResult).value)
        assertEquals(2, jsonCalls)
        assertEquals(0, propertyCalls)
    }

    @Test
    fun nativeObjectListShortcutUsesExpandedMultiParameterRuleInsteadOfPropertyLookup() {
        val raw = Any()
        var propertyLookups = 0
        val payload = LegadoInitialPayload.NativeObjectPayload(
            raw = raw,
            readProperty = { _, _ ->
                propertyLookups++
                EngineResult.Success("unexpected property")
            },
            evaluateJsonPath = { _, _ -> EngineResult.Success(null) },
        )

        val result = LegadoInitialPayloadEvaluator.evaluateList(
            SourceDocument("https://reader.example/", "ignored", initialPayload = payload),
            "prefix{{value}}suffix<js>later()</js>",
            RecordingContext(),
        )

        assertEquals(
            listOf("prefixscriptsuffix"),
            assertIs<EngineResult.Success<List<String>?>>(result).value,
        )
        assertEquals(0, propertyLookups)
    }

    @Test
    fun nativeObjectListShortcutCountsZeroCaptureAsASeparateParameter() {
        val raw = Any()
        var propertyLookups = 0
        val payload = LegadoInitialPayload.NativeObjectPayload(
            raw = raw,
            readProperty = { _, _ ->
                propertyLookups++
                EngineResult.Success("unexpected property")
            },
            evaluateJsonPath = { _, _ -> EngineResult.Success(null) },
        )

        val result = LegadoInitialPayloadEvaluator.evaluateList(
            SourceDocument("https://reader.example/", "ignored", initialPayload = payload),
            "prefix\$0suffix",
            RecordingContext(),
        )

        assertEquals(
            listOf("prefix\$0suffix"),
            assertIs<EngineResult.Success<List<String>?>>(result).value,
        )
        assertEquals(0, propertyLookups)
    }

    @Test
    fun nativeObjectListShortcutRetainsRawPayloadForPropertyReader() {
        val raw = Any()
        val payload = LegadoInitialPayload.NativeObjectPayload(
            raw = raw,
            readProperty = { actual, key ->
                assertSame(raw, actual)
                assertEquals("items", key)
                EngineResult.Success(listOf("one", "two"))
            },
            evaluateJsonPath = { _, _ -> EngineResult.Success(emptyList<String>()) },
        )
        val document = SourceDocument(
            url = "https://reader.example/book",
            body = "not the native object",
            initialPayload = payload,
        )

        val result = LegadoInitialPayloadEvaluator.evaluateList(
            document, "items", RecordingContext(),
        )

        assertEquals(
            listOf("one", "two"),
            assertIs<EngineResult.Success<List<String>?>>(result).value,
        )
    }

    @Test
    fun missingExplicitInitialPayloadFailsClosedInsteadOfGuessingFromBody() {
        val result = LegadoInitialPayloadEvaluator.evaluateScalar(
            document = SourceDocument("https://reader.example/", "plain body"),
            sourceRule = "title",
            context = RecordingContext(),
        )
        assertEquals(
            EngineErrorCode.UNSUPPORTED_RULE,
            assertIs<EngineResult.Failure>(result).code,
        )
    }

    @Test
    fun nativeObjectDirectKeyLookupKeepsOriginalObjectIdentity() {
        val raw = Any()
        val payload = LegadoInitialPayload.NativeObjectPayload(
            raw = raw,
            readProperty = { actual, key ->
                assertSame(raw, actual)
                assertEquals("title", key)
                EngineResult.Success("Native title")
            },
            evaluateJsonPath = { _, _ -> EngineResult.Success("unused") },
        )
        val document = SourceDocument(
            url = "https://reader.example/book",
            body = "body is not the object payload",
            contentType = "application/json",
            initialPayload = payload,
        )

        val result = LegadoInitialPayloadEvaluator.evaluateScalar(
            document = document,
            sourceRule = "title",
            context = RecordingContext(),
        )

        assertEquals("Native title", assertIs<EngineResult.Success<String>>(result).value)
    }

    @Test
    fun nativeObjectJavaScriptShortcutPassesTheOriginalPayloadAndKeepsRawResult() {
        val raw = Any()
        val jsValue = linkedMapOf("value" to 7)
        val payload = LegadoInitialPayload.NativeObjectPayload(
            raw = raw,
            readProperty = { _, _ -> EngineResult.Success(null) },
            evaluateJsonPath = { _, _ -> EngineResult.Success(null) },
        )
        val context = RecordingContext(jsValue)
        val document = SourceDocument(
            url = "https://reader.example/book",
            body = "not the native object",
            initialPayload = payload,
        )

        val result = LegadoRuleExpressionDispatcher.evaluateSourceRuleString(
            document = document,
            sourceRule = "@js:result",
            context = context,
        )

        assertSame(raw, context.jsContent)
        assertEquals(jsValue.toString(), assertIs<EngineResult.Success<String>>(result).value)
    }

    @Test
    fun nativeObjectJsonShortcutDelegatesWithOriginalPayloadIdentity() {
        val raw = Any()
        val payload = LegadoInitialPayload.NativeObjectPayload(
            raw = raw,
            readProperty = { _, _ -> EngineResult.Success(null) },
            evaluateJsonPath = { actual, expression ->
                assertSame(raw, actual)
                assertEquals("$.title", expression)
                EngineResult.Success("JSON title")
            },
        )
        val document = SourceDocument(
            url = "https://reader.example/book",
            body = "not the native object",
            contentType = "application/json",
            initialPayload = payload,
        )

        val result = LegadoRuleExpressionDispatcher.evaluateSourceRuleString(
            document = document,
            sourceRule = "@Json: $.title",
            context = RecordingContext(),
        )

        assertEquals("JSON title", assertIs<EngineResult.Success<String>>(result).value)
    }

    @Test
    fun nativeObjectMakeUpRuleParameterCountUsesExpandedRuleInsteadOfPropertyLookup() {
        val raw = Any()
        var propertyLookups = 0
        val payload = LegadoInitialPayload.NativeObjectPayload(
            raw = raw,
            readProperty = { _, _ ->
                propertyLookups++
                EngineResult.Success("unexpected property")
            },
            evaluateJsonPath = { _, _ -> EngineResult.Success(null) },
        )
        val result = LegadoInitialPayloadEvaluator.evaluateScalar(
            document = SourceDocument("https://reader.example/", "ignored", initialPayload = payload),
            sourceRule = "prefix{{value}}suffix",
            context = RecordingContext(),
        )

        assertEquals(
            "prefixscriptsuffix",
            assertIs<EngineResult.Success<String>>(result).value,
        )
        assertEquals(0, propertyLookups)
    }

    @Test
    fun nativeObjectPropertyCallbackExceptionBecomesTypedFailure() {
        val payload = LegadoInitialPayload.NativeObjectPayload(
            raw = Any(),
            readProperty = { _, _ -> throw IllegalStateException("property failed") },
            evaluateJsonPath = { _, _ -> EngineResult.Success(null) },
        )

        val result = LegadoInitialPayloadEvaluator.evaluateScalar(
            SourceDocument("https://reader.example/", "ignored", initialPayload = payload),
            "title",
            RecordingContext(),
        )

        val failure = assertIs<EngineResult.Failure>(result)
        assertEquals(EngineErrorCode.UNKNOWN, failure.code)
        assertEquals("property failed", failure.cause?.message)
    }

    @Test
    fun nativeObjectJsonPathCallbackExceptionMatchesUpstreamEmptyFallback() {
        val payload = LegadoInitialPayload.NativeObjectPayload(
            raw = Any(),
            readProperty = { _, _ -> EngineResult.Success(null) },
            evaluateJsonPath = { _, _ -> throw IllegalArgumentException("json path failed") },
        )

        val result = LegadoInitialPayloadEvaluator.evaluateScalar(
            SourceDocument("https://reader.example/", "ignored", initialPayload = payload),
            "@Json:$.title",
            RecordingContext(),
        )

        assertEquals("", assertIs<EngineResult.Success<String>>(result).value)
    }

    @Test
    fun nativeObjectJavaScriptCallbackExceptionBecomesTypedFailure() {
        val payload = LegadoInitialPayload.NativeObjectPayload(
            raw = Any(),
            readProperty = { _, _ -> EngineResult.Success(null) },
            evaluateJsonPath = { _, _ -> EngineResult.Success(null) },
        )

        val result = LegadoInitialPayloadEvaluator.evaluateScalar(
            SourceDocument("https://reader.example/", "ignored", initialPayload = payload),
            "@js:result",
            RecordingContext(jsFailure = IllegalStateException("javascript failed")),
        )

        val failure = assertIs<EngineResult.Failure>(result)
        assertEquals(EngineErrorCode.UNKNOWN, failure.code)
        assertEquals("javascript failed", failure.cause?.message)
    }

    @Test
    fun nativeObjectMakeUpRuleCallbackExceptionBecomesTypedFailure() {
        val payload = LegadoInitialPayload.NativeObjectPayload(
            raw = Any(),
            readProperty = { _, _ -> EngineResult.Success(null) },
            evaluateJsonPath = { _, _ -> EngineResult.Success(null) },
        )

        val result = LegadoInitialPayloadEvaluator.evaluateScalar(
            SourceDocument("https://reader.example/", "ignored", initialPayload = payload),
            "prefix{{value}}suffix",
            RecordingContext(jsFailure = IllegalStateException("makeUpRule failed")),
        )

        val failure = assertIs<EngineResult.Failure>(result)
        assertEquals(EngineErrorCode.UNKNOWN, failure.code)
        assertEquals("makeUpRule failed", failure.cause?.message)
    }

    @Test
    fun nativeObjectPropertyCallbackCancellationIsNotConvertedToFailure() {
        val payload = LegadoInitialPayload.NativeObjectPayload(
            raw = Any(),
            readProperty = { _, _ -> throw java.util.concurrent.CancellationException("cancelled") },
            evaluateJsonPath = { _, _ -> EngineResult.Success(null) },
        )

        assertFailsWith<java.util.concurrent.CancellationException> {
            LegadoInitialPayloadEvaluator.evaluateScalar(
                SourceDocument("https://reader.example/", "ignored", initialPayload = payload),
                "title",
                RecordingContext(),
            )
        }
    }

    @Test
    fun linkedTreeMapMissingListKeyPreservesNullInsteadOfEmptyList() {
        val raw = LinkedTreeMap<String, Any?>()
        val payload = assertIs<EngineResult.Success<LegadoInitialPayload.LinkedTreeMapPayload>>(
            LegadoInitialPayload.linkedTreeMap(raw),
        ).value
        val result = LegadoInitialPayloadEvaluator.evaluateList(
            SourceDocument("https://reader.example/", "{}", initialPayload = payload),
            "missing",
            RecordingContext(),
        )

        assertEquals(null, assertIs<EngineResult.Success<List<String>?>>(result).value)
    }

    @Test
    fun linkedTreeMapScalarListResultPreservesUpstreamNullVersusUrlEmptyList() {
        val raw = LinkedTreeMap<String, Any?>().apply { put("count", 7) }
        val payload = assertIs<EngineResult.Success<LegadoInitialPayload.LinkedTreeMapPayload>>(
            LegadoInitialPayload.linkedTreeMap(raw),
        ).value
        val document = SourceDocument("https://reader.example/", "{}", initialPayload = payload)

        val plain = LegadoInitialPayloadEvaluator.evaluateList(
            document, "count", RecordingContext(),
        )
        val urls = LegadoInitialPayloadEvaluator.evaluateList(
            document = document,
            sourceRule = "count",
            context = RecordingContext(),
            isUrl = true,
            redirectUrl = java.net.URL("https://reader.example/"),
        )

        assertEquals(null, assertIs<EngineResult.Success<List<String>?>>(plain).value)
        assertEquals(emptyList(), assertIs<EngineResult.Success<List<String>?>>(urls).value)
    }

    @Test
    fun linkedTreeMapStringListResultSplitsLinesBeforeReturning() {
        val raw = LinkedTreeMap<String, Any?>().apply { put("items", "first\nsecond") }
        val payload = assertIs<EngineResult.Success<LegadoInitialPayload.LinkedTreeMapPayload>>(
            LegadoInitialPayload.linkedTreeMap(raw),
        ).value
        val result = LegadoInitialPayloadEvaluator.evaluateList(
            SourceDocument("https://reader.example/", "{}", initialPayload = payload),
            "items",
            RecordingContext(),
        )

        assertEquals(
            listOf("first", "second"),
            assertIs<EngineResult.Success<List<String>?>>(result).value,
        )
    }

    @Test
    fun urlListDispatcherPreservesNullForMissingInitialPayloadKey() {
        val raw = LinkedTreeMap<String, Any?>()
        val payload = assertIs<EngineResult.Success<LegadoInitialPayload.LinkedTreeMapPayload>>(
            LegadoInitialPayload.linkedTreeMap(raw),
        ).value
        val result = LegadoRuleExpressionDispatcher.evaluateSourceRuleUrls(
            document = SourceDocument("https://reader.example/", "{}", initialPayload = payload),
            sourceRule = "missing",
            redirectUrl = java.net.URL("https://reader.example/"),
            context = RecordingContext(),
        )

        assertEquals(null, assertIs<EngineResult.Success<List<String>?>>(result).value)
    }

    @Test
    fun linkedTreeMapScalarUnescapesHtmlEntitiesAfterStringification() {
        val raw = LinkedTreeMap<String, Any?>().apply {
            put("title", "Tom &amp; Jerry &#x4E2D;")
        }
        val payload = assertIs<EngineResult.Success<LegadoInitialPayload.LinkedTreeMapPayload>>(
            LegadoInitialPayload.linkedTreeMap(raw),
        ).value

        val result = LegadoInitialPayloadEvaluator.evaluateScalar(
            SourceDocument("https://reader.example/", "{}", initialPayload = payload),
            "title",
            RecordingContext(),
        )

        assertEquals("Tom & Jerry 中", assertIs<EngineResult.Success<String>>(result).value)
    }

    @Test
    fun nativeObjectScalarUnescapesHtmlEntitiesAfterReplacement() {
        val payload = LegadoInitialPayload.NativeObjectPayload(
            raw = Any(),
            readProperty = { _, _ -> EngineResult.Success("Tom &amp; Jerry") },
            evaluateJsonPath = { _, _ -> EngineResult.Success(null) },
        )

        val result = LegadoInitialPayloadEvaluator.evaluateScalar(
            SourceDocument("https://reader.example/", "ignored", initialPayload = payload),
            "title##Jerry##Mouse",
            RecordingContext(),
        )

        assertEquals("Tom & Mouse", assertIs<EngineResult.Success<String>>(result).value)
    }

    @Test
    fun nativeObjectJavaScriptListResultRemainsAListForGetStringList() {
        val raw = Any()
        val values = listOf("one", "two")
        val payload = LegadoInitialPayload.NativeObjectPayload(
            raw = raw,
            readProperty = { _, _ -> EngineResult.Success(null) },
            evaluateJsonPath = { _, _ -> EngineResult.Success(null) },
        )

        val result = LegadoInitialPayloadEvaluator.evaluateList(
            SourceDocument("https://reader.example/", "ignored", initialPayload = payload),
            "@js:result",
            RecordingContext(jsValue = values),
        )

        assertEquals<List<String?>?>(values, assertIs<EngineResult.Success<List<String>?>>(result).value)
    }

    @Test
    fun nativeObjectJsonPathListStringifiesNullItemsAndPreservesOrder() {
        val raw = Any()
        val values = listOf("first", null, "third")
        val payload = LegadoInitialPayload.NativeObjectPayload(
            raw = raw,
            readProperty = { _, _ -> EngineResult.Success(null) },
            evaluateJsonPath = { _, _ -> EngineResult.Success(values) },
        )

        val result = LegadoInitialPayloadEvaluator.evaluateList(
            SourceDocument("https://reader.example/", "ignored", initialPayload = payload),
            "@Json:$.items",
            RecordingContext(),
        )

        assertEquals(listOf("first", "null", "third"), assertIs<EngineResult.Success<List<String>?>>(result).value)
    }

    @Test
    fun nativeObjectListReplacementRunsPerItemAndPreservesOrder() {
        val payload = LegadoInitialPayload.NativeObjectPayload(
            raw = Any(),
            readProperty = { _, _ -> EngineResult.Success(listOf("old one", "old two")) },
            evaluateJsonPath = { _, _ -> EngineResult.Success(null) },
        )

        val result = LegadoInitialPayloadEvaluator.evaluateList(
            SourceDocument("https://reader.example/", "ignored", initialPayload = payload),
            "items##old##new",
            RecordingContext(),
        )

        assertEquals(
            listOf("new one", "new two"),
            assertIs<EngineResult.Success<List<String>?>>(result).value,
        )
    }

    @Test
    fun nativeObjectUrlListNormalizesAndDeduplicatesAfterReplacement() {
        val payload = LegadoInitialPayload.NativeObjectPayload(
            raw = Any(),
            readProperty = { _, _ -> EngineResult.Success(listOf("../one", "/two", "../one")) },
            evaluateJsonPath = { _, _ -> EngineResult.Success(null) },
        )

        val result = LegadoInitialPayloadEvaluator.evaluateList(
            document = SourceDocument("https://reader.example/catalog/", "ignored", initialPayload = payload),
            sourceRule = "urls",
            context = RecordingContext(),
            isUrl = true,
            redirectUrl = java.net.URL("https://reader.example/catalog/list"),
        )

        assertEquals(
            listOf("https://reader.example/one", "https://reader.example/two"),
            assertIs<EngineResult.Success<List<String>?>>(result).value,
        )
    }

    @Test
    fun nativeObjectGetStringListReturnsNullForRhinoNativeArrayAndOtherNonListValues() {
        val nativeArray = org.htmlunit.corejs.javascript.NativeArray()
        val payload = LegadoInitialPayload.NativeObjectPayload(
            raw = Any(),
            readProperty = { _, _ -> EngineResult.Success(null) },
            evaluateJsonPath = { _, _ -> EngineResult.Success(null) },
        )

        val nativeArrayResult = LegadoInitialPayloadEvaluator.evaluateList(
            SourceDocument("https://reader.example/", "ignored", initialPayload = payload),
            "@js:result",
            RecordingContext(jsValue = nativeArray),
        )
        val arrayResult = LegadoInitialPayloadEvaluator.evaluateList(
            SourceDocument("https://reader.example/", "ignored", initialPayload = payload),
            "@js:result",
            RecordingContext(jsValue = arrayOf("one", "two")),
        )
        val missingResult = LegadoInitialPayloadEvaluator.evaluateList(
            SourceDocument("https://reader.example/", "ignored", initialPayload = payload),
            "@js:result",
            RecordingContext(jsValue = MissingScriptValue),
        )
        val jsonPayload = LegadoInitialPayload.NativeObjectPayload(
            raw = Any(),
            readProperty = { _, _ -> EngineResult.Success(null) },
            evaluateJsonPath = { _, _ -> EngineResult.Success(nativeArray) },
        )
        val jsonPathObjectResult = LegadoInitialPayloadEvaluator.evaluateList(
            SourceDocument("https://reader.example/", "ignored", initialPayload = jsonPayload),
            "@Json:$.items",
            RecordingContext(),
        )

        assertEquals(null, assertIs<EngineResult.Success<List<String>?>>(nativeArrayResult).value)
        assertEquals(null, assertIs<EngineResult.Success<List<String>?>>(arrayResult).value)
        assertEquals(null, assertIs<EngineResult.Success<List<String>?>>(missingResult).value)
        assertEquals(listOf(nativeArray.toString()), assertIs<EngineResult.Success<List<String>?>>(jsonPathObjectResult).value)
    }

    @Test
    fun nativeObjectGetStringListUsesUncheckedListCastWithoutStringifyingItems() {
        val values = arrayListOf<Any?>("first", 42, null)
        val payload = LegadoInitialPayload.NativeObjectPayload(
            raw = Any(),
            readProperty = { _, _ -> EngineResult.Success(null) },
            evaluateJsonPath = { _, _ -> EngineResult.Success(null) },
        )

        val result = LegadoInitialPayloadEvaluator.evaluateList(
            SourceDocument("https://reader.example/", "ignored", initialPayload = payload),
            "@js:result",
            RecordingContext(jsValue = values),
        )

        val returned = assertIs<EngineResult.Success<List<String>?>>(result).value
        assertSame(values as Any, returned as Any)
        assertEquals(42, (returned as List<*>)[1])
        assertEquals(null, (returned as List<*>)[2])
    }

    @Test
    fun nativeObjectGetStringListNonListUrlResultReturnsEmptyList() {
        val payload = LegadoInitialPayload.NativeObjectPayload(
            raw = Any(),
            readProperty = { _, _ -> EngineResult.Success(null) },
            evaluateJsonPath = { _, _ -> EngineResult.Success(null) },
        )
        val result = LegadoInitialPayloadEvaluator.evaluateList(
            document = SourceDocument("https://reader.example/", "ignored", initialPayload = payload),
            sourceRule = "@js:result",
            context = RecordingContext(jsValue = org.htmlunit.corejs.javascript.NativeArray()),
            isUrl = true,
            redirectUrl = java.net.URL("https://reader.example/"),
        )

        assertEquals(emptyList(), assertIs<EngineResult.Success<List<String>?>>(result).value)
    }

    private class HostStringValue(private val text: String) {
        override fun toString(): String = text
    }

    @Test
    fun nativeObjectGetStringStringifiesJsonNullButKeepsJavaScriptNullEmpty() {
        val undefined = HostStringValue("undefined")
        val notFound = HostStringValue("NOT_FOUND")
        val array = arrayOf("one", "two")
        var jsonValue: Any? = undefined
        val payload = LegadoInitialPayload.NativeObjectPayload(
            raw = Any(),
            readProperty = { _, _ -> EngineResult.Success(null) },
            evaluateJsonPath = { _, _ -> EngineResult.Success(jsonValue) },
        )

        fun evaluate(value: Any?, rule: String = "@js:value"): String =
            assertIs<EngineResult.Success<String>>(
                LegadoInitialPayloadEvaluator.evaluateScalar(
                    SourceDocument("https://reader.example/", "ignored", initialPayload = payload),
                    rule,
                    RecordingContext(jsValue = value),
                ),
            ).value

        assertEquals("", evaluate(null))
        assertEquals("undefined", evaluate(undefined))
        assertEquals("NOT_FOUND", evaluate(notFound))
        assertEquals(array.toString(), evaluate(array))
        for ((value, expected) in listOf(
            undefined to "undefined",
            notFound to "NOT_FOUND",
            array to array.toString(),
            null to "null",
        )) {
            jsonValue = value
            val jsonScalar = LegadoInitialPayloadEvaluator.evaluateScalar(
                SourceDocument("https://reader.example/", "ignored", initialPayload = payload),
                "@Json:$.value",
                RecordingContext(),
            )
            assertEquals(expected, assertIs<EngineResult.Success<String>>(jsonScalar).value)
        }
    }

    @Test
    fun nativeObjectGetStringListTreatsNullUndefinedNotFoundAndArraysAsNonList() {
        val undefined = HostStringValue("undefined")
        val notFound = HostStringValue("NOT_FOUND")
        val nativeArray = org.htmlunit.corejs.javascript.NativeArray()
        val payload = LegadoInitialPayload.NativeObjectPayload(
            raw = Any(),
            readProperty = { _, _ -> EngineResult.Success(null) },
            evaluateJsonPath = { _, _ -> EngineResult.Success(null) },
        )

        for (value in listOf(null, undefined, notFound, arrayOf("one"), nativeArray, 42)) {
            val result = LegadoInitialPayloadEvaluator.evaluateList(
                SourceDocument("https://reader.example/", "ignored", initialPayload = payload),
                "@js:value",
                RecordingContext(jsValue = value),
            )
            assertEquals(null, assertIs<EngineResult.Success<List<String>?>>(result).value)
        }
    }

    @Test
    fun nativeObjectJsonPathListAndScalarValuesAreStringified() {
        val list = arrayListOf<Any?>("text", 12, null)
        var jsonValue: Any? = list
        val payload = LegadoInitialPayload.NativeObjectPayload(
            raw = Any(),
            readProperty = { _, _ -> EngineResult.Success(null) },
            evaluateJsonPath = { _, _ -> EngineResult.Success(jsonValue) },
        )
        val document = SourceDocument("https://reader.example/", "ignored", initialPayload = payload)

        val listResult = LegadoInitialPayloadEvaluator.evaluateList(
            document, "@Json:$.items", RecordingContext(),
        )
        assertEquals(listOf("text", "12", "null"), assertIs<EngineResult.Success<List<String>?>>(listResult).value)

        for (value in listOf(null, HostStringValue("undefined"), HostStringValue("NOT_FOUND"), arrayOf("x"))) {
            jsonValue = value
            val result = LegadoInitialPayloadEvaluator.evaluateList(
                document, "@Json:$.items", RecordingContext(),
            )
            assertEquals(listOf(value.toString()), assertIs<EngineResult.Success<List<String>?>>(result).value)
        }
    }

    @Test
    fun nativeObjectJsonPathUsesDistinctTypedGetStringAndGetStringListCallbacks() {
        val raw = Any()
        val scalarCalls = mutableListOf<String>()
        val listCalls = mutableListOf<String>()
        val payload = LegadoInitialPayload.NativeObjectPayload(
            raw = raw,
            readProperty = { _, _ -> EngineResult.Success(null) },
            evaluateJsonPath = { _, _ -> throw AssertionError("typed JSONPath callbacks must be preferred") },
            evaluateJsonPathString = { actual, expression ->
                assertSame(raw, actual)
                scalarCalls += expression
                EngineResult.Success("first\nsecond")
            },
            evaluateJsonPathStringList = { actual, expression ->
                assertSame(raw, actual)
                listCalls += expression
                EngineResult.Success(listOf("first", "null", "third"))
            },
        )
        val document = SourceDocument("https://reader.example/", "ignored", initialPayload = payload)

        val scalar = LegadoInitialPayloadEvaluator.evaluateScalar(
            document, "@Json:$.scalar", RecordingContext(),
        )
        val list = LegadoInitialPayloadEvaluator.evaluateList(
            document, "@Json:$.items", RecordingContext(),
        )

        assertEquals("first\nsecond", assertIs<EngineResult.Success<String>>(scalar).value)
        assertEquals(listOf("first", "null", "third"), assertIs<EngineResult.Success<List<String>?>>(list).value)
        assertEquals(listOf("$.scalar"), scalarCalls)
        assertEquals(listOf("$.items"), listCalls)
    }

    @Test
    fun nativeObjectJsonPathGetStringListCallbackFailureFallsBackToEmptyList() {
        val payload = LegadoInitialPayload.NativeObjectPayload(
            raw = Any(),
            readProperty = { _, _ -> EngineResult.Success(null) },
            evaluateJsonPath = { _, _ -> EngineResult.Success(null) },
            evaluateJsonPathStringList = { _, _ ->
                EngineResult.Failure(EngineErrorCode.PARSE, "path read failed")
            },
        )
        val result = LegadoInitialPayloadEvaluator.evaluateList(
            SourceDocument("https://reader.example/", "ignored", initialPayload = payload),
            "@Json:$.items",
            RecordingContext(),
        )
        assertEquals(emptyList(), assertIs<EngineResult.Success<List<String>?>>(result).value)
    }

    @Test
    fun nativeObjectGetStringBlankJsonPathReturnsEmptyWithoutCallingCallbacks() {
        var callbackCalls = 0
        val payload = LegadoInitialPayload.NativeObjectPayload(
            raw = Any(),
            readProperty = { _, _ -> EngineResult.Success(null) },
            evaluateJsonPath = { _, _ ->
                callbackCalls++
                EngineResult.Success("raw callback must not run")
            },
            evaluateJsonPathString = { _, _ ->
                callbackCalls++
                EngineResult.Success("typed callback must not run")
            },
        )

        val result = LegadoInitialPayloadEvaluator.evaluateScalar(
            SourceDocument("https://reader.example/", "ignored", initialPayload = payload),
            "@Json:",
            RecordingContext(),
        )

        assertEquals("", assertIs<EngineResult.Success<String>>(result).value)
        assertEquals(0, callbackCalls)
    }

    @Test
    fun nativeObjectFactoryRejectsUnrecognizedHostObjects() {
        val result = LegadoInitialPayload.nativeObject(
            value = Any(),
            readProperty = { _, _ -> EngineResult.Success("value") },
            evaluateJsonPath = { _, _ -> EngineResult.Success("value") },
        )
        assertIs<EngineResult.Failure>(result)
    }
    @Test
    fun linkedTreeMapUrlScalarUnescapesHtml4ExactlyOnceBeforeResolution() {
        val raw = LinkedTreeMap<String, Any?>().apply {
            put("url", "/book?a=1&amp;amp;b=2")
        }
        val payload = assertIs<EngineResult.Success<LegadoInitialPayload.LinkedTreeMapPayload>>(
            LegadoInitialPayload.linkedTreeMap(raw),
        ).value
        val result = LegadoInitialPayloadEvaluator.evaluateScalar(
            document = SourceDocument("https://reader.example/", "{}", initialPayload = payload),
            sourceRule = "url",
            context = RecordingContext(),
            isUrl = true,
            baseUrl = "https://reader.example/base/",
            redirectUrl = java.net.URL("https://reader.example/search/page"),
        )
        assertEquals(
            "https://reader.example/book?a=1&amp;b=2",
            assertIs<EngineResult.Success<String>>(result).value,
        )
    }


    @Test
    fun linkedTreeMapForcedDefaultMarkerUsesStrippedFirstRuleKey() {
        val raw = LinkedTreeMap<String, Any?>().apply {
            put("@@title", "wrong unstripped key")
            put("title", "Map title")
            put("@@titles", listOf("wrong"))
            put("titles", listOf("A", "B"))
        }
        val payload = assertIs<EngineResult.Success<LegadoInitialPayload.LinkedTreeMapPayload>>(
            LegadoInitialPayload.linkedTreeMap(raw),
        ).value
        val document = SourceDocument(
            url = "https://reader.example/book",
            body = "{}",
            contentType = "application/json",
            initialPayload = payload,
        )

        val scalar = LegadoInitialPayloadEvaluator.evaluateScalar(
            document,
            "@@title",
            context = null,
            contentIsJson = true,
        )
        val list = LegadoInitialPayloadEvaluator.evaluateList(
            document,
            "@@titles",
            context = null,
            contentIsJson = true,
        )

        assertEquals("Map title", assertIs<EngineResult.Success<String>>(scalar).value)
        assertEquals(listOf("A", "B"), assertIs<EngineResult.Success<List<String>?>>(list).value)
    }

    @Test
    fun nativeObjectForcedDefaultMarkerUsesPropertyLookupNotJsonPath() {
        val raw = Any()
        val lookups = mutableListOf<String>()
        val payload = LegadoInitialPayload.NativeObjectPayload(
            raw = raw,
            readProperty = { actual, key ->
                assertSame(raw, actual)
                lookups += key
                when (key) {
                    "title" -> EngineResult.Success("Native title")
                    "titles" -> EngineResult.Success(listOf("A", "B"))
                    else -> EngineResult.Success(null)
                }
            },
            evaluateJsonPath = { _, expression ->
                throw AssertionError("forced default CSS mode must not use JSONPath: $expression")
            },
        )
        val document = SourceDocument(
            url = "https://reader.example/book",
            body = "not the native object",
            contentType = "application/json",
            initialPayload = payload,
        )
        val context = RecordingContext()

        val scalar = LegadoInitialPayloadEvaluator.evaluateScalar(
            document,
            "@@title",
            context,
            contentIsJson = true,
        )
        val list = LegadoInitialPayloadEvaluator.evaluateList(
            document,
            "@@titles",
            context,
            contentIsJson = true,
        )

        assertEquals("Native title", assertIs<EngineResult.Success<String>>(scalar).value)
        assertEquals(listOf("A", "B"), assertIs<EngineResult.Success<List<String>?>>(list).value)
        assertEquals(listOf("title", "titles"), lookups)
        assertEquals(emptyList(), context.puts)
    }


    @Test
    fun nativeObjectGetStringListBlankRulesKeepShortcutDispatchAndApplyReplacement() {
        val rules = listOf("@@", "@XPath:", "@Json:", "@js:", "@webjs:     ", "{{empty-rule}}")
        val original = listOf("old one", "old two")
        val replaced = listOf("new one", "new two")

        for (rule in rules) {
            for (withReplacement in listOf(false, true)) {
                val sourceRule = if (withReplacement) "$rule##old##new" else rule
                val raw = Any()
                var propertyKey: String? = null
                var jsonCallbackCalls = 0
                val payload = LegadoInitialPayload.NativeObjectPayload(
                    raw = raw,
                    readProperty = { actual, key ->
                        assertSame(raw, actual)
                        propertyKey = key
                        EngineResult.Success(original)
                    },
                    evaluateJsonPath = { actual, _ ->
                        assertSame(raw, actual)
                        jsonCallbackCalls++
                        EngineResult.Success(original)
                    },
                    evaluateJsonPathStringList = { actual, _ ->
                        assertSame(raw, actual)
                        jsonCallbackCalls++
                        EngineResult.Success(original)
                    },
                )
                val context = RecordingContext(jsValue = original, nestedValue = "")
                val result = LegadoInitialPayloadEvaluator.evaluateList(
                    SourceDocument("https://reader.example/", "ignored", initialPayload = payload),
                    sourceRule,
                    context,
                )

                val expected = when {
                    rule == "@Json:" -> emptyList()
                    rule == "{{empty-rule}}" && withReplacement -> listOf("script")
                    withReplacement -> replaced
                    else -> original
                }
                assertEquals(
                    expected,
                    assertIs<EngineResult.Success<List<String>?>>(result).value,
                    "NativeObject rule='$rule', replacement=$withReplacement",
                )
                when (rule) {
                    "@@" -> {
                        assertEquals("", propertyKey)
                        assertEquals(0, jsonCallbackCalls)
                        assertEquals(emptyList(), context.jsScripts)
                    }
                    "@XPath:" -> {
                        assertEquals("", propertyKey)
                        assertEquals(0, jsonCallbackCalls)
                        assertEquals(emptyList(), context.jsScripts)
                    }
                    "@Json:" -> {
                        assertEquals(null, propertyKey)
                        assertEquals(0, jsonCallbackCalls)
                    }
                    "@js:" -> {
                        assertEquals(listOf(""), context.jsScripts)
                        assertEquals(null, propertyKey)
                        assertEquals(0, jsonCallbackCalls)
                    }
                    "@webjs:     " -> {
                        assertEquals("", propertyKey)
                        assertEquals(0, jsonCallbackCalls)
                        assertEquals(emptyList(), context.jsScripts)
                    }
                    "{{empty-rule}}" -> {
                        assertEquals(if (withReplacement) null else "script", propertyKey)
                        assertEquals(0, jsonCallbackCalls)
                        assertEquals(emptyList(), context.jsScripts)
                    }
                    else -> error("Unexpected native SourceRule fixture: $rule")
                }
            }
        }
    }

    @Test
    fun initialPayloadEmptyFirstRuleUsesOnlyItsShortcutAndKeepsReplacementBoundary() {
        val linkedRaw = LinkedTreeMap<String, Any?>().apply {
            put("", listOf("empty-key value"))
            put("##old##new", listOf("old linked value"))
        }
        val linkedPayload = assertIs<EngineResult.Success<LegadoInitialPayload.LinkedTreeMapPayload>>(
            LegadoInitialPayload.linkedTreeMap(linkedRaw),
        ).value
        val linkedContext = RecordingContext()
        val linkedEmpty = LegadoInitialPayloadEvaluator.evaluateList(
            SourceDocument("https://reader.example/", "ignored", initialPayload = linkedPayload),
            "@@<js>later()</js>",
            linkedContext,
        )
        val linkedSuffix = LegadoInitialPayloadEvaluator.evaluateList(
            SourceDocument("https://reader.example/", "ignored", initialPayload = linkedPayload),
            "@@##old##new<js>later()</js>",
            linkedContext,
        )
        assertEquals(
            listOf("empty-key value"),
            assertIs<EngineResult.Success<List<String>?>>(linkedEmpty).value,
        )
        assertEquals(
            listOf("old linked value"),
            assertIs<EngineResult.Success<List<String>?>>(linkedSuffix).value,
            "LinkedTreeMap reads the first SourceRule key directly and does not apply replacement",
        )
        assertEquals(emptyList(), linkedContext.jsScripts)

        val nativeRaw = Any()
        val propertyKeys = mutableListOf<String>()
        val nativePayload = LegadoInitialPayload.NativeObjectPayload(
            raw = nativeRaw,
            readProperty = { actual, key ->
                assertSame(nativeRaw, actual)
                propertyKeys += key
                EngineResult.Success(listOf("old native value"))
            },
            evaluateJsonPath = { _, _ -> EngineResult.Success(null) },
        )
        val nativeContext = RecordingContext()
        val nativeResult = LegadoInitialPayloadEvaluator.evaluateList(
            SourceDocument("https://reader.example/", "ignored", initialPayload = nativePayload),
            "@@##old##new<js>later()</js>",
            nativeContext,
        )
        assertEquals(
            listOf("new native value"),
            assertIs<EngineResult.Success<List<String>?>>(nativeResult).value,
            "NativeObject prepares the first rule, applies its replacement, and ignores later rules",
        )
        assertEquals(listOf(""), propertyKeys)
        assertEquals(emptyList(), nativeContext.jsScripts)
    }


    @Test
    fun initialPayloadStringAndNullListUrlResultsSplitResolveAndDeduplicate() {
        val redirect = java.net.URL("https://reader.example/catalog/list")
        val expectedLines = listOf(
            "https://reader.example/catalog/one",
            "https://reader.example/catalog/two",
        )
        val expectedValues = listOf(
            "https://reader.example/catalog/one",
            "https://reader.example/catalog/null",
            "https://reader.example/catalog/two",
        )

        val linkedRaw = LinkedTreeMap<String, Any?>().apply {
            put("lines", "one\ntwo\none")
            put("values", listOf("one", null, "two", "one"))
        }
        val linkedPayload = assertIs<EngineResult.Success<LegadoInitialPayload.LinkedTreeMapPayload>>(
            LegadoInitialPayload.linkedTreeMap(linkedRaw),
        ).value
        val linkedDocument = SourceDocument(
            "https://reader.example/catalog/",
            "{}",
            initialPayload = linkedPayload,
        )
        val linkedLines = LegadoInitialPayloadEvaluator.evaluateList(
            linkedDocument, "lines", RecordingContext(), isUrl = true, redirectUrl = redirect,
        )
        val linkedValues = LegadoInitialPayloadEvaluator.evaluateList(
            linkedDocument, "values", RecordingContext(), isUrl = true, redirectUrl = redirect,
        )
        assertEquals(expectedLines, assertIs<EngineResult.Success<List<String>?>>(linkedLines).value)
        assertEquals(expectedValues, assertIs<EngineResult.Success<List<String>?>>(linkedValues).value)

        val nativeRaw = Any()
        val nativePayload = LegadoInitialPayload.NativeObjectPayload(
            raw = nativeRaw,
            readProperty = { actual, key ->
                assertSame(nativeRaw, actual)
                EngineResult.Success(
                    when (key) {
                        "lines" -> "one\ntwo\none"
                        "values" -> listOf("one", null, "two", "one")
                        else -> null
                    },
                )
            },
            evaluateJsonPath = { _, _ -> EngineResult.Success(null) },
        )
        val nativeDocument = SourceDocument(
            "https://reader.example/catalog/",
            "ignored",
            initialPayload = nativePayload,
        )
        val nativeLines = LegadoInitialPayloadEvaluator.evaluateList(
            nativeDocument, "lines", RecordingContext(), isUrl = true, redirectUrl = redirect,
        )
        val nativeValues = LegadoInitialPayloadEvaluator.evaluateList(
            nativeDocument, "values", RecordingContext(), isUrl = true, redirectUrl = redirect,
        )
        assertEquals(expectedLines, assertIs<EngineResult.Success<List<String>?>>(nativeLines).value)
        assertEquals(expectedValues, assertIs<EngineResult.Success<List<String>?>>(nativeValues).value)
    }

}
