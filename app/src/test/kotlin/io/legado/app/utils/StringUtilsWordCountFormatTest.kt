package io.legado.app.utils

import org.junit.Assert.assertEquals
import org.junit.Test

class StringUtilsWordCountFormatTest {
    @Test
    fun integerWordCountsFollowPinnedFormattingBoundaries() {
        assertEquals("", StringUtils.wordCountFormat(0))
        assertEquals("", StringUtils.wordCountFormat(-1))
        assertEquals("9999字", StringUtils.wordCountFormat(9999))
        assertEquals("10000字", StringUtils.wordCountFormat(10000))
        assertEquals("1万字", StringUtils.wordCountFormat(10001))
        assertEquals("12.3万字", StringUtils.wordCountFormat(123456))
    }

    @Test
    fun stringWordCountsPreserveNonNumericTextAndNullSemantics() {
        assertEquals("", StringUtils.wordCountFormat(null))
        assertEquals("", StringUtils.wordCountFormat("0"))
        assertEquals("42字", StringUtils.wordCountFormat("42"))
        assertEquals("1万字", StringUtils.wordCountFormat("10001"))
        assertEquals("约十万字", StringUtils.wordCountFormat("约十万字"))
        assertEquals(" 42 ", StringUtils.wordCountFormat(" 42 "))
        assertEquals("", StringUtils.wordCountFormat("-1"))
    }
}
