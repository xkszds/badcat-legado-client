package app.badcat.client.runtime

import app.badcat.engine.BookSource
import io.legado.app.model.BatchContentContext
import io.legado.app.help.source.withSourceNavigationContext
import com.script.ScriptBindings
import com.script.rhino.RhinoScriptEngine
import com.script.rhino.RhinoWrapFactory
import io.legado.app.help.rhino.NativeBaseSource
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Assert.assertNotSame
import org.junit.Assert.assertTrue
import org.junit.Assert.assertThrows
import org.junit.Test

class RhinoSourceContextCompatibilityTest {
    @Test
    fun javaHelpersExposeTheCurrentBaseSourceContext() {
        val batchContext = BatchContentContext(
            io.legado.app.data.entities.BookSource(),
            io.legado.app.data.entities.Book(),
            emptyList(),
        )
        val sourceModel = BookSource(
            id = "source-context",
            name = "context-tag",
            baseUrl = "https://context.example/",
            rawJson = """{"bookSourceUrl":"source-context","bookSourceName":"context-tag","enabledCookieJar":false}""",
        )
        val source = RhinoSourceLoginExtensions(
            sourceId = "source-context",
            store = InMemorySourceLoginSessionStore,
            sourceNavigationContext = Dispatchers.IO,
            sourceTag = "context-tag",
            sourceModel = sourceModel,
            batchContext = batchContext,
        )
        val java = RhinoSafeSourceJavaExtensions(
            sourceId = "source-context",
            store = InMemorySourceScriptKeyValueStore,
            sourceContextProvider = { source },
        )

        assertNotSame(java, java.getSource())
        assertSame(source.getPinnedSource(), java.getSource())
        assertSame(source, source.getSource())
        assertEquals("context-tag", java.getTag())
        assertEquals(Dispatchers.IO, java.getSourceNavigationContext())
        assertSame(batchContext, java.getBatchContext())

        source.updateSourceNavigationContext(Dispatchers.Default)
        assertEquals(Dispatchers.Default, java.getSourceNavigationContext())
    }



    @Test
    fun pinnedSourceInstanceIsReusedUntilItsRawJsonSnapshotChanges() {
        val sourceId = "source-snapshot-identity"
        val rawJson = """{"bookSourceUrl":"source-snapshot-identity","bookSourceName":"Before"}"""
        val model = BookSource(
            id = sourceId,
            name = "Before",
            baseUrl = "https://snapshot.example/",
            rawJson = rawJson,
        )
        val source = RhinoSourceLoginExtensions(
            sourceId = sourceId,
            store = InMemorySourceLoginSessionStore,
            sourceModel = model,
        )

        val first = source.getPinnedSource()
        assertTrue(first != null)
        source.updateSourceModel(model.copy())
        assertSame(first, source.getPinnedSource())

        val updatedRawJson = rawJson.replace("Before", "After")
        source.updateSourceModel(model.copy(name = "After", rawJson = updatedRawJson))
        assertNotSame(first, source.getPinnedSource())
        assertEquals("After", source.getPinnedSource()?.getTag())
    }

    @Test
    fun navigationBoundBaseSourceReturnsItsOwnContextBoundIdentity() {
        val source = io.legado.app.data.entities.BookSource(
            bookSourceUrl = "https://navigation.example/",
            bookSourceName = "Navigation source",
        )
        val context = Dispatchers.IO + io.legado.app.help.source.SuppressSourceNavigation
        val bound = source.withSourceNavigationContext(context)

        assertTrue(bound is io.legado.app.help.source.SourceNavigationBoundBaseSource)
        assertSame(bound, bound.getSource())
        assertEquals(context, bound.getSourceNavigationContext())
    }


    @Test
    fun navigationBoundBaseSourceRetainsOrdinaryCoroutineJobWithoutSuppressionMarker() {
        val source = io.legado.app.data.entities.BookSource(
            bookSourceUrl = "https://navigation-job.example/",
            bookSourceName = "Ordinary navigation job",
        )
        val job = Job()
        val context = Dispatchers.IO + job

        // WebView continuations carry an ordinary Job even when no navigation-
        // suppression marker is installed. The source wrapper must retain it.
        val bound = source.withSourceNavigationContext(context)

        assertTrue(bound is io.legado.app.help.source.SourceNavigationBoundBaseSource)
        assertSame(bound, bound.getSource())
        assertEquals(context, bound.getSourceNavigationContext())
        assertSame(job, bound.getSourceNavigationContext()[Job])

        job.cancel()
        assertTrue(bound.getSourceNavigationContext()[Job]?.isCancelled == true)
    }

