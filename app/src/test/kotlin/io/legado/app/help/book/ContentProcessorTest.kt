package io.legado.app.help.book

import io.legado.app.data.entities.Book
import io.legado.app.data.entities.BookChapter
import io.legado.app.data.entities.ReplaceRule
import splitties.init.appCtx
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ContentProcessorTest {
    @Test
    fun processBookParagraphsTracksTitleLengthAndIndent() {
        val result = processBookParagraphs(
            content = "Title\nFirst paragraph\nSecond paragraph",
            includeTitle = true,
            titleLineCount = 1,
            paragraphIndent = "  ",
        )
        assertEquals(listOf("Title", "  First paragraph", "  Second paragraph"), result.textList)
        assertEquals(6, result.titleLength)
    }

    @Test
    fun sameTitleMatcherRecognizesBookAndChapterPrefix() {
        val matcher = sameTitleLineMatcher(
            content = "Novel: Chapter One\nBody text",
            namePattern = java.util.regex.Pattern.quote("Novel"),
            titlePattern = java.util.regex.Pattern.quote("Chapter One"),
        )
        assertTrue(matcher.find())
        assertEquals("Novel: Chapter One\n", matcher.group())
    }

}
