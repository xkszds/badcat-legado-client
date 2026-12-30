package io.legado.app.constant

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class LegadoModelConstantsTest {

    @Test
    fun bookSourceTypeValuesMatchPinnedUpstream() {
        assertEquals(0, BookSourceType.default)
        assertEquals(1, BookSourceType.audio)
        assertEquals(2, BookSourceType.image)
        assertEquals(3, BookSourceType.file)
        assertEquals(4, BookSourceType.video)
    }

    @Test
    fun bookTypeBitFlagsMatchPinnedUpstream() {
        assertEquals(4, BookType.video)
        assertEquals(8, BookType.text)
        assertEquals(16, BookType.updateError)
        assertEquals(32, BookType.audio)
        assertEquals(64, BookType.image)
        assertEquals(128, BookType.webFile)
        assertEquals(256, BookType.local)
        assertEquals(512, BookType.archive)
        assertEquals(1024, BookType.notShelf)
        assertEquals(236, BookType.allBookType)
        assertEquals(492, BookType.allBookTypeLocal)
    }

    @Test
    fun sourceGroupsSplitOnAllPinnedSeparators() {
        assertEquals(
            listOf("one", "two", "three", "four"),
            "one,two;three，four".split(AppPattern.splitGroupRegex),
        )
    }

    @Test
    fun sourceJsPatternMatchesBothPinnedForms() {
        assertTrue(AppPattern.JS_PATTERN.matcher("<js>return 1</js>").matches())
        assertTrue(AppPattern.JS_PATTERN.matcher("@js:return 1").matches())
    }
}
