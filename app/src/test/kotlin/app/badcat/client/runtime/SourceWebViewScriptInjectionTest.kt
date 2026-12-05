package app.badcat.client.runtime

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.test.assertFailsWith
import com.google.gson.Gson

class SourceWebViewScriptInjectionTest {
    @Test
    fun ordinaryNavigationScriptIsNotWrapped() {
        val script = "document.documentElement.outerHTML"
        assertEquals(script, SourceWebViewScriptInjection.wrap(script, ruleMode = false))
    }

    @Test
    fun ruleModeGetsLexicalAliasesAndEvaluatesTheOriginalScript() {
        val script = "java.get('marker') + source.getKey() + cache.get('cached')"
        val wrapped = SourceWebViewScriptInjection.wrap(script, ruleMode = true)

        assertTrue(wrapped.contains("const cache = window.cache"))
        assertTrue(wrapped.contains("const source = window.source"))
        assertTrue(wrapped.contains("const nativeJava = window.java"))
        assertTrue(wrapped.contains("new Proxy(nativeJava"))
        assertTrue(wrapped.contains("const result = eval("))
        assertTrue(wrapped.contains("Promise.resolve(result).then("))
        assertTrue(wrapped.contains("__badcatAnalyzeRuleResult"))
        assertTrue(wrapped.contains("java.get"))
        assertTrue(wrapped.contains("makeElement"))
        assertTrue(wrapped.contains("makeCollection"))
        assertTrue(wrapped.contains("makeXPathNode"))
        assertTrue(wrapped.contains("__badcatType: \"cssElement\""))
        assertTrue(wrapped.contains("__badcatType: \"cssCollection\""))
        assertTrue(wrapped.contains("__badcatType: \"xpathNode\""))
        assertTrue(wrapped.contains("selectionItems: selectionItems && selectionItems.length ? selectionItems : null"))
        assertTrue(wrapped.contains("list.toJSON = function()"))
        assertTrue(wrapped.contains("numberExact: value.numberExact"))
        assertTrue(wrapped.contains("nativeJava.cssNodeCallJson"))
        assertTrue(wrapped.contains("target.getElementWithPreviousResultJson"))
        assertTrue(wrapped.contains("target.getStringWithPreviousResultJson"))
        assertTrue(wrapped.contains("target.getStringWithPreviousResultAndUnescapeJson"))
        assertTrue(wrapped.contains("typeof args[0] === \"boolean\""))
        assertTrue(wrapped.contains("target.getStringListWithPreviousResultJson"))
        assertTrue(wrapped.contains("JSON.stringify(previous) || \"null\""))
        assertTrue(wrapped.contains("nativeCall(\"select\", String(selector))"))
        assertTrue(wrapped.contains("nativeJava.xpathNodeSelectJson"))
        assertTrue(wrapped.contains("String(value.nodeToken || \"\"), String(xpath), false"))
        assertTrue(wrapped.contains("String(value.nodeToken || \"\"), String(xpath), true"))
        assertTrue(wrapped.contains("selOne: xpath"))
        assertTrue(wrapped.contains("siblingsHtml"))
        assertTrue(wrapped.contains("ancestorHtml"))
        assertTrue(wrapped.contains("nextHtml"))
        assertTrue(wrapped.contains("children: ()"))
        assertTrue(wrapped.contains("parent: ()"))
        assertTrue(wrapped.contains("siblings: ()"))
        assertTrue(wrapped.contains("value.isEmpty = function()"))
        assertTrue(wrapped.contains("list.size = function()"))
        assertTrue(wrapped.contains("list.isEmpty = function()"))
        assertTrue(wrapped.contains("nativeCall(\"isEmpty\")"))
        assertTrue(wrapped.contains("list.get = function(index)"))
        assertTrue(wrapped.contains("list.toArray = function()"))
        assertTrue(wrapped.contains("nativeCall(\"is\", String(selector))"))
        assertTrue(wrapped.contains("nativeCall(\"has\", String(selector))"))
        assertTrue(wrapped.contains("nativeCall(\"eachText\")"))
        assertTrue(wrapped.contains("nativeCall(\"eachAttr\", String(name))"))
        assertTrue(wrapped.contains("nativeCall(\"not\", String(selector))"))
        assertTrue(wrapped.contains("nativeCall(\"eq\", Number(index))"))
        assertTrue(wrapped.contains(Gson().toJson(script)))
    }

    @Test
    fun ruleModeSeedsPreviousAnalyzeRuleStageResult() {
        val wrapped = SourceWebViewScriptInjection.wrap(
            script = "result.name",
            ruleMode = true,
            initialResultJson = """{"name":"Novel"}""",
        )
        assertTrue(wrapped.contains("window.result = JSON.parse("))
        assertTrue(wrapped.contains(Gson().toJson("""{"name":"Novel"}""")))
    }

