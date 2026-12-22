package io.legado.app.help.webView

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import kotlinx.coroutines.Job
import org.junit.Test
import java.io.File

class WebJsExtensionsContractTest {
    @Test
    fun pinnedAsyncBridgeAndInjectionContractsArePresent() {
        val source = File("src/main/java/io/legado/app/help/webView/WebJsExtensions.kt").readText()
        listOf(
            "RssJsExtensions(activity, source, bookType)",
            "override fun getSourceNavigationContext()",
            "fun upConfig(config: String)",
            "fun request(funName: String, jsParam: Array<String?>, id: String)",
            "\"ajaxAwait\"", "\"connectAwait\"", "\"getAwait\"", "\"headAwait\"", "\"postAwait\"",
            "\"webViewAwait\"", "\"webViewGetSourceAwait\"", "\"decryptStrAwait\"",
            "\"encryptBase64Await\"", "\"encryptHexAwait\"", "\"createSignHexAwait\"",
            "\"downloadFileAwait\"", "\"readTxtFileAwait\"", "\"importScriptAwait\"", "\"getStringAwait\"",
            "CacheManager.putMemory(id, data)",
            "CacheManager.putMemory(id, error.localizedMessage ?: \"err\")",
            "deliverResult(id, success = false, requestOwner)",
            "webView.post {",
            "webView.evaluateJavascript",
            "val JS_INJECTION by lazy", "val JS_INJECTION2 by lazy", "val basicJs by lazy",
            "window." + '$' + "JSBridgeResult",
            "WebViewJavascriptInterfaceNames.nameJava", "WebViewJavascriptInterfaceNames.nameCache",
            "WebViewJavascriptInterfaceNames.nameSource", "WebViewJavascriptInterfaceNames.nameBasic"
        ).forEach { assertTrue("Missing pinned WebJsExtensions contract: $it", source.contains(it)) }
    }

    @Test
    fun localRequestCancellationIsReportedUnlessTheNavigationOwnerWasCancelled() {
        val navigationOwner = Job()
        val requestJob = Job(navigationOwner)

        assertFalse(isWebJsNavigationOwnerCancelled(navigationOwner))
        assertFalse(isWebJsNavigationOwnerCancelled(null))

        // A request-local timeout/cancellation does not cancel the owning page.
        requestJob.cancel()
        assertFalse(isWebJsNavigationOwnerCancelled(navigationOwner))

        navigationOwner.cancel()
        assertTrue(isWebJsNavigationOwnerCancelled(navigationOwner))
    }

    @Test
    fun requestTimeoutPublishesTheJavascriptFailureInsteadOfLeavingThePromisePending() {
        val source = File("src/main/java/io/legado/app/help/webView/WebJsExtensions.kt").readText()
        assertTrue(source.contains("if (isWebJsNavigationOwnerCancelled(requestOwner)) throw cancelled"))
        assertTrue(source.contains("CacheManager.putMemory(id, cancelled.localizedMessage ?: \"err\")"))
        assertTrue(source.contains("deliverResult(id, success = false, requestOwner)"))
    }

    @Test
    fun ruleBridgeRequestsUseNavigationLifecycleWhenNoActivityExists() {
        val source = File("src/main/java/io/legado/app/help/webView/WebJsExtensions.kt").readText()
        val backstage = File("src/main/java/io/legado/app/help/http/BackstageWebView.kt").readText()

        assertTrue(source.contains("navigationContext.takeIf { it[Job] != null }"))
        assertTrue(source.contains("activityRef.get()?.lifecycleScope?.coroutineContext"))
        assertTrue(source.contains("val requestScope = CoroutineScope(requestContext)"))
        assertTrue(source.contains("requestScope.launch(Dispatchers.IO)"))
        assertTrue(source.contains("catch (cancelled: CancellationException)"))
        assertTrue(source.contains("requestOwner?.isActive != false"))
        assertTrue(source.contains("webView.post {"))
        assertTrue(backstage.contains("navigationContext = navigationContext"))
        assertTrue(!source.contains("val activity = activityRef.get() ?: return"))
    }

    @Test
    fun ruleWebViewReceivesTheActiveSourceAndPinnedJavaScriptBridge() {
        val backstage = File("src/main/java/io/legado/app/help/http/BackstageWebView.kt").readText()
        val analyzeRule = File("src/main/java/io/legado/app/model/analyzeRule/AnalyzeRule.kt").readText()
        val navigationBridge = File("src/main/java/io/legado/app/help/source/SourceNavigationBridge.kt").readText()

        listOf(
            "private val source: BaseSource? = null",
            "webView.addJavascriptInterface(WebCacheManager, nameCache)",
            "original.withSourceNavigationContext(navigationContext)",
            "WebJsExtensions(",
            "if (isRule)",
            "\$getInjectionString\\n\$mJavaScript",
        ).forEach { assertTrue("Missing BackstageWebView rule bridge contract: $it", backstage.contains(it)) }
        assertTrue(analyzeRule.contains("source = source,"))
        assertTrue(navigationBridge.contains("fun BaseSource.withSourceNavigationContext"))
    }

