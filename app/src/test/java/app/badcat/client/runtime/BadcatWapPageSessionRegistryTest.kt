package app.badcat.client.runtime

import app.badcat.engine.BadcatWapChapterLink
import app.badcat.engine.BadcatWapPageSnapshot
import app.badcat.engine.ChapterContent
import app.badcat.engine.ChapterImageAnchor
import app.badcat.engine.EngineErrorCode
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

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
            val anchors = mutableListOf(ChapterImageAnchor("img", "https://book.example/a.jpg", null, 1))
            BadcatWapPageSessionRegistry.putChapterContent(detail, chapter, ChapterContent("One", "a", imageAnchors = anchors))
            anchors.clear()
            assertEquals(1, BadcatWapPageSessionRegistry.getChapterContent(detail, chapter)?.imageAnchors?.size)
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
