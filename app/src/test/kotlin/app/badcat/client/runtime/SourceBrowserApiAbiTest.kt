package app.badcat.client.runtime

import android.webkit.JavascriptInterface
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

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
    fun loginBridgeExposesPinnedShowBrowserOverloads() {
        assertStringOverloads(RhinoSourceLoginExtensions::class.java, "showBrowser", setOf(1, 2, 3, 4))
    }

    @Test
    fun webViewJavaBridgeExposesThePinnedCommonJsExtensionSurface() {
        val annotated = SourceBrowserJavaJavascriptInterface::class.java.methods
            .filter { it.isAnnotationPresent(JavascriptInterface::class.java) }
            .groupBy { it.name }
            .mapValues { (_, methods) -> methods.map { it.parameterCount }.toSet() }
        val expected = mapOf(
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
        expected.forEach { (name, arities) ->
            assertEquals("Unexpected pinned WebView ABI for $name", arities, annotated[name])
        }
        assertTrue(annotated.containsKey("request"))
    }
}
