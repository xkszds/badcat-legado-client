package io.legado.app.help.book

import io.legado.app.data.entities.Book
import io.legado.app.data.entities.BookChapter
import io.legado.app.data.entities.ReplaceRule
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

    @Test
    fun contentProcessorAppliesLiteralRuleAndRecordsEffectiveRule() {
        val book = Book(bookUrl = "content-processor-book", name = "Novel", author = "Author")
        val chapter = BookChapter(url = "chapter-1", title = "Chapter One", bookUrl = book.bookUrl)
        val rule = ReplaceRule(
            id = 19001L,
            name = "literal cleanup",
            pattern = "foo",
            replacement = "bar",
            isRegex = false,
            scopeContent = true,
        )
        val result = ContentProcessor.get(book).getContent(
            book = book,
            chapter = chapter,
            content = "Chapter One\nfoo body",
            includeTitle = false,
            useReplace = true,
            chineseConvert = false,
            reSegment = false,
            replaceEnabledOverride = true,
            titleReplaceRulesOverride = emptyList(),
            contentReplaceRulesOverride = listOf(rule),
        )
        assertTrue(result.sameTitleRemoved)
        assertTrue(result.textList.single().endsWith("bar body"))
        assertEquals(listOf(rule), result.effectiveReplaceRules)
    }

    @Test
    fun sameTitleMarkerCanBePersistedWithoutTouchingParsedChapterCache() {
        val book = Book(bookUrl = "content-marker-book", name = "Marker", author = "Author")
        val chapter = BookChapter(url = "chapter-2", title = "Chapter Two", bookUrl = book.bookUrl)
        BookContentProcessorFiles.setRemoveSameTitle(book, chapter, removeSameTitle = false)
        try {
            assertFalse(BookContentProcessorFiles.removeSameTitle(book, chapter))
            assertTrue(BookContentProcessorFiles.getChapterFiles(book).contains(chapter.getFileName("nr")))
        } finally {
            BookContentProcessorFiles.setRemoveSameTitle(book, chapter, removeSameTitle = true)
            BookContentProcessorFiles.clear(book)
        }
    }
}
