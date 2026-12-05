package app.badcat.client.runtime

import android.webkit.JavascriptInterface
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.net.URL

class SourceBrowserApiAbiTest {
    private fun assertStringOverloads(type: Class<*>, method: String, counts: Set<Int>) {
        val found = type.methods.filter { it.name == method }
            .map { it.parameterTypes.toList() }
            .filter { parameters -> parameters.all { it == String::class.java } }
            .map { it.size }
            .toSet()
        assertEquals("Unexpected $method(String...) ABI on ${type.simpleName}", counts, found)
    }

    @Test
    fun javaBridgeExposesPinnedOpenUrlAndShowBrowserOverloads() {
        assertStringOverloads(RhinoSafeSourceJavaExtensions::class.java, "openUrl", setOf(1, 2))
        assertStringOverloads(RhinoSafeSourceJavaExtensions::class.java, "showBrowser", setOf(1, 2, 3, 4))
    }

    @Test
    fun fluentRuleContextBridgePreservesJavascriptChainSemantics() {
        val type = SourceBrowserJavaJavascriptInterface::class.java
        // The Android Java Bridge exposes returned Java objects as JavaScript proxies.
        // Keep the returned object source-scoped and expose only its annotated facade API.
        val contentOverloads = type.methods.filter { it.name == "setContent" }
        assertEquals(setOf(1, 2), contentOverloads.map { it.parameterCount - 1 }.toSet())
        assertTrue(contentOverloads.all { it.returnType == RhinoSourceAnalyzeRuleFacade::class.java })
        assertEquals(RhinoSourceAnalyzeRuleFacade::class.java, type.methods.single {
            it.name == "setBaseUrl" && it.parameterCount == 2
        }.returnType)
        val facadeType = RhinoSourceAnalyzeRuleFacade::class.java
        assertEquals(
            setOf(1, 2, 3),
            facadeType.methods.filter { it.name == "getStringList" }.map { it.parameterCount }.toSet(),
        )
        assertEquals(
            setOf(1, 2),
            facadeType.methods.filter { it.name == "setContent" }.map { it.parameterCount }.toSet(),
        )
        assertEquals(
            setOf(1, 2, 3),
            facadeType.methods.filter { it.name == "getString" }.map { it.parameterCount }.toSet(),
        )
        val twoArgGetString = facadeType.methods.filter { it.name == "getString" && it.parameterCount == 2 }
        assertEquals(2, twoArgGetString.size)
        assertTrue(twoArgGetString.any { it.parameterTypes[1] == Boolean::class.javaPrimitiveType })
        assertTrue(twoArgGetString.any { it.parameterTypes[1] == Any::class.java })
        val threeArgGetString = facadeType.methods.single { it.name == "getString" && it.parameterCount == 3 }
        assertEquals(Any::class.java, threeArgGetString.parameterTypes[1])
        assertEquals(Boolean::class.javaPrimitiveType, threeArgGetString.parameterTypes[2])
        assertEquals(Any::class.java, facadeType.methods.single {
            it.name == "getStringList" && it.parameterCount == 2
        }.parameterTypes[1])
        assertEquals(Any::class.java, facadeType.methods.single {
            it.name == "getStringList" && it.parameterCount == 3
        }.parameterTypes[1])
        assertTrue(facadeType.methods
            .filter { it.name in setOf("content", "getString", "getStringList", "getElement", "getElements", "setBaseUrl", "setContent") }
            .all { it.isAnnotationPresent(JavascriptInterface::class.java) })
        assertEquals(RhinoSourceElementJavascriptFacade::class.java, facadeType.methods
            .single { it.name == "getElement" }.returnType)
        assertEquals(RhinoSourceElementListJavascriptFacade::class.java, facadeType.methods
            .single { it.name == "getElements" }.returnType)
        assertTrue(RhinoSourceElementJavascriptFacade::class.java.declaredMethods
            .filter { it.name !in setOf("ensureActive", "wrap", "wrapList") }
            .all { it.isAnnotationPresent(JavascriptInterface::class.java) })
        assertTrue(RhinoSourceElementListJavascriptFacade::class.java.declaredMethods
            .filter { it.name !in setOf("ensureActive", "wrap") }
            .all { it.isAnnotationPresent(JavascriptInterface::class.java) })
        assertEquals(URL::class.java, type.methods.single {
            it.name == "setRedirectUrl" && it.parameterCount == 2
        }.returnType)
        assertEquals(String::class.java, type.methods.single {
            it.name == "getString" && it.parameterCount == 4 && it.parameterTypes[2] == Boolean::class.javaPrimitiveType
        }.returnType)
        assertTrue(SourceBrowserBridgeNames.create().injectionScript().contains(
            "return typeof value === 'function' ? (...args) => target[property](capability, ...args) : value;"
        ))
        assertTrue(!SourceBrowserBridgeNames.create().injectionScript().contains(
            "target[property](...args); return javaApi;"
        ))
        assertEquals(
            setOf(1, 2, 3, 4),
            type.methods.filter { it.name == "open" && it.isAnnotationPresent(JavascriptInterface::class.java) }
                .map { it.parameterCount - 1 }.toSet(),
        )
    }