    @Test
    fun retainedBaseSourceViewPreservesTheTypedBatchContextProvider() {
        val sourceId = "source-batch-context"
        val batchContext = BatchContentContext(
            io.legado.app.data.entities.BookSource(),
            io.legado.app.data.entities.Book(),
            emptyList(),
        )
        val model = BookSource(
            id = sourceId,
            name = "Batch context source",
            baseUrl = "https://batch-context.example/",
            rawJson = """{"bookSourceUrl":"source-batch-context","bookSourceName":"Batch context source"}""",
        )
        val source = RhinoSourceLoginExtensions(
            sourceId = sourceId,
            store = InMemorySourceLoginSessionStore,
            sourceModel = model,
            batchContextProvider = { batchContext },
        )

        assertSame(batchContext, source.getPinnedSource()?.getBatchContext())
    }

    @Test
    fun javaBridgeUsesPinnedBaseSourcePropertyWriteRules() {
        val model = BookSource(
            id = "base-source-property-contract",
            name = "Property contract",
            baseUrl = "https://property.example/",
            loginUrl = "https://property.example/login",
            rawJson = """{"bookSourceUrl":"base-source-property-contract","bookSourceName":"Property contract","loginUrl":"https://property.example/login"}""",
        )
        val source = RhinoSourceLoginExtensions(
            sourceId = model.id,
            store = InMemorySourceLoginSessionStore,
            loginUrl = model.loginUrl,
            sourceModel = model,
        )
        val pinnedSource = requireNotNull(source.getPinnedSource())
        // The property-write restriction belongs to actual pinned BaseSource objects,
        // not to the separate RhinoSafeSourceJavaExtensions helper facade.
        RhinoWrapFactory.register(pinnedSource.javaClass, NativeBaseSource.factory)
        val scope = ScriptBindings().apply { this["java"] = pinnedSource }

        val result = RhinoScriptEngine.eval(
            "java.loginUrl = 'https://changed.example/login'; " +
                "[java.loginUrl, typeof java.setLoginUrl].join('|')",
            scope,
        )

        assertEquals("https://property.example/login|undefined", result)
        assertEquals("https://property.example/login", source.loginUrl)
        assertEquals("https://property.example/login", pinnedSource.loginUrl)
    }

    @Test
    fun baseSourcePropertiesReadAndWriteThroughTheBookSourceModel() {
        val model = BookSource(
            id = "mutable-source",
            name = "Source name",
            baseUrl = "https://example.test/",
            concurrentRate = "2/1000",
            enabledCookieJar = true,
            header = "{\"X-Test\":\"before\"}",
            jsLib = "var helper = 1",
            loginUrl = "https://example.test/login",
            loginUi = "[]",
        )
        val source = RhinoSourceLoginExtensions(
            sourceId = model.id,
            store = InMemorySourceLoginSessionStore,
            sourceKey = model.id,
            sourceTag = model.name,
            sourceModel = model,
        )
        var updatedConcurrentKey: String? = null
        val java = RhinoSafeSourceJavaExtensions(
            sourceId = model.id,
            store = InMemorySourceScriptKeyValueStore,
            sourceKey = model.id,
            concurrentRateUpdater = { key, _ -> updatedConcurrentKey = key },
            sourceContextProvider = { source },
        )

        assertEquals(model.id, java.getKey())
        java.putConcurrent("2/1000")
        assertEquals(model.id, updatedConcurrentKey)
        source.setVariable("source-variable")
        assertEquals("source-variable", source.getVariable())
        source.put("custom", "source-value")
        assertEquals("source-value", source.get("custom"))
        assertEquals(model.name, source.getTag())
        assertEquals(model.id, source.getKey())
        assertEquals(model.concurrentRate, source.concurrentRate)
        assertEquals(model.enabledCookieJar, source.enabledCookieJar)
        assertEquals(model.header, source.header)
        assertEquals(model.jsLib, source.jsLib)
        assertEquals(model.loginUrl, source.loginUrl)
        assertEquals(model.loginUi, source.loginUi)

        model.name = "Changed name"
        model.baseUrl = "https://changed.example/"
        source.updateSourceModel(model)
        source.concurrentRate = "3/1000"
        source.enabledCookieJar = false
        source.header = "{\"X-Test\":\"after\"}"
        source.jsLib = "var helper = 2"
        source.loginUrl = "https://example.test/new-login"
        source.loginUi = "[{\"name\":\"token\"}]"

        assertEquals("Changed name", model.name)
        assertEquals("https://changed.example/", model.baseUrl)
        assertEquals("Changed name", source.getTag())
        assertEquals(model.id, source.getKey())
        assertEquals(model.id, java.getKey())
        java.putConcurrent("4/1000")
        assertEquals(model.id, updatedConcurrentKey)
        assertEquals("source-variable", source.getVariable())
        assertEquals("source-value", source.get("custom"))
        source.setVariable("new-source-variable")
        assertEquals("new-source-variable", source.getVariable())
        assertEquals("3/1000", model.concurrentRate)
        assertEquals(false, model.enabledCookieJar)
        assertEquals("{\"X-Test\":\"after\"}", model.header)
        assertEquals("var helper = 2", model.jsLib)
        assertEquals("https://example.test/new-login", model.loginUrl)
        assertEquals("[{\"name\":\"token\"}]", model.loginUi)

        val replacement = model.copy(
            name = "Replacement source",
            baseUrl = "https://replacement.example/",
            header = "{\"X-Test\":\"replacement\"}",
        )
        source.updateSourceModel(replacement)
        assertEquals("Replacement source", source.getTag())
        assertEquals(replacement.id, source.getKey())
        assertEquals("{\"X-Test\":\"replacement\"}", source.header)
    }