    @Test
    fun poolCleanupAndRuleBridgeShareTheSameJavascriptInterfaceNames() {
        val registry = File("src/main/java/io/legado/app/help/webView/WebViewJavascriptInterfaceNames.kt").readText()
        val pool = File("src/main/java/io/legado/app/help/webView/WebViewPool.kt").readText()
        val source = File("src/main/java/io/legado/app/help/webView/WebJsExtensions.kt").readText()
        listOf("nameJava", "nameCache", "nameSource", "nameBasic").forEach { name ->
            assertTrue("Missing shared name: $name", registry.contains("val $name"))
            assertTrue("Pool does not clean shared name: $name", pool.contains("WebViewJavascriptInterfaceNames.$name"))
            assertTrue("Bridge does not use shared name: $name", source.contains("WebViewJavascriptInterfaceNames.$name"))
        }
        assertTrue(registry.contains("jsBridgeResult"))
    }
}
 + "JSBridgeResult",
            "WebViewJavascriptInterfaceNames.nameJava", "WebViewJavascriptInterfaceNames.nameCache",
            "WebViewJavascriptInterfaceNames.nameSource", "WebViewJavascriptInterfaceNames.nameBasic"
        ).forEach { assertTrue("Missing pinned WebJsExtensions contract: $it", source.contains(it)) }
    }

    @Test
    fun localRequestCancellationIsReportedUnlessTheNavigationOwnerWasCancelled() {
        val navigationOwner = Job()
        val requestJob = Job(navigationOwner)

        assertFalse(isWebJsNavigationOwnerCancelled(navigationOwner))
        assertFalse(isWebJsNavigationOwnerCancelled(null))

        // A request-local timeout/cancellation does not cancel the owning page.
        requestJob.cancel()
        assertFalse(isWebJsNavigationOwnerCancelled(navigationOwner))

        navigationOwner.cancel()
        assertTrue(isWebJsNavigationOwnerCancelled(navigationOwner))
    }

    @Test
    fun requestTimeoutPublishesTheJavascriptFailureInsteadOfLeavingThePromisePending() {
        val source = File("src/main/java/io/legado/app/help/webView/WebJsExtensions.kt").readText()
        assertTrue(source.contains("if (isWebJsNavigationOwnerCancelled(requestOwner)) throw cancelled"))
        assertTrue(source.contains("CacheManager.putMemory(id, cancelled.localizedMessage ?: \"err\")"))
        assertTrue(source.contains("deliverResult(id, success = false, requestOwner)"))
    }

    @Test
    fun ruleBridgeRequestsUseNavigationLifecycleWhenNoActivityExists() {
        val source = File("src/main/java/io/legado/app/help/webView/WebJsExtensions.kt").readText()
        val backstage = File("src/main/java/io/legado/app/help/http/BackstageWebView.kt").readText()

        assertTrue(source.contains("navigationContext.takeIf { it[Job] != null }"))
        assertTrue(source.contains("activityRef.get()?.lifecycleScope?.coroutineContext"))
        assertTrue(source.contains("val requestScope = CoroutineScope(requestContext)"))
        assertTrue(source.contains("requestScope.launch(Dispatchers.IO)"))
        assertTrue(source.contains("catch (cancelled: CancellationException)"))
        assertTrue(source.contains("requestOwner?.isActive != false"))
        assertTrue(source.contains("webView.post {"))
        assertTrue(backstage.contains("navigationContext = navigationContext"))
        assertTrue(!source.contains("val activity = activityRef.get() ?: return"))
    }

    @Test
    fun ruleWebViewReceivesTheActiveSourceAndPinnedJavaScriptBridge() {
        val backstage = File("src/main/java/io/legado/app/help/http/BackstageWebView.kt").readText()
        val analyzeRule = File("src/main/java/io/legado/app/model/analyzeRule/AnalyzeRule.kt").readText()
        val navigationBridge = File("src/main/java/io/legado/app/help/source/SourceNavigationBridge.kt").readText()

        listOf(
            "private val source: BaseSource? = null",
            "webView.addJavascriptInterface(WebCacheManager, nameCache)",
            "original.withSourceNavigationContext(navigationContext)",
            "WebJsExtensions(",
            "if (isRule)",
            "\$getInjectionString\\n\$mJavaScript",
        ).forEach { assertTrue("Missing BackstageWebView rule bridge contract: $it", backstage.contains(it)) }
        assertTrue(analyzeRule.contains("source = source,"))
        assertTrue(navigationBridge.contains("fun BaseSource.withSourceNavigationContext"))
    }

    @Test
    fun poolCleanupAndRuleBridgeShareTheSameJavascriptInterfaceNames() {
        val registry = File("src/main/java/io/legado/app/help/webView/WebViewJavascriptInterfaceNames.kt").readText()
        val pool = File("src/main/java/io/legado/app/help/webView/WebViewPool.kt").readText()
        val source = File("src/main/java/io/legado/app/help/webView/WebJsExtensions.kt").readText()
        listOf("nameJava", "nameCache", "nameSource", "nameBasic").forEach { name ->
            assertTrue("Missing shared name: $name", registry.contains("val $name"))
            assertTrue("Pool does not clean shared name: $name", pool.contains("WebViewJavascriptInterfaceNames.$name"))
            assertTrue("Bridge does not use shared name: $name", source.contains("WebViewJavascriptInterfaceNames.$name"))
        }
        assertTrue(registry.contains("jsBridgeResult"))
    }
}
