package app.badcat.client.runtime

import app.badcat.engine.BadcatWapChapterLink
import app.badcat.engine.BadcatWapPageSnapshot
import app.badcat.engine.ChapterContent
import app.badcat.engine.ChapterImageAnchor
import app.badcat.engine.ChapterLinkAnchor
import app.badcat.engine.ChapterDocumentAnchor
import app.badcat.engine.EffectiveReplaceRuleSnapshot
import app.badcat.engine.ProcessedBookContent
import app.badcat.engine.EngineErrorCode
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class BadcatWapPageSessionRegistryTest {
    @Test
    fun storesBoundedSnapshotsWithoutRawHtmlAndReturnsDefensiveChapterLists() {
        BadcatWapPageSessionRegistry.clearForTests()
        try {
            val chapters = mutableListOf(BadcatWapChapterLink(0, "第一章", "https://book.example/c/1"))
            val snapshot = BadcatWapPageSnapshot(
                detailUrl = "https://book.example/detail",
                bookName = "Novel",
                author = "Author",
                chapters = chapters,
                tocErrorCode = null,
            )
            BadcatWapPageSessionRegistry.put(snapshot)
            chapters.clear()
            val first = BadcatWapPageSessionRegistry.get(snapshot.detailUrl)
            assertEquals(1, first?.chapters?.size)
            assertEquals("Novel", first?.bookName)
            assertNull(BadcatWapPageSessionRegistry.get("https://other.example/detail"))
        } finally {
            BadcatWapPageSessionRegistry.clearForTests()
        }
    }

    @Test
    fun storesParsedChapterContentDefensivelyAndRequiresSession() {
        BadcatWapPageSessionRegistry.clearForTests()
        try {
            val detail = "https://book.example/detail"
            val chapter = "https://book.example/chapter/1"
            BadcatWapPageSessionRegistry.put(BadcatWapPageSnapshot(detail, "Novel", null, emptyList()))
            val images = mutableListOf(
                ChapterImageAnchor("img-1", "https://book.example/a.jpg", null, 1),
                ChapterImageAnchor("img-2", "https://book.example/b.jpg", null, 2),
            )
            val links = mutableListOf(
                ChapterLinkAnchor("link-1", "https://book.example/next", 0, 1),
                ChapterLinkAnchor("link-2", "https://book.example/other", 1, 2),
            )
            val documentAnchors = mutableListOf(
                ChapterDocumentAnchor("top", 0),
                ChapterDocumentAnchor("middle", 1),
            )
            val nextPages = mutableListOf("https://book.example/page/2", "https://book.example/page/3")
            val processedTexts = mutableListOf("paragraph one", "paragraph two")
            val replaceRules = mutableListOf(
                EffectiveReplaceRuleSnapshot(1L, "trim", pattern = "before", replacement = "after"),
            )
            BadcatWapPageSessionRegistry.putChapterContent(
                detail,
                chapter,
                ChapterContent(
                    "One",
                    "ab",
                    imageAnchors = images,
                    nextPageUrls = nextPages,
                    linkAnchors = links,
                    documentAnchors = documentAnchors,
                    bookContent = ProcessedBookContent(
                        sameTitleRemoved = false,
                        textList = processedTexts,
                        effectiveReplaceRules = replaceRules,
                    ),
                ),
            )
            images.clear()
            links.clear()
            documentAnchors.clear()
            nextPages.clear()
            processedTexts.clear()
            replaceRules.clear()

            val firstRead = BadcatWapPageSessionRegistry.getChapterContent(detail, chapter)
            assertEquals(2, firstRead?.imageAnchors?.size)
            assertEquals(2, firstRead?.linkAnchors?.size)
            assertEquals(2, firstRead?.documentAnchors?.size)
            assertEquals(2, firstRead?.nextPageUrls?.size)
            assertEquals(2, firstRead?.bookContent?.textList?.size)
            assertEquals(1, firstRead?.bookContent?.effectiveReplaceRules?.size)
            assertTrue(runCatching { firstRead?.imageAnchors?.let { (it as MutableList).clear() } }.isFailure)
            assertTrue(runCatching { firstRead?.nextPageUrls?.let { (it as MutableList).clear() } }.isFailure)
            assertTrue(runCatching { firstRead?.linkAnchors?.let { (it as MutableList).clear() } }.isFailure)
            assertTrue(runCatching { firstRead?.documentAnchors?.let { (it as MutableList).clear() } }.isFailure)
            assertTrue(runCatching { firstRead?.bookContent?.textList?.let { (it as MutableList).clear() } }.isFailure)
            assertTrue(runCatching { firstRead?.bookContent?.effectiveReplaceRules?.let { (it as MutableList).clear() } }.isFailure)
            val secondRead = BadcatWapPageSessionRegistry.getChapterContent(detail, chapter)
            assertEquals(2, secondRead?.linkAnchors?.size)
            assertEquals(2, secondRead?.documentAnchors?.size)
            assertEquals(2, secondRead?.bookContent?.textList?.size)
            assertEquals(1, secondRead?.bookContent?.effectiveReplaceRules?.size)
            assertNull(BadcatWapPageSessionRegistry.getChapterContent("https://other/detail", chapter))
            assertNull(BadcatWapPageSessionRegistry.getChapterContent("https://missing/detail", chapter))
        } finally { BadcatWapPageSessionRegistry.clearForTests() }
    }

    @Test
    fun clearingDetailSessionAlsoClearsItsChapterContent() {
        BadcatWapPageSessionRegistry.clearForTests()
        try {
            val detail = "https://book.example/detail"
            val chapter = "https://book.example/chapter/1"
            BadcatWapPageSessionRegistry.put(BadcatWapPageSnapshot(detail, "Novel", null, emptyList()))
            BadcatWapPageSessionRegistry.putChapterContent(detail, chapter, ChapterContent("One", "text"))
            BadcatWapPageSessionRegistry.clear(detail)
            assertNull(BadcatWapPageSessionRegistry.getChapterContent(detail, chapter))
        } finally { BadcatWapPageSessionRegistry.clearForTests() }
    }

    @Test
    fun evictsLeastRecentlyUsedSessionsAtTheConfiguredBound() {
        BadcatWapPageSessionRegistry.clearForTests()
        try {
            repeat(9) { index ->
                val url = "https://book.example/detail/$index"
                BadcatWapPageSessionRegistry.put(
                    BadcatWapPageSnapshot(
                        detailUrl = url,
                        bookName = "Novel $index",
                        author = null,
                        chapters = emptyList(),
                        tocErrorCode = EngineErrorCode.NOT_FOUND,
                        tocErrorMessage = "TOC not on detail page",
                    ),
                )
            }
            assertNull(BadcatWapPageSessionRegistry.get("https://book.example/detail/0"))
            assertEquals("Novel 8", BadcatWapPageSessionRegistry.get("https://book.example/detail/8")?.bookName)
        } finally {
            BadcatWapPageSessionRegistry.clearForTests()
        }
    }
}
