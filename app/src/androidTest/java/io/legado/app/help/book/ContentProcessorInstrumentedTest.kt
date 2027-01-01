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

    @Test
    fun sameTitleMarkerCacheFollowsFolderMigrationAndBookCacheClear() {
        val suffix = System.nanoTime()
        val oldBook = Book(
            bookUrl = "marker-migration-old-$suffix",
            name = "Old marker book $suffix",
            author = "Author",
            origin = "marker-source-$suffix",
        )
        val newBook = Book(
            bookUrl = "marker-migration-new-$suffix",
            name = "New marker book $suffix",
            author = "Author",
            origin = oldBook.origin,
        )
        val oldChapter = BookChapter(
            url = "chapter-1",
            title = "Chapter One",
            bookUrl = oldBook.bookUrl,
        )
        val newChapter = oldChapter.copy(bookUrl = newBook.bookUrl)
        val fileName = oldChapter.getFileName("nr")
        val oldProcessor = ContentProcessor.get(oldBook)
        val newProcessor = ContentProcessor.get(newBook)
        try {
            BookHelp.setRemoveSameTitle(oldBook, oldChapter, removeSameTitle = false)
            assertTrue(oldProcessor.removeSameTitleCache.contains(fileName))

            BookHelp.updateCacheFolder(oldBook, newBook)

            assertFalse(BookHelp.removeSameTitle(newBook, newChapter))
            assertTrue(newProcessor.removeSameTitleCache.contains(fileName))
            assertFalse(oldProcessor.removeSameTitleCache.contains(fileName))

            BookHelp.clearCache(newBook)
            assertTrue(BookHelp.removeSameTitle(newBook, newChapter))
            assertFalse(newProcessor.removeSameTitleCache.contains(fileName))
        } finally {
            BookHelp.clearCache(oldBook)
            BookHelp.clearCache(newBook)
        }
    }

    @Test
    fun globalCacheClearDropsInMemoryDuplicateTitleMarkers() {
        val suffix = System.nanoTime()
        val book = Book(
            bookUrl = "marker-global-clear-$suffix",
            name = "Global marker $suffix",
            author = "Author",
            origin = "marker-source-$suffix",
        )
        val chapter = BookChapter(
            url = "chapter-1",
            title = "Chapter One",
            bookUrl = book.bookUrl,
        )
        val processor = ContentProcessor.get(book)
        val fileName = chapter.getFileName("nr")
        try {
            BookHelp.setRemoveSameTitle(book, chapter, removeSameTitle = false)
            assertTrue(processor.removeSameTitleCache.contains(fileName))

            BookHelp.clearCache()

            assertTrue(BookHelp.removeSameTitle(book, chapter))
            assertFalse(processor.removeSameTitleCache.contains(fileName))
        } finally {
            BookHelp.clearCache(book)
        }
    }
}
