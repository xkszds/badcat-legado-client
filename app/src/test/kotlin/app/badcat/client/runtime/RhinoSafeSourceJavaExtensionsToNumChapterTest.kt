package app.badcat.client.runtime

import org.junit.Assert.assertEquals
import org.junit.Test

class RhinoSafeSourceJavaExtensionsToNumChapterTest {
    private val extensions = RhinoSafeSourceJavaExtensions(
        sourceId = "chapter-number-test",
        store = InMemorySourceScriptKeyValueStore,
    )

    @Test
    fun convertsArabicChineseAndFinancialChineseNumerals() {
        assertEquals("第12章", extensions.toNumChapter("第十二章"))
        assertEquals("第1025章", extensions.toNumChapter("第一零二五章"))
        assertEquals("第2025章", extensions.toNumChapter("第两千零二十五章"))
        assertEquals("第12章", extensions.toNumChapter("第拾贰章"))
    }

    @Test
    fun normalizesFullWidthDigitsAndWhitespace() {
        assertEquals("第12章", extensions.toNumChapter("第 １２ 章"))
        assertEquals("第1025章", extensions.toNumChapter("第１ ０２５章"))
    }

    @Test
    fun preservesUpstreamPatternAndFallbackBehavior() {
        assertEquals("章节十二", extensions.toNumChapter("章节十二"))
        assertEquals("第-1章", extensions.toNumChapter("第未知章"))
        assertEquals("第12章", extensions.toNumChapter("前缀第十二章后缀"))
        assertEquals(null, extensions.toNumChapter(null))
    }

    @Test
    fun bridgeExposesTheJavascriptInterfaceMethod() {
        val bridge = SourceWebViewJavaBridge(
            sourceId = "chapter-number-test",
            keyValueStore = InMemorySourceScriptKeyValueStore,
            userAgent = "test-agent",
        )
        assertEquals("第12章", bridge.toNumChapter("第十二章"))
    }
}
