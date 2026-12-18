package io.legado.app.model.jsSource

import io.legado.app.constant.BookType
import io.legado.app.data.entities.Book
import io.legado.app.data.entities.BookChapter
import io.legado.app.data.entities.BookSource
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class JsSourceMarshallerTest {
    private fun source() = BookSource(
        bookSourceUrl = "https://source.example/",
        bookSourceName = "test source",
        customOrder = 7,
    )

    @Test
    fun searchResultsKeepSourceIdentityAndRejectMalformedEntries() {
        val books = JsSourceMarshaller.parseSearchBooks(
            """[
                {"name":"A","author":"author","bookUrl":"/a","type":4},
                {"name":"missing url"},
                {"name":"B","author":"author","bookUrl":"/b","type":-1},
                null
            ]""",
            source(),
        )

        assertEquals(listOf("A", "B"), books.map { it.name })
        assertEquals(listOf("https://source.example/a", "https://source.example/b"), books.map { it.bookUrl })
        assertEquals(listOf("https://source.example/", "https://source.example/"), books.map { it.origin })
        assertEquals(listOf(7, 7), books.map { it.originOrder })
        assertEquals(BookType.text, books[1].type)
    }

    @Test
    fun detailMergeHonorsRenamePolicyAndNormalizesDownloadUrlsAndVariables() {
        val book = Book(bookUrl = "https://source.example/book/1", name = "existing", author = "")
        JsSourceMarshaller.mergeBookInfo(
            book,
            """{
                "name":"replacement",
                "author":"writer",
                "downloadUrls":["/file.epub","javascript:alert(1)","https://cdn.example/file.pdf"],
                "variable":{"token":"abc"},
                "type":4
            }""",
            source(),
            canReName = false,
        )

        assertEquals("existing", book.name)
        assertEquals("writer", book.author)
        assertEquals(
            listOf("https://source.example/file.epub", "https://cdn.example/file.pdf"),
            book.downloadUrls,
        )
        assertEquals("abc", book.variableMap["token"])
        assertEquals(BookType.video, book.type)
    }

    @Test
    fun chapterResultsResolveRelativeUrlsAndAssignStableIndices() {
        val book = Book(
            bookUrl = "https://source.example/book/1",
            tocUrl = "https://source.example/book/toc/",
        )
        val chapters = JsSourceMarshaller.parseChapters(
            """[
                {"title":"one","url":"1.html"},
                {"title":"two","url":"../2.html"},
                {"title":"","url":"ignored.html"},
                {"title":"volume","url":"volume","isVolume":true}
            ]""",
            book,
            source(),
        )

        assertEquals(3, chapters.size)
        assertEquals(
            listOf(
                "https://source.example/book/toc/1.html",
                "https://source.example/book/2.html",
                "https://source.example/book/toc/volume",
            ),
            chapters.map { it.url },
        )
        assertEquals(listOf(0, 1, 2), chapters.map { it.index })
        assertTrue(chapters.all { it.bookUrl == book.bookUrl && it.baseUrl == book.tocUrl })
        assertFalse(chapters[2].isVolume)
    }

    @Test(expected = Exception::class)
    fun malformedSearchJsonIsNotSilentlyAccepted() {
        JsSourceMarshaller.parseSearchBooks("{", source())
    }
}
