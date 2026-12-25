package app.badcat.client.runtime

import org.junit.Assert.assertEquals
import org.junit.Assert.fail
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.concurrent.CancellationException

class ReaderContentSearchTest {

    @Test
    fun literalSearchReturnsChapterOffsetsAndStableResultAnchors() {
        val content = "标题\nalpha needle beta needle"
        val hits = ReaderContentSearch.search(
            chapterIndex = 3,
            chapterUrl = "chapter-3",
            chapterTitle = "第三章",
            content = content,
            titleLength = 3,
            query = "needle",
            isRegex = false,
        )

        assertEquals(2, hits.size)
        assertEquals("标题\n", hits.first().titlePrefix)
        assertEquals(0, hits.first().matchOrdinal)
        assertEquals("needle", content.substring(
            hits.first().matchStartUtf16,
            hits.first().matchStartUtf16 + hits.first().matchLength,
        ))
        assertNotNull(ReaderContentSearch.resolveMatch(hits.first(), content))
    }

    @Test
    fun regexSearchSupportsVariableLengthMatchesAndRejectsInvalidPatterns() {
        val content = "title\nneedle needled needling"
        val hits = ReaderContentSearch.search(
            chapterIndex = 1,
            chapterUrl = "chapter-1",
            chapterTitle = "第一章",
            content = content,
            titleLength = 6,
            query = "needl(e|ed|ing)",
            isRegex = true,
        )
        assertEquals(listOf("needle", "needled", "needling"), hits.map { hit ->
            content.substring(hit.matchStartUtf16, hit.matchStartUtf16 + hit.matchLength)
        })
        assertTrue(ReaderContentSearch.search(
            chapterIndex = 1,
            chapterUrl = "chapter-1",
            chapterTitle = "第一章",
            content = content,
            titleLength = 6,
            query = "[",
            isRegex = true,
        ).isEmpty())
    }

    @Test
    fun directionalSearchFiltersAroundAnchorAndReversesUpResults() {
        val content = "title\nhit one hit two hit three"
        val first = content.indexOf("hit")
        val second = content.indexOf("hit", first + 1)
        val third = content.indexOf("hit", second + 1)
        val up = ReaderContentSearch.search(
            chapterIndex = 1,
            chapterUrl = "chapter-1",
            chapterTitle = "第一章",
            content = content,
            titleLength = 6,
            query = "hit",
            isRegex = false,
            scope = ReaderContentSearchScope.UP,
            anchorPosition = second,
        )
        val down = ReaderContentSearch.search(
            chapterIndex = 1,
            chapterUrl = "chapter-1",
            chapterTitle = "第一章",
            content = content,
            titleLength = 6,
            query = "hit",
            isRegex = false,
            scope = ReaderContentSearchScope.DOWN,
            anchorPosition = second,
        )

        assertEquals(listOf(second, first), up.map { it.matchStartUtf16 })
        assertEquals(listOf(second, third), down.map { it.matchStartUtf16 })
    }


    @Test
    fun directionalSearchUsesLegadoTitleAndParagraphIndentCoordinates() {
        val content = "第1章 标题\n　　正文第一段\n　　正文第二段"
        val titleLength = content.indexOf("　　正文")
        val hiddenTitle = ReaderContentSearch.directionalContentSearchText(
            content = content,
            titleLength = titleLength,
            displayTitle = "第1章 标题",
            splitTitle = false,
            hideTitle = true,
            isVolume = false,
            paragraphIndent = "　　",
        )
        assertEquals(0, hiddenTitle.second)
        assertEquals("　　正文第一段\n　　正文第二段", hiddenTitle.first)
    }

    @Test
    fun noTitleDirectionalSearchCanAlignTheReaderParagraphIndent() {
        val noTitle = ReaderContentSearch.directionalContentSearchText(
            content = "正文第一段",
            titleLength = 0,
            displayTitle = "",
            splitTitle = false,
            hideTitle = true,
            isVolume = false,
            paragraphIndent = "　　",
        )
        val alreadyIndented = ReaderContentSearch.directionalContentSearchText(
            content = "　　自定义正文",
            titleLength = 0,
            displayTitle = "",
            splitTitle = false,
            hideTitle = true,
            isVolume = false,
            paragraphIndent = "　　",
            indentFirstBodyWhenNoTitle = false,
        )
        assertEquals("　　正文第一段", noTitle.first)
        assertEquals("　　自定义正文", alreadyIndented.first)
    }

    @Test
    fun searchChecksCancellationWhileEnumeratingMatches() {
        var checks = 0
        try {
            ReaderContentSearch.search(
                chapterIndex = 1,
                chapterUrl = "chapter-1",
                chapterTitle = "第一章",
                content = "hit hit hit hit",
                titleLength = 0,
                query = "hit",
                isRegex = false,
                checkActive = {
                    checks++
                    if (checks > 2) throw CancellationException("cancelled")
                },
            )
            fail("Expected cancellation to stop result enumeration")
        } catch (_: CancellationException) {
            assertTrue(checks > 2)
        }
    }

    @Test
    fun upwardSearchReversesEarlierChapterHitsWithoutDirectionalFiltering() {
        val content = "title\nhit one hit two hit three"
        val first = content.indexOf("hit")
        val second = content.indexOf("hit", first + 1)
        val third = content.indexOf("hit", second + 1)
        val hits = ReaderContentSearch.search(
            chapterIndex = 2,
            chapterUrl = "chapter-2",
            chapterTitle = "第二章",
            content = content,
            titleLength = 6,
            query = "hit",
            isRegex = false,
            scope = ReaderContentSearchScope.ALL,
            reverseResults = true,
        )

        assertEquals(listOf(third, second, first), hits.map { it.matchStartUtf16 })
        assertEquals(listOf(2, 1, 0), hits.map { it.matchOrdinal })
    }

    @Test
    fun directionalSearchAnchorRebuildKeepsSyntheticFirstParagraphIndent() {
        val body = "正文 needle 继续"
        val (searchText, titleLength) = ReaderContentSearch.directionalContentSearchText(
            content = body,
            titleLength = 0,
            displayTitle = "",
            splitTitle = false,
            hideTitle = true,
            isVolume = false,
            paragraphIndent = "　　",
        )
        val searchPrefix = searchText.removeSuffix(body)
        val hit = ReaderContentSearch.search(
            chapterIndex = 4,
            chapterUrl = "chapter-4",
            chapterTitle = "第五章",
            content = searchText,
            titleLength = titleLength,
            query = "needle",
            isRegex = false,
            searchPrefix = searchPrefix,
        ).single()

        val rebuilt = hit.searchPrefix + body
        assertEquals(searchText, rebuilt)
        val match = ReaderContentSearch.resolveMatch(hit, rebuilt)
        assertEquals(searchText.indexOf("needle"), match?.first)
        assertEquals(body.indexOf("needle"), (match?.first ?: 0) - hit.searchPrefix.length)
    }

    @Test
    fun changedTextCanResolveOnlyAUniqueContextAnchor() {
        val original = "title\nprefix needle suffix"
        val hit = ReaderContentSearch.search(
            chapterIndex = 1,
            chapterUrl = "chapter-1",
            chapterTitle = "第一章",
            content = original,
            titleLength = 6,
            query = "needle",
            isRegex = false,
        ).single()

        val changed = "title\nchanged prefix needle suffix"
        assertEquals(changed.indexOf("needle"), ReaderContentSearch.resolveMatch(hit, changed)?.first)
        val ambiguous = "title\nprefix needle suffix\nprefix needle suffix"
        assertNull(ReaderContentSearch.resolveMatch(hit, ambiguous))
    }
}