    @Test
    fun jsoupJavaGetHeadPostUseThirtySecondDefaultAndHonorExplicitTimeout() {
        val seen = mutableListOf<Triple<String, String, Long>>()
        val java = RhinoSafeSourceJavaExtensions(
            sourceId = "jsoup-helper-timeouts",
            store = InMemorySourceScriptKeyValueStore,
            httpRequestForJsoup = { method, url, _, _, timeoutMillis ->
                seen += Triple(method, url, timeoutMillis)
                app.badcat.engine.SourceHttpResponse(
                    statusCode = 200,
                    finalUrl = url,
                    body = "ok",
                    statusMessage = "OK",
                )
            },
        )

        java.get("https://example.test/get", null)
        java.head("https://example.test/head", null)
        java.post("https://example.test/post", "x=1", null)
        java.get("https://example.test/custom", null, 12_345)

        assertEquals(
            listOf(
                Triple("GET", "https://example.test/get", 30_000L),
                Triple("HEAD", "https://example.test/head", 30_000L),
                Triple("POST", "https://example.test/post", 30_000L),
                Triple("GET", "https://example.test/custom", 12_345L),
            ),
            seen,
        )
    }

    @Test
    fun downloadFileStreamsRawAnalyzeUrlBodyAndUsesResolvedTypeSuffix() {
        val payload = "streamed-file-payload".toByteArray()
        val store = InMemorySourceScriptLocalFileStore()
        var requestedUrl: String? = null
        val java = RhinoSafeSourceJavaExtensions(
            sourceId = "stream-download",
            store = InMemorySourceScriptKeyValueStore,
            localFileStore = store,
            httpConnectBytesStreamRequest = { url, consumeBody ->
                requestedUrl = url
                java.io.ByteArrayInputStream(payload).use(consumeBody)
                app.badcat.engine.SourceHttpResponse(
                    statusCode = 200,
                    finalUrl = url,
                    body = "",
                    analyzeUrlType = "png",
                )
            },
        )

        val path = java.downloadFile("https://reader.example/file?type=image")

        assertEquals("https://reader.example/file?type=image", requestedUrl)
        assertEquals(true, path.endsWith(".png"))
        assertEquals(payload.toList(), store.readFile(path)?.toList())
    }

    @Test
    fun javaAndroidIdReturnsTheHostDeviceIdentifier() {
        val java = RhinoSafeSourceJavaExtensions(
            sourceId = "android-id",
            store = InMemorySourceScriptKeyValueStore,
            androidIdProvider = { "test-android-id" },
        )
        assertEquals("test-android-id", java.androidId())
    }

