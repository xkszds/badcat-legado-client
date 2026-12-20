package io.legado.app.ui.association

import io.legado.app.data.entities.HighlightRuleFile
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class JsonImportTypeContractTest {
    @Test
    fun classifiesPinnedImportFileShapes() {
        assertEquals("highlightRule", jsonImportType(mapOf("type" to HighlightRuleFile.TYPE)))
        assertEquals("bookSource", jsonImportType(mapOf("bookSourceUrl" to "https://source")))
        assertEquals("rssSource", jsonImportType(mapOf("sourceUrl" to "https://rss")))
        assertEquals("replaceRule", jsonImportType(mapOf("pattern" to "foo")))
        assertEquals("theme", jsonImportType(mapOf("themeName" to "night")))
        assertEquals("dictRule", jsonImportType(mapOf("showRule" to "word")))
        assertEquals("txtRule", jsonImportType(mapOf("name" to "toc", "rule" to "body")))
        assertEquals("autoTask", jsonImportType(mapOf("cron" to "* * * * *", "script" to "1")))
        assertEquals("httpTts", jsonImportType(mapOf("name" to "tts", "url" to "https://tts")))
        assertEquals("bookshelf", jsonImportType(mapOf("name" to "book", "author" to "writer")))
    }

    @Test
    fun ambiguousHighlightAndReplacementShapeIsRejected() {
        assertNull(jsonImportType(mapOf("pattern" to "foo", "style" to "{}", "replacement" to "bar")))
        assertNull(jsonImportType(mapOf("unrelated" to true)))
    }
}
