package io.legado.app.help.webView

import org.junit.Assert.assertTrue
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
            "CacheManager.putMemory(id, it.localizedMessage ?: \"err\")",
            "webViewRef.get()?.evaluateJavascript",
            "val JS_INJECTION by lazy", "val JS_INJECTION2 by lazy", "val basicJs by lazy",
            "window.\\$JSBridgeResult",
            "WebViewJavascriptInterfaceNames.nameJava", "WebViewJavascriptInterfaceNames.nameCache",
            "WebViewJavascriptInterfaceNames.nameSource", "WebViewJavascriptInterfaceNames.nameBasic"
        ).forEach { assertTrue("Missing pinned WebJsExtensions contract: $it", source.contains(it)) }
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
