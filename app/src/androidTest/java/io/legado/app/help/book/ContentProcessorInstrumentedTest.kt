package io.legado.app.help.book

import androidx.test.ext.junit.runners.AndroidJUnit4
import io.legado.app.data.entities.Book
import io.legado.app.data.entities.BookChapter
import io.legado.app.data.entities.ReplaceRule
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ContentProcessorInstrumentedTest {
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
    fun sameTitleMarkerIsPersistedAndVisibleToProcessor() {
        val suffix = System.nanoTime()
        val book = Book(bookUrl = "content-marker-$suffix", name = "Marker $suffix", author = "Author")
        val chapter = BookChapter(url = "chapter-2", title = "Chapter Two", bookUrl = book.bookUrl)
        try {
            BookHelp.setRemoveSameTitle(book, chapter, removeSameTitle = false)
            assertFalse(BookHelp.removeSameTitle(book, chapter))
            assertTrue(ContentProcessor.get(book).removeSameTitleCache.contains(chapter.getFileName("nr")))
        } finally {
            BookHelp.setRemoveSameTitle(book, chapter, removeSameTitle = true)
            BookHelp.clearCache(book)
        }
    }
}