    @Test
    fun everyNativeBridgeMethodRequiresThePerDialogCapabilityFirst() {
        val bridgeTypes = listOf(
            SourceBrowserJavaJavascriptInterface::class.java,
            SourceBrowserSourceJavascriptInterface::class.java,
            SourceBrowserCacheJavascriptInterface::class.java,
            SourceBrowserBasicJavascriptInterface::class.java,
        )
        bridgeTypes.forEach { type ->
            type.methods.filter { it.isAnnotationPresent(JavascriptInterface::class.java) }
                .forEach { method ->
                    assertTrue(
                        "${type.simpleName}.${method.name} must take the capability as its first argument",
                        method.parameterCount >= 1 &&
                            method.parameterTypes[0] == String::class.java,
                    )
                }
        }
        assertEquals(String::class.java, SourceBrowserCacheJavascriptInterface::class.java.methods
            .single { it.name == "getFromMemory" }.parameterTypes[0])
        assertEquals(String::class.java, SourceBrowserBasicJavascriptInterface::class.java.methods
            .single { it.name == "onCloseRequested" }.parameterTypes[0])
    }

    @Test
    fun loginBridgeExposesPinnedShowBrowserOverloads() {
        assertStringOverloads(RhinoSourceLoginExtensions::class.java, "showBrowser", setOf(1, 2, 3, 4))
    }