    @Test
    fun baseSourceEvalJsAppliesTheUpstreamBindingsConfigurator() {
        val source = RhinoSourceLoginExtensions(
            sourceId = "eval-js-bindings",
            store = InMemorySourceLoginSessionStore,
            sourceScriptEvaluatorWithBindings = { _, bindingsConfig ->
                val bindings = ScriptBindings()
                bindingsConfig(bindings)
                bindings.get("configuredValue", bindings)
            },
        )

        assertEquals("from-config", source.evalJS("ignored") {
            this["configuredValue"] = "from-config"
        })
    }

    @Test
    fun baseSourceLoginJsUsesLoginUrlWhenMainJsIsAbsent() {
        val model = BookSource(
            id = "legacy-source",
            name = "Legacy source",
            baseUrl = "https://example.test/",
            loginUrl = "function login(){ return 'legacy'; }",
        )
        val source = RhinoSourceLoginExtensions(
            sourceId = model.id,
            store = InMemorySourceLoginSessionStore,
            loginUrl = model.loginUrl,
            sourceModel = model,
        )
        assertEquals(model.loginUrl, source.getLoginJs())
    }

    @Test
    fun pureJsBookSourceUsesMainJsAsLoginScript() {
        val model = BookSource(
            id = "pure-js-source",
            name = "Pure JS source",
            baseUrl = "https://example.test/",
            loginUrl = "function login(){ return 'legacy'; }",
            mainJs = "function login(){ return 'main'; }",
        )
        val source = RhinoSourceLoginExtensions(
            sourceId = model.id,
            store = InMemorySourceLoginSessionStore,
            loginUrl = model.loginUrl,
            sourceModel = model,
        )
        assertEquals(model.mainJs, source.getLoginJs())
    }

    @Test
    fun baseSourceRefreshHelpersRejectMainThreadCalls() {
        val source = RhinoSourceLoginExtensions(
            sourceId = "refresh-guard",
            store = InMemorySourceLoginSessionStore,
            refreshExploreAction = {},
            refreshJSLibAction = {},
            isMainThreadProvider = { true },
        )
        assertThrows(IllegalStateException::class.java) { source.refreshExplore() }
        assertThrows(IllegalStateException::class.java) { source.refreshJSLib() }

        val unconnected = RhinoSourceLoginExtensions(
            sourceId = "no-explore-cache",
            store = InMemorySourceLoginSessionStore,
        )
        assertThrows(UnsupportedOperationException::class.java) { unconnected.refreshExplore() }
    }

    @Test
    fun getFileUsesTheSameAppPrivateRelativeAndAbsolutePathResolution() {
        val root = File(System.getProperty("java.io.tmpdir"), "badcat-get-file-test")
        val localStore = InMemorySourceScriptLocalFileStore(root)
        val java = RhinoSafeSourceJavaExtensions(
            sourceId = "get-file",
            store = InMemorySourceScriptKeyValueStore,
            localFileStore = localStore,
        )

        assertEquals(File(root, "nested/file.txt").canonicalFile, java.getFile("nested/file.txt"))
        assertEquals(File(root, "absolute/file.txt").canonicalFile, java.getFile("/absolute/file.txt"))
    }

    @Test
    fun getCookieByKeyUsesPinnedCookieMapLastDuplicateWins() {
        val java = RhinoSafeSourceJavaExtensions(
            sourceId = "cookie-key-duplicates",
            store = InMemorySourceScriptKeyValueStore,
            cookieReader = { "token=first; other=value; token=last" },
        )

        assertEquals("last", java.getCookie("https://example.test/", "token"))
        assertEquals("value", java.getCookie("https://example.test/", "other"))
        assertEquals("token=first; other=value; token=last", java.getCookie("https://example.test/"))
    }

    @Test
    fun logPropagatesCancellationFromTheActiveSourceNavigationContext() {
        val cancelledJob = kotlinx.coroutines.Job().apply { cancel() }
        val sourceSession = RhinoSourceLoginExtensions(
            sourceId = "cancelled-log-source",
            store = InMemorySourceLoginSessionStore,
            sourceNavigationContext = cancelledJob,
        )
        val bridge = RhinoSafeSourceJavaExtensions(
            sourceId = "cancelled-log-source",
            store = InMemorySourceScriptKeyValueStore,
            sourceContextProvider = { sourceSession },
        )

        assertThrows(kotlinx.coroutines.CancellationException::class.java) {
            bridge.log("should-not-log-after-cancellation")
        }
    }
}