    @Test
    fun ruleModeExposesPromiseBasedHttpAwaitMethodsAndCorrelatedCallbacks() {
        val wrapped = SourceWebViewScriptInjection.wrap("getAwait('/book')", ruleMode = true)

        assertTrue(wrapped.contains("new Promise"))
        assertTrue(wrapped.contains("java.request(name"))
        assertTrue(wrapped.contains("window.run"))
        assertTrue(wrapped.contains("window.ajaxAwait"))
        assertTrue(wrapped.contains("target.startBrowserAwaitJson"))
        assertTrue(wrapped.contains("makeStrResponse(JSON.parse(target.startBrowserAwaitJson"))
        assertTrue(wrapped.contains("target.ajaxAllJson"))
        assertTrue(wrapped.contains("target.ajaxTestAllJson"))
        assertTrue(wrapped.contains("makeStrResponse"))
        assertTrue(wrapped.contains("raw.code = () => code"))
        assertTrue(wrapped.contains("raw.request = () => requestFacade"))
        assertTrue(wrapped.contains("raw.networkResponse = () => data.networkResponse ? makeRawResponse"))
        assertTrue(wrapped.contains("raw.cacheResponse = () => data.cacheResponse ? makeRawResponse"))
        assertTrue(wrapped.contains("raw.priorResponse = () => data.priorResponse ? makeRawResponse"))
        assertTrue(wrapped.contains("raw.sentRequestAtMillis = () => Number(data.sentRequestAtMillis || 0)"))
        assertTrue(wrapped.contains("raw.receivedResponseAtMillis = () => Number(data.receivedResponseAtMillis || 0)"))
        assertTrue(wrapped.contains("method: () => requestMethod"))
        assertTrue(wrapped.contains("headers: () => requestHeaderFacade"))
        assertTrue(wrapped.contains("name: index =>"))
        assertTrue(wrapped.contains("value: index =>"))
        assertTrue(wrapped.contains("contentLength: () => Number(requestBodyLength)"))
        assertTrue(wrapped.contains("url: () => requestUrlFacade"))
        assertTrue(wrapped.contains("callTime: callTimeValue"))
        assertTrue(wrapped.contains("window.connectAwait"))
        assertTrue(wrapped.contains("window.getStringAwait"))
        assertTrue(wrapped.contains("window.getAwait"))
        assertTrue(wrapped.contains("window.headAwait"))
        assertTrue(wrapped.contains("window.postAwait"))
        assertTrue(wrapped.contains("window.webViewAwait"))
        assertTrue(wrapped.contains("window.webViewGetSourceAwait"))
        assertTrue(wrapped.contains("window.webViewGetOverrideUrlAwait"))
        assertTrue(wrapped.contains("window.decryptStrAwait"))
        assertTrue(wrapped.contains("window.encryptBase64Await"))
        assertTrue(wrapped.contains("window.encryptHexAwait"))
        assertTrue(wrapped.contains("window.createSignHexAwait"))
        assertTrue(wrapped.contains("window.downloadFileAwait"))
        assertTrue(wrapped.contains("window.readTxtFileAwait"))
        assertTrue(wrapped.contains("window.importScriptAwait"))
        assertTrue(wrapped.contains("window.__badcatBridgeResult"))
    }

    @Test
    fun overrideUrlRegexUsesFullMatchAndRejectsInvalidOrOversizedPatterns() {
        val regex = SourceWebViewOverrideUrlPolicy.compile("https://redirect\\.example/.*")
        assertTrue(SourceWebViewOverrideUrlPolicy.matches(regex, "https://redirect.example/book/1"))
        assertEquals(false, SourceWebViewOverrideUrlPolicy.matches(regex, "https://other.example/redirect.example/book"))
        assertFailsWith<IllegalArgumentException> { SourceWebViewOverrideUrlPolicy.compile("[") }
        assertFailsWith<IllegalArgumentException> {
            SourceWebViewOverrideUrlPolicy.compile("x".repeat(SourceWebViewOverrideUrlPolicy.MAX_PATTERN_CHARS + 1))
        }
    }

    @Test
    fun retriesCanReuseTheWrapperWithoutRedeclaringGlobalLexicalBindings() {
        val first = SourceWebViewScriptInjection.wrap("1 + 1", ruleMode = true)
        val second = SourceWebViewScriptInjection.wrap("2 + 2", ruleMode = true)

        assertTrue(first.startsWith("(function ()"))
        assertTrue(second.startsWith("(function ()"))
        assertTrue(first.contains("window.__badcatBridgeCallbacks ||"))
        assertTrue(first.contains("window.__badcatBridgeResult"))
        assertTrue(second.contains("window.__badcatBridgeResult"))
    }
}