    @Test
    fun webViewJavaBridgeExposesThePinnedCommonJsExtensionSurface() {
        val annotatedMethods = SourceBrowserJavaJavascriptInterface::class.java.methods
            .filter { it.isAnnotationPresent(JavascriptInterface::class.java) }
        assertTrue("Every annotated native bridge method must require the hidden capability first",
            annotatedMethods.all { it.parameterCount > 0 && it.parameterTypes[0] == String::class.java })
        val annotated = annotatedMethods.groupBy { it.name }
            .mapValues { (_, methods) -> methods.map { it.parameterCount - 1 }.toSet() }
        val expected = mapOf(
            "upConfig" to setOf(1),
            "request" to setOf(3),
            "toast" to setOf(1),
            "longToast" to setOf(1),
            "log" to setOf(1),
            "ajax" to setOf(1, 2),
            "connect" to setOf(1, 2, 3),
            "post" to setOf(3, 4),
            "head" to setOf(2, 3),
            "put" to setOf(2),
            "get" to setOf(1, 2, 3),
            "getStringList" to setOf(3),
            "getString" to setOf(2, 3),
            "setContent" to setOf(1, 2),
            "setBaseUrl" to setOf(1),
            "setRedirectUrl" to setOf(1),
            "searchBook" to setOf(1, 2),
            "addBook" to setOf(1),
            "showPhoto" to setOf(1),
            "open" to setOf(1, 2, 3, 4),
            "getCookie" to setOf(1, 2),
            "openUrl" to setOf(1, 2),
            "cacheContent" to setOf(2),
            "importScript" to setOf(1),
            "cacheFile" to setOf(1, 2),
            "downloadFile" to setOf(1, 2),
            "base64Decode" to setOf(1, 2),
            "base64Encode" to setOf(1, 2),
            "hexDecodeToString" to setOf(1),
            "hexEncodeToString" to setOf(1),
            "timeFormatUTC" to setOf(3),
            "timeFormat" to setOf(1),
            "encodeURI" to setOf(1, 2),
            "htmlFormat" to setOf(1, 2),
            "t2s" to setOf(1),
            "s2t" to setOf(1),
            "getWebViewUA" to setOf(0),
            "readTxtFile" to setOf(1, 2),
            "deleteFile" to setOf(1),
            "unzipFile" to setOf(1),
            "un7zFile" to setOf(1),
            "unrarFile" to setOf(1),
            "unArchiveFile" to setOf(1),
            "getTxtInFolder" to setOf(1),
            "getZipStringContent" to setOf(2, 3),
            "getRarStringContent" to setOf(2, 3),
            "get7zStringContent" to setOf(2, 3),
            "toNumChapter" to setOf(1),
            "androidId" to setOf(0),
            "randomUUID" to setOf(0),
            "openVideoPlayer" to setOf(2, 3),
            "getReadBookConfig" to setOf(0),
            "getThemeMode" to setOf(0),
            "getThemeConfig" to setOf(0)
        )
        assertEquals("Unexpected annotated WebView Java API surface", expected, annotated)
        assertTrue(SourceBrowserJavaJavascriptInterface::class.java.methods.single {
            it.name == "getStringList" && it.parameterCount == 4
        }.isAnnotationPresent(JavascriptInterface::class.java))
        assertTrue(SourceBrowserJavaJavascriptInterface::class.java.methods.single {
            it.name == "getString" && it.parameterCount == 4
        }.isAnnotationPresent(JavascriptInterface::class.java))
        assertTrue(SourceBrowserJavaJavascriptInterface::class.java.methods.single {
            it.name == "getString" && it.parameterCount == 3
        }.isAnnotationPresent(JavascriptInterface::class.java))
        assertEquals(String::class.java, SourceBrowserJavaJavascriptInterface::class.java.methods
            .single { it.name == "getStringList" }.returnType)
        assertTrue(RhinoSourceAnalyzeRuleFacade::class.java.methods
            .filter { it.name == "getStringList" }
            .all { it.returnType == String::class.java })
        assertEquals(java.net.URL::class.java, SourceBrowserJavaJavascriptInterface::class.java.methods
            .single { it.name == "setRedirectUrl" }.returnType)
        val javaMethods = SourceBrowserJavaJavascriptInterface::class.java.methods
        assertEquals(String::class.java, javaMethods.single {
            it.name == "connect" && it.parameterCount == 4
        }.returnType)
        assertEquals(String::class.java, javaMethods.single {
            it.name == "ajax" && it.parameterCount == 3
        }.returnType)
        assertEquals(String::class.java, javaMethods.single {
            it.name == "head" && it.parameterCount == 4
        }.returnType)
        assertEquals(String::class.java, javaMethods.single {
            it.name == "getStringList" && it.parameterCount == 4
        }.returnType)
        assertEquals(String::class.java, javaMethods.single {
            it.name == "getString" && it.parameterCount == 4
        }.returnType)
        val timeFormatUtc = javaMethods.single {
            it.name == "timeFormatUTC" && it.parameterCount == 4
        }
        assertEquals(String::class.java, timeFormatUtc.returnType)
        assertEquals(String::class.java, timeFormatUtc.parameterTypes[2])
        assertEquals(Long::class.javaPrimitiveType, timeFormatUtc.parameterTypes[1])
        assertEquals(Int::class.javaPrimitiveType, timeFormatUtc.parameterTypes[3])
        assertEquals(Any::class.java, SourceBrowserJavaJavascriptInterface::class.java.methods
            .single { it.name == "setContent" && it.parameterCount == 3 }.parameterTypes[1])
        assertEquals(Any::class.java, SourceBrowserJavaJavascriptInterface::class.java.methods
            .single { it.name == "cacheContent" }.parameterTypes[1])
    }
}
