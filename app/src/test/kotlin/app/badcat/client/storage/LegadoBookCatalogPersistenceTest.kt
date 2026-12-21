package app.badcat.client.storage

import app.badcat.engine.BookChapter
import app.badcat.engine.BookCandidate
import app.badcat.engine.BookDetail
import app.badcat.engine.LegadoBook
import app.badcat.engine.LegadoBookChapter
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class LegadoBookCatalogPersistenceTest {
    @Test
    fun refreshPreservesReadingConfigurationUnknownRawAndChapterMetadata() {
        val oldBook = LegadoBook(
            bookUrl = "https://source/book",
            origin = "source",
            originName = "Old source name",
            name = "Old name",
            author = "Old author",
            totalChapterNum = 1,
            durChapterIndex = 0,
            durChapterPos = 4321,
            durChapterTitle = "Old chapter",
            group = 7,
            readConfig = app.badcat.engine.LegadoReadConfig(reverseToc = true),
            rawJson = """{"futureBookField":{"keep":true}}""",
        )
        val oldChapter = LegadoBookChapter(
            url = "https://source/chapter/1",
            title = "Old chapter",
            bookUrl = oldBook.bookUrl,
            index = 0,
            variable = """{"chapterVar":"keep"}""",
            imgUrl = "https://source/image",
            wordCount = "12万字",
            rawJson = """{"futureChapterField":"keep"}""",
        )
        val detail = BookDetail(
            sourceId = "source",
            name = "Updated name",
            author = "Updated author",
            bookUrl = oldBook.bookUrl,
            tocUrl = "https://source/catalog",
            kind = "Fantasy",
            wordCount = "120万字",
        )
        val result = buildLegadoBookCatalogSnapshot(
            sourceId = "source",
            sourceName = "Current source",
            bookUrl = oldBook.bookUrl,
            fallbackBookName = "Search title",
            detail = detail,
            chapters = listOf(
                BookChapter(
                    index = 0,
                    title = "Old chapter",
                    url = oldChapter.url,
                    bookUrl = oldBook.bookUrl,
                    baseUrl = "https://source/catalog?page=2",
                    wordCount = null,
                ),
                BookChapter(
                    index = 1,
                    title = "Chapter 2",
                    url = "https://source/chapter/2",
                    bookUrl = oldBook.bookUrl,
                    baseUrl = "https://source/catalog?page=2",
                ),
            ),
            previousBook = oldBook,
            previousChapters = listOf(oldChapter),
            tocCountWords = true,
            checkedAt = 99L,
        )
        val (book, chapters) = result
        assertEquals("Updated name", book.name)
        assertEquals("Current source", book.originName)
        assertEquals(7L, book.group)
        assertEquals(4321, book.durChapterPos)
        assertEquals(true, book.readConfig?.reverseToc)
        assertEquals("""{"futureBookField":{"keep":true}}""", book.rawJson)
        assertEquals("12万字", chapters[0].wordCount)
        assertEquals(oldChapter.variable, chapters[0].variable)
        assertEquals(oldChapter.imgUrl, chapters[0].imgUrl)
        assertEquals(oldChapter.rawJson, chapters[0].rawJson)
        assertEquals("https://source/catalog?page=2", chapters[0].baseUrl)
        assertEquals(1, book.lastCheckCount)
        assertEquals(99L, book.latestChapterTime)
    }

    @Test
    fun followsPinnedTocCountWordsGateForExistingChapterMetadata() {
        val detail = BookDetail(
            sourceId = "source",
            name = "Title",
            bookUrl = "https://source/book",
        )
        val previous = LegadoBookChapter(
            url = "https://source/chapter",
            title = "Chapter",
            bookUrl = detail.bookUrl,
            index = 0,
            wordCount = "10万字",
            variable = """{"old":"value"}""",
            imgUrl = "https://source/image",
        )
        val result = buildLegadoBookCatalogSnapshot(
            "source", "Source", detail.bookUrl, "Title", detail,
            listOf(BookChapter(0, "Chapter", previous.url, bookUrl = detail.bookUrl)),
            null, listOf(previous), false, 2L,
        ).second.single()
        assertEquals(null, result.wordCount)
        assertEquals(null, result.variable)
        assertEquals(null, result.imgUrl)
    }


    @Test
    fun fallbackDetailRetainsSearchMetadataWhenDetailAndSearchPersistenceAreUnavailable() {
        val candidate = BookCandidate(
            sourceId = "source",
            name = "Search title",
            author = "Search author",
            bookUrl = "https://source/book",
            coverUrl = "https://source/cover.jpg",
            latestChapter = "Latest from search",
            intro = "Search introduction",
            status = "连载",
            kind = "Fantasy",
            wordCount = "120万字",
            tocUrl = "https://source/catalog?page=2",
        )

        val detail = candidate.toCatalogFallbackBookDetail()

        assertEquals("Search title", detail.name)
        assertEquals("Search author", detail.author)
        assertEquals("https://source/cover.jpg", detail.coverUrl)
        assertEquals("Latest from search", detail.latestChapter)
        assertEquals("Search introduction", detail.intro)
        assertEquals("连载", detail.status)
        assertEquals("Fantasy", detail.kind)
        assertEquals("120万字", detail.wordCount)
        assertEquals("https://source/catalog?page=2", detail.tocUrl)
    }

    @Test
    fun fallbackDetailUsesBookUrlOnlyWhenSearchHasNoTocUrl() {
        val candidate = BookCandidate(
            sourceId = "source",
            name = "Search title",
            bookUrl = "https://source/book",
            tocUrl = " ",
        )

        assertEquals(
            candidate.bookUrl,
            candidate.toCatalogFallbackBookDetail().tocUrl,
        )
    }

    @Test
    fun refusesEmptyOrCrossBookCatalogs() {
        val detail = BookDetail(
            sourceId = "source",
            name = "Title",
            bookUrl = "https://source/book",
        )
        assertThrows(IllegalArgumentException::class.java) {
            buildLegadoBookCatalogSnapshot(
                "source", "Source", detail.bookUrl, "Title", detail,
                emptyList(), null, emptyList(), true, 1L,
            )
        }
        assertThrows(IllegalArgumentException::class.java) {
            buildLegadoBookCatalogSnapshot(
                "source", "Source", detail.bookUrl, "Title", detail,
                listOf(BookChapter(0, "Chapter", "https://source/chapter", bookUrl = "other")),
                null, emptyList(), true, 1L,
            )
        }
    }
}
