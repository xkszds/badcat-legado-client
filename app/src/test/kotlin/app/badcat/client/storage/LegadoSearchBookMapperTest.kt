package app.badcat.client.storage

import app.badcat.engine.BookCandidate
import app.badcat.engine.BookDetail
import app.badcat.engine.BookSource
import app.badcat.engine.LegadoBookType
import app.badcat.engine.LegadoSearchBook
import org.junit.Assert.assertEquals
import org.junit.Test

class LegadoSearchBookMapperTest {
    @Test
    fun searchCandidateMapsAllAvailableSearchBookFieldsAndSourceOrder() {
        val source = BookSource(id = "source://one", name = "Source One", baseUrl = "https://source.example/", customOrder = 17)
        val candidate = BookCandidate(
            sourceId = source.id, name = "Novel", author = "Author",
            bookUrl = "https://reader.example/book/1", coverUrl = "https://reader.example/cover.jpg",
            latestChapter = "Chapter 10", intro = "Intro", status = "连载",
            kind = "Fantasy", wordCount = "10万字", tocUrl = "https://reader.example/toc",
        )
        val mapped = candidate.toLegadoSearchBook(source, time = 123L)
        assertEquals(candidate.bookUrl, mapped.bookUrl)
        assertEquals(source.id, mapped.origin)
        assertEquals(source.name, mapped.originName)
        assertEquals(LegadoBookType.TEXT, mapped.type)
        assertEquals(candidate.name, mapped.name)
        assertEquals(candidate.author, mapped.author)
        assertEquals(candidate.kind, mapped.kind)
        assertEquals(candidate.wordCount, mapped.wordCount)
        assertEquals(candidate.tocUrl, mapped.tocUrl)
        assertEquals(source.customOrder, mapped.originOrder)
        assertEquals(123L, mapped.time)
    }

    @Test
    fun detailRefreshUpdatesKnownFieldsAndRetainsUnknownSearchBookSnapshot() {
        val source = BookSource(id = "source://one", name = "Source One", baseUrl = "https://source.example/", customOrder = 19)
        val previous = LegadoSearchBook(
            bookUrl = "https://reader.example/book/1", origin = source.id, originName = source.name,
            name = "Old name", author = "Old author", intro = "Old intro",
            rawJson = """{"futureSearchField":{"keep":true}}""",
        )
        val detail = BookDetail(
            sourceId = source.id, name = "New name", author = "New author",
            bookUrl = previous.bookUrl, intro = "New intro", tocUrl = "https://reader.example/toc",
            kind = "Fantasy", wordCount = "20万字",
        )
        val mapped = detail.mergeIntoSearchBook(source.id, source.name, source.customOrder, previous, time = 456L)
        assertEquals("New name", mapped.name)
        assertEquals("New author", mapped.author)
        assertEquals("New intro", mapped.intro)
        assertEquals("Fantasy", mapped.kind)
        assertEquals("20万字", mapped.wordCount)
        assertEquals("https://reader.example/toc", mapped.tocUrl)
        assertEquals("""{"futureSearchField":{"keep":true}}""", mapped.rawJson)
        assertEquals(456L, mapped.time)
    }
}
